package MTSTools.ac.ic.doc.mtstools.model;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import net.sf.javabdd.*;
import java.util.*;

public class SymbolicPlantMonolithic implements SymbolicPlant {

    private final List<SymbolicComponent> components;
    private final BDDFactory factory;
    private final List<Map<String, Integer>> labelMaps;
    private final Set<String> alphabet = new HashSet<>();
    private final BDD initial;
    public Set<Integer> fluentVars = new HashSet<>();
    /** Single composed transition relation (state, label, next-state) */
    private BDD composedTransitions;

    /** Justice sets (system) */
    private final List<BDD> Ji_sys = new ArrayList<>();
    private final List<BDD> nextJi_sys = new ArrayList<>();

    private final List<BDD> Ji_env = new ArrayList<>();
    private final List<BDD> nextJi_env = new ArrayList<>();

    private int[] labelVars;
    public Map<Integer, String> intToLabel = new HashMap<>();


    public SymbolicPlantMonolithic(List<LTS<Long, String>> ltss,
                                   Set<LTS<Long, String>> assumptions,
                                   Set<LTS<Long, String>> guarantees) {

        this.labelMaps = new ArrayList<>();
        for (LTS<Long,String> lts : ltss) {
            Map<String,Integer> encoding = encodeAlphabet(lts.getActions());
            labelMaps.add(encoding);
        }

        // ---------------------------------------
        // 1. Compute number of BDD vars required
        // ---------------------------------------
        int totalVars = 0;
        List<Integer> bitWidths = new ArrayList<>();
        List<Integer> labelBits = new ArrayList<>();

        for (int k = 0; k < ltss.size(); k++) {
            LTS<Long,String> lts = ltss.get(k);
            lts.removeAction("tau");

            int nStates = lts.getStates().size();
            int stateBits = Math.max(1, (int) Math.ceil(Math.log(nStates) / Math.log(2)));
            bitWidths.add(stateBits);

            totalVars += stateBits * 2;         // curr + next state bits

            alphabet.addAll(lts.getActions());
        }
        int alphabetSize = alphabet.size();
        int lBits = Math.max(1, (int) Math.ceil(Math.log(alphabetSize) / Math.log(2)));
        totalVars += lBits;
        Map<String,Integer> encoding = encodeAlphabet(alphabet);

        // ---------------------------------------
        // 2. Init BDD factory
        // ---------------------------------------
        factory = JFactory.init(5_000_000, 500_000);
        factory.setIncreaseFactor(2);
        factory.setMinFreeNodes(0.20);
        factory.setVarNum(totalVars);

        // ---------------------------------------
        // 3. Build components
        // ---------------------------------------
        components = new ArrayList<>();
        int offset = lBits;

        for (int k = 0; k < ltss.size(); k++) {
            LTS<Long,String> lts = ltss.get(k);
            int sBits = bitWidths.get(k);

            SymbolicComponent comp =
                    new SymbolicComponent(lts, factory, offset, sBits, lBits, encoding, alphabet);

            components.add(comp);
            offset += sBits * 2;

            // Collect justice sets
            if (lts instanceof MarkedLTS) {
                if(assumptions.contains(lts)){
                    Ji_env.add(comp.getMarkedStatesBDD());
                    nextJi_env.add(comp.getNextMarkedStatesBDD());
                }
                if(guarantees.contains(lts)){
                    Ji_sys.add(comp.getMarkedStatesBDD());
                    nextJi_sys.add(comp.getNextMarkedStatesBDD());
                }
                for (int v : comp.getStateVars()) { fluentVars.add(v); }
                for (int v : comp.getNextStateVars()) { fluentVars.add(v); }
            }
        }

        for (Map.Entry<String, Integer> e : getComponents().get(0).labelToInt.entrySet()) {
            intToLabel.put(e.getValue(), e.getKey());
        }

        // initial states
        List<Long> initialStatesOfLTSs = new ArrayList<>();
        for(LTS<Long, String> automata : ltss) {
            initialStatesOfLTSs.add(automata.getInitialState());
        }
        initial = encodeInitialState(initialStatesOfLTSs);
    }

    private Map<String,Integer> encodeAlphabet(Set<String> actions) {
        Map<String,Integer> map = new HashMap<>();

        int counter = 0;
        for (String a : actions) {
            map.put(a, counter++);
        }
        return map;
    }

    public void setComposedTransitions(BDD transitions){ composedTransitions = transitions; }


    // ================================================================
    // PARALLEL COMPOSITION USING ENCODED TRANSITIONS
    // ================================================================
    public BDD composeParallelTransitions() {

        BDD result = factory.one();

        for (SymbolicComponent comp : components) {
            // Each component provides: state(x), label(l), next-state(x'), next-label(l')
            // The composition is simply conjunction across all components
            BDD t = comp.getTransitionBDD();
            result.andWith(t);
        }

        composedTransitions = result.id();
        return result;
    }


    /* ============================
       LABEL ENCODING
       ============================ */

    private BDD encodeLabel(int labelId) {
        BDD b = factory.one();
        for (int i = 0; i < labelVars.length; i++) {
            boolean bit = ((labelId >> i) & 1) != 0;
            BDD lit = bit ? factory.ithVar(labelVars[i])
                    : factory.nithVar(labelVars[i]);
            BDD tmp = b.and(lit);
            b.free();
            lit.free();
            b = tmp;
        }
        return b;
    }

    public BDD getComposedTransitions() {
        return composedTransitions.id();
    }


    // ================================================================
    // ACCESSORS
    // ================================================================
    public BDDFactory getFactory() { return factory; }

    public List<SymbolicComponent> getComponents() {
        return components;
    }

    public int[] getLblVars() {
        int total = components.get(0).labelVars.length;
        int[] vars = new int[total];

        int off = 0;
        SymbolicComponent c = components.get(0);
        System.arraycopy(c.labelVars, 0, vars, off, c.labelVars.length);
        return vars;
    }

    public int[] getStateVars() {
        int total = components.stream().mapToInt(c -> c.stateVars.length).sum();
        int[] vars = new int[total];

        int off = 0;
        for (SymbolicComponent c : components) {
            System.arraycopy(c.stateVars, 0, vars, off, c.stateVars.length);
            off += c.stateVars.length;
        }
        return vars;
    }

    public int[] getNextStateVars() {
        int total = components.stream().mapToInt(c -> c.nextStateVars.length).sum();
        int[] vars = new int[total];

        int off = 0;
        for (SymbolicComponent c : components) {
            System.arraycopy(c.nextStateVars, 0, vars, off, c.nextStateVars.length);
            off += c.nextStateVars.length;
        }
        return vars;
    }

    public List<BDD> getJi_sys() { return Ji_sys; }
    public List<BDD> getNextJi_sys() { return nextJi_sys; }
    public List<BDD> getJi_env() { return Ji_env; }
    public List<BDD> getNextJi_env() { return nextJi_env; }

    public BDD encodeInitialState(List<Long> initialStatesOfLTSs) {
        BDDFactory factory = this.factory;
        BDD bdd = factory.one();
        int compNum=0;
        for (SymbolicComponent comp : components) {
            BDD initialStateInBDD = comp.encodeState(initialStatesOfLTSs.get(compNum));
            compNum++; bdd.andWith(initialStateInBDD);
        }
        return bdd;
    }

    public BDD computeReachableStates(BDD initialStates) {
        BDDFactory f = this.factory;

        // 1. Crear el conjunto de variables a cuantificar (Estado Actual + Etiquetas)
        BDD varsToEliminate = f.one();
        for (int v : getStateVars()) {
            varsToEliminate.andWith(f.ithVar(v));
        }
        for (int v : getLblVars()) {
            varsToEliminate.andWith(f.ithVar(v));
        }

        // 2. Crear el mapeo de variables para renombrar Next -> Current
        // Esto es crucial para poder iterar
        int[] currentVars = getStateVars();
        int[] nextVars = getNextStateVars();
        BDDPairing nextToCurrent = f.makePair();
        for (int i = 0; i < currentVars.length; i++) {
            nextToCurrent.set(nextVars[i], currentVars[i]);
        }

        BDD reachable = initialStates.id();
        BDD oldReachable;

        // 3. Bucle de punto fijo
        do {
            oldReachable = reachable.id();

            // Encontrar estados sucesores:
            // exist( (Reachable AND Transitions), varsToEliminate )
            BDD step = reachable.and(composedTransitions);
            BDD successorsNext = step.exist(varsToEliminate);

            // Renombrar variables de estado siguiente a estado actual
            BDD successorsCurrent = successorsNext.replace(nextToCurrent);

            // Unión de lo que ya teníamos con lo nuevo
            reachable.orWith(successorsCurrent);

            // Limpieza de memoria temporal
            step.free();
            successorsNext.free();

            // Si reachable y oldReachable son iguales, hemos terminado
        } while (!reachable.equals(oldReachable));

        oldReachable.free();
        varsToEliminate.free();
        // No olvides liberar el pairing si tu versión de JavaBDD lo requiere

        return reachable;
    }

    /**
     * Filtra las transiciones compuestas basándose en un conjunto de estados de origen y/o destino.
     * @param originSet BDD de estados permitidos como origen (usa variables de estado actual).
     * Si es null, no se filtra por origen.
     * @param targetSet BDD de estados permitidos como destino (usa variables de estado actual).
     * Si es null, no se filtra por destino.
     * @return Un nuevo BDD con las transiciones que cumplen los criterios.
     */
    public BDD filterTransitions(BDD originSet, BDD targetSet) {
        // Empezamos con una copia de las transiciones totales
        BDD filtered = composedTransitions.id();

        // 1. Filtrar por Origen (Variables de estado actual)
        if (originSet != null) {
            filtered.andWith(originSet.id());
        }

        // 2. Filtrar por Destino (Variables de estado siguiente)
        if (targetSet != null) {
            // IMPORTANTE: El targetSet viene en variables "current".
            // Debemos moverlas a variables "next" para que coincidan con la transición.
            BDDPairing currentToNext = factory.makePair();
            int[] currentVars = getStateVars();
            int[] nextVars = getNextStateVars();

            for (int i = 0; i < currentVars.length; i++) {
                currentToNext.set(currentVars[i], nextVars[i]);
            }

            BDD targetNext = targetSet.replace(currentToNext);
            filtered.andWith(targetNext);

            // Limpiar temporales
//            targetNext.free();
        }

        return filtered;
    }

    public Set<String> getAllActions() {
        Set<String> allActions = new HashSet<>(); 
        for(SymbolicComponent c : components){ allActions.addAll(c.getActions()); } 
        return allActions;
    }

    /** Implements ∃v . f  =  f[v=0] ∨ f[v=1]  */
    public BDD eliminateVar(BDD f, int varIndex) {

        BDD varTrue  = factory.ithVar(varIndex);   // v = 1
        BDD varFalse = factory.nithVar(varIndex);  // v = 0

        // f0 = f with v→0
        BDD f0 = f.restrict(varFalse);

        // f1 = f with v→1
        BDD f1 = f.restrict(varTrue);

        // ∃v . f = f0 ∨ f1
        BDD res = f0.or(f1);

        // cleanup
        f0.free();
        f1.free();
        varTrue.free();
        varFalse.free();

        return res;
    }

    public BDD getInitial() {
        return initial;
    }

    // ===================
    // Cosas que saco de lugares para enchufar la interfaz. Ver bien donde poner después.
    // ===================
    // En RealizabilityChecker estaba como shiftNext
    // En ControllerBuilder estaba como next
    public BDD sourceToTarget(BDD X) {
        // Build a variable pairing: currentVar -> nextVar
        BDDPairing pair = factory.makePair();

        BDD support = X.support();
        // For each component, map current state variable to its corresponding next variable
        for (SymbolicComponent c : components) {
            int[] s = c.getStateVars();       // current variables
            int[] ns = c.getNextStateVars();  // next variables

            for (int k = 0; k < s.length; k++) {
                int cur = s[k];
                int nxt = ns[k];
                boolean present = X.varProfile()[nxt] != 0;
                if(!present) {
                    pair.set(cur, nxt);
                }
            }
        }
        // Apply the renaming
        BDD res = X.replace(pair);
//        pair.free();  // free pairing resources if needed // este comentario solo estaba en ControllerBuilder
        return res;
    }

    // En RealizabilityChecker estaba como existNext
    // También estaba acá más arriba como existLabelAndNext (sin usar)
    public BDD sourceStates(BDD transitions) {
        BDD result = transitions.id();  // make a copy because we’ll mutate it
        for (int var : components.get(0).labelVars) {  // assume this array holds the indices of “next” variables
            BDD tmp = result.exist(factory.ithVar(var));
            result.free();
            result = tmp;
        }
        for (int var : getNextStateVars()) {  // assume this array holds the indices of “next” variables
            BDD tmp = result.exist(factory.ithVar(var));
            result.free();
            result = tmp;
        }
        return result;
    }

    // En RealizabilityChecker era parte de encodeUncontrollableLabels
    public BDD getLabelEncoding(String label) {
        return components.get(0).encodeLabelAsBDD(label);
    }

    // Estaba en LTSCreator con el mismo nombre
    /**
     * Extract label ID from valuation of labelVars.
     */
    public String decodeLabel(BDD sat) {
        BDD cube = sat.satOne();   // fija una valuación concreta
        int id = 0;

        // Esta línea la agregué yo porque labelVars nunca se inicializaba
        if (labelVars == null) labelVars = getLblVars();

        for (int i = 0; i < labelVars.length; i++) {
            int v = labelVars[i];

            BDD test = cube.and(factory.ithVar(v));
            boolean is1 = !test.isZero();
            test.free();
            if(is1)
                id |= (1 << i);   // i = peso del bit (LSB → MSB)
        }

        cube.free();
        return intToLabel.get(id);
    }

    // =======================
    // Inner class: SymbolicComponent
    // =======================
    public static class SymbolicComponent {

        private final LTS<Long, String> lts;
        private final BDDFactory factory;

        private final Set<String> alphabet;
        public final int[] labelVars;
        private final int[] stateVars;
        private final int[] nextStateVars;

        private final Map<Long, BDD> stateEncodings = new HashMap<>();
        private final Map<Long, BDD> nextStateEncodings = new HashMap<>();

        public final Map<String, Integer> labelToInt;
        private final BDD markedStatesBDD;
        private final BDD nextMarkedStatesBDD;

        public SymbolicComponent(
                LTS<Long, String> lts,
                BDDFactory factory,
                int varOffset,
                int stateBits,
                int labelBits,
                Map<String,Integer> labelToInt, Set<String> alphabet)
        {
            this.lts = lts;
            this.factory = factory;
            this.labelToInt = labelToInt;
            this.alphabet = alphabet;
            // Allocate state + next-state bits
            this.labelVars = new int[labelBits];
            this.stateVars = new int[stateBits];
            this.nextStateVars = new int[stateBits];

            for (int i = 0; i < labelBits; i++) {
                this.labelVars[i] = i;
            }

            for (int i = 0; i < stateBits; i++) {
                this.stateVars[i] = varOffset + i;
                this.nextStateVars[i] = varOffset + i + stateBits;
            }

            encodeStates();

            // Marked states
            if (lts instanceof MarkedLTS) {
                BDD m = factory.zero();
                BDD nextM = factory.zero();
                for (Long s : ((MarkedLTS<Long, String>) lts).getMarkedStates()){
                    m.orWith(stateEncodings.get(s).id());
                    nextM.orWith(nextStateEncodings.get(s).id());
                }
                this.markedStatesBDD = m;
                this.nextMarkedStatesBDD = nextM;
            } else {
                this.markedStatesBDD = factory.one();
                this.nextMarkedStatesBDD = factory.one();
            }
        }


    /* ============================
       STATE ENCODING
       ============================ */

        private void encodeStates() {
            for (Long id : lts.getStates()){
                stateEncodings.put(id, encodeState(id));
                nextStateEncodings.put(id, encodeNextState(id));
            }
        }


        private BDD encodeState(long id) {
            BDD b = factory.one();
            for (int i = 0; i < stateVars.length; i++) {
                boolean bit = ((id >> i) & 1) != 0;
                BDD lit = bit ? factory.ithVar(stateVars[i])
                        : factory.nithVar(stateVars[i]);
                BDD tmp = b.and(lit);
                b.free();
                lit.free();
                b = tmp;
            }
            return b;
        }

    /* ============================
       NEXT STATE ENCODING
       ============================ */

        private BDD encodeNextState(long id) {
            BDD b = factory.one();
            for (int i = 0; i < nextStateVars.length; i++) {
                boolean bit = ((id >> i) & 1) != 0;
                BDD lit = bit ? factory.ithVar(nextStateVars[i])
                        : factory.nithVar(nextStateVars[i]);
                BDD tmp = b.and(lit);
                b.free();
                lit.free();
                b = tmp;
            }
            return b;
        }


    /* ============================
       COMPLETE TRANSITION BDD
       ============================ */

        /**
         * Build the BDD:
         *      OR over all transitions (s --label--> t):
         *          state(s) ∧ label(label) ∧ next(t)
         */
        public BDD getTransitionBDD() {

            BDD trans = factory.zero();

            for (Long src : lts.getStates()) {
                BDD srcBDD = stateEncodings.get(src);

                // Outgoing transitions of this component
                BinaryRelation<String, Long> outs = lts.getTransitions(src);
                Set<String> usedLabels = new HashSet<>();

                if (outs != null) {

                    for (Pair<String, Long> e : outs) {

                        String label = e.getFirst();
                        usedLabels.add(label);

                        BDD lblBDD = encodeLabelAsBDD(label);
                        BDD dstBDD = encodeNextState(e.getSecond());

                        BDD tuple = srcBDD.id().and(lblBDD).and(dstBDD);
                        trans.orWith(tuple);

                        lblBDD.free();
                        dstBDD.free();
                    }

                    // --- ADD STUTTERING FOR UNUSED LABELS ---
                    for (String globalLabel : alphabet) {

                        if (usedLabels.contains(globalLabel) || lts.getActions().contains(globalLabel))
                            continue;  // already encoded

                        // stutter: nextState == src
                        BDD lblBDD = encodeLabelAsBDD(globalLabel);
                        BDD dstBDD = encodeNextState(src);

                        BDD st = srcBDD.id().and(lblBDD).and(dstBDD);
                        trans.orWith(st);

                        lblBDD.free();
                        dstBDD.free();
                    }
                }


            }

            return trans;
        }

        public BDD encodeLabelAsBDD(String label) {
            int labelId = labelToInt.get(label);

            BDD b = factory.one();
            for (int i = 0; i < labelVars.length; i++) {
                boolean bit = ((labelId >> i) & 1) == 1;

                BDD lit = bit
                        ? factory.ithVar(labelVars[i])
                        : factory.nithVar(labelVars[i]);

                BDD tmp = b.and(lit);
                b.free();
                lit.free();
                b = tmp;
            }

            return b;
        }

        public int decodeLabelFromBDD(BDD b) {
            int labelId = 0;

            for (int i = 0; i < labelVars.length; i++) {
                int var = labelVars[i];

                // Check if the BDD is compatible with var = 1
                BDD one = b.restrict(factory.ithVar(var));     // force bit = 1

                boolean bitIsOne = !one.isZero();
                one.free();

                if (bitIsOne) {
                    labelId |= (1 << i);
                }
            }

            return labelId;
        }


        public BDD getMarkedStatesBDD() { return markedStatesBDD; }
        public BDD getNextMarkedStatesBDD() { return nextMarkedStatesBDD; }
        public int[] getStateVars()      { return stateVars; }
        public int[] getNextStateVars()  { return nextStateVars; }
        private Set<String> getActions() { return lts.getActions(); }
    }

}
