package MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis;

import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlantMonolithic;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.BoolExpr;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.DPA;
import MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.DPATransition;
import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;

import java.util.*;

import static MTSTools.ac.ic.doc.mtstools.model.operations.LTLSynthesis.parser.Kind.*;

/**
 * Producto síncrono simbólico entre un SymbolicPlantMonolithic (LTS + fluents)
 * y un DPA, siguiendo la definición:
 *
 *   δ_P((s,q), a) = (δ(s,a),  δ_D(q, L(δ(s,a))))
 *   c_P(s,q)     = c(q)
 *
 * El resultado es un LTS simbólico extendido con prioridades.
 * Estructura dual a SymbolicPlantMonolithic pero NO implementa SymbolicPlant:
 * es una clase separada, orientada a síntesis de paridad.
 */
public class SymbolicParityLTS {

    // ---------------- Referencias / contexto ----------------
    private final BDDFactory factory;
    private final SymbolicPlantMonolithic plant;
    private final DPA dpa;

    // ---------------- Variables BDD ----------------
    /** Variables del plant (heredadas, no redeclaradas) + nuevas del DPA. */
    private final int[] dpaStateVars;
    private final int[] dpaNextStateVars;
    private final int qBits;

    /** BDDs agregados útiles para quantificación. */
    private final BDD dpaStateVarsBDD;       // ∧ dpaStateVars
    private final BDD dpaNextStateVarsBDD;   // ∧ dpaNextStateVars

    // ---------------- Resultado del producto ----------------
    private final BDD initial;               // plant.initial ∧ (q = q0)
    private final BDD composedTransitions;   // T((s,q), a, (s',q'))

    // ---------------- Prioridades (ambas representaciones) ----------------
    /** priorityByDpaState[q] = c(q). Indexado por valor decimal de q. */
    private final int[] priorityByDpaState;

    /** statesWithPriority[k] = BDD sobre dpaStateVars de todos los q con c(q)=k. */
    private final BDD[] statesWithPriority;

    private final int maxPriority;


    public SymbolicParityLTS(SymbolicPlantMonolithic plant, DPA dpa) {
        this.plant = plant;
        this.dpa = dpa;
        this.factory = plant.getFactory();

        int numQ = dpa.numStates;
        this.qBits = Math.max(1, (int) Math.ceil(Math.log(numQ) / Math.log(2)));

        // 1. Reservar variables BDD nuevas para q y q' (intercaladas al final)
        int base = factory.varNum();
        factory.setVarNum(base + 2 * qBits);
        this.dpaStateVars     = new int[qBits];
        this.dpaNextStateVars = new int[qBits];
        for (int i = 0; i < qBits; i++) {
            dpaStateVars[i]     = base + 2 * i;
            dpaNextStateVars[i] = base + 2 * i + 1;
        }

        // BDDs agregados (cubos) para quantificación existencial
        this.dpaStateVarsBDD     = conjunctOfVars(dpaStateVars);
        this.dpaNextStateVarsBDD = conjunctOfVars(dpaNextStateVars);

        // 2. Mapa AP → BDD sobre NEXT-state vars del plant
        Map<String, BDD> apToNextBDD = buildApToNextBDD();

        // 3. Estado inicial del producto
//        BDD q0BDD = encodeDpaState(dpa.initialStateId(), dpaStateVars);
        this.initial = plant.getInitial().and(factory.one());

        // 4. Relación de transición del producto
        this.composedTransitions = buildTransitions(apToNextBDD);

        // 5. Prioridades (dos representaciones)
        this.priorityByDpaState = new int[numQ];
        int max = 0;
        for (int q = 0; q < numQ; q++) {
            priorityByDpaState[q] = dpa.priorityByState[q];
            if (priorityByDpaState[q] > max) max = priorityByDpaState[q];
        }
        this.maxPriority = max;

        this.statesWithPriority = new BDD[max + 1];
        for (int k = 0; k <= max; k++) statesWithPriority[k] = factory.zero();
        for (int q = 0; q < numQ; q++) {
            int k = priorityByDpaState[q];
            statesWithPriority[k] = statesWithPriority[k].or(encodeDpaState(q, dpaStateVars));
        }
    }

    // ==================== Construcción ====================

    /** Arma el mapa nombre-de-AP → BDD sobre nextStateVars del plant. */
    private Map<String, BDD> buildApToNextBDD() {
        Map<String, BDD> plantFluents = new HashMap<>();
        Map<String, BDD> result = new HashMap<>();
        for (String ap : dpa.aps) {
            BDD fluentNext = plantFluents.get(ap);
            if (fluentNext == null) {
                throw new IllegalArgumentException(
                        "AP '" + ap + "' del DPA no corresponde a ningún fluent del plant. " +
                                "Fluents disponibles: " + plantFluents.keySet());
            }
            result.put(ap, fluentNext);
        }
        return result;
    }

    /** T((s,q), a, (s',q')) = OR_edge [ plantT ∧ q=src ∧ q'=dst ∧ cond(L(s')) ]. */
    private BDD buildTransitions(Map<String, BDD> apToNextBDD) {
        BDD plantT = plant.getComposedTransitions();
        BDD result = factory.zero();

        for (DPATransition e : dpa.transitions) {
            BDD qSrc = encodeDpaState(e.source, dpaStateVars);
            BDD qDst = encodeDpaState(e.target, dpaNextStateVars);
            BDD cond = translateCond(e.condition, apToNextBDD);

            // plantT ∧ qSrc ∧ qDst ∧ cond
            BDD edge = plantT.and(qSrc).and(qDst).and(cond);
            result = result.or(edge);

            // Liberación de intermedios que no vuelvo a usar
            qSrc.free(); qDst.free(); cond.free(); edge.free();
        }
        return result;
    }

    /** Traduce el árbol BoolExpr a una BDD sobre las next-state vars del plant. */
    private BDD translateCond(BoolExpr cond, Map<String, BDD> apToNextBDD) {
        switch (cond.getKind()) {
            case TRUE:  return factory.one();
            case FALSE: return factory.zero();
            case AP: {
                String apName = dpa.aps.get(cond.apIndex);
                return apToNextBDD.get(apName).id();
            }
            case NOT:
                return translateCond(cond.children.get(0), apToNextBDD).not();
            case AND: {
                BDD r = factory.one();
                for (BoolExpr c : cond.children)
                    r = r.andWith(translateCond(c, apToNextBDD));
                return r;
            }
            case OR: {
                BDD r = factory.zero();
                for (BoolExpr c : cond.children)
                    r = r.orWith(translateCond(c, apToNextBDD));
                return r;
            }
            default:
                throw new IllegalStateException("Nodo BoolExpr desconocido: " + cond.getKind());
        }
    }

    // ==================== Helpers ====================

    /** Codifica q ∈ ℕ como conjunción de literales sobre el array de vars dado. */
    private BDD encodeDpaState(int q, int[] vars) {
        BDD res = factory.one();
        for (int i = 0; i < vars.length; i++) {
            boolean bit = ((q >> i) & 1) == 1;
            res = res.andWith(bit ? factory.ithVar(vars[i]) : factory.nithVar(vars[i]));
        }
        return res;
    }

    /** Cubo ∧ v_i para los vars dados (útil para quantificación existencial). */
    private BDD conjunctOfVars(int[] vars) {
        BDD r = factory.one();
        for (int v : vars) r = r.andWith(factory.ithVar(v));
        return r;
    }

    // ==================== Getters ====================

    public BDDFactory getFactory()              { return factory; }
    public BDD getInitial()                     { return initial; }
    public BDD getComposedTransitions()         { return composedTransitions; }

    public int[] getDpaStateVars()              { return dpaStateVars; }
    public int[] getDpaNextStateVars()          { return dpaNextStateVars; }
    public BDD getDpaStateVarsBDD()             { return dpaStateVarsBDD; }
    public BDD getDpaNextStateVarsBDD()         { return dpaNextStateVarsBDD; }

    /** c(q) indexado por estado del DPA. */
    public int[] getPriorityByDpaState()        { return priorityByDpaState; }

    /** statesWithPriority[k] = {q : c(q)=k}, como BDD sobre dpaStateVars. */
    public BDD[] getStatesWithPriority()        { return statesWithPriority; }

    public int getMaxPriority()                 { return maxPriority; }

    /** Referencias al plant y DPA originales por si alguien los necesita. */
    public SymbolicPlantMonolithic getPlant()   { return plant; }
    public DPA getDPA()                     { return dpa; }
}