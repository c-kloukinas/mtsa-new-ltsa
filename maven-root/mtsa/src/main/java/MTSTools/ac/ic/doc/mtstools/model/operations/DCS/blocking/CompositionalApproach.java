package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking;

import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.EmptyLTSOuput;
import ltsa.lts.LTSOutput;

import java.util.*;

public class CompositionalApproach<State, Action> {

    /** List of LTS that compose the environment. Note that the marked ltss are a prefix of the list! */
    private Set<Action> controllable;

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
            CompositeState compState = new CompositeState();
            LTSOutput output = new EmptyLTSOuput();
            compState.setMachines(machinesToCompose.getFirst());
            compState.setComponentAlphabet(machinesToCompose.getSecond().getFirst());
            compState.compose(output);

            MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(compState.composition);

            MTS<Long, String> envMinimized = this.minimiseWithLocalEvents(env, machinesToCompose.getSecond());

            machines.add(MTSToAutomataConverter.getInstance().convert(envMinimized, "machineComposed", false));
        }





        //CompactState compactito = MTSToAutomataConverter.getInstance().convert(ltssToCompose.get(0), "prueba");


        return null;
    }

    private MTS<Long, String> minimiseWithLocalEvents(MTS<Long, String> env, Pair<Vector<String>, Vector<String>> labels) {

        Vector<String> allLabels = labels.getFirst();
        Vector<String> localLabels = labels.getSecond();

        Set<Long> visitedStates = new HashSet<>();
        Deque<Long> statesToVisit = new ArrayDeque<>(Collections.singleton(env.getInitialState()));


        while(statesToVisit.size()>0){

            Long stateToCheck = statesToVisit.pop();
            BinaryRelation<String, Long> transitionsFromState = env.getTransitions(stateToCheck, MTS.TransitionType.REQUIRED);

            for(Pair<String, Long> transitionFromState : transitionsFromState){

                String label = transitionFromState.getFirst();
                Long stateTo = transitionFromState.getSecond();

                if(!visitedStates.contains(stateTo)) statesToVisit.add(stateTo);
                /** if label is local it should be reduced **/
                if(localLabels.contains(label) && !visitedStates.contains(stateTo)){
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
                            env.addTransition(stateToCheck, outTransition.getFirst(), outTransition.getSecond(), MTS.TransitionType.REQUIRED);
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
