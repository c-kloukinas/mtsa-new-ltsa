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
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;

import java.io.IOException;
import java.util.*;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

public class LocalSynt {

    /**
     * @param composedSubSys
     * @param goal
     * @param localAlphabet
     * @param totalAlphabet
     * @param translatedControllableLabels
     * @param totalTranslator
     * @param output
     * @param statistics
     * @param spectraEngine
     * @param strixEngine
     * @return winning states of local synthesis
     * @throws CloneNotSupportedException
     */
    public static MTS<Long, String> localSynthesis(CompositeState composedSubSys,
                                                   ControllerGoal<String> goal,
                                                   Set<String> localAlphabet,
                                                   Set<String> totalAlphabet,
                                                   HashSet<String> translatedControllableLabels,
                                                   Vector<HashMap<String, String>> totalTranslator,
                                                   LTSOutput output, Statistics statistics, boolean spectraEngine, boolean strixEngine) throws CloneNotSupportedException {

        ControllerGoal<String> localGoal = (ControllerGoal<String>) goal.clone();
        projectGoal(localGoal, composedSubSys.composition, localAlphabet, totalAlphabet, translatedControllableLabels);

        if (localGoal.getFluents().isEmpty())
            return AutomataToMTSConverter.getInstance().convert(composedSubSys.composition);
        else
            return AutomataToMTSConverter.getInstance().convert(composedSubSys.composition);

//        assertFalse("Spectra and Strix engines cannot be set simultaneously.", spectraEngine && strixEngine);
//
//        composedSubSys.goal = localGoal;
//        try {
//            long spectraStartTime = System.currentTimeMillis();
//            TransitionSystemDispatcher.synthesiseWithAnotherEngine(composedSubSys, spectraEngine, strixEngine, output, statistics);
//            long spectraEndTime = System.currentTimeMillis();
//            if (spectraEngine) {
//                System.out.print("Spectra Controller Synt time: " + (spectraEndTime-spectraStartTime) + "ms" + "\n");
//            }
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
//
//
//        long mtsaStartTime = System.currentTimeMillis();
//        output.outln("Building winning states from Local Synthesis ..");
//        MTS<Long, String> winningStatesFromEnv = getWinningStatesFromEnv(composedSubSys, localGoal, translatedControllableLabels, localAlphabet, output);
//        long mtsaEndTime = System.currentTimeMillis();
//
//        if(spectraEngine || strixEngine)
//            statistics.registerTimeToReduce(mtsaEndTime-mtsaStartTime);
//
//        if (winningStatesFromEnv == null)
//            return null;
//
//        StringBuilder partialControllerName = new StringBuilder(" (");
//        for(CompactState machine : composedSubSys.getMachines()){
//            partialControllerName.append(machine.getName());
//            partialControllerName.append("||");
//        }
//        partialControllerName.append(")^C) ");
//
//        return winningStatesFromEnv;
    }


    /**
     * @param goal
     * @param machineToControl
     * @param localAlphabet
     * @param totalAlphabet
     * @param translatedControllableLabels
     */
    private static void projectGoal(ControllerGoal<String> goal,
                                    CompactState machineToControl,
                                    Set<String> localAlphabet,
                                    Set<String> totalAlphabet,
                                    HashSet<String> translatedControllableLabels) {


        Set<String> newControllableActions = new HashSet<String>();

        /**  I want to set new controllable actions **/
        // the new controllable actions will be also shared uncontrollable actions
        newControllableActions.addAll(translatedControllableLabels);

        Set<String> sharedAlphabet = new HashSet<>(totalAlphabet);
        sharedAlphabet.removeAll(localAlphabet);
        newControllableActions.addAll(sharedAlphabet);
        newControllableActions.retainAll(machineToControl.getAlphabetV());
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
                                Set<String> localAlphabet,
                                LTSOutput output) {

        CompactState c = compositeState.composition;

        MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(c);
        MTS<Long, String> plant = ControllerUtils.embedFluents(env, goal, output);

        /** result mtsimpl**/

        ControllerSynthesisFacade<Long, String, Integer> facade = new ControllerSynthesisFacade<>();
        goal.setPermissive(true);
        MTS<StrategyState<Long, Integer>, String> synthesised = facade.synthesiseController(plant, goal);


        Set<Long> winningStatesOfEnv = plant.getWinningStatesOfOriginalEnv();

        // Winning States of Env must be a subset of environment states
        assertTrue(env.getStates().containsAll(winningStatesOfEnv));

        // If all states are winning, we return Env.
        if(winningStatesOfEnv.size()==env.getStates().size())
            return env;

        // If winning states is a smaller subset, we have to remove losing states of Env.
        MTSImpl<Long, String> result = new MTSImpl<>(env.getInitialState());

        // adding winning states and original transitions to result
        result.addActions(env.getActions());
        Long newState = 0L;
        Map<Long, Long> oldToNewStates = new HashMap<Long, Long>();
        for(Long winningState : winningStatesOfEnv ) {
            if(!oldToNewStates.containsKey(winningState)) {
                oldToNewStates.put(winningState, newState);
                newState++;
            }
            result.addState(oldToNewStates.get(winningState));
            BinaryRelation<String, Long> transitionsFromWinningState = env.getTransitions(winningState, MTS.TransitionType.REQUIRED);
            for(Pair<String, Long> transition : transitionsFromWinningState){
                String label = transition.getFirst();
                Long dstState = transition.getSecond();
                if(winningStatesOfEnv.contains(dstState)){
                    if(!oldToNewStates.containsKey(dstState)){
                        oldToNewStates.put(dstState, newState);
                        newState++;
                    }
                    result.addState(oldToNewStates.get(dstState));
                    result.addRequired(oldToNewStates.get(winningState), label, oldToNewStates.get(dstState));
                }
            }
        }


        assertTrue("Result could not be bigger than original environment.",
                result.getNumberOfTransitions()<=env.getNumberOfTransitions() && result.getStates().size()<=env.getStates().size());

        return result;



        /*
        if(synthesised==null){
            return null;
        }else{
            MTSImpl<Long, String> result = new MTSImpl<>(env.getInitialState());
            // get both initial states
            Long initialLTS = env.getInitialState();
            StrategyState<Long, Integer> initialStrategy = synthesised.getInitialState();

            result.addActions(synthesised.getActions());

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
        }*/
    }

}
