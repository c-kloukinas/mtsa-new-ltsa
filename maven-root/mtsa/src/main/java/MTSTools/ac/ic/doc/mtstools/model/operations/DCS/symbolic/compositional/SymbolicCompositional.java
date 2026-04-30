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
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.WeakBisimulationCalculator;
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
        this.pendingLTSs = new ArrayList<LTS<Long, String>>();
        compositeState = cs;
        this.alphabet = new HashSet<>();
        for (CompactState m : cs.getMachines()) {
            pendingCompactStates.add(m);
            Vector<String> machineAlphabet = m.getAlphabetV();
            for (String action : machineAlphabet) {
                if (!action.equals("tau") && !action.endsWith("?")) {
                    this.alphabet.add(action);
                }
            }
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

    public Pair compositionalSynthesis() {

        // ============================================================
        //  TIMING ACCUMULATORS
        // ============================================================
        long t_formulaTranslation     = 0;
        long t_managerInit            = 0;
        long t_clusteringStrategy     = 0;
        long t_subplantConstruction   = 0;  // sum across batches
        long t_parallelComposition    = 0;  // sum across batches
        long t_subproblemSolving      = 0;  // sum across batches
        long t_classMapComputation    = 0;  // sum across batches
        long t_knowledgeBookkeeping   = 0;  // sum across batches (history + winningRegion AND)
        long t_monolithicSolve        = 0;
        long t_classMapsFreeing       = 0;

        long stepStart;
        long compositionalStart = System.nanoTime();

        // ============================================================
        //  1. Translate formulas (assumptions + guarantees) to LTSs
        // ============================================================
        stepStart = System.nanoTime();
        FormulaToMarkedLTS translator = new FormulaToMarkedLTS();

        List<LTS<Long, String>> allAssumptionLTSs = new ArrayList<>();
        for (Formula f : this.goal.getAssumptions()) {
            allAssumptionLTSs.add(translator.translate(f));
        }

        List<LTS<Long, String>> allGuaranteeLTSs = new ArrayList<>();
        for (Formula f : this.goal.getGuarantees()) {
            allGuaranteeLTSs.add(translator.translate(f));
        }
        t_formulaTranslation = System.nanoTime() - stepStart;

        // ============================================================
        //  2. Symbolic manager initialization
        // ============================================================
        stepStart = System.nanoTime();
        SymbolicManager manager = new SymbolicManager(
                this.pendingLTSs,
                allAssumptionLTSs,
                allGuaranteeLTSs,
                this.alphabet
        );
        t_managerInit = System.nanoTime() - stepStart;

        // ============================================================
        //  3. Clustering strategy
        // ============================================================
        stepStart = System.nanoTime();
        CompositionHeuristic heuristic = new CompositionHeuristic();
        int BATCH_SIZE = 2;
        List<List<CompactState>> strategy =
                heuristic.generateClusteringStrategy(compositeState.machines, BATCH_SIZE);
        t_clusteringStrategy = System.nanoTime() - stepStart;

        BDDFactory factory = manager.getFactory();
        BDD winningRegion  = factory.one();

        SymbolicSolver solver = new SymbolicSolver(manager.getFactory());
        CustomSymbolicPlant subPlant = null;

        IncrementalKnowledgeBase history = new IncrementalKnowledgeBase(manager.getFactory());

        int firstFreeVar = manager.getNextFreeVar();

        // ============================================================
        //  4. Per-batch loop
        // ============================================================
        for (List<CompactState> batch : strategy) {

            long batchStart = System.nanoTime();

            BDD accumulatedKnowledge = history.getConstraintFor(batch);

            iterationCounter++;
            System.out.println("--- Iteración " + iterationCounter + " ---");
            System.out.println("Procesando Batch: "
                    + batch.stream().map(c -> c.name).collect(Collectors.toList()));

            List<CompactState> toCompose = batch;

            Set<String> subplantAlphabet = toCompose.stream()
                    .flatMap(m -> Arrays.stream(m.getAlphabet()))
                    .collect(Collectors.toSet());

            Set<String> restAlphabet = compositeState.machines.stream()
                    .filter(m -> !toCompose.contains(m))
                    .flatMap(m -> Arrays.stream(m.getAlphabet()))
                    .collect(Collectors.toSet());

            Set<String> strictlyLocalAlphabet = new HashSet<>(subplantAlphabet);
            strictlyLocalAlphabet.removeAll(restAlphabet);

            try {
                // ----- 4a. Build subplant -----
                stepStart = System.nanoTime();
                ControllerGoal<String> adaptedGoal = GoalAdapter.adaptGoal(
                        toCompose,
                        this.goal,
                        this.controllableActions,
                        strictlyLocalAlphabet
                );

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
                long t_thisSubplant = System.nanoTime() - stepStart;
                t_subplantConstruction += t_thisSubplant;

                // ----- 4b. Parallel composition -----
                stepStart = System.nanoTime();
                subPlant.composeParallelTransitions();
                long t_thisCompose = System.nanoTime() - stepStart;
                t_parallelComposition += t_thisCompose;

                BDD support = subPlant.getComposedTransitions().support();

                // ----- 4c. Solve subproblem -----
                stepStart = System.nanoTime();
                BDD winningStates = solver.solveSubproblem(
                        subPlant, adaptedGoal, accumulatedKnowledge);
                long t_thisSolve = System.nanoTime() - stepStart;
                t_subproblemSolving += t_thisSolve;

                if (!winningStates.isZero()) {
                    System.out.println("Sub-problema controlable.");

                    // Eliminar variables de fórmula
                    BDD formulaVarsCube = subPlant.getFactory().one();
                    for (CustomSymbolicPlant.SymbolicComponent comp
                            : subPlant.getFormulaComponents()) {
                        for (int v : comp.getStateVars())
                            formulaVarsCube.andWith(factory.ithVar(v));
                        for (int v : comp.getNextStateVars())
                            formulaVarsCube.andWith(factory.ithVar(v));
                    }
                    BDD cleanWinningStates = winningStates.exist(formulaVarsCube);

                    // ----- 4d. Compute classMap (bisimulation) -----
                    stepStart = System.nanoTime();
                    WeakBisimulationCalculator bisimCalc = new WeakBisimulationCalculator(
                            subPlant,
                            firstFreeVar,
                            strictlyLocalAlphabet,
                            this.controllableActions
                    );

                    WeakBisimulationCalculator.ClassMapInfo classMapInfo =
                            bisimCalc.compute(cleanWinningStates);
                    long t_thisClassMap = System.nanoTime() - stepStart;
                    t_classMapComputation += t_thisClassMap;

                    // ----- 4e. Knowledge base bookkeeping -----
                    stepStart = System.nanoTime();
                    history.storeClassMap(batch, classMapInfo);
                    firstFreeVar = bisimCalc.getNextFreeVar();
                    history.store(batch, cleanWinningStates);
                    winningRegion.andWith(cleanWinningStates.id());
                    long t_thisBookkeeping = System.nanoTime() - stepStart;
                    t_knowledgeBookkeeping += t_thisBookkeeping;

                    winningStates.free();
                    formulaVarsCube.free();

                    // Per-batch breakdown
                    long t_thisBatch = System.nanoTime() - batchStart;
                    System.out.printf(
                            "  [TIME batch %d] subplant=%.2f ms | compose=%.2f ms | solve=%.2f ms | classMap=%.2f ms | bookkeeping=%.2f ms | total=%.2f ms%n",
                            iterationCounter,
                            t_thisSubplant      / 1e6,
                            t_thisCompose       / 1e6,
                            t_thisSolve         / 1e6,
                            t_thisClassMap      / 1e6,
                            t_thisBookkeeping   / 1e6,
                            t_thisBatch         / 1e6
                    );

                } else {
                    throw new RuntimeException(
                            "Incontrolable en iteración " + iterationCounter);
                }

            } catch (CloneNotSupportedException e) {
                System.err.println("Error en iteración " + iterationCounter
                        + ": " + e.getMessage());
            }
        }

        // ============================================================
        //  5. Pre-solve analysis
        // ============================================================
        if (winningRegion != null) {
            BDD support = winningRegion.support();
            double states = winningRegion.satCount(support);
            System.out.println("\n===== PRE-SOLVE ANALYSIS =====");
            System.out.println("Nodos: " + winningRegion.nodeCount());
            System.out.printf("Estados: 2^%.2f%n",
                    Math.log(states) / Math.log(2));
            System.out.println("==============================\n");
            support.free();
        }

        // ============================================================
        //  6. Monolithic solve
        // ============================================================
        List<WeakBisimulationCalculator.ClassMapInfo> classMaps =
                history.getAllClassMaps();

        stepStart = System.nanoTime();
        Pair result = solveWithMonolithic(
                this.compositeState, winningRegion, factory, classMaps);
        t_monolithicSolve = System.nanoTime() - stepStart;

        // ============================================================
        //  7. Free class maps
        // ============================================================
        stepStart = System.nanoTime();
        classMaps.forEach(WeakBisimulationCalculator.ClassMapInfo::free);
        t_classMapsFreeing = System.nanoTime() - stepStart;

        long t_total = System.nanoTime() - compositionalStart;

        // ============================================================
        //  FINAL TIMING REPORT
        // ============================================================
        System.out.println("\n========== TIMING REPORT (ms) ==========");
        System.out.printf("Formula translation       : %10.2f%n", t_formulaTranslation   / 1e6);
        System.out.printf("Manager init              : %10.2f%n", t_managerInit           / 1e6);
        System.out.printf("Clustering strategy       : %10.2f%n", t_clusteringStrategy    / 1e6);
        System.out.println("---- Per-batch totals ----");
        System.out.printf("Subplant construction (Σ) : %10.2f%n", t_subplantConstruction  / 1e6);
        System.out.printf("Parallel composition  (Σ) : %10.2f%n", t_parallelComposition   / 1e6);
        System.out.printf("Subproblem solving    (Σ) : %10.2f%n", t_subproblemSolving     / 1e6);
        System.out.printf("ClassMap computation  (Σ) : %10.2f%n", t_classMapComputation   / 1e6);
        System.out.printf("Knowledge bookkeeping (Σ) : %10.2f%n", t_knowledgeBookkeeping  / 1e6);
        System.out.println("--------------------------");
        System.out.printf("Monolithic solve          : %10.2f%n", t_monolithicSolve       / 1e6);
        System.out.printf("ClassMaps freeing         : %10.2f%n", t_classMapsFreeing      / 1e6);
        System.out.println("----------------------------------------");
        System.out.printf("TOTAL                     : %10.2f%n", t_total                 / 1e6);
        System.out.println("========================================\n");

        // Mantengo el log original para compatibilidad
        System.out.println("Compositional total time: " + t_total / 1e6 + " ms");

        return result;
    }

    private Pair solveWithMonolithic(
            CompositeState compositeState,
            BDD winningRegion,
            BDDFactory factory,
            List<WeakBisimulationCalculator.ClassMapInfo> classMaps) {

        ControllerGoal<String> goal = compositeState.goal;

        List<LTS<Long, String>> ltss   = new ArrayList<>();
        Set<String>             actions = new HashSet<>();
        for (CompactState automata : compositeState.getMachines()) {
            LTS<Long, String> lts = new LTSAdapter<>(
                    AutomataToMTSConverter.getInstance().convert(automata),
                    MTS.TransitionType.REQUIRED);
            actions.addAll(lts.getActions());
            ltss.add(lts);
        }

        FormulaToMarkedLTS ftm = new FormulaToMarkedLTS();

        Set<LTS<Long, String>> guarantees =
                Collections.newSetFromMap(new IdentityHashMap<>());
        Set<LTS<Long, String>> assumptions =
                Collections.newSetFromMap(new IdentityHashMap<>());

        if (!goal.getGuarantees().isEmpty()) {
            for (Formula a : goal.getAssumptions()) {
                LTS<Long, String> fLts = ftm.translate(a);
                ltss.add(fLts);
                assumptions.add(fLts);
            }
            for (Formula g : goal.getGuarantees()) {
                LTS<Long, String> fLts = ftm.translate(g);
                ltss.add(fLts);
                guarantees.add(fLts);
            }
        }

        List<Long> initialStates = new ArrayList<>();
        for (LTS<Long, String> lts : ltss) {
            initialStates.add(lts.getInitialState());
        }

        SymbolicPlantMonolithic sp =
                new SymbolicPlantMonolithic(factory, ltss, assumptions, guarantees);

        sp.composeParallelTransitions();

        Set<String> controllableActions = new HashSet<>(goal.getControllableActions());
        int[]       nextVars            = sp.getNextStateVars();
        List<BDD>   Ji_sys              = sp.getJi_sys();
        List<BDD>   Ji_env              = sp.getJi_env();

        BDD initBDD = sp.encodeInitialState(initialStates);
//        sp.computeReachableStates(initBDD);
//        winningRegion = winningRegion.andWith(sp.getReachableStates());

        RealizabilityChecker checker = new RealizabilityChecker(
                sp.getFactory(),
                controllableActions,
                nextVars,
                Ji_sys,
                Ji_env,
                sp,
                winningRegion,
                classMaps
        );

        long startTime = System.nanoTime();
        boolean realizable = checker.checkRealizability(initBDD);
        checker.printPerformanceMetrics();

        System.out.println("Last synth time: "
                + (System.nanoTime() - startTime) / 1_000_000.0 + " ms");

        String resultStr = realizable ? "REALIZABLE" : "UNREALIZABLE";
        System.out.println("GR(1) Realizability check result: " + resultStr);
        System.out.println("======================================");

        return new Pair(sp, checker);
    }
}


// =========================================================
//  Helper classes
// =========================================================

class CompactStateGroup {
    private final Set<String> machineNames;

    public CompactStateGroup(Collection<CompactState> machines) {
        this.machineNames = machines.stream()
                .map(cs -> cs.name)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CompactStateGroup)) return false;
        return Objects.equals(machineNames, ((CompactStateGroup) o).machineNames);
    }

    @Override public int hashCode() { return Objects.hash(machineNames); }
    public Set<String> getNames()   { return machineNames; }
}


class IncrementalKnowledgeBase {

    private final Map<CompactStateGroup, BDD> cache = new HashMap<>();
    private final BDDFactory factory;

    private final List<WeakBisimulationCalculator.ClassMapInfo> classMaps
            = new ArrayList<>();

    public IncrementalKnowledgeBase(BDDFactory factory) {
        this.factory = factory;
    }

    // --- Región ganadora ---

    public void store(List<CompactState> batch, BDD winningRegion) {
        cache.put(new CompactStateGroup(batch), winningRegion.id());
    }

    public BDD getConstraintFor(List<CompactState> currentBatch) {
        BDD combined = factory.one();
        CompactStateGroup currentGroup = new CompactStateGroup(currentBatch);
        for (Map.Entry<CompactStateGroup, BDD> entry : cache.entrySet()) {
            if (currentGroup.getNames().containsAll(entry.getKey().getNames())) {
                combined.andWith(entry.getValue().id());
            }
        }
        return combined;
    }

    // --- ClassMap ---

    public void storeClassMap(List<CompactState> batch,
                              WeakBisimulationCalculator.ClassMapInfo info) {
        classMaps.add(info);
    }

    public List<WeakBisimulationCalculator.ClassMapInfo> getAllClassMaps() {
        return Collections.unmodifiableList(classMaps);
    }
}