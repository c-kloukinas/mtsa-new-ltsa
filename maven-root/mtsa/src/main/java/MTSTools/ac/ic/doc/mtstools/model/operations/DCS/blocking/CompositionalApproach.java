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
import ltsa.control.util.ControllerUtils;
import ltsa.lts.*;
import ltsa.ui.StandardOutput;
import org.javatuples.Triplet;

import java.util.*;

public class CompositionalApproach<State, Action> {

    private final Map<Long, List<List<String>>> labelTraces = new HashMap<>();
    /** List of LTS that compose the environment. Note that the marked ltss are a prefix of the list! */
    private Set<Action> controllable;

    /** mapping path in composed plant where we have to insert minimised local strategy **/
    private HashMap<Vector<String>, Vector<String>> strategyByPath = new HashMap<>();
    private HashMap<Long, HashSet<Vector<String>>> ancestorsPathByState = new HashMap<>();
    private Map<Pair<Long, Long>, List<List<String>>> pathsMap;
    private HashMap<Long, Set<Long>> splitList;
    private HashMap<Long, Long> referenceStateToClass;

    public CompactState synthesize(CompositeState compositeState) throws Exception {

        ControllerGoal<String> goal = compositeState.goal;
        if (checkCorrectGoal(goal)) return null;

        Vector<CompactState> machines = compositeState.getMachines();
        Vector<Vector<String>> alphabetOfEachMachine = this.getAlphabetOfEachMachine(machines);


        while(machines.size()>=1){

            Pair<Vector<CompactState>, Pair<Vector<String>, Vector<String>>> machinesToCompose = this.getMachinesToCompose(machines, 2);
            machines.removeAll(machinesToCompose.getFirst());
            /** now we compose the selected machines **/
            CompositeState compState = getCompositeState(machinesToCompose);

            MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(compState.composition);

            findPaths(env);
            List<Pair<Set<Long>, Set<Long>>> partition = WSOE(env, machinesToCompose.getSecond(), goal.getControllableActions());

            env.removeUnreachableStates();
            // MTS<Long, String> envMinimized = this.minimiseWithLocalEvents(env, machinesToCompose.getSecond());

            //machines.add(MTSToAutomataConverter.getInstance().convert(envMinimized, "machineComposed", false));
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




        return null;
    }

    private List<Pair<Set<Long>, Set<Long>>> WSOE(MTS<Long, String> env, Pair<Vector<String>, Vector<String>> labels, Set<String> controllableActions) throws Exception {
        Vector<String> allLabels = labels.getFirst();
        Vector<String> localLabels = labels.getSecond();


        // HARCODE EXAMPLE PAPER
        localLabels.add("a");
        localLabels.add("b");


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
                    stablePartitionReached = SplitOn(env, partition, splitter.getSecond(), action, env.getActions(), controllableActions, localLabels);
                }
            }
            i--;
        }


        return partition;
    }

    private boolean SplitOn(MTS<Long, String> env, List<Pair<Set<Long>, Set<Long>>> partition, Set<Long> splitter, String action, Set<String> envActions, Set<String> controllableActions, Vector<String> localLabels) throws Exception {


        Set<String> uncontrollableActions = new HashSet<>(envActions);
        uncontrollableActions.removeAll(controllableActions);

        if(uncontrollableActions.contains(action)){
            for(Long end : splitter){
                // lines 3 to 5 algorithm2
                Set<Long> sources = getSourcesOf(end);
                for(Long source : sources){
                    Pair<Long, Long> sourceEndStates = new Pair<Long, Long>(source, end);
                    if(pathsMap.keySet().contains(sourceEndStates)){
                        List<List<String>> paths = pathsMap.get(sourceEndStates);
                        for(List<String> path : paths){ // want to check if path = t1 P_shared(action) t2 with t1, t2 "local uncontrollable" path.
                            boolean addSrc = checkUncontrollablePath(path, action, envActions, controllableActions, localLabels);
                            if(addSrc){
                                // line 4 of algorithm
                                // 4: move src to split list in [src]
                                Pair<Set<Long>, Set<Long>> equivalenceClassOfSrc = partition.get(Math.toIntExact(referenceStateToClass.get(source)));
                                equivalenceClassOfSrc.getFirst().add(source);
                            }
                        }
                    }
                }
            }
        }else{
            // lines 8 to 11
            for(Long end : splitter){
                BS(action, end, partition, localLabels, env);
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

        return partitionChangeHappens;

    }

    private boolean checkUncontrollablePath(List<String> path, String actionTaken, Set<String> envActions, Set<String> controllableActions, Vector<String> localLabels) throws Exception {

        if(path.isEmpty()) throw new Exception("Path cannot be empty");

        String firstAction = path.get(0);
        if(controllableActions.contains(firstAction)){
            return false;
        }

        boolean sharedActionAlreadyTaken = false;
        for(String action : path){
            if(action.equals(actionTaken)) sharedActionAlreadyTaken=true;
            if(!sharedActionAlreadyTaken && (controllableActions.contains(action) || !localLabels.contains(action))) return false;
            if(sharedActionAlreadyTaken && !action.equals(actionTaken)){
                if(controllableActions.contains(action) || !localLabels.contains(action)) return false;
            }
        }
        return true;
    }

    private Set<Long> getSourcesOf(Long end) {
        HashSet<Long> sources = new HashSet<Long>();
        for(Pair<Long, Long> pairStates : pathsMap.keySet()){
            if(pairStates.getSecond().equals(end)){
                if(!pathsMap.get(pairStates).isEmpty())  sources.add(pairStates.getFirst());
            }
        }
        return sources;
    }

    private void BS(String action, Long end, List<Pair<Set<Long>, Set<Long>>> partition, Vector<String> localLabels, MTS<Long, String> env) {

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
                Set<Long> sources = getSourcesOf(currentState);
                for(Long source : sources){

                    Pair<Long, Long> sourceCurrent = new Pair<>(source, currentState);
                    List<List<String>> paths = pathsMap.get(sourceCurrent);

                    boolean hasSpecialTransition = false;
                    String specialLabel = null;

                    for(List<String> path : paths){
                        if(path.size()==1 && localLabels.contains( path.get(0) )){
                            specialLabel = path.get(0);
                            hasSpecialTransition = true;
                        }
                    }

                    if(hasSpecialTransition){
                        Triplet<Long, Boolean, Long> addedTriple;
                        if(!controllable.contains(specialLabel)){
                            // line 11
                            addedTriple = new Triplet<Long, Boolean, Long>(source, false, startClass);
                        }else{
                            // line 13
                            addedTriple = new Triplet<Long, Boolean, Long>(source, false, referenceStateToClass.get(currentState));
                        }
                        queue.add(addedTriple);
                    }

                }




            }else{ // line 16 of algorithm

                // TODO LINE 17 TO 40
                Set<Long> sources = getSourcesOf(currentState);
                for(Long source : sources) {
                    BinaryRelation<String, Long> sourceTransitions = env.getTransitions(source, MTS.TransitionType.REQUIRED);

                    for(Pair<String, Long> sourceTransition : sourceTransitions){

                        String label = sourceTransition.getFirst();
                        Long dstState = sourceTransition.getSecond();

                        if(dstState.equals(currentState) && localLabels.contains(label)){
                            boolean controllable = true;



                        }
                    }


                }



            }



            

        }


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


        // populateAncestors(env);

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


    public Map<Pair<Long, Long>, List<List<String>>> findPaths(MTS<Long, String> env) {
        pathsMap = new HashMap<>();
        Set<Long> allStates = env.getStates();

        for (Long start : allStates) {
            for (Long end : allStates) {
                if (start != end) { // Avoid looping paths
                    Set<Long> visited = new HashSet<>();
                    List<String> currentTransitions = new ArrayList<>();
                    List<List<String>> finalTransitions = new ArrayList<>();
                    dfs(start, end, visited, currentTransitions, finalTransitions, env);
                    pathsMap.put(new Pair<Long, Long>(start, end), finalTransitions);
                }
            }
        }

        return pathsMap;
    }

    private void dfs(Long current, Long target, Set<Long> visited, List<String> currentTransitions, List<List<String>> finalTransitions, MTS<Long, String> env) {
        visited.add(current);
        if (current == target) {
            finalTransitions.add(new ArrayList(currentTransitions));
        } else {
            for(Pair<String, Long> transition : env.getTransitions(current, MTS.TransitionType.REQUIRED)){
                Long neighbor = transition.getSecond();
                String label = transition.getFirst();
                if (!visited.contains(neighbor)) {
                    currentTransitions.add(label);
                    dfs(neighbor, target, visited, currentTransitions, finalTransitions, env);
                    currentTransitions.remove(currentTransitions.size() - 1);
                }
            }
        }
        visited.remove(current);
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
