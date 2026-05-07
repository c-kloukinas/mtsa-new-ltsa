package MTSTools.ac.ic.doc.mtstools.model;

import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.util.FormulaToMarkedLTS;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.SymbolicManager;
import net.sf.javabdd.*;
import java.util.*;
import java.util.stream.Collectors;

public class CustomSymbolicPlant implements SymbolicPlant {

    private List<SymbolicComponent> components;
    private BDDFactory factory;
    private  Map<String, Integer> labelEncoding;
    private  Map<Integer, String> intToLabel = new HashMap<>();
    private  BDD initial;
    private int nextFreeBit;
    private  ArrayList<SymbolicComponent> formulaComponents;
    private  ArrayList<SymbolicComponent> plantComponents;
    private BDD composedTransitions;
    private  BDD lblVarsBDD;

    private final List<BDD> Ji_sys = new ArrayList<>();
    private final List<BDD> nextJi_sys = new ArrayList<>();
    private final List<BDD> Ji_env = new ArrayList<>();
    private final List<BDD> nextJi_env = new ArrayList<>();

    /**
     * @param manager La fábrica global ya inicializada por el Manager.
     * @param ltss Lista de LTSs del subproblema actual.
     * @param globalStateVarsMap Mapa global que asocia cada LTS con sus variables fijas.
     * @param globalLabelEncoding Codificación única de etiquetas del Manager.
     * @param labelVars Índices de las variables de etiqueta (bits lBits).
     */
    public CustomSymbolicPlant(SymbolicManager manager,
                               List<LTS<Long, String>> ltss,
                               Map<LTS<Long, String>, int[]> globalStateVarsMap,
                               Map<String, Integer> globalLabelEncoding,
                               int[] labelVars,
                               List<Formula> assumptions,
                               List<Formula> guarantees) {

        this.factory = manager.getFactory();
        this.labelEncoding = globalLabelEncoding;
        this.labelEncoding.forEach((label, code) -> intToLabel.put(code, label));
        // 0. Inicialización de punteros y listas
        this.nextFreeBit = manager.getPlantVarsLimit();
        this.components = new ArrayList<>();
        this.plantComponents = new ArrayList<>();   // Lista nueva para identificar qué NO borrar
        this.formulaComponents = new ArrayList<>(); // Lista nueva para identificar qué borrar

// 1. Traducir Fórmulas a LTSs marcados
        FormulaToMarkedLTS ftm = new FormulaToMarkedLTS();
        Set<LTS<Long, String>> assumptionLTSs = translateFormulas(assumptions, ftm);
        Set<LTS<Long, String>> guaranteeLTSs = translateFormulas(guarantees, ftm);

// 2. Definir el alfabeto de la subplanta (Unión de todos)
        Set<String> subplantAlphabet = new HashSet<>();
        ltss.forEach(l -> subplantAlphabet.addAll(l.getActions()));
        assumptionLTSs.forEach(l -> subplantAlphabet.addAll(l.getActions()));
        guaranteeLTSs.forEach(l -> subplantAlphabet.addAll(l.getActions()));

// 3. Procesar Componentes de la PLANTA (Bits Fijos)
        for (LTS<Long, String> lts : ltss) {
            int[] plantVars = globalStateVarsMap.get(lts);
            if (plantVars == null) {
                throw new IllegalStateException("El LTSAdapter " + lts + " no tiene variables en el Manager.");
            }

            SymbolicComponent comp = new SymbolicComponent(
                    lts, factory, plantVars, labelVars, globalLabelEncoding, subplantAlphabet);

            this.components.add(comp);
            this.plantComponents.add(comp);
        }

// 4. Procesar Componentes de FÓRMULAS (Bits Dinámicos/Temporales)
        List<LTS<Long, String>> allFormulas = new ArrayList<>();
        allFormulas.addAll(assumptionLTSs);
        allFormulas.addAll(guaranteeLTSs);

        for (LTS<Long, String> fLts : allFormulas) {
            if(fLts.getStates().size()==1) continue;
            // Calcular cuántos bits necesita esta fórmula específica
            int nStates = fLts.getStates().size();
            int sBits = Math.max(1, (int) Math.ceil(Math.log(nStates) / Math.log(2)));

            // Asegurar que la factory tenga espacio para estos bits temporales
            if (nextFreeBit + (sBits * 2) > this.factory.varNum()) {
                factory.setVarNum(nextFreeBit + (sBits * 2));
            }

            // Crear el arreglo de variables temporales
            int[] fVars = new int[sBits];
            for (int i = 0; i < sBits; i++) {
                fVars[i] = nextFreeBit + (i * 2); // Dejamos el i*2+1 para el NextState
            }

            SymbolicComponent comp = new SymbolicComponent(
                    fLts, factory, fVars, labelVars, globalLabelEncoding, subplantAlphabet);

            this.components.add(comp);
            this.formulaComponents.add(comp);

            // Asignar a Justicia (Ji)
            if (assumptionLTSs.contains(fLts)) {
                Ji_env.add(comp.getMarkedStatesBDD());
                nextJi_env.add(comp.getNextMarkedStatesBDD());
            } else { // es una garantía
                Ji_sys.add(comp.getMarkedStatesBDD());
                nextJi_sys.add(comp.getNextMarkedStatesBDD());
            }

            // Desplazar el puntero para la siguiente fórmula
            nextFreeBit += sBits * 2;
            this.formulaComponents.add(comp);
        }

// 5. Estado inicial global (Combina todos: Planta + Fórmulas)
        List<LTS<Long, String>> allLts = new ArrayList<>(ltss);
        allLts.addAll(allFormulas);

        this.initial = encodeInitialState(allLts.stream()
                .map(LTS::getInitialState)
                .collect(Collectors.toList()));

// 6. BDD de variables de etiquetas (para composición)
        this.lblVarsBDD = factory.one();
        for (int v : labelVars) {
            lblVarsBDD.andWith(factory.ithVar(v));
        }
    }
    protected CustomSymbolicPlant() {
        // intentionally empty — for test subclasses that override all getters
    }

    public List<SymbolicComponent> getFormulaComponents() {
        return formulaComponents;
    }

    // --- MÉTODOS DE LEGACY ADAPTADOS ---
    public BDD composeParallelTransitions() {
        BDD result = factory.one();
        for (SymbolicComponent comp : components) {
            result.andWith(comp.getTransitionBDD());
        }
        this.composedTransitions = result.id();
        return result;
    }

    @Override
    public BDD encodeInitialState(List<Long> initialStates) {
        BDD bdd = factory.one();
        for (int i = 0; i < components.size(); i++) {
            SymbolicComponent comp = components.get(i);
            // Le pasamos el ID del estado inicial y sus variables de estado actual
            BDD compInitial = comp.encodeState(initialStates.get(i), comp.getStateVars());
            bdd.andWith(compInitial);
        }
        return bdd;
    }

    @Override
    public BDD getComposedTransitions() {
        return composedTransitions;
    }

    public Set<String> getAllActions() {
        Set<String> allActions = new HashSet<>();
        for(SymbolicComponent c : components){ allActions.addAll(c.lts.getActions()); }
        return allActions;
    }

    @Override
    public int[] getStateVars() {
        return new int[0];
    }

    // Accessors delegados
    public BDDFactory getFactory() { return factory; }
    public List<BDD> getJi_sys() { return Ji_sys; }
    public List<BDD> getJi_env() { return Ji_env; }

    @Override
    public BDD pipelinePreImage(BDD and) {
        return null;
    }

    public int[] getNextStateVars() {
        return components.stream().flatMapToInt(c -> Arrays.stream(c.getNextStateVars())).toArray();
    }
    public int[] getLblVars() { return components.get(0).labelVars; }

    @Override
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

    public List<SymbolicComponent> getPlantComponents() {
        return plantComponents;
    }

    @Override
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

    @Override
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
        int[] labelVars = getLblVars();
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

    public BDD getInitial() { return initial;   }

    /**
     * Método auxiliar para traducir una lista de fórmulas a un set de LTS marcados.
     */
    private Set<LTS<Long, String>> translateFormulas(List<Formula> formulas, FormulaToMarkedLTS ftm) {
        Set<LTS<Long, String>> result = Collections.newSetFromMap(new IdentityHashMap<>());
        for (Formula f : formulas) {
            result.add(ftm.translate(f));
        }
        return result;
    }

    // Reutilizamos el SymbolicComponent pero modificamos su constructor para recibir variables fijas
    public static class SymbolicComponent {
        private final LTS<Long, String> lts;
        private final BDDFactory factory;
        private final int[] labelVars;
        private final int[] stateVars;
        private final int[] nextStateVars;
        private final Map<String, Integer> labelToInt;
        private final Set<String> alphabet;

        // Mapas de encodamiento de estados
        private final Map<Long, BDD> stateEncodings = new HashMap<>();
        private final Map<Long, BDD> nextStateEncodings = new HashMap<>();

        private final BDD markedStatesBDD;
        private final BDD nextMarkedStatesBDD;

        public SymbolicComponent(LTS<Long, String> lts, BDDFactory factory,
                                 int[] stateVarsFixed, int[] labelVarsFixed,
                                 Map<String, Integer> labelToInt, Set<String> alphabet) {
            this.lts = lts;
            this.factory = factory;
            this.labelToInt = labelToInt;
            this.alphabet = alphabet;
            this.labelVars = labelVarsFixed;
            this.stateVars = stateVarsFixed;

            // El Manager asigna bits de a pares (actual, siguiente)
            this.nextStateVars = new int[stateVars.length];
            for(int i = 0; i < stateVars.length; i++) {
                this.nextStateVars[i] = stateVars[i] + 1;
            }

            // --- CRUCIAL: Inicializar los encodamientos antes de usarlos ---
            this.encodeStates();

            // Inicializar estados marcados (Justicia)
            if (lts instanceof MarkedLTS) {
                BDD m = factory.zero();
                BDD nm = factory.zero();
                for (Long s : ((MarkedLTS<Long, String>) lts).getMarkedStates()){
                    m.orWith(stateEncodings.get(s).id());
                    nm.orWith(nextStateEncodings.get(s).id());
                }
                this.markedStatesBDD = m;
                this.nextMarkedStatesBDD = nm;
            } else {
                this.markedStatesBDD = factory.one();
                this.nextMarkedStatesBDD = factory.one();
            }
        }

        private void encodeStates() {
            for (Long id : lts.getStates()){
                stateEncodings.put(id, encodeState(id, stateVars));
                nextStateEncodings.put(id, encodeState(id, nextStateVars));
            }
        }

        private BDD encodeState(long id, int[] vars) {
            BDD b = factory.one();
            for (int i = 0; i < vars.length; i++) {
                // Verificamos el i-ésimo bit del ID del estado
                boolean bit = ((id >> i) & 1) != 0;
                BDD lit = bit ? factory.ithVar(vars[i]) : factory.nithVar(vars[i]);
                b.andWith(lit);
            }
            return b;
        }

        public BDD getTransitionBDD() {
            BDD trans = factory.zero();

            for (Long src : lts.getStates()) {
                BDD srcBDD = stateEncodings.get(src);
                BinaryRelation<String, Long> transitions = lts.getTransitions(src);
                Set<String> labelsUsedByThisState = new HashSet<>();

                if (transitions != null) {
                    for (Pair<String, Long> edge : transitions) {
                        String label = edge.getFirst();
                        labelsUsedByThisState.add(label);

                        BDD lblBDD = encodeLabelAsBDD(label);
                        BDD dstBDD = nextStateEncodings.get(edge.getSecond());

                        // t = src ∧ label ∧ next
                        BDD tuple = srcBDD.id().andWith(lblBDD).andWith(dstBDD.id());
                        trans.orWith(tuple);
                    }
                }

                // --- STUTTERING ---
                // Si el componente no conoce una acción del alfabeto de la subplanta,
                // debe permanecer en el mismo estado (auto-lazo).
                for (String globalLabel : alphabet) {
                    if (!labelsUsedByThisState.contains(globalLabel) && !lts.getActions().contains(globalLabel)) {
                        BDD lblBDD = encodeLabelAsBDD(globalLabel);
                        BDD dstBDD = nextStateEncodings.get(src);

                        BDD stutter = srcBDD.id().andWith(lblBDD).andWith(dstBDD.id());
                        trans.orWith(stutter);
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
                b.andWith(bit ? factory.ithVar(labelVars[i]) : factory.nithVar(labelVars[i]));
            }
            return b;
        }

        // Getters necesarios para la planta
        public BDD getMarkedStatesBDD() { return markedStatesBDD; }
        public BDD getNextMarkedStatesBDD() { return nextMarkedStatesBDD; }
        public int[] getStateVars() { return stateVars; }
        public int[] getNextStateVars() { return nextStateVars; }
    }
}