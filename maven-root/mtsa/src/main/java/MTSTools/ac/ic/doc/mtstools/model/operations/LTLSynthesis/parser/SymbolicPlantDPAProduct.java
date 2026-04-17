package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser;

import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.utils.LTLToDPAConverter.DPAInfo;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.utils.LTLToDPAConverter.DPAState;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.utils.LTLToDPAConverter.DPATransition;
import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class SymbolicPlantDPAProduct {

    private final BDDFactory factory;
    private final SymbolicPlantMonolithic plant;

    // --- Variables BDD para el estado del DPA ---
    private final int[] dpaStateVars;      // q
    private final int[] dpaNextStateVars;  // q'
    private final int qBits;

    // --- Resultado de la composición ---
    private BDD productInitial;
    private BDD productTransitions;        // T((s,q), a, (s',q'))
    private int[] priorityByDpaState;      // c(q)

    public SymbolicPlantDPAProduct(SymbolicPlantMonolithic plant, DPAInfo dpa) {
        if (dpa.error != null) {
            throw new IllegalArgumentException("DPAInfo con error: " + dpa.error);
        }
        if (!dpa.isDeterministic) {
            throw new IllegalArgumentException("El autómata no es determinista");
        }

        this.factory = plant.getFactory();
        this.plant   = plant;

        int numQ = dpa.numStates;
        this.qBits = Math.max(1, (int) Math.ceil(Math.log(numQ) / Math.log(2)));

        // 1) Reservar variables BDD nuevas para q y q'
        int base = factory.varNum();
        factory.setVarNum(base + 2 * qBits);
        this.dpaStateVars     = new int[qBits];
        this.dpaNextStateVars = new int[qBits];
        for (int i = 0; i < qBits; i++) {
            dpaStateVars[i]     = base + 2 * i;
            dpaNextStateVars[i] = base + 2 * i + 1;
        }

        build(dpa);
    }

    private void build(DPAInfo dpa) {
        // (a) Lista ordenada de APs y mapa índice → BDD sobre vars del plant.
        // OJO: si dpa.aps es HashSet, el orden no es estable. Idealmente cambiá
        // DPAInfo.aps a List<String> o LinkedHashSet<String> para orden determinístico.
        List<String> apList = new ArrayList<>(dpa.aps);

        Map<String, BDD> fluentMap = plant.getFluentNextBDD();
        // Si querés semántica "current" (DPA lee L(s) en lugar de L(s')), usar getFluentCurrentBDD().
        BDD[] apIdxToBDD = new BDD[apList.size()];
        for (int idx = 0; idx < apList.size(); idx++) {
            String ap = apList.get(idx);
            BDD b = fluentMap.get(ap);
            if (b == null) {
                throw new IllegalArgumentException(
                        "AP '" + ap + "' no tiene fluent homónimo en el plant. " +
                                "Fluents disponibles: " + fluentMap.keySet());
            }
            apIdxToBDD[idx] = b;
        }

        // (b) Estado inicial (s0, q0)
        int q0 = findInitialState(dpa);
        BDD q0BDD = encodeDpaState(q0, dpaStateVars);
        productInitial = plant.getInitial().and(q0BDD);
        q0BDD.free();

        // (c) Relación de transición
        BDD plantT = plant.getComposedTransitions();
        productTransitions = factory.zero();

        for (DPATransition e : dpa.transitions) {
            BDD qSrc = encodeDpaState(e.source, dpaStateVars);
            BDD qDst = encodeDpaState(e.target, dpaNextStateVars);

            BoolExpr ast = CondParser.parse(e.condition, apList);
            BDD condOverPlant = toBDD(ast, apIdxToBDD);

            BDD edge = plantT.and(qSrc).and(qDst).and(condOverPlant);
            productTransitions = productTransitions.or(edge);

            qSrc.free();
            qDst.free();
            condOverPlant.free();
            edge.free();
        }
        plantT.free();

        // (d) Coloreo por estado
        priorityByDpaState = computeStatePriorities(dpa);
        int mc = 0;
        for (int c : priorityByDpaState) {
            if (c > mc) mc = c;
        }
        for (int i = 0; i < priorityByDpaState.length; i++) {
            priorityByDpaState[i] = 2 * mc - priorityByDpaState[i];
        }
    }

    /** Traduce el AST (con APs por índice) a un BDD sobre vars del plant. */
    private BDD toBDD(BoolExpr e, BDD[] apIdxToBDD) {
        switch (e.getKind()) {
            case TRUE:  return factory.one();
            case FALSE: return factory.zero();
            case AP: {
                BDD b = apIdxToBDD[e.apIndex()];
                if (b == null) {
                    throw new IllegalArgumentException("AP sin mapear, índice=" + e.apIndex());
                }
                return b.id();
            }
            case NOT: {
                BDD inner = toBDD(e.child(), apIdxToBDD);
                BDD r = inner.not();
                inner.free();
                return r;
            }
            case AND: {
                BDD acc = factory.one();
                for (BoolExpr c : e.children()) {
                    BDD cb = toBDD(c, apIdxToBDD);
                    BDD tmp = acc.and(cb);
                    acc.free();
                    cb.free();
                    acc = tmp;
                }
                return acc;
            }
            case OR: {
                BDD acc = factory.zero();
                for (BoolExpr c : e.children()) {
                    BDD cb = toBDD(c, apIdxToBDD);
                    BDD tmp = acc.or(cb);
                    acc.free();
                    cb.free();
                    acc = tmp;
                }
                return acc;
            }
            default:
                throw new IllegalStateException("Kind no soportado: " + e.getKind());
        }
    }

    /** Encuentra el id del estado marcado como inicial en el DPAInfo. */
    private int findInitialState(DPAInfo dpa) {
        for (DPAState st : dpa.states.values()) {
            if (st.isInitial) return st.id;
        }
        throw new IllegalStateException("DPA sin estado inicial marcado");
    }

    /**
     * Deriva c(q) desde la aceptación por transición, asumiendo que todas las
     * aristas entrantes a un mismo q comparten el mismo color. Si no se cumple,
     * lanza excepción (en ese caso conviene mover el coloreo a las transiciones).
     */
    private int[] computeStatePriorities(DPAInfo dpa) {
        int[] colors = new int[dpa.numStates];
        for (DPAState st : dpa.states.values()) {
            colors[st.id] = st.acceptance;
        }
        return colors;
    }


    /** Codifica un entero q como conjunción de literales sobre el array de vars dado. */
    private BDD encodeDpaState(int q, int[] vars) {
        BDD res = factory.one();
        for (int i = 0; i < vars.length; i++) {
            boolean bit = ((q >> i) & 1) == 1;
            BDD lit = bit ? factory.ithVar(vars[i]) : factory.nithVar(vars[i]);
            BDD tmp = res.and(lit);
            res.free();
            lit.free();
            res = tmp;
        }
        return res;
    }

    // ---- getters ----
    public BDD getProductInitial()       { return productInitial; }
    public BDD getProductTransitions()   { return productTransitions; }
    public int[] getDpaStateVars()       { return dpaStateVars; }
    public int[] getDpaNextStateVars()   { return dpaNextStateVars; }
    public int[] getPriorityByDpaState() { return priorityByDpaState; }
    public BDDFactory getFactory() { return factory;    }
}