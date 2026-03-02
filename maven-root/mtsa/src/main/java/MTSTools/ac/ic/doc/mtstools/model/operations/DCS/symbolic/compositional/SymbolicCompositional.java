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


        CompositionHeuristic heuristic = new CompositionHeuristic();
        int BATCH_SIZE = 5; // TODO: reemplazar por alguna heurística más adelante

        SymbolicManager manager = new SymbolicManager(pendingLTSs, this.alphabet);
        BDDFactory factory = manager.getFactory();
        BDD winningRegion = factory.one();

        SymbolicSolver solver = new SymbolicSolver(manager.getFactory());

        CustomSymbolicPlant subPlant = null;
        while (pendingCompactStates.size() > 1 && pendingCompactStates.size()>BATCH_SIZE) {

            iterationCounter++;
            System.out.println("--- Iteración " + iterationCounter + " ---");

            // 1. Usar la heurística para obtener los X mejores CompactStates
            List<CompactState> toCompose = heuristic.selectBestCandidates(pendingCompactStates, BATCH_SIZE); // TODO: reemplazar por alguna heurística más adelante

            // 1. Alfabeto de la subplanta actual (el grupo elegido)
            Set<String> subplantAlphabet = toCompose.stream()
                    .flatMap(m -> Arrays.stream(m.getAlphabet()))
                    .collect(Collectors.toSet());
            pendingCompactStates.removeAll(toCompose); // Removerlos de las listas de pendientes

            // 2. Alfabeto del resto de las maquinas
            Set<String> restAlphabet = pendingCompactStates.stream()
                    .flatMap(m -> Arrays.stream(m.getAlphabet()))
                    .collect(Collectors.toSet());

            // 3. Alfabeto ESTRICTAMENTE local
            // (Acciones que están en la subplanta y NO en el resto)
            Set<String> strictlyLocalAlphabet = new HashSet<>(subplantAlphabet);
            strictlyLocalAlphabet.removeAll(restAlphabet);

            // 2. Project formula for the subplant
            // 3. Llamada al Adaptador de Goal
            try {
                // Esta llamada proyecta las fórmulas y ajusta las acciones controlables
                // basándose solo en las máquinas 'pairToCompose'

//              // Adaptamos el objetivo usando el alfabeto estrictamente local
                ControllerGoal<String> adaptedGoal = GoalAdapter.adaptGoal(
                        toCompose,
                        this.goal,
                        this.controllableActions,
                        strictlyLocalAlphabet
                );

                System.out.println("Goal adaptado para la iteración " + iterationCounter);
                System.out.println("Acciones controlables actuales: " + adaptedGoal.getControllableActions());

                // Ahora tengo que conseguir los estados ganadores para la nueva fórmula
                // y la nueva planta
                // C. Preparación de LTSs
                List<LTS<Long, String>> currentLTSs = new ArrayList<>();
                for (CompactState automata : toCompose) {
                    currentLTSs.add(ltsCache.get(automata));
                }

                // Construimos la planta inyectando los recursos del manager
                subPlant = new CustomSymbolicPlant(
                        manager,
                        currentLTSs,
                        manager.getStateVarsMap(),
                        manager.getGlobalLabelEncoding(),
                        manager.getLabelVars(),
                        adaptedGoal.getAssumptions(), // Convertidos a LTS previamente
                        adaptedGoal.getGuarantees()
                );

                subPlant.composeParallelTransitions();

                // D. Resolución Simbólica
                BDD winningStates = solver.solveSubproblem(subPlant, adaptedGoal);
                if (!winningStates.isZero()) {
                    System.out.println("Sub-problema controlable. Estados ganadores calculados.");

                    // --- INICIO DEL FILTRADO ---
                    // 1. Creamos un cubo con todas las variables de las fórmulas de esta subplanta
                    BDD formulaVarsCube = subPlant.getFactory().one();
                    for (CustomSymbolicPlant.SymbolicComponent comp : subPlant.getFormulaComponents()) {
                        for (int v : comp.getStateVars()) {
                            formulaVarsCube.andWith(subPlant.getFactory().ithVar(v));
                        }
                        // Incluimos nextStateVars por seguridad si el BDD las tuviera
                        for (int v : comp.getNextStateVars()) {
                            formulaVarsCube.andWith(subPlant.getFactory().ithVar(v));
                        }
                    }

                    // 2. Proyectamos winningStates eliminando las variables de las fórmulas
                    // Esto hace que el BDD resultante solo dependa de los LTSAdapters (Planta)
                    BDD cleanWinningStates = winningStates.exist(formulaVarsCube);

                    // 3. Liberamos el BDD original "sucio" y el cubo temporal
                    winningStates.free();
                    formulaVarsCube.free();
                    // --- FIN DEL FILTRADO ---

                    // Ahora guardamos solo los estados de la planta en la estructura global
                    // Usamos .id() para asegurarnos de que winningRegion sea dueña de su copia
                    winningRegion.andWith(cleanWinningStates);

                    // Opcional: si ya no vas a usar cleanWinningStates en esta iteración, libéralo después del andWith
                    // cleanWinningStates.free();
                }

            } catch (CloneNotSupportedException e) {
                System.err.println("Error al clonar el objetivo: " + e.getMessage());
            }
        }

        // Cuando terminan las iteraciones quiero llamar al solver monolítico
        // con el problema original pero diciéndole que solo haga cox con los
        // estados ganadores

        return solveWithMonolithic(this.compositeState, winningRegion, manager.getFactory());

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

        BDD initialStates = sp.encodeInitialState(initialStatesOfLTSs);
        boolean realizable = checker.checkRealizability(initialStates);

        long endTime = System.nanoTime();

        long durationNs = endTime - startTime;
        double durationMs = durationNs / 1_000_000.0;

        System.out.println("Tiempo: " + durationMs + " ms");

        return new Pair(sp, checker);
    }

    private BDD calculateWinningStates(SymbolicPlant plant, BDD trans) {
        // Aquí llamarías a tu RealizabilityChecker o algoritmo de punto fijo
        // Por ahora, devolvemos un placeholder:
        return plant.getFactory().one();
    }

    private LTS<Long, String> extractSimplifiedLTS(SymbolicPlant plant, BDD trans, BDD winners) {
        // Aquí usarías el método getLTSFromTransBDD que optimizamos antes,
        // pero filtrando solo por los 'winners'
        return null; // Placeholder
    }
}