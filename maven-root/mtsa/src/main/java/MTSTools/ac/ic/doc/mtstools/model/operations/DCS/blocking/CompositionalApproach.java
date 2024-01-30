package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking;

import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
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
        Pair<Vector<CompactState>, Vector<String>> machinesToCompose = this.getMachinesToCompose(machines, 2);


        /** now we compose the selected machines **/
        CompositeState compState = new CompositeState();
        LTSOutput output = new EmptyLTSOuput();
        compState.setMachines(machinesToCompose.getFirst());
        compState.setComponentAlphabet(machinesToCompose.getSecond());
        compState.compose(output);

        MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(compState.composition);

        CompactState controller = TransitionSystemDispatcher.synthesise(compState, goal, output);


        //CompactState compactito = MTSToAutomataConverter.getInstance().convert(ltssToCompose.get(0), "prueba");


        return null;
    }

    private Vector<Vector<String>> getAlphabetOfEachMachine(Vector<CompactState> machines) {

        Vector<Vector<String>> alphabetOfEachMachine = new Vector<>();

        for(CompactState machine : machines){
            Vector<String> alphabetOfMachine = new Vector<>(List.of(machine.getAlphabet()));
            alphabetOfEachMachine.add(alphabetOfMachine);
        }

        return alphabetOfEachMachine;


    }


    private Pair<Vector<CompactState>, Vector<String>> getMachinesToCompose(Vector<CompactState> machines, int i) {

        /**TODO: heuristic to get machines combinations using alphabet **/
        Vector<CompactState> machinesToCompose = new Vector<>();
        Set<String> sharedAlphabet = new HashSet<>();

        Integer countMachines = 0;
        for(CompactState machine : machines){
            machinesToCompose.add(machine);
            sharedAlphabet.addAll(List.of(machine.getAlphabet()));
            countMachines++;
            if(countMachines.equals(i)) break;
        }
        Vector<String> sharedAlphabetV = new Vector<>(sharedAlphabet);
        Pair<Vector<CompactState>, Vector<String>> machinesToComposeWithAlphabet = new Pair<>(machinesToCompose, sharedAlphabetV);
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
