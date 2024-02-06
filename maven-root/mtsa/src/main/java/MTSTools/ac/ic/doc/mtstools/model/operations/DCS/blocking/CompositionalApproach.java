package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.ControllerSynthesisFacade;
import MTSSynthesis.controller.gr.StrategyState;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.EmptyLTSOuput;
import ltsa.lts.LTSOutput;
import ltsa.ui.StandardOutput;

import java.util.*;

public class CompositionalApproach<State, Action> {

    private final Map<Long, List<List<String>>> labelTraces = new HashMap<>();
    /** List of LTS that compose the environment. Note that the marked ltss are a prefix of the list! */
    private Set<Action> controllable;

    /** mapping path in composed plant where we have to insert minimised local strategy **/
    private HashMap<Vector<String>, Vector<String>> strategyByPath = new HashMap<>();
    private HashMap<Long, HashSet<Vector<String>>> ancestorsPathByState = new HashMap<>();

    public CompactState synthesize(CompositeState compositeState)
    {

        ControllerGoal<String> goal = compositeState.goal;
        if (checkCorrectGoal(goal)) return null;

        Vector<CompactState> machines = compositeState.getMachines();
        Vector<Vector<String>> alphabetOfEachMachine = this.getAlphabetOfEachMachine(machines);


        while(machines.size()>1){

            Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> machinesToCompose = this.getMachinesToCompose(machines, 2);
            machines.removeAll(machinesToCompose.getFirst());
            /** now we compose the selected machines **/
            CompositeState compState = getCompositeState(machinesToCompose);

            MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(compState.composition);

            MTS<Long, String> envMinimized = this.minimiseWithLocalEvents(env, machinesToCompose.getSecond());

            machines.add(MTSToAutomataConverter.getInstance().convert(envMinimized, "machineComposed", false));
        }


        /** synthesise final composed plant **/
        if(machines.size()!=1) throw new RuntimeException("Machines vector should have only one element.");
        CompactState machineToControl = machines.get(0);

        //TODO: Goal formula projection
        ControllerGoal<String> projectedGoal = projectGoal(goal, machineToControl);

        MTS<StrategyState<Long, Integer>, String> synthesised = null;
        MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(machineToControl);
        LTSOutput ltsOutput = new StandardOutput();
        MTS<Long, String> plant = ControllerUtils.embedFluents(env, goal, ltsOutput);
        ControllerSynthesisFacade<Long, String, Integer> facade = new ControllerSynthesisFacade<>();
        synthesised = facade.synthesiseController(plant, goal);



        /** add saved strategy **/
        addLocalStrategy(synthesised);


        return null;
    }

    private void addLocalStrategy(MTS<StrategyState<Long, Integer>, String> synthesised) {




    }

    private ControllerGoal<String> projectGoal(ControllerGoal<String> goal, CompactState machineToControl) {

        /** using only one fluent in a single Formula **/
        /** TODO: extend this function **/

        Vector<String> machineAlphabet = machineToControl.getAlphabetV();
        Set<Fluent> goalFluents = goal.getFluents();
        Set<Fluent> projectedFluents = new HashSet<>();
        boolean fluentHasInitiatingAction = false;

        for(Fluent goalFluent : goalFluents){
            Set<Symbol> fluentInitiatingActions = goalFluent.getInitiatingActions();

            for(Symbol fluentInitiatingAction : fluentInitiatingActions){
                if(machineAlphabet.contains(fluentInitiatingAction.toString()))
                    fluentHasInitiatingAction=true;
            }
        }

        if(!fluentHasInitiatingAction) return null;

        return goal;
    }

    private static CompositeState getCompositeState(Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> machinesToCompose) {
        CompositeState compState = new CompositeState();
        LTSOutput output = new EmptyLTSOuput();
        compState.setMachines(machinesToCompose.getFirst());
        compState.setComponentAlphabet(machinesToCompose.getSecond().getFirst());
        compState.compose(output);
        return compState;
    }

    private MTS<Long, String> minimiseWithLocalEvents(MTS<Long, String> env, Pair<Vector<String>, Vector<String>> labels) {

        Vector<String> allLabels = labels.getFirst();
        Vector<String> localLabels = labels.getSecond();

        Set<Long> visitedStates = new HashSet<>();
        Deque<Long> statesToVisit = new ArrayDeque<>(Collections.singleton(env.getInitialState()));


        populateAncestors(env, visitedStates, statesToVisit);

        statesToVisit = new ArrayDeque<>(env.getStates());
        while(statesToVisit.size()>0){

            Long stateToCheck = statesToVisit.pop();
            BinaryRelation<String, Long> transitionsFromState = env.getTransitions(stateToCheck, MTS.TransitionType.REQUIRED);

            for(Pair<String, Long> transitionFromState : transitionsFromState){

                String label = transitionFromState.getFirst();
                Long stateTo = transitionFromState.getSecond();

                //if(!visitedStates.contains(stateTo)) statesToVisit.add(stateTo);
                /** if label is local it should be reduced **/
                if(localLabels.contains(label)){
                    Set<String> labelsGoingToStateTo = new HashSet<>();
                    boolean allTransitionsLocal = true;
                    for(Pair<String, Long> anotherTransitionFromState : transitionsFromState) {
                        if(anotherTransitionFromState.getSecond().equals(stateTo)){
                            labelsGoingToStateTo.add(anotherTransitionFromState.getFirst());
                        }
                    }
                    boolean anotherSharedTransitionGoesToStateTo = !localLabels.containsAll(labelsGoingToStateTo);

                    // if allTransitionsLocal is false means that label is a local transition to stateTo but there is another shared transition to same state
                    if(!anotherSharedTransitionGoesToStateTo){
                        // we have to minimise transition (stateToCheck, label, stateTo).

                        BinaryRelation<String, Long> outgoingTransitions = env.getTransitions(stateTo, MTS.TransitionType.REQUIRED);
                        // reconnect transitions

                        for(Pair<String, Long> outTransition : outgoingTransitions){

                            // consider self-loop?
                            //if(!stateToCheck.equals(outTransition.getSecond())){
                                env.addTransition(stateToCheck, outTransition.getFirst(), outTransition.getSecond(), MTS.TransitionType.REQUIRED);
                            //}

                        }
                        for(String labelToMinimise : labelsGoingToStateTo){
                            env.removeRequired(stateToCheck, labelToMinimise, stateTo);
                        }
                    }
                    visitedStates.add(stateToCheck);
                }
            }
        }
        env.removeUnreachableStates();
        return env;
    }

    private void dfs(Long currentState, List<String> currentTrace, List<List<String>> allTraces, Set<Long> visited, MTS<Long, String> env) {
        visited.add(currentState);
        for (Pair<String,Long> transition : env.getTransitions(currentState, MTS.TransitionType.REQUIRED)) {
            Long nextState = transition.getSecond();
            String label = transition.getFirst();
            allTraces = labelTraces.get(nextState);

            List<String> newTrace = new ArrayList<>(currentTrace);
            newTrace.add(label);
            allTraces.add(newTrace);

            if (!visited.contains(nextState)) {
                dfs(nextState, newTrace, labelTraces.get(nextState), visited, env);
            }
        }

        visited.remove(currentState); // Backtrack to explore other paths
    }

    private Map<Long, List<List<String>>> populateAncestors(MTS<Long, String> env, Set<Long> visitedStates, Deque<Long> statesToVisit) {

        Set<Long> visited = new HashSet<>();
        for (Long initialState : env.getStates()) {
            labelTraces.put(initialState, new ArrayList<>());
        }
        Long initialState = env.getInitialState();
        dfs(initialState, new ArrayList<>(), labelTraces.get(initialState), visited, env);

        return labelTraces;

        /* while(statesToVisit.size()>0) {

            Long stateToCheck = statesToVisit.pop();
            BinaryRelation<String, Long> transitionsFromState = env.getTransitions(stateToCheck, MTS.TransitionType.REQUIRED);
            Map<Long, BinaryRelation<String, Long>> transitions = env.getTransitions(MTS.TransitionType.REQUIRED);

            for (Pair<String, Long> transitionFromState : transitionsFromState) {

                String label = transitionFromState.getFirst();
                Long stateTo = transitionFromState.getSecond();

                if(!visitedStates.contains(stateToCheck)){
                    visitedStates.add(stateToCheck);
                }
                if(!visitedStates.contains(stateTo)){
                    //statesToVisit.add(stateTo);
                }



                if (!ancestorsPathByState.containsKey(stateToCheck))
                    ancestorsPathByState.put(stateToCheck, new HashSet<>());

                HashSet<Vector<String>> ancestorsOfStateFrom = ancestorsPathByState.get(stateToCheck);
                if (ancestorsPathByState.containsKey(stateTo)) {
                    HashSet<Vector<String>> ancestorsOfStateTo = ancestorsPathByState.get(stateTo);

                    Set<Vector<String>> removeOldAncestors = new HashSet<>();
                    for (Vector<String> ancestorsPath : ancestorsOfStateFrom) {
                        Vector<String> newAncestorOfStateTo = new Vector<>(ancestorsPath);
                        newAncestorOfStateTo.add(label);
                        ancestorsOfStateTo.add(newAncestorOfStateTo);
                        // removeOldAncestors.add(ancestorsPath);
                    }
                    ancestorsPathByState.put(stateTo, ancestorsOfStateTo);

                    // ancestorsOfStateFrom.removeAll(removeOldAncestors);
                } else {
                    // stateTo has not ancestor list yet
                    HashSet<Vector<String>> ancestorsOfStateTo = new HashSet<>();
                    if(ancestorsOfStateFrom.size()>0){
                        for (Vector<String> ancestorsPath : ancestorsOfStateFrom) {
                            Vector<String> newAncestorOfStateTo = new Vector<>(ancestorsPath);
                            newAncestorOfStateTo.add(label);
                            ancestorsOfStateTo.add(newAncestorOfStateTo);
                        }
                    }else{
                        Vector<String> newAncestorOfStateTo = new Vector<>(Collections.singleton(label));
                        ancestorsOfStateTo.add(newAncestorOfStateTo);
                    }
                    ancestorsPathByState.put(stateTo, ancestorsOfStateTo);

                }
            }
        } */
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
    private Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> getMachinesToCompose(Vector<CompactState> machines, int i) {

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



}
