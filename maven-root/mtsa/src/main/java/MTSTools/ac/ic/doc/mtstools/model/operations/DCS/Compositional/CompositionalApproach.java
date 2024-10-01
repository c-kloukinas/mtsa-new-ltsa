package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSSynthesis.ar.dc.uba.model.condition.*;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.Transition;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.DirectedControllerSynthesisBlocking;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.LogFormatter;
import com.sun.org.apache.regexp.internal.RE;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;
import ltsa.lts.PrintTransitions;
import org.ejml.data.DMatrixRMaj;
import org.javatuples.Triplet;

import java.io.PrintWriter;
import java.util.*;
import java.util.logging.ConsoleHandler;
import java.util.logging.Level;
import java.util.logging.Logger;

import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.TransitiveClosureUtils.searchPathsWithMatrix;
import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.Utils.removeUnusedActions;
import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.Utils.translateFromOriginal;
import static org.junit.Assert.*;


public class CompositionalApproach<State, Action> {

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
    private DMatrixRMaj existUncontrollableLocalPathMatrix;
    private Map<String, String> translatorControllable = new HashMap<>();
    private boolean checkRealizability = false;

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

        PrintWriter writer = new PrintWriter("/home/hernan/Escritorio/output.txt");
        Statistics statistics = new Statistics();

        statistics.start();

        ControllerGoal<String> goal = compositeState.goal;
        ControllerGoal<String> originalGoal = (ControllerGoal<String>) goal.clone();

        // translate controllable goal events
        Set<String> controllableLabels = originalGoal.getControllableActions();
        HashSet<String> translatedControllableLabels = new HashSet<String>(controllableLabels);

        if (Utils.checkCorrectGoal(goal)) {
            System.out.print("Not correct goal." + "\n");
            return;
        };

        /* Statistics */
        // Map<Integer, Map<Integer, Integer>> commonAlphabet = Utils.sensePlantArchitecture(compositeState, writer);
        //compositeState.compose(output);

        System.out.print("\n\n");
        System.out.print("--------" + "\n");

        /* Statistics */
        Vector<CompactState> machines = new Vector<>(compositeState.getMachines());

        Vector<CompactState> controlled = new Vector<>();
        int caseNumber = 30;
        while(caseNumber>0) {
            machines = new Vector<>(compositeState.getMachines());
            Collections.shuffle(machines);
            controlled.clear();
            System.out.print("Case number: " + caseNumber +"\n");
            HashSet<String> totalAlphabet = new HashSet<>();
            for(CompactState machine : machines){
                System.out.print(machine.getName() + "\n");
                totalAlphabet.addAll(machine.getAlphabetV());
            }

            int k=0;

            while(machines.size()>1){

                k++;
                // machines = selfLoopRemoval(machines);

                /** Selecting sybsystem
                 // subsys will return  < subsys, <alphabetOfMachines, localAlphabetOfMachines> >
                 // subsys is the total LTS list to Compose
                 // alphabetOfMachines is the total alphabet of the LTS list
                 // localAlphabetOfMachines is the local alphabet of the LTS list
                 **/
                Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> subsys  = SubSystemSelectionHeuristics.selectSubSystemSimple(machines, 2, k);
                //Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> subsys = SubSystemSelectionHeuristics.selectSubSystemWithHeuristic(machines, "minS");

                /* Statistics */

                System.out.print("\n\n");
                System.out.print("--------" + "\n");
                System.out.print(k + " composition:\n");
                for(CompactState machine : subsys.getFirst()){
                    System.out.print(machine.getName() + " - " + machine.maxStates + "\n");
                }
                /* Statistics */

                // G = G \ subsys
                machines.removeAll(subsys.getFirst());

                boolean lastIteration = machines.isEmpty();

                /** Composing the selected machines **/
                CompositeState composedSubSys = Utils.getCompositeState(subsys, output);


                /* Statistics */
                System.out.print("Composition: " + composedSubSys.composition.maxStates + " states" + "\n");
                /* Statistics */


                /** Applying Local Synthesis **/
                // translate controllable goal events
                translatedControllableLabels = new HashSet<>();
                translateControllableLabels(controllableLabels, translatedControllableLabels);

                // translatorControllable is the uncontrollable self-loop renaming
                translatedControllableLabels.addAll(translatorControllable.keySet());
                for(CompactState cs : composedSubSys.machines){
                    PrintTransitions pt22 = new PrintTransitions(cs);
                    String fsppt2 = pt22.getFSP(999999);
                    System.currentTimeMillis();
                }
                ControllerGoal<String> adaptedGoal = FormulaUtils.adaptGoal(composedSubSys.composition, goal, totalTranslator, translatorControllable);
                if(lastIteration) {
                    for(CompactState cs : composedSubSys.machines){
                        PrintTransitions pt22 = new PrintTransitions(cs);
                        String fsppt2 = pt22.getFSP(999999);
                        System.currentTimeMillis();
                    }
                    composedSubSys.compose(output);

                    HashSet<String> newControllables = new HashSet<>(originalGoal.getControllableActions());
                    newControllables.addAll(translatorControllable.keySet());
                    newControllables.addAll(translatedControllableLabels);
                    adaptedGoal.setControllableActions(newControllables);


                    Set<String> selfLoopUnc = new HashSet<>();
                    selfLoopUnc.addAll(translatorControllable.keySet());
                    adaptedGoal.setSelfLoopsUncontrollable(selfLoopUnc);

                    CompactState synthesised = TransitionSystemDispatcher.synthesise(composedSubSys, adaptedGoal, output);
                    statistics.end();
                    System.out.print(statistics.toString() + "\n");
                    break;
                    //return;

                    /*
                    PrintTransitions pt2 = new PrintTransitions(composedSubSys.composition);
                    PrintTransitions ptSynt = new PrintTransitions(synthesised);
                    String fsppt2 = pt2.getFSP(999999);
                    String fspptSynt = ptSynt.getFSP(999999);


                    Vector<CompactState> newMachines = new Vector<>();

                    Vector<CompactState> newSynth = new Vector<CompactState>();
                    removeFakeControllableLoops(new Vector<>(Collections.singleton(synthesised)), newSynth);
                    newMachines.addAll(newSynth);

                    Vector<CompactState> newControlled = new Vector<CompactState>();
                    removeFakeControllableLoops(controlled, newControlled);
                    newMachines.addAll(newControlled);

                    for(CompactState cs : newMachines){
                        pt2 = new PrintTransitions(cs);
                        fsppt2 = pt2.getFSP(999999);
                        System.currentTimeMillis();
                    }

                    compositeState.setMachines(newMachines);
                    compositeState.compose(output);

                    pt2 = new PrintTransitions(compositeState.composition);
                    fsppt2 = pt2.getFSP(9999999);
                    return; */
                }



                CompactState localController = LocalSynt.localSynthesis(composedSubSys, adaptedGoal, subsys.getSecond().getSecond(), subsys.getSecond().getFirst(), translatedControllableLabels, totalTranslator, output);
                if(localController==null){
                    System.out.print("There is no solution for local Controller" + "\n");
                    statistics.end();
                    writer.close();
                    return;
                }

                /* Statistics */
                System.out.print("Local Controller: " + localController.maxStates + " states" + "\n");
                /* Statistics */

                goal = (ControllerGoal<String>) originalGoal.clone();

                MTS<Long, String> localControllerMTS = AutomataToMTSConverter.getInstance().convert(localController);
                int countTransitions = Utils.countTransitions(localControllerMTS);
                localControllerMTS.removeAction("tau");

                statistics.startTransitiveClosure();
                System.out.print("controllable path paths method with " + localControllerMTS.getStates().size() + " states and "+ countTransitions + " transitions."+ "\n");
                long started = System.currentTimeMillis();
                Set<String> relevantLabelsFromFormula = FormulaUtils.getRelevantLabelsFrom(adaptedGoal);

                // sourceWithLabel has one key for each lts state
                // if one state has not predecessor, it will have an empty hashmap as value
                sourceWithLabel = TransitiveClosureUtils.getPredecessors(localControllerMTS);
                long end = System.currentTimeMillis();
                System.out.print("controllable path method finishes in " + (end-started) + "ms"+ "\n");


                System.out.print("Starting uncontrollable paths method with " + localControllerMTS.getStates().size() + " states."+ "\n");
                started = System.currentTimeMillis();

                // i want to check uncontrollable and local paths between states
                Set<String> allowedLabels = new HashSet<>(subsys.getSecond().getSecond());
                allowedLabels.removeAll(translatedControllableLabels);
                // now i have to remove all initiating labels from fluents in formula
                allowedLabels.removeAll(relevantLabelsFromFormula);
                existUncontrollableLocalPathMatrix = searchPathsWithMatrix(localControllerMTS, allowedLabels, output);
                end = System.currentTimeMillis();
                System.out.print("findPaths method finishes in " + (end-started) + "ms" + "\n");
                statistics.endTransitiveClosure();

                long init = System.currentTimeMillis();

                SyntEquivalence syntEq = new SyntEquivalence(totalTranslator, sourceWithLabel, existUncontrollableLocalPathMatrix, existUncontrollableLocalPath, output);
                List<Pair<Set<Long>, Set<Long>>> partition = syntEq.WSOE(localControllerMTS, subsys.getSecond(), translatedControllableLabels, goal.getFluents(), output);
                referenceStateToClass = syntEq.getReferenceStateToClass();

                // if minimization has a selfloop change, we have to use the new distinguisher, if null we use localControlerMTS

                MTS<Long, String> minimizationResult
                        = syntEq.minimiseWithPartition(partition, localControllerMTS, subsys.getSecond().getSecond(), translatedControllableLabels, translatorControllable);

                if(minimizationResult==null){
                    minimizationResult = localControllerMTS;
                }else{
                    System.currentTimeMillis();
                }
                MTS<Long, String> minimisedEnv = minimizationResult;
                minimisedEnv.removeUnreachableStates();
                statesToBeFixed = NonDeterministicUtils.checkStatesToBeFixedForNonDeterminism(minimisedEnv, translatorControllable);

                System.out.print("Minimized by local events: " + minimisedEnv.getStates().size() + " states" + "\n");
                long endT = System.currentTimeMillis();
                long total = (endT-init);

                if(!statesToBeFixed.isEmpty()){

                    //non-deterministic reduction
                    Triplet<HashMap<String, String>, MTS<Long, String>, MTS<Long, String>> distinguisher
                            = NonDeterministicUtils.makeDistinguisher(minimisedEnv, localControllerMTS, partition, statesToBeFixed, totalTranslator, referenceStateToClass, output);


                    // apply inverse renaming to machines and controlled set
                    machines = inverseRenaming(machines, distinguisher.getValue0(), output);
                    controlled = inverseRenaming(controlled, distinguisher.getValue0(), output);

                    machines.add(MTSToAutomataConverter.getInstance().convert(distinguisher.getValue1(), "machineComposed", false));
                    controlled.add(MTSToAutomataConverter.getInstance().convert(distinguisher.getValue2(), "distinguisher", false));

                    for(Set<String> renamedLabels : statesToBeFixed.values()){
                        for(String labelToCheck : renamedLabels){
                            assertFalse("Label " + labelToCheck + " should not be included in renamed LTS.", distinguisher.getValue1().getActions().contains(labelToCheck));
                        }
                    }


                }else{
                    //deterministic reduction
                    // machines.add(localController);
                    machines.add(0, MTSToAutomataConverter.getInstance().convert(minimisedEnv, "machineComposed", false));
                    controlled.add(localController);
                }
                endT = System.currentTimeMillis();
                total = (endT-init);
            }
            caseNumber--;
            output.outln("\n\n\n\n------------------------");
            output.outln("END OF CASE");
            output.outln("------------------------\n\n\n\n");
        }

        return;

        /*
        if(false){
            assertFalse("Machines vector should have only one element.", machines.size()>1);
            System.out.print("Realizability checking ended \n");
            statistics.end();
            System.out.print(statistics.toString() + "\n");


            if(checkRealizability){
                statistics.end();
                writer.close();
                return;
            }else{
                statistics.start();
                // check translations
                checkTranslationsOf(controlled);

                Vector<CompactState> newControlled = new Vector<CompactState>();
                removeFakeControllableLoops(controlled, newControlled);

            /*
            for(CompactState controlledfsp : newControlled){
                PrintTransitions pt = new PrintTransitions(controlledfsp);
                String fsppt = pt.getFSP(999999);
                System.currentTimeMillis();
            }
                // compositeState will be new composed controller
                compositeState.setMachines(newControlled);




                // set controllable goal events
                prepareNewGoalForFinalController(compositeState, goal, originalGoal, controllableLabels, translatedControllableLabels);
                // compositeState.goal = originalGoal;

                // TransitionSystemDispatcher.hcs(compositeState, output);

                // synthesis
                compositeState.compose(output);

                CompactState synthesised = TransitionSystemDispatcher.synthesise(compositeState, goal, output);
                assertNotNull(synthesised);
                System.out.print("Controller [" + synthesised.states.length + "] generated successfully. \n");

                // compositeState is prepared for testing against Check machine
                newControlled.clear();
                newControlled.add(synthesised);
                compositeState.setMachines(newControlled);
                compositeState.compose(output);
                statistics.end();
                System.out.print(statistics.toString() + "\n");

            }
        } */

        /** **/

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

    private void removeFakeControllableLoops(Vector<CompactState> controlled, Vector<CompactState> newControlled) {
        HashMap<Long, Set<String>> specialSelfLoop = new HashMap<Long, Set<String>>();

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
                                        System.currentTimeMillis();
                                    }
                                }

                                    //toRemoveTransitions.addTransition(stateFrom, renamedAction, stateDst, MTS.TransitionType.REQUIRED);

                                transitionsFromState.remove();
                            }
                        }
                    }
                    toRemoveTransitions.removeAction(actionToRename);
                }
                assertFalse("There are remaining self loop "+actionToRename+" transitions", toRemoveTransitions.getActions().contains(actionToRename));
            }
            
            fixLoopOfNonControllableWithOutgoingTransition(toRemoveTransitions);
            newControlled.add(MTSToAutomataConverter.getInstance().convert(toRemoveTransitions, "machineComposed", false));
        }
    }

    private void fixLoopOfNonControllableWithOutgoingTransition(MTS<Long, String> toRemoveTransitions) {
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