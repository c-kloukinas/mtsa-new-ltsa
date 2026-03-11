package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional;

import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.util.FormulaToMarkedLTS;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.*;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.RealizabilityChecker;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.CompositionHeuristic;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.GoalAdapter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import net.sf.javabdd.BDD;
import net.sf.javabdd.BDDFactory;

import java.util.*;
import java.util.stream.Collectors;


public class SymbolicCompositional {

    private final ControllerGoal<String> goal;
    private final CompositeState compositeState;
    private List<CompactState> pendingCompactStates = new ArrayList<>();
    private List<LTS<Long, String>> pendingLTSs;
    private final Map<Integer, BDD> winningStatesLog = new HashMap<>();
    private final Set<String> alphabet;
    private final Set<String> controllableActions;
    private int iterationCounter = 0;
    private Map<CompactState, LTS<Long, String>> ltsCache = new IdentityHashMap<>();

    public SymbolicCompositional(CompositeState cs) {
        // Convertimos los CompactState de LTSA a nuestra interfaz LTS
        this.pendingLTSs = new ArrayList<LTS<Long, String>>();
        compositeState = cs;
        this.alphabet = new HashSet<>();
        for (CompactState m : cs.getMachines()) {
            pendingCompactStates.add(m);
            Vector<String> machineAlphabet = m.getAlphabetV();
            for (String action : machineAlphabet) {
                // Aplicamos el filtro:
                // 1. Que no sea "tau"
                // 2. Que no termine con '?'
                if (!action.equals("tau") && !action.endsWith("?")) {
                    this.alphabet.add(action);
                }
            }
            // Convertimos UNA sola vez y guardamos la referencia
            LTS<Long, String> adapter = new LTSAdapter<>(
                    AutomataToMTSConverter.getInstance().convert(m),
                    MTS.TransitionType.REQUIRED);
            adapter.removeAction("tau");
            ltsCache.put(m, adapter);
            pendingLTSs.add(adapter);
        }
        this.controllableActions = cs.goal.getControllableActions();
        this.controllableActions.removeIf(a -> a.equals("tau") || a.endsWith("?"));
        this.goal = cs.goal;

    }

    private LTS<Long, String> convertLTS(CompactState m) {
        return new LTSAdapter<>(
                    AutomataToMTSConverter.getInstance().convert(m), MTS.TransitionType.REQUIRED);
    }

    /**
     * * Metodo iterativo principal
     *
     * @return
     */
    public Pair compositionalSynthesis() {

        // 1. Traducir TODAS las fórmulas a LTS antes de empezar
        // Esto es necesario para que el Manager reserve los bits fijos de cada una
        FormulaToMarkedLTS translator = new FormulaToMarkedLTS();

        List<LTS<Long, String>> allAssumptionLTSs = new ArrayList<>();
        for (Formula f : this.goal.getAssumptions()) {
            allAssumptionLTSs.add(translator.translate(f));
        }

        List<LTS<Long, String>> allGuaranteeLTSs = new ArrayList<>();
        for (Formula f : this.goal.getGuarantees()) {
            allGuaranteeLTSs.add(translator.translate(f));
        }

        // 2. Inicializar el SymbolicManager con la Planta COMPLETA y todas las FÓRMULAS
        // Esto reserva el espacio de bits de forma definitiva (Inmutable)
        SymbolicManager manager = new SymbolicManager(
                this.pendingLTSs,     // Lista de CompactState de la planta original
                allAssumptionLTSs,
                allGuaranteeLTSs,
                this.alphabet
        );

        CompositionHeuristic heuristic = new CompositionHeuristic();
        int BATCH_SIZE = 2; // TODO: reemplazar por alguna heurística más adelante


        List<List<CompactState>> strategy = heuristic.generateClusteringStrategy(compositeState.machines, BATCH_SIZE);

        BDDFactory factory = manager.getFactory();
        BDD winningRegion = factory.one();

        SymbolicSolver solver = new SymbolicSolver(manager.getFactory());

        CustomSymbolicPlant subPlant = null;

        // Inicializar el Manager de Conocimiento
        IncrementalKnowledgeBase history = new IncrementalKnowledgeBase(manager.getFactory());

        long startTime = System.nanoTime();

        for (List<CompactState> batch : strategy) {
            // 0. Recuperar conocimiento previo: Poda acumulada de subgrupos ya resueltos
            BDD accumulatedKnowledge = history.getConstraintFor(batch);

            iterationCounter++;
            System.out.println("--- Iteración " + iterationCounter + " ---");
            System.out.println("Procesando Batch: " + batch.stream().map(c -> c.name).collect(Collectors.toList()));

            List<CompactState> toCompose = batch;

            // 1. Cálculo de alfabetos para proyección de Goal
            Set<String> subplantAlphabet = toCompose.stream()
                    .flatMap(m -> Arrays.stream(m.getAlphabet()))
                    .collect(Collectors.toSet());

            // El 'resto' son todas las máquinas menos las que estamos componiendo ahora
            Set<String> restAlphabet = compositeState.machines.stream()
                    .filter(m -> !toCompose.contains(m))
                    .flatMap(m -> Arrays.stream(m.getAlphabet()))
                    .collect(Collectors.toSet());

            Set<String> strictlyLocalAlphabet = new HashSet<>(subplantAlphabet);
            strictlyLocalAlphabet.removeAll(restAlphabet);

            try {
                // 2. Adaptación del Goal
                ControllerGoal<String> adaptedGoal = GoalAdapter.adaptGoal(
                        toCompose,
                        this.goal,
                        this.controllableActions,
                        strictlyLocalAlphabet
                );

                // 3. Preparación de LTSs y Planta Simbólica
                List<LTS<Long, String>> currentLTSs = new ArrayList<>();
                for (CompactState automata : toCompose) {
                    currentLTSs.add(ltsCache.get(automata));
                }

                subPlant = new CustomSymbolicPlant(
                        manager,
                        currentLTSs,
                        manager.getStateVarsMap(),
                        manager.getGlobalLabelEncoding(),
                        manager.getLabelVars(),
                        adaptedGoal.getAssumptions(),
                        adaptedGoal.getGuarantees()
                );


                subPlant.composeParallelTransitions();

                BDD support = subPlant.getComposedTransitions().support();
                System.out.println("[DEBUG] Cantidad de variables activas en la planta: " + support);

                // 4. RESOLUCIÓN: Pasamos accumulatedKnowledge al solver
                // El solver usará este BDD para restringir el punto fijo de GR(1)
                BDD winningStates = solver.solveSubproblem(subPlant, adaptedGoal, accumulatedKnowledge);

                if (!winningStates.isZero()) {
                    System.out.println("Sub-problema controlable.");

                    // 5. FILTRADO (Abstracción de variables de fórmulas)
                    BDD formulaVarsCube = subPlant.getFactory().one();
                    for (CustomSymbolicPlant.SymbolicComponent comp : subPlant.getFormulaComponents()) {
                        for (int v : comp.getStateVars()) formulaVarsCube.andWith(factory.ithVar(v));
                        for (int v : comp.getNextStateVars()) formulaVarsCube.andWith(factory.ithVar(v));
                    }

                    // cleanWinningStates contiene solo restricciones sobre variables de la Planta
                    BDD cleanWinningStates = winningStates.exist(formulaVarsCube);

                    // 6. ACTUALIZAR HISTORIAL: Guardamos para futuras iteraciones que contengan este batch
                    history.store(batch, cleanWinningStates);

                    // 7. ACTUALIZAR REGIÓN GLOBAL: (Opcional, dependiendo de si solveWithMonolithic la usa)
                    winningRegion.andWith(cleanWinningStates.id());

                    // Limpieza selectiva
                    winningStates.free();
                    formulaVarsCube.free();
                } else {
                    throw new RuntimeException("Incontrolable en iteración " + iterationCounter);
                }

            } catch (CloneNotSupportedException e) {
                System.err.println("Error en la iteración " + iterationCounter + ": " + e.getMessage());
            }
        }

        // Cuando terminan las iteraciones quiero llamar al solver monolítico
        // con el problema original pero diciéndole que solo haga cox con los
        // estados ganadores

        // --- FINAL STEP: PLANTA DE CIERRE ---

        if (winningRegion != null) {
            // Construimos el cubo de variables activas para que satCount funcione
            BDD support = winningRegion.support();
            double states = winningRegion.satCount(support);
            int nVars = support.nodeCount() - 1; // Aproximación de cuántas variables hay en el soporte

            System.out.println("\n===== PRE-SOLVE ANALYSIS =====");
            System.out.println("Nodos (Complejidad): " + winningRegion.nodeCount());
            System.out.println("Variables involucradas: " + nVars);
            System.out.printf("Estados en este subespacio: 2^%.2f\n", (Math.log(states) / Math.log(2)));
            System.out.println("==============================\n");

            support.free();
        }

        Pair result = solveWithMonolithic(this.compositeState, winningRegion, manager.getFactory());
        long endTime = System.nanoTime();

        long durationNs = endTime - startTime;
        double durationMs = durationNs / 1_000_000.0;

        System.out.println("Compositional total time: " + durationMs + " ms");
        return result;
    }

    private Pair solveWithMonolithic(CompositeState compositeState, BDD winningRegion, BDDFactory factory) {
        ControllerGoal<String> goal = compositeState.goal;
        // ltss
        List<LTS<Long, String>> ltss = new ArrayList<>();
        Set<String> actions = new HashSet<>();
        for (CompactState automata : compositeState.getMachines()) {
            LTS<Long, String> lts = new LTSAdapter<>(
                    AutomataToMTSConverter.getInstance().convert(automata), MTS.TransitionType.REQUIRED);
            actions.addAll(lts.getActions());
            ltss.add(lts);
        }

        // goal (marked or blocking)
        FormulaToMarkedLTS ftm = new FormulaToMarkedLTS();

        Set<LTS<Long,String>> guarantees =
                Collections.newSetFromMap(new IdentityHashMap<>());

        Set<LTS<Long,String>> assumptions =
                Collections.newSetFromMap(new IdentityHashMap<>());

        if (!goal.getGuarantees().isEmpty()) { // GR(1)
            for(int ai = 0; ai<goal.getAssumptions().size(); ai++){
                Formula a = goal.getAssumptions().get(ai);
                LTS<Long,String> formulaLTS = ftm.translate(a); //states that negate an assumption are winning states
                ltss.add(formulaLTS);
                assumptions.add(formulaLTS);
            }
            for(int gi = 0; gi<goal.getGuarantees().size(); gi++){
                Formula g = goal.getGuarantees().get(gi);
                LTS<Long,String> formulaLTS = ftm.translate(g);
                ltss.add(formulaLTS);
                guarantees.add(formulaLTS);
            }
        }

        // initial states
        List<Long> initialStatesOfLTSs = new ArrayList<>();
        for(LTS<Long, String> automata : ltss) {
            initialStatesOfLTSs.add(automata.getInitialState());
        }
        SymbolicPlantMonolithic sp = new SymbolicPlantMonolithic(factory, ltss, assumptions, guarantees);

        // Compose transitions into a global symbolic representation
        BDD composed = sp.composeParallelTransitions();
        Set<String> controllableActions = new HashSet<>();
        controllableActions.addAll(goal.getControllableActions());
        Set<String> uncontrollableActions = new HashSet<>(sp.getAllActions());
        uncontrollableActions.removeAll(controllableActions);
        int[] nextVars = sp.getNextStateVars();

        // Prepare justice sets for system and environment
        List<BDD> Ji_sys = sp.getJi_sys();    // list of BDDs
        List<BDD> Ji_env = sp.getJi_env();

        BDD initialStates = sp.encodeInitialState(initialStatesOfLTSs);
        sp.computeReachableStates(initialStates);
        winningRegion = winningRegion.andWith(sp.getReachableStates());
        RealizabilityChecker checker = new RealizabilityChecker(
                sp.getFactory(),
                controllableActions,
                nextVars,
                Ji_sys,
                Ji_env,
                sp,
                winningRegion
        );

        long startTime = System.nanoTime();


        boolean realizable = checker.checkRealizability(initialStates);
        checker.printPerformanceMetrics();

        long endTime = System.nanoTime();

        long durationNs = endTime - startTime;
        double durationMs = durationNs / 1_000_000.0;

        System.out.println("Last synth time: " + durationMs + " ms");

        return new Pair(sp, checker);
    }

}


/**
 * Clases helper para manejar la elección composicional
 */
class CompactStateGroup {
    // Usamos los nombres o IDs para que la firma sea única e independiente del orden
    private final Set<String> machineNames;

    public CompactStateGroup(Collection<CompactState> machines) {
        this.machineNames = machines.stream()
                .map(cs -> cs.name) // O cs.getName()
                .collect(Collectors.toCollection(TreeSet::new));
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CompactStateGroup)) return false;
        CompactStateGroup that = (CompactStateGroup) o;
        return Objects.equals(machineNames, that.machineNames);
    }

    @Override
    public int hashCode() {
        return Objects.hash(machineNames);
    }

    public Set<String> getNames() { return machineNames; }
}

class IncrementalKnowledgeBase {
    private final Map<CompactStateGroup, BDD> cache = new HashMap<>();
    private final BDDFactory factory;

    public IncrementalKnowledgeBase(BDDFactory factory) {
        this.factory = factory;
    }

    /**
     * Guarda la región ganadora de un subconjunto específico.
     */
    public void store(List<CompactState> batch, BDD winningRegion) {
        cache.put(new CompactStateGroup(batch), winningRegion.id());
    }

    /**
     * Genera una restricción compuesta por todos los sub-problemas ya
     * resueltos que están contenidos en el batch actual.
     */
    public BDD getConstraintFor(List<CompactState> currentBatch) {
        BDD combined = factory.one();
        CompactStateGroup currentGroup = new CompactStateGroup(currentBatch);

        for (Map.Entry<CompactStateGroup, BDD> entry : cache.entrySet()) {
            // Si el grupo guardado es un subconjunto del actual, inyectamos su conocimiento
            if (currentGroup.getNames().containsAll(entry.getKey().getNames())) {
                combined.andWith(entry.getValue().id());
            }
        }
        return combined;
    }
}