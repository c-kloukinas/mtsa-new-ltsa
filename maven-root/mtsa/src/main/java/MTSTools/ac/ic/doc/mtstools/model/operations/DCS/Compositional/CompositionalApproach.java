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

import java.io.PrintWriter;
import java.util.*;

import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.TransitiveClosureUtils.searchPaths;
import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.TransitiveClosureUtils.searchPathsWithMatrix;
import static MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional.Utils.translateFromOriginal;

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
    private boolean weak = false;
    private HashSet<Pair<Long, String>> nonDeterministicTransitionsAfterReduce;
    private HashMap<Long, Set<String>> statesToBeFixed;
    private HashMap<String, String> actualTranslator = new HashMap<>();
    private Vector<HashMap<String, String>> totalTranslator = new Vector<>();
    private Set<Triplet> preventDuplicates = new HashSet();
    private Map<Long, HashMap<Long, Set<List<String>>>> pathsFloyd;

    private HashSet<Triplet> repeatedTriplets = new HashSet<>();
    private HashMap<Long, HashMap<String, Set<Long>>> sourceWithLabel;
    private CompactState finishController;
    private Map<Long, Map<Long, Boolean>> existUncontrollableLocalPath;
    private DMatrixRMaj existUncontrollableLocalPathMatrix;

    public void synthesize(CompositeState compositeState, LTSOutput output) throws Exception {


        PrintWriter writer = new PrintWriter("/home/hernan/Escritorio/output.txt");
        Statistics statistics = new Statistics();

        statistics.start();

        ControllerGoal<String> goal = compositeState.goal;
        ControllerGoal<String> originalGoal = (ControllerGoal<String>) goal.clone();

        // translate controllable goal events
        Set<String> controllableLabels = originalGoal.getControllableActions();
        HashSet<String> translatedControllableLabels = new HashSet<String>();
        translatedControllableLabels.addAll(controllableLabels);

        if (checkCorrectGoal(goal)) {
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
        Vector<HashMap<String, String>> renames = new Vector<>();


        Vector<Vector<String>> alphabetOfEachMachine = this.getAlphabetOfEachMachine(machines);
        HashSet<String> totalAlphabet = new HashSet<>();
        for(Vector<String> machineAlphabet : alphabetOfEachMachine){
            totalAlphabet.addAll(machineAlphabet);
        }

        int k=0;
        while(machines.size()>1){

            k++;
            machines = selfLoopRemoval(machines);

            /** Selecting sybsystem
             // subsys will return  < subsys, <alphabetOfMachines, localAlphabetOfMachines> >
             // subsys is the total LTS list to Compose
             // alphabetOfMachines is the total alphabet of the LTS list
             // localAlphabetOfMachines is the local alphabet of the LTS list **/
            Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> subsys = this.selectSubSystem(machines, 3);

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
            boolean lastIteration = machines.size()==0;

            /** Composing the selected machines **/
            CompositeState composedSubSys = getCompositeState(subsys, output);

            /* Statistics */
            writer.print("Composition: " + composedSubSys.composition.maxStates + " states" + "\n");
            /* Statistics */

            /** Applying Local Synthesis **/
            // translate controllable goal events
            translateControllableLabels(controllableLabels, translatedControllableLabels);

            PrintTransitions transitions = new PrintTransitions(composedSubSys.composition);
            String fsp = transitions.getFSP(9000);
            CompactState localController = localSynthesis(composedSubSys, goal, subsys.getSecond().getSecond(), subsys.getSecond().getFirst(), translatedControllableLabels, lastIteration, output);
            if(localController==null){
                transitions = new PrintTransitions(composedSubSys.composition);
                fsp = transitions.getFSP(9000);
                output.outln("There is no solution for local Controller");
                return;
            }
            transitions = new PrintTransitions(localController);
            fsp = transitions.getFSP(9000);
            if(lastIteration){
                finishController = localController;
                controlled.add(finishController);
                //localController = localSynthesis(composedSubSys, goal, subsys.getSecond().getSecond(), subsys.getSecond().getFirst(), translatedControllableLabels, lastIteration, output);

                break;
            }
            /* Statistics */
            writer.print("Local Controller: " + localController.maxStates + " states" + "\n");
            /* Statistics */

            goal = (ControllerGoal<String>) originalGoal.clone();

            controlled.add(localController);

            /** Applying reduction by synthesis equivalence **/
            MTS<Long, String> localControllerMTS = AutomataToMTSConverter.getInstance().convert(localController);
            Integer countTransitions = countTransitions(localControllerMTS);


            statistics.startTransitiveClosure();
            output.outln("controllable path paths method with " + localControllerMTS.getStates().size() + " states and "+ countTransitions + " transitions.");
            long started = System.currentTimeMillis();
            sourceWithLabel = getPredecessors(localControllerMTS, translatedControllableLabels, output);
            long end = System.currentTimeMillis();
            output.outln("controllable path method finishes in " + (end-started) + "ms");

            output.outln("Starting uncontrollable paths method with " + localControllerMTS.getStates().size() + " states.");
            started = System.currentTimeMillis();


            // i want to check uncontrollable and local paths between states
            Set<String> allowedLabels = new HashSet<>(subsys.getSecond().getSecond());
            allowedLabels.removeAll(translatedControllableLabels);
            // existUncontrollableLocalPath = searchPaths(localControllerMTS, allowedLabels, output);
            existUncontrollableLocalPathMatrix = searchPathsWithMatrix(localControllerMTS, allowedLabels, output);
            end = System.currentTimeMillis();
            output.outln("findPaths method finishes in " + (end-started) + "ms");
            statistics.endTransitiveClosure();

            List<Pair<Set<Long>, Set<Long>>> partition = WSOE(localControllerMTS, subsys.getSecond(), translatedControllableLabels, goal.getFluents());
            MTS<Long, String> minimisedEnv = minimiseWithPartition(partition, localControllerMTS, subsys.getSecond().getSecond());
            minimisedEnv.removeUnreachableStates();
            checkStatesToBeFixedForNonDeterminism(minimisedEnv);


            output.outln("Minimized by local events: " + minimisedEnv.getStates().size() + " states" + "\n");
            writer.print("Minimized by local events: " + minimisedEnv.getStates().size() + " states" + "\n");

            if(statesToBeFixed.size()>0){
                //non-deterministic reduction
                Triplet<HashMap<String, String>, MTS<Long, String>, MTS<Long, String>> distinguisher = makeDistinguisher(minimisedEnv, localControllerMTS, partition);

                // apply inverse renaming to machines and controlled set
                machines = inverseRenaming(machines, distinguisher.getValue0());
                controlled = inverseRenaming(controlled, distinguisher.getValue0());

                machines.add(MTSToAutomataConverter.getInstance().convert(distinguisher.getValue1(), "machineComposed", false));
                controlled.add(MTSToAutomataConverter.getInstance().convert(distinguisher.getValue2(), "distinguisher", false));


            }else{
                //deterministic reduction
                machines.add(MTSToAutomataConverter.getInstance().convert(minimisedEnv, "machineComposed", false));
            }

        }


        /** synthesise final composed plant **/
        if(machines.size()>1) throw new RuntimeException("Machines vector should have only one element.");


        MTS<Long, String> machineMTS = AutomataToMTSConverter.getInstance().convert(finishController);

        // translate controllable goal events
        translatedControllableLabels = new HashSet<String>(controllableLabels);

        for(String controllableLabel : controllableLabels){
            for(HashMap<String, String> translatorDict : totalTranslator){
                for(Map.Entry<String, String> translate : translatorDict.entrySet()){
                    if(translatedControllableLabels.contains(translate.getValue())){
                        translatedControllableLabels.add(translate.getKey());
                    }
                }
            }
        }

        translatedControllableLabels.retainAll(machineMTS.getActions());
        originalGoal.setControllableActions(translatedControllableLabels);

        renameGoal(goal, originalGoal, machineMTS);


        Vector<CompactState> machinesToSynthesize = new Vector<>();

        //machinesToSynthesize.add(finishController);
        machinesToSynthesize.add(MTSToAutomataConverter.getInstance().convert(machineMTS, "machineComposed", false));
        compositeState.setMachines(machinesToSynthesize);
        compositeState.compose(output);

        CompactState synthesised = TransitionSystemDispatcher.synthesise(compositeState, originalGoal, output);

        statistics.end();

        //statistics.toString(writer);
        statistics.toString(writer);

        if(synthesised==null){
            writer.write("FALLO");
        }
        writer.close();

        if (synthesised != null) {
            return;
            /*
            Vector<CompactState> newControlled = new Vector<CompactState>();
            for(CompactState controlledAutomata : controlled){
                MTS<Long, String> toRemoveTransitions = AutomataToMTSConverter.getInstance().convert(controlledAutomata);
                removeUnusedActions(toRemoveTransitions, new HashSet<>());
                newControlled.add(MTSToAutomataConverter.getInstance().convert(toRemoveTransitions, "machineComposed", false));
            }
            MTS<Long, String> toRemoveTransitionsSynt = AutomataToMTSConverter.getInstance().convert(synthesised);
            removeUnusedActions(toRemoveTransitionsSynt, new HashSet<>());
            newControlled.add(MTSToAutomataConverter.getInstance().convert(toRemoveTransitionsSynt, "controllerSynt", false));

            compositeState.setMachines(newControlled);
            compositeState.compose(output);
            PrintTransitions transitions3 = new PrintTransitions(compositeState.composition);
            String fsp3 = transitions3.getFSP(9000);

            output.outln("Controller [" + synthesised.states.length + "] generated successfully.");
            //output.outln(statistics.toString());

             */
        } else {
            output.outln("There is no controller for model " + compositeState.name + " for the given setting.");
            //output.outln(statistics.toString());
        }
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
                Fluent translatedFluent = new FluentPropositionalVariable(new FluentImpl(fluent.getName(), stringToSymbol(translatedInitiatingActions), stringToSymbol(translatedTerminantingActions), false)).getFluent();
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
                Formula translatedGuarantee = new FluentPropositionalVariable(new FluentImpl(fluentOfGuarantee.getName(), stringToSymbol(translatedInitiatingActions), stringToSymbol(translatedTerminantingActions), false));
                projectedGuarantees.add(translatedGuarantee);
            }

        }

        originalGoal.setGuarantees(projectedGuarantees);
    }

    private Integer countTransitions(MTS<Long, String> lts) {

        Integer result = 0;
        for(Long state : lts.getStates()){
            BinaryRelation<String, Long> transitions = lts.getTransitions(state, MTS.TransitionType.REQUIRED);
            result += transitions.size();
        }
        return result;
    }

    private Set<String> symbolToString(Set<Symbol> actions) {

        Set<String> result = new HashSet<>();
        for(Symbol initAction : actions){
            result.add(initAction.toString());
        }
        return result;
    }

    private Set<Symbol> stringToSymbol(Set<String> actions) {

        Set<Symbol> result = new HashSet<>();
        for(String action : actions){
            result.add(new SingleSymbol(action));
        }
        return result;
    }

    private void removeUnusedActions(MTS<Long, String> minimisedEnv, Set<String> ignoreActions) {


        Set<String> ltsActions = minimisedEnv.getActions();
        Set<String> removeActions = new HashSet<>();
        Set<Long> ltsStates = minimisedEnv.getStates();

        for(String action : ltsActions){
            boolean removeAction = true;
            for(Long state : ltsStates){
                BinaryRelation<String, Long> transitions = minimisedEnv.getTransitions(state, MTS.TransitionType.REQUIRED);
                for(Pair<String, Long> transition : transitions){
                    if(transition.getFirst().equals(action)) removeAction = false;
                }
            }

            if(removeAction && !ignoreActions.contains(action)) removeActions.add(action);
        }

        for(String action : removeActions){
            minimisedEnv.removeAction(action);
        }

    }


    // this method translate from Sigma_1 to Sigma_2
    // implements this function ρ−1(→) = { (x, σ, y) | x ρ(σ) −−−→ y }.
    private Vector<CompactState> inverseRenaming(Vector<CompactState> machines, HashMap<String, String> translator) {
        // MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(machineToControl);
        Vector<CompactState> renamedMachines = new Vector<>();
        for(CompactState machine : machines){
            MTS<Long, String> machineMTS = AutomataToMTSConverter.getInstance().convert(machine);

            MTSImpl<Long, String> renamed = new MTSImpl<>(machineMTS.getInitialState());
            for(String originalAction : machineMTS.getActions()){
                if(translator.containsValue(originalAction)){
                    for(Map.Entry<String, String> elemTranslator : translator.entrySet()){
                        if(elemTranslator.getValue().equals(originalAction)){
                            renamed.addAction(elemTranslator.getKey());
                        }
                    }
                }else{
                    renamed.addAction(originalAction);
                }
            }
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
            removeUnusedActions(renamed, new HashSet<>());
            renamedMachines.add(MTSToAutomataConverter.getInstance().convert(renamed, "inverseRenamed", false));
        }

        return renamedMachines;
    }

    private Triplet<HashMap<String, String>, MTS<Long, String>, MTS<Long, String>> makeDistinguisher(MTS<Long, String> minimised, MTS<Long, String> original, List<Pair<Set<Long>, Set<Long>>> partition) {

        Set<Long> originalStates = original.getStates();
        Set<Long> minimisedStates = minimised.getStates();

        // renamedMinimised will be minimised automaton after non-deterministic fix and right renaming
        MTSImpl<Long, String> renamedMinimised = new MTSImpl<>(minimised.getInitialState());
        renamedMinimised.addStates(minimisedStates);

        HashMap<String, String> translator = new HashMap<>();

        // this method updates renamedMinimised only adding non-deterministic fixed transitions
        // important: updates translator variable!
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
                    if(translator.values().contains(label) && !statesToBeFixed.get(stateOfMinimised).contains(label)){
                        // label has a translation
                        for(Map.Entry<String, String> translation : translator.entrySet()){
                            if(translation.getValue().equals(label)){
                                renamedMinimised.addAction(translation.getKey());
                                renamedMinimised.addRequired(stateOfMinimised, translation.getKey(), transition.getSecond());
                            }
                        }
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

    private Vector<CompactState> selfLoopRemoval(Vector<CompactState> machines) {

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

    private CompactState localSynthesis(CompositeState composedSubSys,
                                        ControllerGoal<String> goal,
                                        Vector<String> localAlphabet,
                                        Vector<String> totalAlphabet,
                                        HashSet<String> translatedControllableLabels,
                                        boolean lastIteration, LTSOutput output) throws CloneNotSupportedException {

        ControllerGoal<String> localGoal = (ControllerGoal<String>) goal.clone();
        projectGoal(localGoal, composedSubSys.composition, localAlphabet, totalAlphabet, translatedControllableLabels, lastIteration, output);

        if (localGoal.getFluents().isEmpty())
            return composedSubSys.composition;

        output.outln("Building winning states from Local Synthesis ..");
        MTS<Long, String> winningStatesFromEnv = getWinningStatesFromEnv(composedSubSys, localGoal, translatedControllableLabels, localAlphabet, output);

        if (winningStatesFromEnv == null)
            return null;

        return MTSToAutomataConverter.getInstance().convert(winningStatesFromEnv, "machineComposed", false);
    }

    private MTS<Long, String> minimiseWithPartition(List<Pair<Set<Long>, Set<Long>>> partition, MTS<Long, String> env, Vector<String> localAlphabet) {


        MTS<Long, String> result = new MTSImpl<Long, String>(0L);
        result.addActions(env.getActions());
        for(int i=0; i<partition.size(); i++ ) result.addState(Long.valueOf(i));

        Long classIndex= Long.valueOf(0);
        Long initialState = Long.valueOf(-1);

        for(Pair<Set<Long>, Set<Long>> equivalenceClass : partition){

            Set<Long> statesInClass = equivalenceClass.getSecond();
            if(statesInClass.contains(Long.valueOf(0))) initialState = classIndex;

            for(Long state : statesInClass){
                BinaryRelation<String, Long> stateEnvTransitions = env.getTransitions(state, MTS.TransitionType.REQUIRED);
                for(Pair<String, Long> transition : stateEnvTransitions){
                    String label = transition.getFirst();
                    Long dstState = transition.getSecond();
                    Long dstClass = referenceStateToClass.get(dstState);

                    if(!classIndex.equals(dstClass)){
                        result.addTransition(classIndex, label, dstClass, MTS.TransitionType.REQUIRED);
                    }else{
                        if(!localAlphabet.contains(label)){
                            result.addTransition(classIndex, label, dstClass, MTS.TransitionType.REQUIRED);
                        }
                    }


                }
            }
            classIndex++;
        }

        if(initialState!=-1) result.setInitialState(Long.valueOf(initialState));

        return result;
    }

    private List<Pair<Set<Long>, Set<Long>>> WSOE(MTS<Long, String> env, Pair<Vector<String>, Vector<String>> labels, Set<String> controllableActions, Set<Fluent> fluents) throws Exception {
        Vector<String> allLabels = labels.getFirst();
        Vector<String> localLabels = labels.getSecond();

        //
        HashSet<String> allInitiatingActions = new HashSet<>();
        for(Fluent fluent : fluents) {
            for (Symbol initiatingAction : fluent.getInitiatingActions()) {

                allInitiatingActions.addAll(translateFromOriginal(initiatingAction.toString(), totalTranslator));
                String stringAction = initiatingAction.toString();
                allInitiatingActions.add(stringAction);
            }
        }

        localLabels.removeAll(allInitiatingActions);

        // partition = List < (splitlist, states) >
        List<Pair<Set<Long>, Set<Long>>> partition = new ArrayList(Collections.singleton(new Pair<Set<Long>, Set<Long>>(new HashSet<>(), (new HashSet<>(env.getStates())))));
        Set<String> alphabet = env.getActions();
        boolean stablePartitionReached = false;

        // map state -> equivalence class
        referenceStateToClass = new HashMap<>();
        // initializing
        for(Long state : env.getStates()){
            referenceStateToClass.put(state, Long.valueOf(0));
        }

        int i = 20;
        while(i>0){

            for(Pair<Set<Long>, Set<Long>> splitter : new ArrayList<>(partition)){
                for(String action : alphabet){
                    //if(!allInitiatingActions.contains(action))
                        stablePartitionReached = SplitOn(env, partition, splitter.getSecond(), action, env.getActions(), controllableActions, localLabels, allInitiatingActions);
                }
            }
            i--;
        }


        return partition;
    }

    private boolean SplitOn(MTS<Long, String> env, List<Pair<Set<Long>, Set<Long>>> partition, Set<Long> splitter, String action, Set<String> envActions, Set<String> controllableActions, Vector<String> localLabels, HashSet<String> allInitiatingActions) throws Exception {

        Set<String> uncontrollableActions = new HashSet<>(envActions);
        uncontrollableActions.removeAll(controllableActions);

        boolean isLocalAction = localLabels.contains(action);

        if(uncontrollableActions.contains(action)){
            for(Long end : splitter){
                // lines 3 to 5 algorithm2
                //Set<Long> sources = getSourcesOf(end);
                Set<Long> sourcesByUncontrollableLocalPath = getSourcesByUncontrollableLocalPath2(end, action, isLocalAction);
                for(Long source : sourcesByUncontrollableLocalPath){
                    // line 4 of algorithm
                    // 4: move src to split list in [src]
                    Pair<Set<Long>, Set<Long>> equivalenceClassOfSrc = partition.get(Math.toIntExact(referenceStateToClass.get(source)));
                    equivalenceClassOfSrc = partition.get(Math.toIntExact(referenceStateToClass.get(source)));
                    equivalenceClassOfSrc.getFirst().add(source);

                    /** PREVIOUS CODE **/
                    /*
                    // I get all uncontrollable paths, not all paths are correct.
                    Set<List<String>> paths = pathsFloyd.get(source).get(end);

                    Pair<Set<Long>, Set<Long>> equivalenceClassOfSrc = partition.get(Math.toIntExact(referenceStateToClass.get(source)));

                    if(source.equals(end) && isLocalAction) {
                        equivalenceClassOfSrc = partition.get(Math.toIntExact(referenceStateToClass.get(source)));
                        equivalenceClassOfSrc.getFirst().add(source);
                    }

                    // if action is shared action, we have to repeat this action
                    for(List<String> path : paths){ // want to check if path = t1 P_shared(action) t2 with t1, t2 "local uncontrollable" path.
                        boolean addSrc = checkUncontrollablePath(path, action, envActions, controllableActions, localLabels, allInitiatingActions, isLocalAction, source, end);

                        if(addSrc){
                            // line 4 of algorithm
                            // 4: move src to split list in [src]
                            equivalenceClassOfSrc = partition.get(Math.toIntExact(referenceStateToClass.get(source)));
                            equivalenceClassOfSrc.getFirst().add(source);
                        }
                    }

                     */
                }
            }
        }else{
            // lines 8 to 11
            if(true){
                //if(!allInitiatingActions.contains(action)){
                repeatedTriplets = new HashSet<Triplet>();
                for(Long end : splitter){
                    BS(action, end, partition, localLabels, env, controllableActions, allInitiatingActions);
                }
            }
        }


        /** lines 12-16 of SplitOn paper's algorithm **/
        int idx = 0;
        boolean partitionChangeHappens = false;

        for( Pair<Set<Long>, Set<Long>> equivalenceClass : new ArrayList<>(partition) ){

            Set<Long> equivalenceSplitList = equivalenceClass.getFirst();
            Set<Long> equivalenceStates = equivalenceClass.getSecond();

            boolean emptySplitList = equivalenceSplitList.isEmpty();
            boolean fullSplitList = (equivalenceSplitList.size()== equivalenceStates.size());
            boolean hasTrivialSplitList = ( emptySplitList | fullSplitList);

            if(!hasTrivialSplitList){
                // line 14 of algorithm
                Pair<Set<Long>, Set<Long>> actualPartition = partition.get(idx);
                Pair<Set<Long>, Set<Long>> newClass = new Pair<>(new HashSet<>(), new HashSet<>(actualPartition.getFirst()));
                for(Long statesToChangeClass : actualPartition.getFirst()){
                    referenceStateToClass.put(statesToChangeClass, Long.valueOf(partition.size()));
                }
                Set<Long> splittedActualStates = actualPartition.getSecond();
                splittedActualStates.removeAll(actualPartition.getFirst());
                actualPartition.getFirst().clear();
                partition.add(newClass);
                partitionChangeHappens=true;
            }
            idx++;
        }

        for(Pair<Set<Long>, Set<Long>> classPartition : partition){
            classPartition.getFirst().clear();
        }

        return partitionChangeHappens;

    }

    private Set<Long> getSourcesByUncontrollableLocalPath(Long end, String action, boolean isLocalAction) {

        /** we have two options:
         * 1) if isLocalAction, the sources will be all local/uncontrollable paths
         * 2) if is not a local action, the sources will have  unc/loc paths before and after action.
         */

        Set<Long> sources = new HashSet<>();
        if(isLocalAction){
            // * 1) if isLocalAction, the sources will be all local/uncontrollable paths
            for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                if(sourceByLocalUncontrollable.getValue().containsKey(end)){
                    sources.add(sourceByLocalUncontrollable.getKey());
                }
            }
        }else{
            // * 2) if is not a local action, the sources will have  unc/loc paths before and after action.
            HashSet<Long> intermediateSources = new HashSet<Long>();
            for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                if(sourceByLocalUncontrollable.getValue().containsKey(end)){
                    intermediateSources.add(sourceByLocalUncontrollable.getKey());
                }
            }

            // now we want to check if intermediateSources have a predecessor taking "action" label
            for(Long intermediateSource : intermediateSources){
                if(sourceWithLabel.get(intermediateSource).containsKey(action)){
                    sources.addAll(sourceWithLabel.get(intermediateSource).get(action));
                }
            }

            // now i want to add all sources of actual sources by unc/loc paths
            Set<Long> finalSources = new HashSet<Long>();
            for(Long source : sources){
                for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                    if(sourceByLocalUncontrollable.getValue().containsKey(source) && source!= sourceByLocalUncontrollable.getKey()){
                        finalSources.add(sourceByLocalUncontrollable.getKey());
                    }
                }
            }
            sources.addAll(finalSources);
        }

        return sources;
    }
    private Set<Long> getSourcesByUncontrollableLocalPath2(Long end, String action, boolean isLocalAction) {

        /** we have two options:
         * 1) if isLocalAction, the sources will be all local/uncontrollable paths
         * 2) if is not a local action, the sources will have  unc/loc paths before and after action.
         */

        Long adjustedEnd=end;
        if(end==-1)
            adjustedEnd= Long.valueOf(existUncontrollableLocalPathMatrix.getNumRows()-1);


        Set<Long> sources = new HashSet<>();
        Set<Long> sources2 = new HashSet<>();
        if(isLocalAction){
            // * 1) if isLocalAction, the sources will be all local/uncontrollable paths
            for(int possibleSources = 0; possibleSources < existUncontrollableLocalPathMatrix.getNumRows(); possibleSources++){
                if(existUncontrollableLocalPathMatrix.get(possibleSources, Math.toIntExact(adjustedEnd))>0){
                    if(possibleSources!=existUncontrollableLocalPathMatrix.getNumRows()-1){
                        sources.add(Long.valueOf(possibleSources));
                    }else{
                        sources.add(Long.valueOf(-1));
                    }
                }
            }

            /*
            for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                if(sourceByLocalUncontrollable.getValue().containsKey(end)){
                    sources2.add(sourceByLocalUncontrollable.getKey());
                }
            }

            if(!sources.equals(sources2))
                System.currentTimeMillis();*/
        }else{
            // * 2) if is not a local action, the sources will have  unc/loc paths before and after action.
            HashSet<Long> intermediateSources = new HashSet<Long>();
            HashSet<Long> intermediateSources2 = new HashSet<Long>();


            for(int possibleSources = 0; possibleSources < existUncontrollableLocalPathMatrix.getNumRows(); possibleSources++){
                if(existUncontrollableLocalPathMatrix.get(possibleSources, Math.toIntExact(adjustedEnd))>0){
                    if(possibleSources!=existUncontrollableLocalPathMatrix.getNumRows()-1){
                        intermediateSources.add(Long.valueOf(possibleSources));
                    }else{
                        intermediateSources.add(Long.valueOf(-1));
                    }
                }
            }

            /*
            for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                if(sourceByLocalUncontrollable.getValue().containsKey(end)){
                    intermediateSources2.add(sourceByLocalUncontrollable.getKey());
                }
            }*/


            // now we want to check if intermediateSources have a predecessor taking "action" label
            for(Long intermediateSource : intermediateSources){
                Long adaptedIntermediateSource = intermediateSource;

                if(sourceWithLabel.get(adaptedIntermediateSource).containsKey(action)){
                    sources.addAll(sourceWithLabel.get(adaptedIntermediateSource).get(action));
                }
            }


            // now i want to add all sources of actual sources by unc/loc paths
            Set<Long> finalSources = new HashSet<Long>();
            Set<Long> finalSources2 = new HashSet<Long>();


            for(Long source : sources){
                for(int possibleSources = 0; possibleSources < existUncontrollableLocalPathMatrix.getNumRows(); possibleSources++){
                    if(existUncontrollableLocalPathMatrix.get(possibleSources, Math.toIntExact(source))>0 && source!= possibleSources){
                        finalSources.add(Long.valueOf(possibleSources));
                    }
                }
            }

/*
            for(Long source : sources){
                for(Map.Entry<Long, Map<Long, Boolean>> sourceByLocalUncontrollable : existUncontrollableLocalPath.entrySet()) {
                    if(sourceByLocalUncontrollable.getValue().containsKey(source) && source!= sourceByLocalUncontrollable.getKey()){
                        finalSources2.add(sourceByLocalUncontrollable.getKey());
                    }
                }
            } */

            sources.addAll(finalSources);
        }


        return sources;
    }

    private boolean checkUncontrollablePath(List<String> path, String actionTaken, Set<String> envActions, Set<String> controllableActions, Vector<String> localLabels, HashSet<String> allInitiatingActions, boolean isLocalAction, Long source, Long end) throws Exception {

        /* this is the case when you have an empty path and is representing e-> action (when you stay in same state) */
        if(path.isEmpty()) return isLocalAction && source.equals(end);

        // path should not have any controllable action
        for(String controllableAction : controllableActions){
            if(path.contains(controllableAction))
                return false;
        }

        // check if actionTaken is local or shared
        boolean isActionTakenLocal = localLabels.contains(actionTaken);

        if(isActionTakenLocal) {
            for (String action : path) {
                if ((controllableActions.contains(action) || !localLabels.contains(action))) return false;
            }
            return true;
        }else{
            boolean sharedActionAlreadyTaken = false;
            for(String action : path){
                if(action.equals(actionTaken)) sharedActionAlreadyTaken=true;
                if(!sharedActionAlreadyTaken && (controllableActions.contains(action) || !localLabels.contains(action))) return false;
                if(sharedActionAlreadyTaken && !action.equals(actionTaken)){
                    if(controllableActions.contains(action) || !localLabels.contains(action)) return false;
                }
            }

            if(sharedActionAlreadyTaken) return true;
            return false;
        }
    }

    private Set<Long> getSourcesOf(Long end) {
        HashSet<Long> sources = new HashSet<Long>();
        for(Long keyState : pathsFloyd.keySet()){
            if(pathsFloyd.containsKey(keyState) && pathsFloyd.get(keyState).containsKey(end))
                if(!pathsFloyd.get(keyState).get(end).isEmpty() || keyState.equals(end)){
                    sources.add(keyState);
                }
        }
        return sources;
    }

    private void BS(String action, Long end, List<Pair<Set<Long>, Set<Long>>> partition, Vector<String> localLabels, MTS<Long, String> env, Set<String> controllableActions, HashSet<String> allInitiatingActions) {

        ArrayDeque<Triplet> queue = new ArrayDeque<>();
        Long noneStartClass = Long.valueOf(-1);

        // BS Algorithm uses triple structure in a queue
        // triple --> < currentState, searchInSecondPartOfThePath, startClass >
        Triplet<Long, Boolean, Long> queueTriple = new Triplet<Long, Boolean, Long>(end, true, noneStartClass);
        queue.add(queueTriple);

        while(!queue.isEmpty()){ // main loop 3rd line of algorithm

            Triplet currentTriple = queue.pop();
            Long currentState = (Long) currentTriple.getValue0();
            Boolean searchInSecondPartOfThePath = (Boolean) currentTriple.getValue1();
            Long startClass = (Long) currentTriple.getValue2();


            if(!searchInSecondPartOfThePath){ // line 5 of algorithm

                boolean startClassIsNone = startClass.equals(noneStartClass);
                Long currentStateClass = referenceStateToClass.get(currentState);
                boolean startClassEqualsCurrentStateClass = startClass.equals(currentStateClass);

                if(startClassIsNone || startClassEqualsCurrentStateClass){ // line 6 of BS Algorithm
                    // Line7: move currentState to split list in [currentState]
                    Pair<Set<Long>, Set<Long>> equivalenceClassOfSrc = partition.get(Math.toIntExact(referenceStateToClass.get(currentState)));
                    equivalenceClassOfSrc.getFirst().add(currentState);
                }

                // for of line9
                HashMap<String, Set<Long>> sourcesOfCurrent = sourceWithLabel.computeIfAbsent(currentState, k -> null);

                if(sourcesOfCurrent!=null){
                    for(Map.Entry<String, Set<Long>> source : sourcesOfCurrent.entrySet()){
                        String sourceLabel = source.getKey();
                        if(localLabels.contains(sourceLabel)){
                            Triplet<Long, Boolean, Long> addedTriple;
                            Set<Long> sourceStates = source.getValue();

                            if( !controllableActions.contains(sourceLabel)){
                                // line 11
                                for(Long sourceState : sourceStates){
                                    addedTriple = new Triplet<Long, Boolean, Long>(sourceState, false, startClass);
                                    if(!repeatedTriplets.contains(addedTriple))
                                        queue.add(addedTriple);
                                    repeatedTriplets.add(addedTriple);
                                }

                            }else if(startClassIsNone || startClassEqualsCurrentStateClass){
                                // line 13
                                for(Long sourceState : sourceStates) {
                                    addedTriple = new Triplet<Long, Boolean, Long>(sourceState, false, referenceStateToClass.get(currentState));
                                    if(!repeatedTriplets.contains(addedTriple))
                                        queue.add(addedTriple);
                                    repeatedTriplets.add(addedTriple);
                                }
                            }

                        }
                    }
                }

            }else{ // line 16 of algorithm

                if(weak){
                    // TODO LINE 17 TO 40
                    Set<Long> sources = getSourcesOf(currentState);
                    for(Long source : sources) {
                        BinaryRelation<String, Long> sourceTransitions = env.getTransitions(source, MTS.TransitionType.REQUIRED);
                        boolean controllable = true;

                        for (Pair<String, Long> sourceTransition : sourceTransitions) {

                            String label = sourceTransition.getFirst();
                            Long dstState = sourceTransition.getSecond();

                            if (dstState.equals(currentState) && localLabels.contains(label)) {
                                controllable = true;

                                Set<Long> succesors = getUncontrollableLocalsDstOf(source, controllableActions, localLabels);

                                Long classOfSrc = referenceStateToClass.get(source);
                                Long classOfCurrent = referenceStateToClass.get(currentState);
                                Long classOfEnd = referenceStateToClass.get(end);

                                for (Long succ : succesors) {
                                    if (!referenceStateToClass.get(succ).equals(classOfSrc)
                                            || !referenceStateToClass.get(succ).equals(classOfCurrent)
                                            || !referenceStateToClass.get(succ).equals(classOfEnd)) {
                                        controllable = false;
                                    } else {
                                        // line 23
                                        BinaryRelation<String, Long> succStateTransitions = env.getTransitions(succ, MTS.TransitionType.REQUIRED);
                                        HashSet<Long> succStateSuccessors = new HashSet<Long>();
                                        for (Pair<String, Long> succStateTrans : succStateTransitions) {
                                            if (!localLabels.contains(succStateTrans.getFirst()) && !controllableActions.contains(succStateTrans.getFirst())) {
                                                // line 24-26
                                                succStateSuccessors.add(succStateTrans.getSecond());
                                            }
                                        }

                                        // 24: if not [end ] γ ⇒u [succ′] then
                                        for (Long succStateSuccesor : succStateSuccessors) {
                                            if (!classGetsAnotherThroughUncontrollable(end, succStateSuccesor, localLabels, env, partition, controllableActions))
                                                controllable = false;
                                        }
                                    }

                                }
                            }
                        }


                        // line 30
                        if (controllable) {
                            // line 31
                            queue.add(new Triplet(source, true, noneStartClass));
                        }
                    }

                } // end for of line 33

                if(localLabels.contains(action)){ // line 34
                    Triplet addedTriple = new Triplet(currentState, false, noneStartClass);
                    if(!repeatedTriplets.contains(addedTriple))
                        queue.add(addedTriple);
                    repeatedTriplets.add(addedTriple);
                }else{
                    //lines 34-39

                    //Set<Long> sourcesOfCurrent = getSourcesOf(currentState);
                    HashMap<String, Set<Long>> sourcesOfCurrent = sourceWithLabel.computeIfAbsent(currentState, k -> new HashMap<>());

                    for(Map.Entry<String, Set<Long>> source : sourcesOfCurrent.entrySet()){
                        if(source.getKey().equals(action)){
                            for(Long sourceState : source.getValue()){
                                Triplet addedTriple = new Triplet(sourceState, false, noneStartClass);
                                if(!repeatedTriplets.contains(addedTriple))
                                    queue.add(addedTriple);
                                repeatedTriplets.add(addedTriple);
                            }
                        }
                    }
                } // end if line 40
            } // end if line 41
        } // end while line 42
    }


    private boolean classGetsAnotherThroughUncontrollable(Long end, Long succStateSuccessor, Vector<String> localLabels, MTS<Long, String> env, List<Pair<Set<Long>, Set<Long>>> partition, Set<String> controllableActions) {

        Long classOfSucc = referenceStateToClass.get(succStateSuccessor);
        Long classOfEnd = referenceStateToClass.get(end);

        Set<Long> statesOfClassSucc = partition.get(Math.toIntExact(classOfSucc)).getSecond();
        Set<Long> statesOfClassEnd = partition.get(Math.toIntExact(classOfEnd)).getSecond();

        for(Long stateOfClassSucc : statesOfClassSucc){
            Set<Long> sources = getSourcesOf(stateOfClassSucc);
            sources.retainAll(statesOfClassEnd);
            for(Long source : sources){
                for(Pair<String, Long> transitionsOfSource : env.getTransitions(source, MTS.TransitionType.REQUIRED)){
                    String label = transitionsOfSource.getFirst();
                    Long dstState = transitionsOfSource.getSecond();
                    if(localLabels.contains(label) && !controllableActions.contains(label) && statesOfClassSucc.contains(dstState)){
                        return true;
                    }
                }
            }
        }

        return false;

    }

    private Set<Long> getUncontrollableLocalsDstOf(Long source, Set<String> controllableActions, Vector<String> localLabels) {

        Set<Long> succ = new HashSet<>();
        // for all src u → succ with u ∈ (Σu ∩ Υ)∗ do

        for( Pair<Long, Long> paths : pathsMap.keySet() ){

            if(paths.getFirst().equals(source)){
                List<List<String>> completePaths = pathsMap.get(paths);
                for(List<String> eachCompletePath : completePaths){
                    if(uncontrollableAndLocalPath(eachCompletePath, controllableActions, localLabels)){
                        succ.add(paths.getSecond());
                    }
                }
            }
        }
        return succ;
    }

    // checks if path ∈ (Σu ∩ Υ)∗
    private boolean uncontrollableAndLocalPath(List<String> path, Set<String> controllableActions, Vector<String> local) {
        if(path.isEmpty()) return true;
        for(String label : path){
            if(!local.contains(label)) return false;
            if(controllableActions.contains(label)) return false;
        }
        return true;
    }

    private void projectGoal(ControllerGoal<String> goal,
                             CompactState machineToControl,
                             Vector<String> localAlphabet,
                             Vector<String> totalAlphabet,
                             HashSet<String> translatedControllableLabels,
                             boolean lastIteration,
                             LTSOutput output) {

        /** Input: **/
        // goal:
        // machineToControl:

        List<Formula> projectedGuarantees = new ArrayList<>();
        Set<Fluent> projectedFluents = new HashSet<>();

        for(Formula guarantee : goal.getGuarantees()){
            Formula projectedFormula = projectFormula(guarantee, machineToControl, localAlphabet, totalAlphabet, goal, output);
            projectedGuarantees.add(projectedFormula);
        }

        goal.setGuarantees(projectedGuarantees);

        for(Fluent fluent : goal.getFluents()){
            for(Formula guarantee : projectedGuarantees){
                if(guarantee.getClass().getSimpleName().equals("FluentPropositionalVariable")){
                    if(((FluentPropositionalVariable) guarantee).getFluent().equals(fluent)){
                        projectedFluents.add(((FluentPropositionalVariable) guarantee).getFluent());
                    }
                }
            }
        }

        for(Fluent fluent : projectedFluents){
            Set<Symbol> actionsToErase = new HashSet<>();
            Set<Symbol> terminatingActions = fluent.getTerminatingActions();
            for(Symbol terminatingAction : terminatingActions){
                if(!totalAlphabet.contains(terminatingAction.toString()))
                    actionsToErase.add(terminatingAction);
            }
            terminatingActions.removeAll(actionsToErase);
        }
        goal.setFluents(projectedFluents);

        Set<String> newControllableActions = new HashSet<String>(translatedControllableLabels);
        if(!lastIteration){
            /**  I want to set new controllable actions **/
            Set<String> sharedAlphabet = new HashSet<>(totalAlphabet);
            Set<String> uncontrollableLocalAlphabet = new HashSet<>(localAlphabet);
            uncontrollableLocalAlphabet.removeAll(translatedControllableLabels);
            sharedAlphabet.removeAll(uncontrollableLocalAlphabet);
            newControllableActions.addAll(sharedAlphabet);
        }
        // translating controllable actions

        newControllableActions.retainAll(getLabelsOfActiveTransitions(AutomataToMTSConverter.getInstance().convert(machineToControl)));
        goal.setControllableActions(newControllableActions);

    }

    private Formula projectFormula(Formula formula, CompactState machineToControl, Vector<String> localAlphabet, Vector<String> totalAlphabet, ControllerGoal<String> goal, LTSOutput output) {

        if(formula.getClass().getSimpleName().equals("AndFormula")) {
            Formula leftFormula = projectFormula(((AndFormula) formula).getLeftFormula(), machineToControl, localAlphabet, totalAlphabet, goal, output);
            Formula rightFormula = projectFormula(((AndFormula) formula).getRightFormula(), machineToControl, localAlphabet, totalAlphabet, goal, output);
            return new AndFormula(leftFormula, rightFormula);
        }else{

            if(formula.getClass().getSimpleName().equals("FluentPropositionalVariable")) {
                Fluent atomicFluent = ((FluentPropositionalVariable) formula).getFluent();
                boolean fluentHasAction = true;

                Set<Symbol> fluentInitiatingActions = atomicFluent.getInitiatingActions();

                Set<String> fluentInitiatingActionsStr = symbolToString(fluentInitiatingActions);
                Set<String> translatedInitiatingActions = Utils.translateFromOriginalSet(fluentInitiatingActionsStr, totalTranslator);


                Set<String> transitionsLabels = getLabelsOfActiveTransitions(AutomataToMTSConverter.getInstance().convert(machineToControl));

                // Vector<String> actionsOfLTS = machineToControl.getAlphabetV();

                for(String transInitAction : translatedInitiatingActions){
                    if(!transitionsLabels.contains(transInitAction)) {
                        fluentHasAction = false;
                        break;
                    }
                }

                if(!fluentHasAction)
                    return Formula.TRUE_FORMULA;

                return new FluentPropositionalVariable(new FluentImpl(((FluentPropositionalVariable) formula).getName(),
                        stringToSymbol(translatedInitiatingActions),
                        ((FluentPropositionalVariable) formula).getFluent().getTerminatingActions(), false));

            }else{
                return Formula.TRUE_FORMULA;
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

    private static CompositeState getCompositeState(Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> machinesToCompose, LTSOutput output) {
        CompositeState compState = new CompositeState();
        compState.setMachines(machinesToCompose.getFirst());
        compState.setComponentAlphabet(machinesToCompose.getSecond().getFirst());
        compState.compose(output);
        return compState;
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


    /**
     * Returns a Hashmap with === state -> (label1 -> <pred1, pred2, pred3>, label2 -> <pred4, pred2>) **
     **/
    private HashMap<Long, HashMap<String, Set<Long>>> getPredecessors(MTS<Long, String> lts, HashSet<String> controllables, LTSOutput output) {

        HashMap<Long, HashMap<String, Set<Long>>> sourceLocal = new HashMap<Long, HashMap<String, Set<Long>>>();
        Set<Long> states = lts.getStates();

        for(Long state : states){

            //sourceLocal.putIfAbsent(state, new HashMap<String, Set<Long>>());
            BinaryRelation<String, Long> transitions = lts.getTransitions(state, MTS.TransitionType.REQUIRED);

            for(Pair<String, Long> transition : transitions){
                String label = transition.getFirst();
                Long dst = transition.getSecond();

                //if(dst!=state){
                if(!sourceLocal.containsKey(dst)){
                    sourceLocal.put(dst, new HashMap<String, Set<Long>>());
                    sourceLocal.get(dst).put(label, new HashSet<>(Collections.singleton(state)));
                }else{
                    HashMap<String, Set<Long>> innerHashmap = sourceLocal.get(dst);
                    if(innerHashmap.containsKey(label)){
                        innerHashmap.get(label).add(state);
                    }else{
                        innerHashmap.put(label, new HashSet<>(Collections.singleton(state)));
                    }
                }
                // }
            }
        }
        return sourceLocal;
    }

    public static Map<Long, HashMap<Long, Set<List<String>>>> floydWarshall(MTS<Long, String> env, HashSet<String> controllableLabels, LTSOutput output) {
        // Initialize the shortest paths with the labels of direct edges
        Map<Long, HashMap<Long, Set<List<String>>>> paths = new HashMap<>();
        Set<Long> states = env.getStates();
        for (Long source : states) {
            paths.put(source, new HashMap<>());
            for (Pair<String, Long> edge : env.getTransitions(source, MTS.TransitionType.REQUIRED)) {
                String label = edge.getFirst();
                if (!controllableLabels.contains(label)) {
                    List<String> firstPath = Collections.singletonList(label);
                    paths.get(source).put(edge.getSecond(), new HashSet<List<String>>(Collections.singleton(firstPath)));
                }
            }
        }

        for (Long k : states) {
            output.outln(k.toString());
            for (Long i : states) {
                for (Long j : states) {

                    if (paths.get(i).containsKey(k) && paths.get(k).containsKey(j)) {
                        Set<List<String>> pathIK = paths.get(i).get(k);
                        Set<List<String>> pathKJ = paths.get(k).get(j);

                        Set<List<String>> pathsToAdd = new HashSet<>();
                        for (List<String> pathsIK : pathIK) {
                            for (List<String> pathsKJ : pathKJ) {
                                List<String> newPathIJ = new ArrayList<>(pathsIK);
                                newPathIJ.addAll(pathsKJ);
                                if (!isLoopPath(newPathIJ, env, i, j)) {
                                    pathsToAdd.add(newPathIJ);
                                }
                            }
                        }

                        paths.computeIfAbsent(i, k1 -> new HashMap<>()).merge(j, pathsToAdd, (oldPaths, newPaths) -> {
                            oldPaths.addAll(newPaths);
                            return oldPaths;
                        });

                    }
                }
            }
        }

        // Handle paths from a node to itself
        for (Long node : states) {
            paths.computeIfAbsent(node, k -> new HashMap<>()).put(node, new HashSet<>());
        }

        return paths;
    }

    private static boolean isLoopPath(List<String> pathsIK, MTS<Long, String> env, Long src, Long dst) {

        BinaryRelation<String, Long> transitionsFromSrc = env.getTransitions(src, MTS.TransitionType.REQUIRED);
        Long stateCheck = src;
        int pathIdx = 0;
        Set<Long> visitedStates = new HashSet<Long>();
        while (!stateCheck.equals(dst)) {

            if(stateCheck==dst){
                return pathIdx!=pathsIK.size();
            }

            if(pathIdx>=pathsIK.size())
                System.currentTimeMillis();

            transitionsFromSrc = env.getTransitions(stateCheck, MTS.TransitionType.REQUIRED);
            for (Pair<String, Long> transFromSrc : transitionsFromSrc) {
                if (transFromSrc.getFirst().equals(pathsIK.get(pathIdx))) {
                    stateCheck = transFromSrc.getSecond();
                    if (visitedStates.contains(stateCheck)){
                        if(stateCheck!=dst)
                            return true;
                    }
                    visitedStates.add(stateCheck);
                    pathIdx++;
                    break;
                }

            }
        }

        return pathIdx!=pathsIK.size();
    }

    private Vector<Vector<String>> getAlphabetOfEachMachine(Vector<CompactState> machines) {

        Vector<Vector<String>> alphabetOfEachMachine = new Vector<>();

        for(CompactState machine : machines){
            Vector<String> alphabetOfMachine = new Vector<>(List.of(machine.getAlphabet()));
            alphabetOfEachMachine.add(alphabetOfMachine);
        }

        return alphabetOfEachMachine;


    }


    /** returns < machinesToCompose, <alphabetOfMachines, localAlphabetOfMachines> > */
    private Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> selectSubSystem(Vector<CompactState> machines, int i) {

        /**TODO: heuristic to get machines combinations using alphabet **/
        Vector<CompactState> machinesToCompose = new Vector<>();
        Set<String> sharedAlphabet = new HashSet<>();
        Set<String> localAlphabet = new HashSet<>();

        /** last machines to compose **/
        if(machines.size()<=i){
            machinesToCompose.addAll(machines);
            for(CompactState machine : machines){
                sharedAlphabet.addAll(List.of(machine.getAlphabet()));
            }
        }else{
            Integer countMachines = 0;
            for(CompactState machine : machines){
                if(countMachines < i){
                    machinesToCompose.add(machine);
                    sharedAlphabet.addAll(List.of(machine.getAlphabet()));
                    localAlphabet.addAll(List.of(machine.getAlphabet()));
                    countMachines++;
                }else{
                    localAlphabet.removeAll(List.of(machine.getAlphabet()));
                }
            }
        }

        Vector<String> sharedAlphabetV = new Vector<>(sharedAlphabet);
        Vector<String> localAlphabetV = new Vector<>(localAlphabet);

        if(machines.size()<=i){
            //localAlphabetV.addAll(sharedAlphabetV);
        }
        Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> machinesToComposeWithAlphabet = new Pair<>(machinesToCompose, new Pair<>(sharedAlphabetV, localAlphabetV));
        return machinesToComposeWithAlphabet;
    }

    private static boolean checkCorrectGoal(ControllerGoal<String> goal) {
        if (!(goal.getGuarantees().isEmpty() ^ goal.getMarking().isEmpty())) {
            System.out.print("Marking or liveness requirements (exactly one of them) are required for heuristic analysis.");
            return true;
        }
        if (!goal.getMarking().isEmpty() && goal.getAssumptions().size() > 1) {
            System.out.print(("Multiple assumptions are not supported by the heuristic analysis when using marking as goals."));
            return true;
        } return false;
    }


    public MTS<Long, String> getWinningStatesFromEnv(CompositeState compositeState, ControllerGoal<String> goal, Set<String> generalControllables, Vector<String> localAlphabet, LTSOutput output) {
        CompactState c = compositeState.composition;

        MTS<StrategyState<Long, Integer>, String> synthesised = null;
        MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(c);
        MTS<Long, String> plant = ControllerUtils.embedFluents(env, goal, output);

        /** result mtsimpl**/
        MTSImpl<Long, String> result = new MTSImpl<>(env.getInitialState());

        ControllerSynthesisFacade<Long, String, Integer> facade = new ControllerSynthesisFacade<>();

        goal.setPermissive(true);
        synthesised = facade.synthesiseController(plant, goal);

        if(synthesised!=null){
            // get both initial states
            Long initialLTS = env.getInitialState();
            StrategyState<Long, Integer> initialStrategy = synthesised.getInitialState();

            Deque<Pair<StrategyState<Long, Integer>, Long>> toVisitStrategy = new ArrayDeque<>();
            toVisitStrategy.add(new Pair<>(initialStrategy, initialLTS));
            HashMap<Long, HashSet<String>> enabledLTSTransitions = new HashMap<>();

            Long actualLTSState = initialLTS;
            StrategyState<Long, Integer> actualStrategyState = initialStrategy;
            HashSet<StrategyState<Long, Integer>> visitedStrategyStates = new HashSet<>();

            // while keeps strategy states to visit
            while(!toVisitStrategy.isEmpty()){

                Pair<StrategyState<Long, Integer>, Long> toCheck = toVisitStrategy.remove();
                actualLTSState = toCheck.getSecond();
                actualStrategyState = toCheck.getFirst();

                BinaryRelation<String, StrategyState<Long, Integer>> actualStrategyTransitions
                        = synthesised.getTransitions(actualStrategyState, MTS.TransitionType.REQUIRED);

                for(Pair<String, StrategyState<Long, Integer>> strategyTransition : actualStrategyTransitions){

                    if(enabledLTSTransitions.containsKey(actualLTSState)){
                        HashSet<String> currentEnabledTransitions = enabledLTSTransitions.get(actualLTSState);
                        currentEnabledTransitions.add(strategyTransition.getFirst());
                        enabledLTSTransitions.put(actualLTSState, currentEnabledTransitions);
                    }else{
                        enabledLTSTransitions.put(actualLTSState, new HashSet(Collections.singleton(strategyTransition.getFirst())));
                    }

                    if(!visitedStrategyStates.contains(strategyTransition.getSecond())){
                        BinaryRelation<String, Long> transitionsFromActualLTSState = env.getTransitions(actualLTSState, MTS.TransitionType.REQUIRED);
                        for(Long destStateLTS : transitionsFromActualLTSState.getImage(strategyTransition.getFirst())){
                            toVisitStrategy.add(new Pair<>(strategyTransition.getSecond(), destStateLTS));
                        }
                        visitedStrategyStates.add(strategyTransition.getSecond());

                    }
                }
            }

            // rebuild MTSImpl result with a reduced LTS
            result.addActions(env.getActions());
            for(Long originalState : env.getStates()){
                if(enabledLTSTransitions.containsKey(originalState)){
                    result.addState(originalState);
                    BinaryRelation<String, Long> transitionsFromOriginalState = env.getTransitions(originalState, MTS.TransitionType.REQUIRED);
                    HashSet<String> enabledTransitionsOfState = enabledLTSTransitions.get(originalState);
                    for(Pair<String, Long> transitionFromOriginalState : transitionsFromOriginalState){
                        String transitionLabelToAdd = transitionFromOriginalState.getFirst();
                        Long destinationState = transitionFromOriginalState.getSecond();

                        if(enabledTransitionsOfState.contains(transitionLabelToAdd)){
                            result.addState(destinationState);
                            result.addTransition(originalState, transitionLabelToAdd, destinationState, MTS.TransitionType.REQUIRED);
                        }else{
                            if(!generalControllables.contains(transitionLabelToAdd) && !localAlphabet.contains(transitionLabelToAdd)){
                                Long errorState = Long.valueOf(-1);
                                result.addState(errorState);
                                result.addTransition(originalState, transitionLabelToAdd, errorState, MTS.TransitionType.REQUIRED);
                            }
                        }
                    }
                }
            }
            return result;

        }
        return null;
    }

    private void addSourcesOf(Long originalState, Long destinationState, MTSImpl<Long, String> result) {

        Set<Long> actualSources = sourcesOf.computeIfAbsent(destinationState, k -> new HashSet<>());
        actualSources.add(originalState);

        // add originalSources to destinationSources
        Set<Long> originalSources = sourcesOf.computeIfAbsent(originalState, k -> new HashSet<>());
        actualSources.addAll(originalSources);

        // update forward
        BinaryRelation<String, Long> destinationTransitions = result.getTransitions(destinationState, MTS.TransitionType.REQUIRED);


        for(Pair<String, Long> transition : destinationTransitions){
            if(!alreadyCheckedSource.contains(transition.getSecond())){
                alreadyCheckedSource.add(transition.getSecond());
                addSourcesOf(destinationState, transition.getSecond(), result);
            }
        }



    }

}