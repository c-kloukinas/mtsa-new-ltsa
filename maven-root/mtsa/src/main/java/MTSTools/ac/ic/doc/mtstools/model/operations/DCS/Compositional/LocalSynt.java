package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.Compositional;

import MTSSynthesis.ar.dc.uba.model.condition.*;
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
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import java.util.*;
import java.util.stream.Collectors;

public class LocalSynt {

    /**
     *
     * @param composedSubSys
     * @param goal
     * @param localAlphabet
     * @param totalAlphabet
     * @param translatedControllableLabels
     * @param totalTranslator
     * @param output
     *
     * @return winning states of local synthesis
     *
     * @throws CloneNotSupportedException
     */
    public static CompactState localSynthesis(CompositeState composedSubSys,
                                        ControllerGoal<String> goal,
                                        Vector<String> localAlphabet,
                                        Vector<String> totalAlphabet,
                                        HashSet<String> translatedControllableLabels,
                                              Vector<HashMap<String, String>> totalTranslator,
                                        LTSOutput output) throws CloneNotSupportedException {

        ControllerGoal<String> localGoal = (ControllerGoal<String>) goal.clone();
        projectGoal(localGoal, composedSubSys.composition, localAlphabet, totalAlphabet, totalTranslator, translatedControllableLabels, output);

        if (localGoal.getFluents().isEmpty())
            return composedSubSys.composition;

        output.outln("Building winning states from Local Synthesis ..");
        MTS<Long, String> winningStatesFromEnv = getWinningStatesFromEnv(composedSubSys, localGoal, translatedControllableLabels, localAlphabet, output);

        if (winningStatesFromEnv == null)
            return null;

        return MTSToAutomataConverter.getInstance().convert(winningStatesFromEnv, "machineComposed", false);
    }


    /**
     * @param goal
     * @param machineToControl
     * @param localAlphabet
     * @param totalAlphabet
     * @param totalTranslator
     * @param translatedControllableLabels
     * @param output                       modify goal in this way:
     *                                     1) controllable labels will be previous controllable labels and shared alphabet
     *                                     2) liveness formula will be projected according existing initiating actions of each fluent
     */
    private static void projectGoal(ControllerGoal<String> goal,
                                    CompactState machineToControl,
                                    Vector<String> localAlphabet,
                                    Vector<String> totalAlphabet,
                                    Vector<HashMap<String, String>> totalTranslator, HashSet<String> translatedControllableLabels,
                                    LTSOutput output) {


        List<Formula> projectedGuarantees = new ArrayList<>();
        for(Formula guarantee : goal.getGuarantees()){
            Formula projectedFormula = projectFormula(guarantee, machineToControl, localAlphabet, totalAlphabet, totalTranslator, goal, output);
            projectedGuarantees.add(projectedFormula);
        }
        goal.setGuarantees(projectedGuarantees);

        Set<Fluent> projectedFluents = new HashSet<>();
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
        /**  I want to set new controllable actions **/
        totalAlphabet.retainAll(getLabelsOfActiveTransitions(AutomataToMTSConverter.getInstance().convert(machineToControl)));
        Set<String> sharedAlphabet = new HashSet<>(totalAlphabet);
        Set<String> uncontrollableLocalAlphabet = new HashSet<>(localAlphabet);
        uncontrollableLocalAlphabet.removeAll(translatedControllableLabels);
        sharedAlphabet.removeAll(uncontrollableLocalAlphabet);
        newControllableActions.addAll(sharedAlphabet);

        // translating controllable actions
        newControllableActions.retainAll(getLabelsOfActiveTransitions(AutomataToMTSConverter.getInstance().convert(machineToControl)));
        goal.setControllableActions(newControllableActions);

    }

    private static Set<String> getLabelsOfActiveTransitions(MTS<Long, String> env) {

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

    /**
     *
     * @param formula
     * @param machineToControl
     * @param localAlphabet
     * @param totalAlphabet
     * @param totalTranslator
     * @param goal
     * @param output
     * @return
     */
    private static Formula
        projectFormula(Formula formula, CompactState machineToControl,
                       Vector<String> localAlphabet,
                       Vector<String> totalAlphabet,
                       Vector<HashMap<String, String>> totalTranslator, ControllerGoal<String> goal, LTSOutput output) {

        if(formula.getClass().getSimpleName().equals("AndFormula")) {
            Formula leftFormula = projectFormula(((AndFormula) formula).getLeftFormula(), machineToControl, localAlphabet, totalAlphabet, totalTranslator, goal, output);
            Formula rightFormula = projectFormula(((AndFormula) formula).getRightFormula(), machineToControl, localAlphabet, totalAlphabet, totalTranslator, goal, output);
            return new AndFormula(leftFormula, rightFormula);
        }else{

            if(formula.getClass().getSimpleName().equals("FluentPropositionalVariable")) {
                Fluent atomicFluent = ((FluentPropositionalVariable) formula).getFluent();
                boolean fluentHasAction = true;

                Set<Symbol> fluentInitiatingActions = atomicFluent.getInitiatingActions();

                Set<String> fluentInitiatingActionsStr = Utils.symbolToString(fluentInitiatingActions);
                Set<String> translatedInitiatingActions = Utils.translateFromOriginalSet(fluentInitiatingActionsStr, totalTranslator);

                Set<String> machineAlphabet
                        = new HashSet<>(machineToControl.getAlphabetV());

                fluentHasAction = machineAlphabet.containsAll(translatedInitiatingActions);

                if(!fluentHasAction)
                    return Formula.TRUE_FORMULA;


                Set<String> fluentTerminatingActionsStr = Utils.symbolToString(atomicFluent.getTerminatingActions());
                Set<String> translatedTerminatingActions = Utils.translateFromOriginalSet(fluentTerminatingActionsStr, totalTranslator);
                // Filter the set to include only strings that start with "c_"
                Set<String> filteredStrings = totalAlphabet.stream()
                        .filter(s -> s.startsWith("c_"))
                        .collect(Collectors.toSet());
                translatedTerminatingActions.addAll(filteredStrings);

                return new FluentPropositionalVariable(new FluentImpl(((FluentPropositionalVariable) formula).getName(),
                        Utils.stringToSymbol(translatedInitiatingActions),
                        Utils.stringToSymbol(translatedTerminatingActions), false));

            }else{
                return Formula.TRUE_FORMULA;
            }

        }
    }

    /**
     *
     * @param compositeState
     * @param goal
     * @param generalControllables
     * @param localAlphabet
     * @param output
     * @return winning states with permissive transitions
     */
    public static MTS<Long, String>
        getWinningStatesFromEnv(CompositeState compositeState,
                                ControllerGoal<String> goal,
                                Set<String> generalControllables,
                                Vector<String> localAlphabet,
                                LTSOutput output) {

        CompactState c = compositeState.composition;

        MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(c);
        MTS<Long, String> plant = ControllerUtils.embedFluents(env, goal, output);

        /** result mtsimpl**/

        ControllerSynthesisFacade<Long, String, Integer> facade = new ControllerSynthesisFacade<>();
        goal.setPermissive(true);
        MTS<StrategyState<Long, Integer>, String> synthesised = facade.synthesiseController(plant, goal);

        if(synthesised==null){
            return null;
        }else{
            MTSImpl<Long, String> result = new MTSImpl<>(env.getInitialState());
            // get both initial states
            Long initialLTS = env.getInitialState();
            StrategyState<Long, Integer> initialStrategy = synthesised.getInitialState();

            Deque<Pair<StrategyState<Long, Integer>, Long>> toVisitStrategy = new ArrayDeque<>();
            toVisitStrategy.add(new Pair<>(initialStrategy, initialLTS));
            HashMap<Long, HashSet<String>> enabledLTSTransitions = new HashMap<>();

            Long actualLTSState = initialLTS;
            StrategyState<Long, Integer> actualStrategyState = initialStrategy;
            HashSet<Pair<StrategyState<Long, Integer>, Long>> visitedStrategyStates = new HashSet<>();

            // while keeps strategy states to visit
            while(!toVisitStrategy.isEmpty()){

                Pair<StrategyState<Long, Integer>, Long> toCheck = toVisitStrategy.remove();
                actualLTSState = toCheck.getSecond();
                actualStrategyState = toCheck.getFirst();

                BinaryRelation<String, StrategyState<Long, Integer>> actualStrategyTransitions
                        = synthesised.getTransitions(actualStrategyState, MTS.TransitionType.REQUIRED);

                for(Pair<String, StrategyState<Long, Integer>> strategyTransition : actualStrategyTransitions) {
                    enabledLTSTransitions
                            .computeIfAbsent(actualLTSState, k -> new HashSet<>())
                            .add(strategyTransition.getFirst());

                    Set<Long> dstLTSStates = env.getTransitions(actualLTSState, MTS.TransitionType.REQUIRED).getImage(strategyTransition.getFirst());

                    for(Long dstLTSState : dstLTSStates){
                        Pair<StrategyState<Long, Integer>, Long> toVisit = new Pair<>(strategyTransition.getSecond(), dstLTSState);
                        if(!visitedStrategyStates.contains(toVisit)){
                            toVisitStrategy.add(toVisit);
                            visitedStrategyStates.add(toVisit);
                        }
                    }

                }
                /* for(Pair<String, StrategyState<Long, Integer>> strategyTransition : actualStrategyTransitions){

                    HashSet<String> currentEnabledTransitions = enabledLTSTransitions.getOrDefault(actualLTSState, new HashSet<>());
                    currentEnabledTransitions.add(strategyTransition.getFirst());
                    enabledLTSTransitions.put(actualLTSState, currentEnabledTransitions);

                    if(!visitedStrategyStates.contains(strategyTransition.getSecond())){
                        BinaryRelation<String, Long> transitionsFromActualLTSState = env.getTransitions(actualLTSState, MTS.TransitionType.REQUIRED);
                        for(Long destStateLTS : transitionsFromActualLTSState.getImage(strategyTransition.getFirst())){
                            toVisitStrategy.add(new Pair<>(strategyTransition.getSecond(), destStateLTS));
                        }
                        visitedStrategyStates.add(strategyTransition.getSecond());
                    }
                } */
            }

            assertTrue(enabledLTSTransitions.containsKey(env.getInitialState()));

            // rebuild MTSImpl result with a reduced LTS
            for(Long originalState : env.getStates()){
                if(enabledLTSTransitions.containsKey(originalState)){
                    result.addState(originalState);
                    BinaryRelation<String, Long> transitionsFromOriginalState
                            = env.getTransitions(originalState, MTS.TransitionType.REQUIRED);
                    HashSet<String> enabledTransitionsOfState
                            = enabledLTSTransitions.get(originalState);

                    for(Pair<String, Long> transitionFromOriginalState : transitionsFromOriginalState){
                        String transitionLabelToAdd = transitionFromOriginalState.getFirst();
                        Long destinationState = transitionFromOriginalState.getSecond();

                        if(enabledTransitionsOfState.contains(transitionLabelToAdd)){
                            result.addState(destinationState);
                            result.addAction(transitionLabelToAdd);
                            result.addTransition(originalState, transitionLabelToAdd, destinationState, MTS.TransitionType.REQUIRED);
                        }else{
                            if(!generalControllables.contains(transitionLabelToAdd)){
                                Long errorState = (long) -1;
                                result.addState(errorState);
                                result.addAction(transitionLabelToAdd);
                                result.addTransition(originalState, transitionLabelToAdd, errorState, MTS.TransitionType.REQUIRED);
                            }
                        }
                    }
                }
            }
            return result;
        }
    }

}
