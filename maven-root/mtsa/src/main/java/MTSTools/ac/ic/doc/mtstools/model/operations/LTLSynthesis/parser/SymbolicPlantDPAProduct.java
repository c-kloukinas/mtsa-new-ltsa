package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser;

import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.BoolExpr;
import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;

import java.util.HashMap;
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

    public SymbolicPlantDPAProduct(SymbolicPlantMonolithic plant, DPA dpa) {
        this.factory = plant.getFactory();   // getter a agregar
        this.plant   = plant;

        int numQ = dpa.numStates();
        this.qBits = Math.max(1, (int) Math.ceil(Math.log(numQ) / Math.log(2)));

        // 1) Reservar variables BDD nuevas para q y q'
        int base = factory.varNum();
        factory.setVarNum(base + 2 * qBits);
        this.dpaStateVars     = new int[qBits];
        this.dpaNextStateVars = new int[qBits];
        for (int i = 0; i < qBits; i++) {
            dpaStateVars[i]     = base + 2*i;
            dpaNextStateVars[i] = base + 2*i + 1;
        }

        build(dpa);
    }

    private void build(DPA dpa) {
        BDD[] apToNextBDD = new BDD[dpa.aps.size()];
        for (int i = 0; i < dpa.aps.size(); i++) {
            String ap = dpa.aps.get(i);
            BDD fluentNext = plant.getNextJi_sys().get(0); // TODO: cambiar esto a que use el fluent de esa AP
            if (fluentNext == null)
                throw new IllegalArgumentException("AP '" + ap + "' no mapea a ningún fluent del plant");
            apToNextBDD[i] = fluentNext;
        }
        // === (a) Mapa AP → BDD sobre NEXT-state vars del plant ===
        // porque δ_P usa L(δ(s,a)) = fluents en el estado destino
//        for (String ap : dpa.getAtomicPropositions()) {
//            BDD fluentNext = plant.getFluentToNextMarkingBDD().get(ap);
//            if (fluentNext == null)
//                throw new IllegalArgumentException("AP '" + ap + "' no mapea a ningún fluent del plant");
//            apToNextBDD.put(ap, fluentNext);
//        }

        // === (b) Estado inicial: (s0, q0) ===
//        BDD q0BDD = encodeDpaState(dpa.initialState(), dpaStateVars);
//        productInitial = plant.getInitial().and(q0BDD);
//
//        // === (c) Relación de transición ===
//        // Recorremos cada arista del DPA y la "pegamos" a las transiciones del plant
//        BDD plantT = plant.getComposedTransitions();
//        productTransitions = factory.zero();
//
//        for (DpaEdge e : dpa.edges()) {          // (src, dst, cond, acc)
//            // Codificar src y dst del DPA
//            BDD qSrc  = encodeDpaState(e.src, dpaStateVars);
//            BDD qDst  = encodeDpaState(e.dst, dpaNextStateVars);
//
//            // Traducir la condición booleana sobre APs a una BDD sobre NEXT plant vars
//            BDD condOverPlant = translateCond(e.cond, apToNextBDD);
//
//            // Arista del producto: plantT ∧ qSrc ∧ qDst ∧ cond(nextPlant)
//            BDD edgeBDD = plantT.and(qSrc).and(qDst).and(condOverPlant);
//            productTransitions = productTransitions.or(edgeBDD);
//        }
//
//        // === (d) Coloreo por estado del DPA ===
//        priorityByDpaState = new int[dpa.numStates()];
//        for (int q = 0; q < dpa.numStates(); q++) {
//            priorityByDpaState[q] = dpa.priorityOf(q);  // c(q)
//        }
    }

    /** Codifica un entero q como conjunción de literales sobre el array de vars dado. */
    private BDD encodeDpaState(int q, int[] vars) {
        BDD res = factory.one();
        for (int i = 0; i < vars.length; i++) {
            boolean bit = ((q >> i) & 1) == 1;
            res = res.and(bit ? factory.ithVar(vars[i]) : factory.nithVar(vars[i]));
        }
        return res;
    }

    /**
     * Traduce recursivamente una condición booleana del DPA (árbol AND/OR/NOT/AP)
     * a una BDD sobre las next-state vars del plant, sustituyendo cada AP
     * por su marking-BDD en next-state.
     */
    private BDD translateCond(BoolExpr cond, Map<String, BDD> apToNextBDD) {

        switch (cond.kind()) {
            case TRUE:  return factory.one();
            case FALSE: return factory.zero();
            case AP:    return apToNextBDD.get(cond.apIndex).id();
            case NOT:   return translateCond(cond.child(), apToNextBDD).not();
            case AND: {
                BDD r = factory.one();
                for (BoolExpr c : cond.children())
                    r = r.and(translateCond(c, apToNextBDD));
                return r;
            }
            case OR: {
                BDD r = factory.zero();
                for (BoolExpr c : cond.children())
                    r = r.or(translateCond(c, apToNextBDD));
                return r;
            }
            default: throw new IllegalStateException("Nodo desconocido: " + cond.kind());
        }
    }

    // ---- getters ----
    public BDD getProductInitial()       { return productInitial; }
    public BDD getProductTransitions()   { return productTransitions; }
    public int[] getDpaStateVars()       { return dpaStateVars; }
    public int[] getDpaNextStateVars()   { return dpaNextStateVars; }
    public int[] getPriorityByDpaState() { return priorityByDpaState; }
}