package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional;

import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.util.FormulaToMarkedLTS;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.*;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.RealizabilityChecker;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.compositional.utils.*;
import MTSSynthesis.controller.model.ControllerGoal;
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

        FormulaToMarkedLTS translator = new FormulaToMarkedLTS();

        List<LTS<Long, String>> allAssumptionLTSs = new ArrayList<>();
        for (Formula f : this.goal.getAssumptions()) {
            allAssumptionLTSs.add(translator.translate(f));
        }

        List<LTS<Long, String>> allGuaranteeLTSs = new ArrayList<>();
        for (Formula f : this.goal.getGuarantees()) {
            allGuaranteeLTSs.add(translator.translate(f));
        }

        SymbolicManager manager = new SymbolicManager(
                this.pendingLTSs,
                allAssumptionLTSs,
                allGuaranteeLTSs,
                this.alphabet
        );

        CompositionHeuristic heuristic = new CompositionHeuristic();
        int BATCH_SIZE = 2;

        List<List<CompactState>> strategy =
                heuristic.generateClusteringStrategy(compositeState.machines, BATCH_SIZE);

        BDDFactory factory = manager.getFactory();
        BDD winningRegion  = factory.one();

        SymbolicSolver solver = new SymbolicSolver(manager.getFactory());
        CustomSymbolicPlant subPlant = null;

        IncrementalKnowledgeBase history = new IncrementalKnowledgeBase(manager.getFactory());

        long startTime = System.nanoTime();

        int firstFreeVar = manager.getNextFreeVar();

        for (List<CompactState> batch : strategy) {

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

                subPlant.composeParallelTransitions();

                BDD support = subPlant.getComposedTransitions().support();
                BDD winningStates = solver.solveSubproblem(
                        subPlant, adaptedGoal, accumulatedKnowledge);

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

                    // Calcular synthesis observational equivalence (~Υ)
                    WeakBisimulationCalculator bisimCalc = new WeakBisimulationCalculator();

                    WeakBisimulationCalculator.PartitionResult partition = bisimCalc.compute(
                            currentLTSs,
                            subplantAlphabet,
                            null,                               // null = todos los winningStates
                            strictlyLocalAlphabet,              // Υ
                            this.controllableActions);          // Σc

                    ClassMapBuilder.BuildOutput built = ClassMapBuilder.build(
                            manager.getFactory(),
                            firstFreeVar,
                            currentLTSs,
                            manager.getStateVarsMap(),
                            buildNextVarsMap(manager),          // helper: para cada LTS, los nextVars
                            partition);

                    history.storeClassMap(batch, built.info);
                    firstFreeVar = built.nextFreeVar;

                    // Guardar región ganadora
                    history.store(batch, cleanWinningStates);
                    winningRegion.andWith(cleanWinningStates.id());

                    winningStates.free();
                    formulaVarsCube.free();

                } else {
                    throw new RuntimeException(
                            "Incontrolable en iteración " + iterationCounter);
                }

            } catch (CloneNotSupportedException e) {
                System.err.println("Error en iteración " + iterationCounter
                        + ": " + e.getMessage());
            }
        }

        // Pre-análisis de la región ganadora acumulada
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

        // Pasar ClassMapInfos al solver monolítico
        List<ClassMapInfo> classMaps =
                history.getAllClassMaps();

        Pair result = solveWithMonolithic(
                this.compositeState, winningRegion, factory, classMaps);

        long endTime = System.nanoTime();
        System.out.println("Compositional total time: "
                + (endTime - startTime) / 1_000_000.0 + " ms");

        return result;
    }

    private Map<LTS<Long, String>, int[]> buildNextVarsMap(SymbolicManager manager) {
        Map<LTS<Long, String>, int[]> result = new IdentityHashMap<>();
        for (Map.Entry<LTS<Long, String>, int[]> e : manager.getStateVarsMap().entrySet()) {
            int[] cur = e.getValue();
            int[] nxt = new int[cur.length];
            for (int i = 0; i < cur.length; i++) nxt[i] = cur[i] + 1;
            result.put(e.getKey(), nxt);
        }
        return result;
    }

    private Pair solveWithMonolithic(
            CompositeState compositeState,
            BDD winningRegion,
            BDDFactory factory,
            List<ClassMapInfo> classMaps) {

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

    private final List<ClassMapInfo> classMaps
            = new ArrayList<ClassMapInfo>();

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
                              ClassMapInfo info) {
        classMaps.add(info);
    }

    public List<ClassMapInfo> getAllClassMaps() {
        return Collections.unmodifiableList(classMaps);
    }
}