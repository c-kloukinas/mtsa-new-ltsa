package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSSynthesis.ar.dc.uba.model.condition.*;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.ControllerSynthesisFacade;
import MTSSynthesis.controller.gr.StrategyState;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;
import ltsa.lts.PrintTransitions;
import org.ejml.data.DMatrixRMaj;
import org.javatuples.Triplet;
import org.junit.Assert.*;

import java.io.PrintWriter;
import java.util.*;

import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.TransitiveClosureUtils.searchPathsWithMatrix;
import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.Utils.removeUnusedActions;
import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.Utils.translateFromOriginal;
import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.SelfLoopRemoval.*;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;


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

    public void synthesize(CompositeState compositeState, LTSOutput output) throws Exception {


        PrintWriter writer = new PrintWriter("/home/hernan/Desktop/output.txt");
        Statistics statistics = new Statistics();

        statistics.start();

        ControllerGoal<String> goal = compositeState.goal;
        ControllerGoal<String> originalGoal = (ControllerGoal<String>) goal.clone();

        // translate controllable goal events
        Set<String> controllableLabels = originalGoal.getControllableActions();
        HashSet<String> translatedControllableLabels = new HashSet<String>(controllableLabels);

        if (Utils.checkCorrectGoal(goal)) {
            output.outln("Not correct goal.");
            return;
        };

        /* Statistics */
        //compositeState.compose(output);

        writer.print("\n\n");
        writer.print("--------");
        //writer.print("Total composition: " + compositeState.getComposition().maxStates + "\n");
        /* Statistics */


        Vector<CompactState> machines = new Vector<>(compositeState.getMachines());
        Vector<CompactState> controlled = new Vector<>();

        HashSet<String> totalAlphabet = new HashSet<>();
        for(CompactState machine : machines){
            totalAlphabet.addAll(machine.getAlphabetV());
        }

        int k=0;
        while(machines.size()>1){

            k++;
            machines = selfLoopRemoval2(machines);

            /** Selecting sybsystem
             // subsys will return  < subsys, <alphabetOfMachines, localAlphabetOfMachines> >
             // subsys is the total LTS list to Compose
             // alphabetOfMachines is the total alphabet of the LTS list
             // localAlphabetOfMachines is the local alphabet of the LTS list
             **/
            Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> subsys  = SubSystemSelectionHeuristics.selectSubSystemSimple(machines, 2);

            // Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> subsys = SubSystemSelectionHeuristics.selectSubSystemWithHeuristic(machines, "maxL");

            /* Statistics */
            writer.print("\n\n");
            writer.print("--------");
            writer.print(k + " composition:\n");
            for(CompactState machine : subsys.getFirst()){
                writer.print(machine.getName() + " - " + machine.maxStates + "\n");
            }
            /* Statistics */

            // G = G \ subsys
            machines.removeAll(subsys.getFirst());

            boolean lastIteration = machines.isEmpty();

            /** Composing the selected machines **/
            CompositeState composedSubSys = Utils.getCompositeState(subsys, output);

            /* Statistics */
            writer.print("Composition: " + composedSubSys.composition.maxStates + " states" + "\n");
            /* Statistics */

            /** Applying Local Synthesis **/
            // translate controllable goal events
            translateControllableLabels(controllableLabels, translatedControllableLabels);
            PrintTransitions transitions = new PrintTransitions(composedSubSys.composition);
            String fsp = transitions.getFSP(9000);
            CompactState localController = LocalSynt.localSynthesis(composedSubSys, goal, subsys.getSecond().getSecond(), subsys.getSecond().getFirst(), translatedControllableLabels, totalTranslator, output);
            if(localController==null){
                output.outln("There is no solution for local Controller");
                statistics.end();
                statistics.toString(writer);
                writer.close();
                return;
            }

            /* Statistics */
            writer.print("Local Controller: " + localController.maxStates + " states" + "\n");
            /* Statistics */

            goal = (ControllerGoal<String>) originalGoal.clone();

            if(lastIteration){
                controlled.add(localController);
                break;
            }
            controlled.add(localController);
            // machines.add(localController);


            MTS<Long, String> localControllerMTS = AutomataToMTSConverter.getInstance().convert(localController);
            int countTransitions = Utils.countTransitions(localControllerMTS);
            localControllerMTS.removeAction("tau");


            statistics.startTransitiveClosure();
            output.outln("controllable path paths method with " + localControllerMTS.getStates().size() + " states and "+ countTransitions + " transitions.");
            long started = System.currentTimeMillis();

            // sourceWithLabel has one key for each lts state
            // if one state has not predecessor, it will have an empty hashmap as value
            sourceWithLabel = TransitiveClosureUtils.getPredecessors(localControllerMTS);
            long end = System.currentTimeMillis();
            output.outln("controllable path method finishes in " + (end-started) + "ms");


            output.outln("Starting uncontrollable paths method with " + localControllerMTS.getStates().size() + " states.");
            started = System.currentTimeMillis();
            // i want to check uncontrollable and local paths between states
            Set<String> allowedLabels = new HashSet<>(subsys.getSecond().getSecond());
            allowedLabels.removeAll(translatedControllableLabels);
            //existUncontrollableLocalPathMatrix = new DMatrixRMaj(1,1);
            existUncontrollableLocalPathMatrix = searchPathsWithMatrix(localControllerMTS, allowedLabels, output);
            end = System.currentTimeMillis();
            output.outln("findPaths method finishes in " + (end-started) + "ms");
            statistics.endTransitiveClosure();


            SyntEquivalence syntEq = new SyntEquivalence(totalTranslator, sourceWithLabel, existUncontrollableLocalPathMatrix, output);
            List<Pair<Set<Long>, Set<Long>>> partition = syntEq.WSOE(localControllerMTS, subsys.getSecond(), translatedControllableLabels, goal.getFluents(), output);
            referenceStateToClass = syntEq.getReferenceStateToClass();
            MTS<Long, String> minimisedEnv = syntEq.minimiseWithPartition(partition, localControllerMTS);
            minimisedEnv.removeUnreachableStates();
            statesToBeFixed = NonDeterministicUtils.checkStatesToBeFixedForNonDeterminism(minimisedEnv);

            output.outln("Minimized by local events: " + minimisedEnv.getStates().size() + " states" + "\n");
            writer.print("Minimized by local events: " + minimisedEnv.getStates().size() + " states" + "\n");

            if(!statesToBeFixed.isEmpty()){

                //non-deterministic reduction
                Triplet<HashMap<String, String>, MTS<Long, String>, MTS<Long, String>> distinguisher
                        = NonDeterministicUtils.makeDistinguisher(minimisedEnv, localControllerMTS, partition, statesToBeFixed, totalTranslator, referenceStateToClass, output);

                // apply inverse renaming to machines and controlled set
                machines = inverseRenaming(machines, distinguisher.getValue0(), output);
                controlled = inverseRenaming(controlled, distinguisher.getValue0(), output);


                machines.add(MTSToAutomataConverter.getInstance().convert(distinguisher.getValue1(), "machineComposed", false));
                controlled.add(MTSToAutomataConverter.getInstance().convert(distinguisher.getValue2(), "distinguisher", false));


            }else{
                //deterministic reduction
                machines.add(MTSToAutomataConverter.getInstance().convert(minimisedEnv, "machineComposed", false));
            }


        }


        /** synthesise final composed plant **/
        if(machines.size()>1) throw new RuntimeException("Machines vector should have only one element.");

/*
        MTS<Long, String> machineMTS = AutomataToMTSConverter.getInstance().convert(machines.get(0));

        // translate controllable goal events
        translatedControllableLabels = new HashSet<String>(controllableLabels);

        for(HashMap<String, String> translatorDict : totalTranslator){
            translatedControllableLabels.addAll(NonDeterministicUtils.translateActions(translatedControllableLabels, translatorDict));
        }
        translatedControllableLabels.retainAll(machineMTS.getActions());
        originalGoal.setControllableActions(translatedControllableLabels);
        renameGoal(goal, originalGoal, machineMTS);

        Vector<CompactState> machinesToSynthesize = new Vector<>();
        machinesToSynthesize.add(MTSToAutomataConverter.getInstance().convert(machineMTS, "machineComposed", false));
        compositeState.setMachines(machinesToSynthesize);
        compositeState.compose(output);

        CompactState lastWinning = LocalSynt.localSynthesis(compositeState, originalGoal, new Vector<>(), compositeState.composition.getAlphabetV(), translatedControllableLabels, totalTranslator, output);
        MTS<Long, String> lastWinningStates = LocalSynt.getWinningStatesFromEnv(compositeState, originalGoal, translatedControllableLabels, compositeState.composition.getAlphabetV(), output);


        if(lastWinningStates==null){
            writer.write("FALLO");
            statistics.end();
            statistics.toString(writer);
            writer.close();
        } */



        if (true) {



            Vector<CompactState> newControlled = new Vector<CompactState>(controlled);
            for(CompactState controlledAutomata : controlled){
                MTS<Long, String> toRemoveTransitions = AutomataToMTSConverter.getInstance().convert(controlledAutomata);
                removeUnusedActions(toRemoveTransitions, new HashSet<>());
                newControlled.add(MTSToAutomataConverter.getInstance().convert(toRemoveTransitions, "machineComposed", false));
            }


            // removeUnusedActions(lastWinningStates, new HashSet<>());
            // newControlled.add(lastWinning);
            compositeState.setMachines(newControlled);
            compositeState.compose(output);

            // set controllable goal events
            translatedControllableLabels.clear();
            translatedControllableLabels.addAll(controllableLabels);
            for(HashMap<String, String> translatorDict : totalTranslator){
                translatedControllableLabels.addAll(NonDeterministicUtils.translateActions(translatedControllableLabels, translatorDict));
            }
            originalGoal.setControllableActions(translatedControllableLabels);
            renameGoal(goal, originalGoal, AutomataToMTSConverter.getInstance().convert(compositeState.composition));

            CompactState synthesised = TransitionSystemDispatcher.synthesise(compositeState, originalGoal, output);
            // CompactState synthesised = null;
            // assertNotNull(synthesised);

            statistics.end();
            statistics.toString(writer);
            writer.close();

            newControlled.clear();
            newControlled.add(synthesised);
            compositeState.setMachines(newControlled);
            compositeState.compose(output);


            output.outln("Controller [" + synthesised.states.length + "] generated successfully.");
            //output.outln(statistics.toString());

        } else {
            output.outln("There is no controller for model " + compositeState.name + " for the given setting.");
            //output.outln(statistics.toString());
        }
    }

    private Vector<CompactState> selfLoopRemoval2(Vector<CompactState> machines) {

        Vector<CompactState> newMachines = new Vector<CompactState>();
        Set<String> selfLoopOnlyLabels = new HashSet<>();

        HashSet<Triplet<Long, String, Long>> deletedTransitions = new HashSet<>();
        Set<String> labelsWithoutTransitions = new HashSet<>();

        for(CompactState envCompact : machines ){
            MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(envCompact);
            deletedTransitions.clear();
            labelsWithoutTransitions.clear();
            selfLoopOnlyLabels.clear();
            selfLoopOnlyLabels.addAll(env.getActions());
            labelsWithoutTransitions.addAll(env.getActions());
            for( Long state : env.getStates() ){

                for(Pair<String, Long> transition : env.getTransitions(state, MTS.TransitionType.REQUIRED)){
                    String transitionLabel = transition.getFirst();
                    labelsWithoutTransitions.remove(transitionLabel);

                    if(state.equals(transition.getSecond())){
                        Triplet<Long,String,Long> transitionToDelete = new Triplet<Long, String, Long>(state, transitionLabel, transition.getSecond());
                        deletedTransitions.add(transitionToDelete);
                        //selfLoopOnlyLabels.add(transitionLabel);
                    }else{
                        selfLoopOnlyLabels.remove(transitionLabel);
                    }
                }
            }

            selfLoopOnlyLabels.remove("tau");
            if(!selfLoopOnlyLabels.isEmpty()){
                for(Triplet<Long,String,Long> transitionToDelete : deletedTransitions){
                    if(selfLoopOnlyLabels.contains(transitionToDelete.getValue1()))
                        env.removeRequired(transitionToDelete.getValue0(), transitionToDelete.getValue1(),transitionToDelete.getValue2());
                }
                removeUnusedActions(env, labelsWithoutTransitions);
            }
            newMachines.add(MTSToAutomataConverter.getInstance().convert(env, envCompact.getName()));
        }

        return newMachines;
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

    private void renameGoal(ControllerGoal<String> goal, ControllerGoal<String> originalGoal, MTS<Long, String> machineMTS) {
        List<Formula> projectedGuarantees = new ArrayList<>();
        Set<Fluent> projectedFluents = new HashSet<>();

        for(Fluent fluent : goal.getFluents()){

            Set<String> translatedInitiatingActions = new HashSet<String>();
            Set<String> initiatingActions = symbolToString(fluent.getInitiatingActions());
            for(String initAction : initiatingActions){
                translatedInitiatingActions.addAll(translateFromOriginal(initAction.toString(), totalTranslator));
            }
            translatedInitiatingActions.retainAll(machineMTS.getActions());

            Set<String> translatedTerminantingActions = new HashSet<String>();
            Set<String> terminatingActions = symbolToString(fluent.getTerminatingActions());
            for(String termAction : terminatingActions){
                translatedTerminantingActions.addAll(translateFromOriginal(termAction.toString(), totalTranslator));
            }
            translatedTerminantingActions.retainAll(machineMTS.getActions());
            translatedTerminantingActions.addAll(machineMTS.getActions());
            translatedTerminantingActions.removeAll(translatedInitiatingActions);
            translatedTerminantingActions.remove("tau");

            if(translatedTerminantingActions.isEmpty() && translatedTerminantingActions.isEmpty()){
                projectedFluents.add(fluent);
            }else{
                Fluent translatedFluent = new FluentPropositionalVariable(new FluentImpl(fluent.getName(), Utils.stringToSymbol(translatedInitiatingActions), Utils.stringToSymbol(translatedTerminantingActions), false)).getFluent();
                projectedFluents.add(translatedFluent);
            }

        }
        originalGoal.setFluents(projectedFluents);

        for(Formula guarantee : goal.getGuarantees()){
            Fluent fluentOfGuarantee = ((FluentPropositionalVariable) guarantee).getFluent();


            Set<String> translatedInitiatingActions = new HashSet<String>();
            Set<String> initiatingActions = symbolToString(fluentOfGuarantee.getInitiatingActions());
            for(String initAction : initiatingActions){
                translatedInitiatingActions.addAll(translateFromOriginal(initAction.toString(), totalTranslator));

            }
            translatedInitiatingActions.retainAll(machineMTS.getActions());

            Set<String> translatedTerminantingActions = new HashSet<String>();
            Set<String> terminatingActions = symbolToString(fluentOfGuarantee.getTerminatingActions());
            for(String termAction : terminatingActions){
                translatedTerminantingActions.addAll(translateFromOriginal(termAction.toString(), totalTranslator));

            }
            translatedTerminantingActions.retainAll(machineMTS.getActions());
            translatedTerminantingActions.addAll(machineMTS.getActions());
            translatedTerminantingActions.removeAll(translatedInitiatingActions);

            if(translatedTerminantingActions.isEmpty() && translatedTerminantingActions.isEmpty()){
                projectedGuarantees.add(guarantee);
            }else{
                Formula translatedGuarantee = new FluentPropositionalVariable(new FluentImpl(fluentOfGuarantee.getName(), Utils.stringToSymbol(translatedInitiatingActions), Utils.stringToSymbol(translatedTerminantingActions), false));
                projectedGuarantees.add(translatedGuarantee);
            }

        }

        originalGoal.setGuarantees(projectedGuarantees);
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


            Set<String> actionsWithoutTransitions = new HashSet<>(renamedActions);

            renamed.addStates(machineMTS.getStates());
            for(Long originalState : machineMTS.getStates()){
                BinaryRelation<String, Long> transitionsOfMachineMTS = machineMTS.getTransitions(originalState, MTS.TransitionType.REQUIRED);
                for(Pair<String,Long> transition : transitionsOfMachineMTS){
                    String label = transition.getFirst();
                    Long dstState = transition.getSecond();
                    actionsWithoutTransitions.remove(label);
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

            removeUnusedActions(renamed, actionsWithoutTransitions);
            renamedMachines.add(MTSToAutomataConverter.getInstance().convert(renamed, "r_"+machine.getName(), false));
        }

        return renamedMachines;
    }

    private Triplet<HashMap<String, String>, MTS<Long, String>, MTS<Long, String>> makeDistinguisher(MTS<Long, String> minimised, MTS<Long, String> original, List<Pair<Set<Long>, Set<Long>>> partition, LTSOutput output) {

        Set<Long> originalStates = original.getStates();
        Set<Long> minimisedStates = minimised.getStates();

        // renamedMinimised will be minimised automaton after non-deterministic fix and right renaming
        MTSImpl<Long, String> renamedMinimised = new MTSImpl<>(minimised.getInitialState());
        renamedMinimised.addStates(minimisedStates);

        HashMap<String, String> translator = new HashMap<>();

        // this method updates renamedMinimised only adding non-deterministic fixed transitions
        // important: builds translator variable!
        for(Long stateOfMinimised : minimisedStates){
            fixNonDeterministic(stateOfMinimised, minimised, renamedMinimised, translator);
        }

        // now i have to update possible translation of deterministic transitions of all states
        for(Long stateOfMinimised : minimisedStates){
            if(!statesToBeFixed.keySet().contains(stateOfMinimised)){
                BinaryRelation<String, Long> transitionsFromState = minimised.getTransitions(stateOfMinimised, MTS.TransitionType.REQUIRED);

                for(Pair<String, Long> transition : transitionsFromState){
                    String label = transition.getFirst();

                    // if label has no translation
                    if(!translator.values().contains(label)){
                        renamedMinimised.addAction(label);
                        renamedMinimised.addRequired(stateOfMinimised, label, transition.getSecond());
                    }else{
                        // label has a translation
                        for(Map.Entry<String, String> translation : translator.entrySet()){
                            if(translation.getValue().equals(label)){
                                renamedMinimised.addAction(translation.getKey());
                                renamedMinimised.addRequired(stateOfMinimised, translation.getKey(), transition.getSecond());
                            }
                        }
                    }
                }
            }else{
                BinaryRelation<String, Long> transitionsFromState = minimised.getTransitions(stateOfMinimised, MTS.TransitionType.REQUIRED);

                for(Pair<String, Long> transition : transitionsFromState){
                    String label = transition.getFirst();

                    // if label has no translation
                    if(translator.values().contains(label) ){
                        // label has a translation
                        for(Map.Entry<String, String> translation : translator.entrySet()){
                            if(translation.getValue().equals(label) && !statesToBeFixed.get(stateOfMinimised).contains(label)){
                                renamedMinimised.addAction(translation.getKey());
                                renamedMinimised.addRequired(stateOfMinimised, translation.getKey(), transition.getSecond());
                            }
                        }
                    }else{
                        renamedMinimised.addAction(label);
                        renamedMinimised.addRequired(stateOfMinimised, label, transition.getSecond());
                    }
                }
            }
        }


        if(!totalTranslator.contains(translator))
            totalTranslator.add(translator);


        // if another state has a translated label without non-deterministic issues
        // we have to rename label
        HashSet<Triplet<Long, String, Long>> erasedTransitions = new HashSet<>();
        for(Long state : minimisedStates){
            BinaryRelation<String, Long> transitions = renamedMinimised.getTransitions(state, MTS.TransitionType.REQUIRED);
            for(Pair<String, Long> transition : transitions){
                String label = transition.getFirst();
                if(translator.containsValue(label)){
                    for(Map.Entry<String, String> translation : translator.entrySet()){
                        if(translation.getValue().equals(label)){
                            renamedMinimised.addRequired(state, translation.getKey(), transition.getSecond());
                            erasedTransitions.add(new Triplet<>(state, label, transition.getSecond()));
                        }
                    }
                }
            }
        }

        for(Triplet<Long, String, Long> toErase : erasedTransitions){
            renamedMinimised.removeRequired(toErase.getValue0(), toErase.getValue1(), toErase.getValue2());
        }

        removeUnusedActions(renamedMinimised, new HashSet<>());

        // we will use translator to build translated original LTS
        MTS<Long,String> translatedOriginal = translate(original, translator, renamedMinimised);
        removeUnusedActions(translatedOriginal, new HashSet<>());

        Triplet<HashMap<String, String>, MTS<Long,String>, MTS<Long,String>> result = new Triplet<HashMap<String, String>, MTS<Long,String>, MTS<Long,String>>(translator,
                renamedMinimised,
                translatedOriginal);

        return result;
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