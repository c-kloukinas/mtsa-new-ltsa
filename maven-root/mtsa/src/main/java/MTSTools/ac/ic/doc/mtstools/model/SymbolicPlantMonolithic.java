package MTSTools.ac.ic.doc.mtstools.model;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import net.sf.javabdd.*;
import java.util.*;

public class SymbolicPlantMonolithic implements SymbolicPlant {

    private List<SymbolicComponent> components = new ArrayList<>();
    private BDDFactory factory;
    private List<Map<String, Integer>> labelMaps;
    private Set<String> alphabet = new HashSet<>();
    private BDD initial = null;
    private Map<String, Integer> labelEncoding;
    public Set<Integer> fluentVars = new HashSet<>();
    /** Single composed transition relation (state, label, next-state) */
    private BDD composedTransitions;

    /** Justice sets (system) */
    private final List<BDD> Ji_sys = new ArrayList<>();
    private final List<BDD> nextJi_sys = new ArrayList<>();

    private final List<BDD> Ji_env = new ArrayList<>();
    private final List<BDD> nextJi_env = new ArrayList<>();

    /** Fluent name → BDD sobre stateVars del componente (estados donde el fluent vale). */
    private final Map<String, BDD> fluentToCurrentBDD = new LinkedHashMap<>();
    /** Fluent name → BDD sobre nextStateVars del componente (idem, en post-estado). */
    private final Map<String, BDD> fluentToNextBDD = new LinkedHashMap<>();

    /** Mapeo opcional MarkedLTS -> nombre de fluent. Si es null, se usa fallback. */
    private Map<MarkedLTS<Long, String>, String> fluentNames;

    private int[] labelVars;
    private BDD lblVarsBDD;
    private final Map<Integer, String> intToLabel = new HashMap<>();
    private BDD reachableStates;


    public SymbolicPlantMonolithic(BDDFactory factory,
                                   List<LTS<Long, String>> ltss,
                                   Set<LTS<Long, String>> assumptions,
                                   Set<LTS<Long, String>> guarantees) {
        this.factory = factory;
        this.fluentNames = null;
        initialize(ltss, assumptions, guarantees);
    }

    // Constructor para OTROS (ellos no ven la factory)
    public SymbolicPlantMonolithic(List<LTS<Long, String>> ltss,
                                   Set<LTS<Long, String>> assumptions,
                                   Set<LTS<Long, String>> guarantees) {
        this.factory = JFactory.init(5_000_000, 500_000);
        this.factory.setIncreaseFactor(2);
        this.factory.setMinFreeNodes(0.20);
        this.fluentNames = null;
        initialize(ltss, assumptions, guarantees);
    }

    /**
     * Nuevo constructor: recibe además un mapa MarkedLTS -> nombre de fluent.
     * El nombre debe coincidir con el nombre de la AP usada en el DPA, para que
     * la composición simbólica plant ⊗ DPA pueda resolver cada AP a su BDD.
     */
    public SymbolicPlantMonolithic(List<LTS<Long, String>> ltss,
                                   Set<LTS<Long, String>> assumptions,
                                   Set<LTS<Long, String>> guarantees,
                                   Map<MarkedLTS<Long, String>, String> fluentNames) {
        this.factory = JFactory.init(5_000_000, 500_000);
        this.factory.setIncreaseFactor(2);
        this.factory.setMinFreeNodes(0.20);
        this.fluentNames = fluentNames;
        initialize(ltss, assumptions, guarantees);
    }

    /** Variante con factory externa + mapa de nombres. */
    public SymbolicPlantMonolithic(BDDFactory factory,
                                   List<LTS<Long, String>> ltss,
                                   Set<LTS<Long, String>> assumptions,
                                   Set<LTS<Long, String>> guarantees,
                                   Map<MarkedLTS<Long, String>, String> fluentNames) {
        this.factory = factory;
        this.fluentNames = fluentNames;
        initialize(ltss, assumptions, guarantees);
    }

    private void initialize(List<LTS<Long, String>> ltss,
                            Set<LTS<Long, String>> assumptions,
                            Set<LTS<Long, String>> guarantees) {

        this.alphabet = new HashSet<>();
        for (LTS<Long, String> lts : ltss) {
            lts.removeAction("tau");
            alphabet.addAll(lts.getActions());
        }

        // 1. Calcular el orden modular por afinidad (Jaccard)
//        List<Integer> modularOrder = getAffinitiveOrder(ltss);
        List<Integer> modularOrder = new ArrayList<>();
        for (int i = 0; i < ltss.size(); i++) {
            modularOrder.add(i);
        }

        // 2. Codificar Alfabeto Global
        int alphabetSize = alphabet.size();
        int lBits = Math.max(1, (int) Math.ceil(Math.log(alphabetSize) / Math.log(2)));
        this.labelEncoding = encodeAlphabet(alphabet);
        labelEncoding.forEach((label, code) -> intToLabel.put(code, label));

        // 3. Pre-calcular bitWidths y totalVars en el orden modular
        int totalVars = 0;
        int[] bitWidthsOrdered = new int[ltss.size()];
        for (int k : modularOrder) {
            LTS<Long, String> lts = ltss.get(k);
            int nStates = lts.getStates().size();
            int sBits = Math.max(1, (int) Math.ceil(Math.log(nStates) / Math.log(2)));
            bitWidthsOrdered[k] = sBits;
            totalVars += sBits * 2; // curr + next
        }

        int labelStartOffset = totalVars;
        totalVars += lBits;

        if (this.factory.varNum() < totalVars) {
            this.factory.setVarNum(totalVars);
        }

        this.components = new ArrayList<>();
        SymbolicComponent[] orderedComponents = new SymbolicComponent[ltss.size()];

        // 1. LAS ETIQUETAS EMPIEZAN EN 0
        labelStartOffset = 0;

        // 2. LOS ESTADOS EMPIEZAN DESPUÉS DE LAS ETIQUETAS
        int currentStateOffset = lBits;

        // 3. Generamos el array de labels una sola vez (es compartido)
        int[] lVars = new int[lBits];
        for (int i = 0; i < lBits; i++) {
            lVars[i] = labelStartOffset + i;
        }

        // 4. Build components
        for (int k : modularOrder) {
            LTS<Long, String> lts = ltss.get(k);
            int sBits = bitWidthsOrdered[k];

            int[] sVars = new int[sBits];
            int[] nsVars = new int[sBits];
            for (int i = 0; i < sBits; i++) {
                sVars[i] = currentStateOffset + (2 * i);
                nsVars[i] = currentStateOffset + (2 * i) + 1;
            }

            SymbolicComponent comp = new SymbolicComponent(
                    lts, factory, sVars, nsVars, lVars, labelEncoding, alphabet);

            orderedComponents[k] = comp;
            currentStateOffset += sBits * 2;
        }

        totalVars = currentStateOffset;
        if (this.factory.varNum() < totalVars) {
            this.factory.setVarNum(totalVars);
        }

        // 6. Coleccionar componentes y sets de justicia + registro de fluents
        for (int i = 0; i < ltss.size(); i++) {
            SymbolicComponent comp = orderedComponents[i];
            components.add(comp);
            LTS<Long, String> lts = ltss.get(i);

            if (lts instanceof MarkedLTS) {
                // --- Resolver nombre del fluent ---
                String fluentName = resolveFluentName(lts, i);
                if (fluentName != null && !fluentName.isEmpty()) {
                    if (fluentToCurrentBDD.containsKey(fluentName)) {
                        throw new IllegalStateException(
                                "Fluent duplicado en la planta: '" + fluentName + "'");
                    }
                    fluentToCurrentBDD.put(fluentName, comp.getMarkedStatesBDD());
                    fluentToNextBDD.put(fluentName,    comp.getNextMarkedStatesBDD());
                }

                // --- Justicia ---
                if (assumptions.contains(lts)) {
                    Ji_env.add(comp.getMarkedStatesBDD());
                    nextJi_env.add(comp.getNextMarkedStatesBDD());
                }
                if (guarantees.contains(lts)) {
                    Ji_sys.add(comp.getMarkedStatesBDD());
                    nextJi_sys.add(comp.getNextMarkedStatesBDD());
                }
                for (int v : comp.getStateVars())     { fluentVars.add(v); }
                for (int v : comp.getNextStateVars()) { fluentVars.add(v); }
            }
        }

        // Initial state encoding
        List<Long> initialStatesOfLTSs = new ArrayList<>();
        for (LTS<Long, String> automata : ltss) {
            initialStatesOfLTSs.add(automata.getInitialState());
        }
        initial = encodeInitialState(initialStatesOfLTSs);

        // Label vars BDD
        lblVarsBDD = factory.one();
        for (int index : this.getLblVars()) {
            lblVarsBDD.andWith(factory.ithVar(index));
        }
    }

    /**
     * Devuelve el nombre del fluent asociado a un MarkedLTS.
     * Prioridad: (1) mapa explícito pasado al constructor, (2) null si no hay info.
     * Si querés un fallback automático (ej. lts.toString()), agregalo acá.
     */
    private String resolveFluentName(LTS<Long, String> lts, int index) {
        if (fluentNames != null && fluentNames.containsKey(lts)) {
            return fluentNames.get(lts);
        }
        // Sin mapa: no registramos el fluent (queda fuera del producto con el DPA).
        // Si preferís lanzar excepción cuando es MarkedLTS y no hay nombre, descomentar:
        // throw new IllegalStateException("MarkedLTS sin nombre de fluent en índice " + index);
        return null;
    }

    /**
     * Heurística de afinidad: Ordena los LTS de modo que los que comparten más etiquetas
     * estén cerca en el BDD, reduciendo el "ancho" de los niveles intermedios.
     */
    private List<Integer> getAffinitiveOrder(List<LTS<Long, String>> ltss) {
        List<Integer> order = new ArrayList<>();
        if (ltss.isEmpty()) return order;

        Set<Integer> remaining = new HashSet<>();
        for (int i = 0; i < ltss.size(); i++) remaining.add(i);

        int current = 0;
        order.add(current);
        remaining.remove(current);

        while (!remaining.isEmpty()) {
            int bestNext = -1;
            double maxAffinity = -1.0;

            for (int candidate : remaining) {
                double aff = calculateJaccard(ltss.get(current), ltss.get(candidate));
                if (aff > maxAffinity) {
                    maxAffinity = aff;
                    bestNext = candidate;
                }
            }
            current = bestNext;
            order.add(current);
            remaining.remove(current);
        }
        return order;
    }

    private double calculateJaccard(LTS<?, String> a, LTS<?, String> b) {
        Set<String> s1 = a.getActions();
        Set<String> s2 = b.getActions();
        long intersect = s1.stream().filter(s2::contains).count();
        if (s1.isEmpty() && s2.isEmpty()) return 1.0;
        return (double) intersect / (s1.size() + s2.size() - intersect);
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
            BDD t = comp.getTransitionBDD();
            result.andWith(t);
        }

        composedTransitions = result.id();
        return result;
    }


    /* ============================
       LABEL ENCODING
       ============================ */
    public BDD getComposedTransitions() {
        return composedTransitions.id();
    }

    // =============================================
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
    public Map<Integer, String> getIntToLabel() { return intToLabel; }

    public BDD encodeInitialState(List<Long> initialStatesOfLTSs) {
        BDDFactory factory = this.factory;
        BDD bdd = factory.one();
        int compNum = 0;
        for (SymbolicComponent comp : components) {
            BDD initialStateInBDD = comp.encodeState(initialStatesOfLTSs.get(compNum));
            compNum++;
            bdd.andWith(initialStateInBDD);
        }
        return bdd;
    }

    public BDD computeReachableStates(BDD initialStates) {
        BDDFactory f = this.factory;

        BDD varsToEliminate = f.one();
        for (int v : getStateVars()) {
            varsToEliminate.andWith(f.ithVar(v));
        }
        for (int v : getLblVars()) {
            varsToEliminate.andWith(f.ithVar(v));
        }

        int[] currentVars = getStateVars();
        int[] nextVars = getNextStateVars();
        BDDPairing nextToCurrent = f.makePair();
        for (int i = 0; i < currentVars.length; i++) {
            nextToCurrent.set(nextVars[i], currentVars[i]);
        }

        BDD reachable = initialStates.id();
        BDD oldReachable;

        do {
            oldReachable = reachable.id();

            BDD step = reachable.and(composedTransitions);
            BDD successorsNext = step.exist(varsToEliminate);

            BDD successorsCurrent = successorsNext.replace(nextToCurrent);

            reachable.orWith(successorsCurrent);

            step.free();
            successorsNext.free();
        } while (!reachable.equals(oldReachable));

        oldReachable.free();
        varsToEliminate.free();
        this.reachableStates = reachable;
        return reachable;
    }

    /**
     * Filtra las transiciones compuestas basándose en un conjunto de estados de origen y/o destino.
     */
    public BDD filterTransitions(BDD originSet, BDD targetSet) {
        BDD filtered = composedTransitions.id();

        if (originSet != null) {
            filtered.andWith(originSet.id());
        }

        if (targetSet != null) {
            BDDPairing currentToNext = factory.makePair();
            int[] currentVars = getStateVars();
            int[] nextVars = getNextStateVars();

            for (int i = 0; i < currentVars.length; i++) {
                currentToNext.set(currentVars[i], nextVars[i]);
            }

            BDD targetNext = targetSet.replace(currentToNext);
            filtered.andWith(targetNext);
        }

        return filtered;
    }

    public Set<String> getAllActions() {
        Set<String> allActions = new HashSet<>();
        for (SymbolicComponent c : components) { allActions.addAll(c.getActions()); }
        return allActions;
    }

    /** Implements ∃v . f  =  f[v=0] ∨ f[v=1]  */
    public BDD eliminateVar(BDD f, int varIndex) {
        BDD varTrue  = factory.ithVar(varIndex);
        BDD varFalse = factory.nithVar(varIndex);

        BDD f0 = f.restrict(varFalse);
        BDD f1 = f.restrict(varTrue);

        BDD res = f0.or(f1);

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
    // Cosas que saco de lugares para enchufar la interfaz.
    // ===================
    public BDD sourceToTarget(BDD X) {
        BDDPairing pair = factory.makePair();

        BDD support = X.support();
        for (SymbolicComponent c : components) {
            int[] s = c.getStateVars();
            int[] ns = c.getNextStateVars();

            for (int k = 0; k < s.length; k++) {
                int cur = s[k];
                int nxt = ns[k];
                boolean present = X.varProfile()[nxt] != 0;
                if (!present) {
                    pair.set(cur, nxt);
                }
            }
        }
        BDD res = X.replace(pair);
        return res;
    }

    public BDD sourceStates(BDD transitions) {
        if (transitions.isZero() || transitions.isOne()) return transitions.id();

        prepareCube();
        return transitions.exist(allVarsToEliminate);
    }

    private BDD allVarsToEliminate = null;

    private void prepareCube() {
        if (allVarsToEliminate == null) {
            allVarsToEliminate = factory.one();

            for (int var : components.get(0).labelVars) {
                allVarsToEliminate.andWith(factory.ithVar(var));
            }

            for (int var : getNextStateVars()) {
                allVarsToEliminate.andWith(factory.ithVar(var));
            }
        }
    }

    private BDD nextAndLabelCube = null;

    private void prepareNextCube() {
        if (nextAndLabelCube == null) {
            nextAndLabelCube = factory.one();

            for (int var : components.get(0).labelVars) {
                nextAndLabelCube.andWith(factory.ithVar(var));
            }

            for (int var : getNextStateVars()) {
                nextAndLabelCube.andWith(factory.ithVar(var));
            }
        }
    }

    /**
     * Pre-imagen: { s | existe s', label : (s, label, s') ∈ Trans AND s' ∈ targetStates }
     */
    public BDD nextToSource(BDD transitions, BDD targetStatesInNext) {
        if (transitions.isZero() || targetStatesInNext.isZero()) return factory.zero();

        prepareNextCube();

        BDD combined = transitions.and(targetStatesInNext);
        BDD result = combined.exist(nextAndLabelCube);
        combined.free();

        return result;
    }

    public BDD getLabelEncoding(String label) {
        return components.get(0).encodeLabelAsBDD(label);
    }

    /**
     * Extract label ID from valuation of labelVars.
     */
    public String decodeLabel(BDD sat) {
        BDD cube = sat.satOne();
        int id = 0;

        if (labelVars == null) labelVars = getLblVars();

        for (int i = 0; i < labelVars.length; i++) {
            int v = labelVars[i];

            BDD test = cube.and(factory.ithVar(v));
            boolean is1 = !test.isZero();
            test.free();
            if (is1)
                id |= (1 << i);
        }

        cube.free();
        return intToLabel.get(id);
    }

    @Override
    public BDD pipelinePreImage(BDD targetConstraint) {
        BDD res = targetConstraint;

        for (SymbolicComponent comp : this.components) {
            BDD nextStep = res.and(comp.getTransitionBDD());
            res.free();
            res = nextStep;

            BDD simplified = res.exist(comp.getNextStateVarsBDD());
            res.free();
            res = simplified;
        }

        BDD allLabels = this.getLblVarsBDD();
        BDD finalSource = res.exist(allLabels);
        res.free();

        return finalSource;
    }

    private BDD getLblVarsBDD() { return lblVarsBDD; }

    public BDD getReachableStates() {
        return reachableStates;
    }

    /** Mapa fluent → BDD sobre next-state vars (para evaluar L(δ(s,a))). */
    public Map<String, BDD> getFluentNextBDD() {
        return Collections.unmodifiableMap(fluentToNextBDD);
    }

    /** Mapa fluent → BDD sobre current-state vars (para evaluar L(s)). */
    public Map<String, BDD> getFluentCurrentBDD() {
        return Collections.unmodifiableMap(fluentToCurrentBDD);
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
        private final BDD nextStateVarsBDD;

        public SymbolicComponent(
                LTS<Long, String> lts,
                BDDFactory factory,
                int[] stateVars,
                int[] nextStateVars,
                int[] labelVars,
                Map<String, Integer> labelToInt,
                Set<String> alphabet)
        {
            this.lts = lts;
            this.factory = factory;
            this.stateVars = stateVars;
            this.nextStateVars = nextStateVars;
            this.labelVars = labelVars;
            this.labelToInt = labelToInt;
            this.alphabet = alphabet;

            this.nextStateVarsBDD = factory.one();
            for (int index : this.nextStateVars) {
                this.nextStateVarsBDD.andWith(factory.ithVar(index));
            }

            encodeStates();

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

        public BDD getTransitionBDD() {
            BDD trans = factory.zero();

            for (Long src : lts.getStates()) {
                BDD srcBDD = stateEncodings.get(src);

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

                    // Stuttering para etiquetas no usadas
                    for (String globalLabel : alphabet) {
                        if (usedLabels.contains(globalLabel) || lts.getActions().contains(globalLabel))
                            continue;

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

        public BDD getMarkedStatesBDD() { return markedStatesBDD; }
        public BDD getNextMarkedStatesBDD() { return nextMarkedStatesBDD; }
        public int[] getStateVars()      { return stateVars; }
        public int[] getNextStateVars()  { return nextStateVars; }
        public BDD getNextStateVarsBDD()  { return nextStateVarsBDD; }
        private Set<String> getActions() { return lts.getActions(); }
    }
}