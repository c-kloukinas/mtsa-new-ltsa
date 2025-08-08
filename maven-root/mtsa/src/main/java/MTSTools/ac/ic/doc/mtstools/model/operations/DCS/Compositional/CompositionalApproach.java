package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSSynthesis.ar.dc.uba.model.condition.*;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.LogFormatter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;
import ltsa.lts.PrintTransitions;
import org.javatuples.Triplet;

import java.io.FileWriter;
import java.util.*;
import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.TransitiveClosureUtils.searchPathsWithMatrix;
import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.Utils.selfLoopRemoval;
import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.Utils.translateFromOriginal;
import static org.junit.Assert.*;



public class CompositionalApproach<State, Action> {

    public static Boolean justCSV = false;
    public static String plantSenser;
    private  Map<Long, Set<Long>> sourcesOf = new HashMap<>();
    private  HashSet<Long> alreadyCheckedSource = new HashSet<>();
    private final Map<Long, List<List<String>>> labelTraces = new HashMap<>();
    /** List of LTS that compose the environment. Note that the marked ltss are a prefix of the list! */
    private Set<Action> controllable;

    /** mapping path in composed plant where we have to insert minimised local strategy **/
    private HashMap<Vector<String>, Vector<String>> strategyByPath = new HashMap<>();
    private HashMap<Long, HashSet<Vector<String>>> ancestorsPathByState = new HashMap<>();
    private Map<Pair<Long, Long>, List<List<String>>> pathsMap;
    private HashMap<Long, Set<Long>> splitList;
    private HashMap<Long, Long> referenceStateToClass;


    /** this field indicates if we do Weak SOE or just SOE **/
    private HashSet<Pair<Long, String>> nonDeterministicTransitionsAfterReduce;
    private HashMap<Long, Set<String>> statesToBeFixed;
    private Vector<HashMap<String, String>> totalTranslator = new Vector<>();
    private Set<Triplet> preventDuplicates = new HashSet();

    private HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel;
    private Map<Long, Map<Long, Boolean>> existUncontrollableLocalPath;
    private BitSet[] existUncontrollableLocalPathMatrix;
    private Map<String, String> translatorControllable = new HashMap<>();
    private boolean checkRealizability = false;

    private static CandidateSelectionHeuristic candidateSelectionHeuristic = CandidateSelectionHeuristic.Simple;
    private static CompositionOrderHeuristic compositionOrderHeuristic = CompositionOrderHeuristic.Simple;
    public static String sensePlantArchitecture = null;
    public static boolean spectraEngine = false;
    public static boolean strixEngine = false;
    public static boolean enabledWarmupMinimization = false;
    private Map<Long, Set<Long>> sourcesWithUncontrollablePath;

    public static void setCandidateSelectionHeuristic(String heuristic) {
        candidateSelectionHeuristic = CandidateSelectionHeuristic.valueOf(heuristic);
    }

    public static void setCompositionOrderHeuristic(String heuristic) {
        compositionOrderHeuristic = CompositionOrderHeuristic.valueOf(heuristic);
    }

    /** Logger */
    private final Logger logger = Logger.getLogger(CompositionalApproach.class.getName());

    public void synthesize(CompositeState compositeState, LTSOutput output) throws Exception {
        //LOGGER
        //set logger formatter for more control over logs
        logger.setUseParentHandlers(false);
        ConsoleHandler handler = new ConsoleHandler();
        LogFormatter formatter = new LogFormatter();
        handler.setFormatter(formatter);
        logger.addHandler(handler);
        //Sets the minimum level required for messages to be logged
        // SEVERE > WARNING > INFO > CONFIG > FINE > FINER > FINEST
        // we use fine/finer/finest to log exploration info
        logger.setLevel(Level.FINEST);
        handler.setLevel(Level.FINEST);


        //

        Statistics statistics = new Statistics();

        statistics.start();

        ControllerGoal<String> goal = compositeState.goal;
        ControllerGoal<String> originalGoal = (ControllerGoal<String>) goal.clone();

        // translate controllable goal events
        Set<String> controllableLabels = originalGoal.getControllableActions();
        HashSet<String> translatedControllableLabels = new HashSet<String>(controllableLabels);

        if (Utils.checkCorrectGoal(goal)) {
            System.err.print("Not correct goal." + "\n");
            return;
        };

        /* Statistics */
        if(sensePlantArchitecture!=null){
            FileWriter plantArchitecture = new FileWriter(sensePlantArchitecture);
            String graphPlantArchitecture = Utils.PlantSensers.sensePlantArchitecture(plantSenser,compositeState);
            plantArchitecture.write(graphPlantArchitecture);
            plantArchitecture.close();
            return;
        }

        /* Statistics */
        Vector<CompactState> machines = new Vector<>(compositeState.getMachines());
        Vector<CompactState> originalMachines = new Vector<>(compositeState.getMachines());

        if(machines.size()==1){
            CompositeState composedSubSys = new CompositeState("LivenesController", machines);
            composedSubSys.compose(output);

            CompactState livenessController = TransitionSystemDispatcher.synthesise(composedSubSys, goal, output);

            assertFalse("Spectra and Strix engines cannot be set simultaneously.", spectraEngine && strixEngine);
            TransitionSystemDispatcher.synthesiseWithAnotherEngine(composedSubSys, spectraEngine, strixEngine, output, statistics);

            // CompactState livenessControllerSpectra =

            compositeState.setComposition(livenessController);
            return;
        }

        Vector<CompactState> controlled = new Vector<>();
        CompactState livenessController;

        HashSet<String> totalAlphabet = new HashSet<>();
        for(CompactState machine : machines){
            totalAlphabet.addAll(machine.getAlphabetV());
        }

        int k=0;
        int originalNumberOfMachines = originalMachines.size();
        while(true){

            k++;
            /* Statistics */
            if (!justCSV){
                System.out.print("\n\n");
                System.out.print("--------" + "\n");
                System.out.print(k + " composition:\n");
            }
            statistics.startNewIteration(k);
            /* Statistics  */
            selfLoopRemoval(machines);

            /** Selecting sybsystem
             // subsys will return  < subsys, <alphabetOfMachines, localAlphabetOfMachines> >
             // subsys is the total LTS list to Compose
             // alphabetOfMachines is the total alphabet of the LTS list
             // localAlphabetOfMachines is the local alphabet of the LTS list
             **/
            long startHeuristic = System.currentTimeMillis();
            Pair<Vector<CompactState>, Pair<Set<String>, Set<String>>> subsys;
            if (k > originalNumberOfMachines || !enabledWarmupMinimization) {
                 subsys = SubSystemSelectionHeuristics.selectSubSystemWithHeuristic(machines, candidateSelectionHeuristic, compositionOrderHeuristic,originalGoal);
            } else {
                // First iterations are warmup minimizing initial machines
                Set<CompactState> selection = new HashSet<>();
                selection.add(originalMachines.get(k-1));
                subsys = SubSystemSelectionHeuristics.postprocessSelectedCandidate(selection,machines);
            }
            long endHeuristic = System.currentTimeMillis();
            statistics.registerHeuristicRunningMS(endHeuristic-startHeuristic);

            /* Statistics */
            for(CompactState machine : subsys.getFirst()){
                if (!justCSV){
                    System.out.print(machine.getName() + " - " + machine.maxStates + "\n");
                }
                statistics.registerMachineStates(machine.maxStates);
            }
            /* Statistics */

            // G = G \ subsys
            machines.removeAll(subsys.getFirst());

            boolean lastIteration = machines.isEmpty();

            /** Composing the selected machines **/
            CompositeState composedSubSys = Utils.getCompositeState(subsys, output);
            String CompositionName = "CompositionIteration" + k;
            composedSubSys.composition.name = CompositionName;
            statistics.registerComposition(composedSubSys,k);
            Set<String> localAlphabet = subsys.getSecond().getSecond();

            /* Statistics */
            if (!justCSV) {
                System.out.print("Composition: " + composedSubSys.composition.maxStates + " states" + "\n");
            }
            statistics.registerCompositionStates(composedSubSys.composition.maxStates);
            /* Statistics */

            /** Applying Local Synthesis **/
            // translate controllable goal events
            translatedControllableLabels = new HashSet<>();
            translateControllableLabels(controllableLabels, translatedControllableLabels);

            // translatorControllable is the uncontrollable self-loop renaming
            translatedControllableLabels.addAll(translatorControllable.keySet());
            ControllerGoal<String> adaptedGoal = FormulaUtils.adaptGoal(composedSubSys.composition, goal, totalTranslator, translatorControllable, translatedControllableLabels, localAlphabet);

            if(lastIteration) {
                if(spectraEngine || strixEngine){
                    composedSubSys.goal = adaptedGoal;
                    TransitionSystemDispatcher.synthesiseWithAnotherEngine(composedSubSys, spectraEngine, strixEngine, output, statistics);
                    statistics.end();
                    if (!justCSV) {
                        System.out.print(statistics.toString() + "\n");
                    }
                    statistics.saveCSV();
                    statistics.saveGraph();
                    return;
                }

                statistics.startLastIteration();
                composedSubSys.compose(output);
                HashSet<String> newControllables = new HashSet<>(originalGoal.getControllableActions());
                newControllables.addAll(translatorControllable.keySet());
                newControllables.addAll(translatedControllableLabels);
                adaptedGoal.setControllableActions(newControllables);

                Set<String> selfLoopUnc = new HashSet<>();
                selfLoopUnc.addAll(translatorControllable.keySet());
                adaptedGoal.setSelfLoopsUncontrollable(selfLoopUnc);

                if(!spectraEngine && !strixEngine){
                    long mtsaStartTime = System.currentTimeMillis();
                    PrintTransitions printer = new PrintTransitions(composedSubSys.composition);
                    String lastToControl = printer.getFSP(99999999);
                    livenessController = TransitionSystemDispatcher.synthesise(composedSubSys, adaptedGoal, output);

                    MTS<Long, String> livenessControllerMTS = AutomataToMTSConverter.getInstance().convert(livenessController);

                    Set<String> finalAlphabet = new HashSet<>();
                    for(Long state : livenessControllerMTS.getStates()){
                        BinaryRelation<String, Long> transitionsFromState = livenessControllerMTS.getTransitions(state, MTS.TransitionType.REQUIRED);
                        Iterator<Pair<String, Long>> transitionsFromStateIt = transitionsFromState.iterator();
                        while(transitionsFromStateIt.hasNext()){
                            Pair<String, Long> transition = transitionsFromStateIt.next();
                            if(controllableLabels.contains(transition.getFirst()) && state.equals(transition.getSecond())){
                                finalAlphabet.add(transition.getFirst());
                                livenessControllerMTS.removeRequired(state, transition.getFirst(), transition.getSecond());
                            }else{
                                finalAlphabet.remove(transition.getFirst());
                            }
                        }
                    }
                    for(String toRemove : finalAlphabet)
                        livenessControllerMTS.removeAction(toRemove);


                    if(livenessController==null) {
                        System.out.println("There is no live controller");
                        statistics.end();
                        if (!justCSV) {
                            System.out.print(statistics.toString() + "\n");
                        }
                        statistics.saveCSV();
                        statistics.saveGraph();
                        return;
                    }
                    controlled.add(livenessController);
//                    controlled.add(MTSToAutomataConverter.getInstance().convert(livenessControllerMTS, "liveCont", true));
                    long mtsaEndTime = System.currentTimeMillis();
                }

                assertFalse("Spectra and Strix engines cannot be set simultaneously.", spectraEngine && strixEngine);

                composedSubSys.goal = adaptedGoal;
                TransitionSystemDispatcher.synthesiseWithAnotherEngine(composedSubSys, spectraEngine, strixEngine, output, statistics);
                statistics.endLastIteration();

                statistics.end();
                if (!justCSV) {
                    System.out.print(statistics.toString() + "\n");
                }
                statistics.saveCSV();

                statistics.saveGraph();

//                Vector<CompactState> controlledWithoutFakeSelfLoop = new Vector<CompactState>();
                Vector<CompactState> controlledWithoutFakeSelfLoop = removeFakeControllableLoops(controlled);
                statistics.saveController(controlledWithoutFakeSelfLoop);

                // compositeState will be new composed controller
                compositeState.setMachines(controlledWithoutFakeSelfLoop); //

                // synthesis
                compositeState.compose(output);
                CompactState controller =
                        removeControllableLoopsFromFinalController(compositeState.composition, controllableLabels, translatorControllable);

                compositeState.setComposition(controller);
//                break;
                PrintTransitions  printer = new PrintTransitions(compositeState.composition);
                String controllerFinal = printer.getFSP(999999);
                /*ESTO QUE ESTÁ ACÁ SIRVE PARA IMPRIMIR LAS DOS LINEAS FINALES DEL LOG.
                BÁSICAMENTE EL .END() CALCULA LOS MILISEGUNDOS Y GUARDA EL TIEMPO TOTAL DESDE EL .START*/
//                statistics.end();
//                statistics.toString();
                break;

                /*
                ESTO QUE ESTÁ ACÁ SIRVE PARA IMPRIMIR LAS DOS LINEAS FINALES DEL LOG.
                BÁSICAMENTE EL .END() CALCULA LOS MILISEGUNDOS Y GUARDA EL TIEMPO TOTAL DESDE EL .START
                statistics.end();
                statistics.toString();
                return;

                ESTE RETURN ES PORQUE CUANDO QUEREMOS HACER EXPERIMENTACIÓN PODEMOS CORTAR EL FLUJO Y NO HACEMOS MODEL CHECKING QUE ES EL TESTEO
                DEL FINAL.

                */

            }

            long mtsaStartTime = System.currentTimeMillis();
            Set<String> localLabels = subsys.getSecond().getSecond();
            CompactState localController = LocalSynt.localSynthesis(composedSubSys, adaptedGoal, localLabels, subsys.getSecond().getFirst(), translatedControllableLabels, totalTranslator, output, statistics, spectraEngine, strixEngine);
            long mtsaEndTime = System.currentTimeMillis();

            statistics.registerLocalControllerTime(mtsaEndTime-mtsaStartTime);

            if(spectraEngine || strixEngine)
                statistics.registerTimeToReduce(mtsaEndTime-mtsaStartTime);

            assertFalse("Spectra and Strix engines cannot be set simultaneously.", spectraEngine && strixEngine);

            composedSubSys.goal = adaptedGoal;

            if (checkLocalControllerNotNull(localController, statistics)) return;

            /* Statistics */
            if (!justCSV) {
                System.out.print("Local Controller: " + localController.maxStates + " states" + "\n");
            }
            statistics.registerLocalControllerStates(localController.maxStates);
            /* Statistics */

            goal = (ControllerGoal<String>) originalGoal.clone();

            MTS<Long, String> localControllerMTS = AutomataToMTSConverter.getInstance().convert(localController);
            int countTransitions = Utils.countTransitions(localControllerMTS);
            localControllerMTS.removeAction("tau");
            // PREPROCESS
//            localControllerMTS = SyntEquivalence.WSOEPreprocess(localControllerMTS,subsys.getSecond(),translatedControllableLabels,goal.getFluents(),totalTranslator);
//            statistics.registerPreprocessMinimizationStates(localControllerMTS.getStates().size());

            statistics.startTransitiveClosure();
            int t = localControllerMTS.getStates().size();
            if (!justCSV) {
                System.out.print("controllable path paths method with " + t + " states and " + countTransitions + " transitions." + "\n");
            }
            statistics.registerControlablePathStates(t);
            statistics.registerCountTransitions(countTransitions);

            long started = System.currentTimeMillis();
            Set<String> relevantLabelsFromFormula = FormulaUtils.getRelevantLabelsFrom(adaptedGoal);

            // sourceWithLabel has one key for each lts state
            // if one state has not predecessor, it will have an empty hashmap as value
            sourceWithLabel = TransitiveClosureUtils.getPredecessors(localControllerMTS);
            long end = System.currentTimeMillis();
            if (!justCSV) {
                System.out.print("controllable path method finishes in " + (end - started) + "ms" + "\n");
            }
            statistics.registerControllablePathms(end-started);

            if (!justCSV) {
                System.out.print("Starting uncontrollable paths method with " + localControllerMTS.getStates().size() + " states." + "\n");
            }
            started = System.currentTimeMillis();
            // i want to check uncontrollable and local paths between states
            Set<String> uncontrollableLocalLabels = getUncontrollableLocalLabels(localLabels, translatedControllableLabels, relevantLabelsFromFormula);
            calculatePathsForWSOE(output, localControllerMTS, uncontrollableLocalLabels);
            end = System.currentTimeMillis();
            if (!justCSV) {
                System.out.print("findPaths method finishes in " + (end - started) + "ms" + "\n");
            }
            statistics.endTransitiveClosure();
            statistics.registerFindPathMS(end-started);

            started = System.currentTimeMillis();
            SyntEquivalence syntEq = new SyntEquivalence(totalTranslator, sourceWithLabel, existUncontrollableLocalPathMatrix, sourcesWithUncontrollablePath, existUncontrollableLocalPath, output);
            List<Pair<Set<Long>, Set<Long>>> partition = syntEq.WSOE(localControllerMTS,
                    subsys.getSecond(),
                    translatedControllableLabels,
                    goal.getFluents(),
                    output);
            referenceStateToClass = syntEq.getReferenceStateToClass();
            end = System.currentTimeMillis();
            if (!justCSV) {
                System.out.print("WSOE method finishes in " + (end - started) + "ms" + "\n");
            }
            statistics.registerWsoeTime(end-started);

            // if minimization has a selfloop change, we have to use the new distinguisher, if null we use localControlerMTS

            MTS<Long, String> minimizationResult
                    = syntEq.minimiseWithPartition(partition, localControllerMTS, localLabels, translatedControllableLabels, translatorControllable);

            MTS<Long, String> minimisedEnv = minimizationResult;
            minimisedEnv.removeUnreachableStates();
            statesToBeFixed = NonDeterministicUtils.checkStatesToBeFixedForNonDeterminism(minimisedEnv, translatorControllable);

            PrintTransitions printer = new PrintTransitions(localController);
            String printerStr = printer.getFSP(99999);

            if (!justCSV) {
                System.out.print("Minimized by local events: " + minimisedEnv.getStates().size() + " states" + "\n");
            }
            statistics.registerMinimizedStates(minimisedEnv.getStates().size());

            if(!statesToBeFixed.isEmpty()){

                //non-deterministic reduction
                Triplet<HashMap<String, String>, MTS<Long, String>, MTS<Long, String>> distinguisher
                        = NonDeterministicUtils.makeDistinguisher(minimisedEnv, localControllerMTS, partition, statesToBeFixed, totalTranslator, referenceStateToClass, output);


                // apply inverse renaming to machines and controlled set
                machines = inverseRenaming(machines, distinguisher.getValue0(), output);
                controlled = inverseRenaming(controlled, distinguisher.getValue0(), output);

                machines.add(MTSToAutomataConverter.getInstance().convert(distinguisher.getValue1(), CompositionName, false));
                controlled.add(MTSToAutomataConverter.getInstance().convert(distinguisher.getValue2(), "distinguisher", false));

                for(Set<String> renamedLabels : statesToBeFixed.values()){
                    for(String labelToCheck : renamedLabels){
                        assertFalse("Label " + labelToCheck + " should not be included in renamed LTS.", distinguisher.getValue1().getActions().contains(labelToCheck));
                    }
                }


            }else{
                //deterministic reduction
                // machines.add(localController);
                machines.add(MTSToAutomataConverter.getInstance().convert(minimisedEnv, CompositionName, false));
                controlled.add(localController);
            }
        }

        /** synthesise final composed plant **/
        // check translations

        /*
        controlled.add(livenessController);  // modularController.add(lc) (pseudocódigo)
        checkTranslationsOf(controlled);

        Vector<CompactState> modularController = new Vector<CompactState>();
        removeFakeControllableLoops(controlled, modularController); // modularControler.add(C)

        // compositeState will be new composed controller
        compositeState.setMachines(modularController); //

        // set controllable goal events
        prepareNewGoalForFinalController(compositeState, goal, originalGoal, controllableLabels, translatedControllableLabels);

        // synthesis
        compositeState.compose(output);

        statistics.end();
        if (!justCSV) {
            System.out.print(statistics.toString() + "\n");
        }
        statistics.saveCSV();
        statistics.saveGraph();


         */


    }

    private static boolean checkLocalControllerNotNull(CompactState localController, Statistics statistics) {
        if(localController ==null){
            System.err.print("There is no solution for local Controller" + "\n");
            statistics.end();
            statistics.saveCSV();
            statistics.saveGraph();
            return true;
        }
        return false;
    }

    private CompactState removeControllableLoopsFromFinalController(CompactState controllerWithoutFakeSelfLoop,
                                                                    Set<String> controllableLabels,
                                                                    Map<String, String> translatorControllable) {

        Set<String> controllableFakeSelfLoops = translatorControllable.keySet();
        controllableFakeSelfLoops.retainAll(controllableLabels);
        MTS<Long, String> toRemoveTransitions = AutomataToMTSConverter.getInstance().convert(controllerWithoutFakeSelfLoop);
        Map<Long, BinaryRelation<String, Long>> transitions = toRemoveTransitions.getTransitions(MTS.TransitionType.REQUIRED);
        for(Map.Entry<Long, BinaryRelation<String, Long>> transition : transitions.entrySet()) {
            Long stateFrom = transition.getKey();
            if(transition.getValue().size()>1){
                boolean hasNonLocalTransition = false;
                for (Pair<String, Long> stringLongPair : transition.getValue()) {
                    if (!controllableFakeSelfLoops.contains(stringLongPair.getFirst())) {
                        hasNonLocalTransition = true;
                        break;
                    }
                }
                if(hasNonLocalTransition){
                    Iterator<Pair<String, Long>> iterator = transition.getValue().iterator();
                    while(iterator.hasNext()){
                        Pair<String, Long> pair = iterator.next();
                        if(controllableFakeSelfLoops.contains(pair.getFirst())){
                            iterator.remove();
                        }
                    }
                }
            }
        }
        toRemoveTransitions.removeUnreachableStates();
        return MTSToAutomataConverter.getInstance().convert(toRemoveTransitions, "controller", true);
    }

    private void calculatePathsForWSOE(LTSOutput output, MTS<Long, String> localControllerMTS, Set<String> uncontrollableLocalLabels) throws InterruptedException {
        existUncontrollableLocalPathMatrix = searchPathsWithMatrix(localControllerMTS, uncontrollableLocalLabels, output);
        sourcesWithUncontrollablePath = getSourcesWithUncontrollablePath(existUncontrollableLocalPathMatrix);
    }

    private static Set<String> getUncontrollableLocalLabels(Set<String> localLabels, HashSet<String> translatedControllableLabels, Set<String> relevantLabelsFromFormula) {
        Set<String> uncontrollableLocalLabels = new HashSet<>(localLabels);
        uncontrollableLocalLabels.removeAll(translatedControllableLabels);
        // now i have to remove all initiating labels from fluents in formula
        uncontrollableLocalLabels.removeAll(relevantLabelsFromFormula);
        return uncontrollableLocalLabels;
    }

    private Map<Long, Set<Long>> getSourcesWithUncontrollablePath(BitSet[] existUncontrollableLocalPathMatrix) {
        Map<Long, Set<Long>> sources = new HashMap<Long, Set<Long>>();
        int n = existUncontrollableLocalPathMatrix.length;

        for(long possibleDst = 0; possibleDst<n; possibleDst++){
            sources.putIfAbsent(possibleDst, new HashSet<>());
            for (long possibleSource = 0; possibleSource < n; possibleSource++) {
                if (existUncontrollableLocalPathMatrix[Math.toIntExact(possibleSource)].get((int) possibleDst)) {
                    sources.get(possibleDst).add(possibleSource);
                }
            }
        }
        return sources;

    }

    private void prepareNewGoalForFinalController(CompositeState compositeState, ControllerGoal<String> goal, ControllerGoal<String> originalGoal, Set<String> controllableLabels, HashSet<String> translatedControllableLabels) {
        translatedControllableLabels.clear();
        translatedControllableLabels.addAll(controllableLabels);
        for(HashMap<String, String> translatorDict : totalTranslator){
            translatedControllableLabels.addAll(NonDeterministicUtils.translateActions(translatedControllableLabels, translatorDict));
        }
        Set<String> alphabet = new HashSet<>();
        for(CompactState lts : compositeState.getMachines()){
            alphabet.addAll(lts.getAlphabetV());
        }
        translatedControllableLabels.retainAll(alphabet);
        goal.setControllableActions(translatedControllableLabels);
        renameGoal(goal, originalGoal, alphabet);
    }

    /**
     *
     * @param controlled: vector of controlled automatas
     * @return controlled automatas without fake controllable loops
     *
     */
    public Vector<CompactState> removeFakeControllableLoops(Vector<CompactState> controlled) {
        HashMap<Long, Set<String>> specialSelfLoop = new HashMap<Long, Set<String>>();
        Vector<CompactState> newControlled = new Vector<CompactState>();

        for(CompactState controlledAutomata : controlled){
            specialSelfLoop.clear();
            MTS<Long, String> toRemoveTransitions = AutomataToMTSConverter.getInstance().convert(controlledAutomata);
            for(String actionToRename : translatorControllable.keySet()){
                if(toRemoveTransitions.getActions().contains(actionToRename)){ // if lts has a renamed self-loop
                    String renamedAction = translatorControllable.get(actionToRename);
                    Set<String> renamedActions = translateFromOriginal(renamedAction, totalTranslator);
                    if(renamedActions.size()>1){
                        renamedActions.remove(renamedAction);
                    }
                    toRemoveTransitions.addActions(renamedActions);
                    Map<Long, BinaryRelation<String, Long>> transitions = toRemoveTransitions.getTransitions(MTS.TransitionType.REQUIRED);
                    for(Map.Entry<Long, BinaryRelation<String, Long>> transition : transitions.entrySet()){
                        Long stateFrom = transition.getKey();
                        Iterator<Pair<String, Long>> transitionsFromState = transition.getValue().iterator();
                        while(transitionsFromState.hasNext()){
                            Pair<String, Long> transitionFromState = transitionsFromState.next();
                            Long stateDst = transitionFromState.getSecond();
                            if(transitionFromState.getFirst().equals(actionToRename)){ // we have to rename to original label
                                for(String actionToAdd : renamedActions){
                                    if(!ltsHasOutgoingTransition(stateFrom, actionToAdd, toRemoveTransitions)){
                                        toRemoveTransitions.addTransition(stateFrom, actionToAdd, stateDst, MTS.TransitionType.REQUIRED);
                                    }else{
                                        specialSelfLoop.putIfAbsent(stateFrom, new HashSet<>());
                                        specialSelfLoop.get(stateFrom).add(actionToRename);
                                    }
                                }
                                transitionsFromState.remove();
                            }
                        }
                    }
                    toRemoveTransitions.removeAction(actionToRename);
                }
                assertFalse("There are remaining self loop "+actionToRename+" transitions", toRemoveTransitions.getActions().contains(actionToRename));
            }

            newControlled.add(MTSToAutomataConverter.getInstance().convert(toRemoveTransitions, "machineComposed", false));
        }
        return newControlled;
    }

    private void checkTranslationsOf(Vector<CompactState> controlled) {
        for(CompactState controlledAutomata : controlled){
            for(HashMap<String, String> translator : totalTranslator){
                for(String alphabetElem : controlledAutomata.getAlphabetV()){
                    assertFalse("Controlled Automata has non-translated action in alphabet.", translator.containsValue(alphabetElem));
                }
            }
        }
    }

    private boolean ltsHasOutgoingTransition(Long state, String label, MTS<Long, String> env) {

        BinaryRelation<String, Long> stateEnvTransitions = env.getTransitions(state, MTS.TransitionType.REQUIRED);
        for(Pair<String, Long> transition : stateEnvTransitions){
            String labelTransition = transition.getFirst();
            Long dstState = transition.getSecond();
            if(labelTransition.equals(label) && !state.equals(dstState))
                return true;
            }
        return false;
    }

    private void translateControllableLabels(Set<String> controllableLabels, HashSet<String> translatedControllableLabels) {
        translatedControllableLabels.clear();
        translatedControllableLabels.addAll(controllableLabels);
        HashSet<String> translatesToAdd = new HashSet<String>();
        for(HashMap<String, String> translatorDict : totalTranslator){
            translatesToAdd.clear();
            for(String contLabel : translatedControllableLabels){
                for(Map.Entry<String, String> translate : translatorDict.entrySet()){
                    if(contLabel.equals(translate.getValue())){
                        translatesToAdd.add(translate.getKey());
                    }
                }
            }
            translatedControllableLabels.addAll(translatesToAdd);
        }
    }

    private void renameGoal(ControllerGoal<String> goal, ControllerGoal<String> originalGoal, Set<String> alphabet) {
        List<Formula> projectedGuarantees = new ArrayList<>();
        Set<Fluent> projectedFluents = new HashSet<>();

        for(Fluent fluent : goal.getFluents()){

            Set<String> translatedInitiatingActions = new HashSet<String>();
            Set<String> initiatingActions = symbolToString(fluent.getInitiatingActions());
            for(String initAction : initiatingActions){
                translatedInitiatingActions.addAll(translateFromOriginal(initAction.toString(), totalTranslator));
            }
            translatedInitiatingActions.retainAll(alphabet);

            Set<String> translatedTerminantingActions = new HashSet<String>();
            Set<String> terminatingActions = symbolToString(fluent.getTerminatingActions());
            for(String termAction : terminatingActions){
                translatedTerminantingActions.addAll(translateFromOriginal(termAction.toString(), totalTranslator));
            }
            translatedTerminantingActions.retainAll(alphabet);
            translatedTerminantingActions.remove("tau");

            if(translatedTerminantingActions.isEmpty() && translatedTerminantingActions.isEmpty()){
                projectedFluents.add(fluent);
            }else{
                fluent.setInitiatingActions(Utils.stringToSymbol(translatedInitiatingActions));
                fluent.setTerminatingActions(Utils.stringToSymbol(translatedTerminantingActions));
                Fluent translatedFluent = new FluentPropositionalVariable(
                        new FluentImpl(fluent.getName(),
                                       Utils.stringToSymbol(translatedInitiatingActions),
                                       Utils.stringToSymbol(translatedTerminantingActions),
                             false)).getFluent();
                projectedFluents.add(translatedFluent);
            }

        }
        // originalGoal.setFluents(projectedFluents);

/*
        for(Formula guarantee : goal.getGuarantees()){
            Fluent fluentOfGuarantee = ((FluentPropositionalVariable) guarantee).getFluent();


            Set<String> translatedInitiatingActions = new HashSet<String>();
            Set<String> initiatingActions = symbolToString(fluentOfGuarantee.getInitiatingActions());
            for(String initAction : initiatingActions){
                translatedInitiatingActions.addAll(translateFromOriginal(initAction.toString(), totalTranslator));

            }
            translatedInitiatingActions.retainAll(alphabet);

            Set<String> translatedTerminantingActions = new HashSet<String>();
            Set<String> terminatingActions = symbolToString(fluentOfGuarantee.getTerminatingActions());
            for(String termAction : terminatingActions){
                translatedTerminantingActions.addAll(translateFromOriginal(termAction.toString(), totalTranslator));

            }
            translatedTerminantingActions.retainAll(alphabet);

            if(translatedTerminantingActions.isEmpty() && translatedTerminantingActions.isEmpty()){
                projectedGuarantees.add(guarantee);
            }else{
                Formula translatedGuarantee = new FluentPropositionalVariable(new FluentImpl(fluentOfGuarantee.getName(), Utils.stringToSymbol(translatedInitiatingActions), Utils.stringToSymbol(translatedTerminantingActions), false));
                projectedGuarantees.add(translatedGuarantee);
            }
        }
        originalGoal.setGuarantees(projectedGuarantees); */
    }


    private Set<String> symbolToString(Set<Symbol> actions) {

        Set<String> result = new HashSet<>();
        for(Symbol initAction : actions){
            result.add(initAction.toString());
        }
        return result;
    }





    // this method translate from Sigma_1 to Sigma_2
    // implements this function ρ−1(→) = { (x, σ, y) | x ρ(σ) −−−→ y }.
    private Vector<CompactState> inverseRenaming(Vector<CompactState> machines,
                                                 HashMap<String, String> translator,
                                                 LTSOutput output) {

        // MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(machineToControl);
        Vector<CompactState> renamedMachines = new Vector<>();
        for(CompactState machine : machines){
            MTS<Long, String> machineMTS = AutomataToMTSConverter.getInstance().convert(machine);

            MTSImpl<Long, String> renamed = new MTSImpl<>(machineMTS.getInitialState());
            Set<String> renamedActions = NonDeterministicUtils.translateActions(machineMTS.getActions(), translator);
            renamed.addActions(renamedActions);

            renamed.addStates(machineMTS.getStates());
            for(Long originalState : machineMTS.getStates()){
                BinaryRelation<String, Long> transitionsOfMachineMTS = machineMTS.getTransitions(originalState, MTS.TransitionType.REQUIRED);
                for(Pair<String,Long> transition : transitionsOfMachineMTS){
                    String label = transition.getFirst();
                    Long dstState = transition.getSecond();
                    if(translator.containsValue(label)){
                        for(Map.Entry<String, String> elemTranslator : translator.entrySet()){
                            if(elemTranslator.getValue().equals(label)){
                                renamed.addTransition(originalState, elemTranslator.getKey(), dstState, MTS.TransitionType.REQUIRED);
                            }
                        }
                    }else{
                        renamed.addTransition(originalState, label, dstState, MTS.TransitionType.REQUIRED);
                    }
                }
            }

            renamedMachines.add(MTSToAutomataConverter.getInstance().convert(renamed, "r_"+machine.getName(), false));
        }

        return renamedMachines;
    }



    // this method translates original LTS alphabet Sigma_1 to renamed alphabet Sigma_2
    private MTS<Long, String> translate(MTS<Long, String> original, HashMap<String, String> translator, MTSImpl<Long, String> renamedMinimised) {
        MTSImpl<Long, String> translated = new MTSImpl<>(original.getInitialState());
        Set<Long> originalStates = original.getStates();
        Collection<String> translatedValues = translator.values();

        Set<String> translatedActions = translateActions(original.getActions(), translator);

        translated.addActions(translatedActions);
        translated.addStates(originalStates);

        Map<Long, BinaryRelation<String, Long>> originalTransitions = original.getTransitions(MTS.TransitionType.REQUIRED);

        for(Long originalState : originalStates){
            for(Pair<String, Long> originalTransition : original.getTransitions(originalState, MTS.TransitionType.REQUIRED)){
                String label = originalTransition.getFirst();
                Long dstState = originalTransition.getSecond();

                if(translatedValues.contains(label)){
                    Set<String> setOfTranslationLabel = inverseTranslateLabel(label, translator);
                    String translatedDistinguisherLabel = getTranslatedDistinguisherLabel(originalState, dstState, setOfTranslationLabel, renamedMinimised);
                    if(translatedDistinguisherLabel==null) {
                        translated.addAction(label);
                        translatedDistinguisherLabel=label;
                    }
                    translated.addRequired(originalState, translatedDistinguisherLabel, dstState);
                }else{
                    translated.addRequired(originalState, label, dstState);
                }
            }
        }
        return translated;
    }

    private String getTranslatedDistinguisherLabel(Long originalState, Long dstState, Set<String> setOfTranslationLabel, MTSImpl<Long, String> renamedMinimised) {

        Long originalPartitionSrcState = referenceStateToClass.get(originalState);
        Long originalPartitionDstState = referenceStateToClass.get(dstState);

        BinaryRelation<String, Long> originalStateTransitions = renamedMinimised.getTransitions(originalPartitionSrcState, MTS.TransitionType.REQUIRED);

        for(Pair<String,Long> transition : originalStateTransitions){
            String label = transition.getFirst();
            Long dstReducedState = transition.getSecond();

            if(setOfTranslationLabel.contains(label) && dstReducedState.equals(originalPartitionDstState)){
                // its the reduced label
                return label;
            }

        }
        return null;
    }

    private Set<String> inverseTranslateLabel(String label, HashMap<String, String> translator) {
        Set<String> result = new HashSet<>();
        for(String indexTranslator : translator.keySet()){
            if(translator.get(indexTranslator).equals(label)){
                result.add(indexTranslator);
            }
        }
        return result;
    }

    private Set<String> translateActions(Set<String> actions, HashMap<String, String> translator) {
        Set<String> translatedActions = new HashSet<>();

        for(String action : actions){
            if(translator.containsValue(action)){
                translatedActions.addAll(inverseTranslateLabel(action, translator));
            }else{
                translatedActions.add(action);
            }
        }

        return translatedActions;
    }

    private HashMap<String, String> fixNonDeterministic(Long stateOfMinimised, MTS<Long, String> minimised, MTS<Long, String> renamed, HashMap<String, String> translator) {

        BinaryRelation<String, Long> transitionsFromState = minimised.getTransitions(stateOfMinimised, MTS.TransitionType.REQUIRED);
        boolean stateHasNoDeterministicTransition = statesToBeFixed.keySet().contains(stateOfMinimised);

        if(stateHasNoDeterministicTransition) {
            Set<String> transitionsToRename = statesToBeFixed.get(stateOfMinimised);
            Integer k=0;

            for(Pair<String, Long> transitionToRename : transitionsFromState){

                String label = transitionToRename.getFirst();
                Long dstState = transitionToRename.getSecond();

                if(transitionsToRename.contains(label)){
                    String renamedLabel = "r_" + k + label;
                    renamed.addAction(renamedLabel);
                    renamed.addTransition(stateOfMinimised, renamedLabel, dstState, MTS.TransitionType.REQUIRED);
                    translator.put(renamedLabel, label);
                    k++;
                }else{
                    renamed.addAction(label);
                    renamed.addTransition(stateOfMinimised, label, dstState, MTS.TransitionType.REQUIRED);
                }
            }
        }

        return translator;
    }




    private void checkStatesToBeFixedForNonDeterminism(MTS<Long, String> env) {
        nonDeterministicTransitionsAfterReduce = new HashSet<Pair<Long,String>>();
        statesToBeFixed = new HashMap<Long, Set<String>>();
        Set<String> repeatedTransitions = new HashSet<>();

        for( Long state : env.getStates() ){
            repeatedTransitions.clear();
            for(Pair<String, Long> transition : env.getTransitions(state, MTS.TransitionType.REQUIRED)){
                String transitionLabel = transition.getFirst();
                if (repeatedTransitions.contains(transitionLabel)) {
                    statesToBeFixed.computeIfAbsent(state, k -> new HashSet<>()).add(transitionLabel);
                    nonDeterministicTransitionsAfterReduce.add(new Pair<>(state, transitionLabel));
                }
                repeatedTransitions.add(transitionLabel);
            }
        }
    }

    private Set<String> getLabelsOfActiveTransitions(MTS<Long, String> env) {

        Set<String> labels = new HashSet<String>();
        Set<Long> toConvertStates = env.getStates();

        for(Long state : toConvertStates){
            BinaryRelation<String, Long> transitions = env.getTransitions(state, MTS.TransitionType.REQUIRED);
            for(Pair<String, Long> transition : transitions){
                labels.add(transition.getFirst());
            }
        }

        return labels;
    }

    // This method returns label -string- translation from newest alphabet to original one
    private String getTranslationOf(String label, Vector<HashMap<String, String>> totalTranslator) {

        String actualSearchString = label;
        for (int index = totalTranslator.size() - 1; index >= 0; index--) {
            HashMap<String, String> translator = totalTranslator.get(index);
            actualSearchString = translator.get(actualSearchString);
        }
        return (actualSearchString==null) ? label : actualSearchString;
    }

    private Set<String> getTranslationsOf(String label, HashMap<String, String> translator) {

        Set<String> translations = new HashSet<String>();

        for(Map.Entry<String, String> eachTranslation : translator.entrySet()){
            if(eachTranslation.getValue().equals(label)){
                translations.add(eachTranslation.getKey());
            }
        }

        return translations;

    }

}