package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.util.Scanner;

public class InteractiveExplorationHeuristic<State, Action> extends FrontierListExplorationHeuristic<State, Action> {

    private final DirectedControllerSynthesisNonBlocking<State,Action> dcs;
    private final Scanner scanner;

    InteractiveExplorationHeuristic(DirectedControllerSynthesisNonBlocking<State,Action> dcs) {
        super();
        this.dcs = dcs;
        this.scanner = new Scanner(System.in);
    }

    public void expansionDone(Compostate<State, Action> first, HAction<State, Action> second, Compostate<State, Action> child) {
        if(dcs.isFinished()){
            System.out.println("done");
        } else {
            System.out.println("continue");
        }
    }


    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        explorationFrontier.removeIf(stateAction -> !stateAction.getFirst().isStatus(Status.NONE));

        System.out.println(explorationFrontier.size());
        for(Pair<Compostate<State, Action>, HAction<State, Action>> stateAction : explorationFrontier){
            printFeatures(stateAction);
        }

        Pair<Compostate<State, Action>, HAction<State, Action>> stateAction = explorationFrontier.remove(Integer.parseInt(scanner.nextLine()));

        stateAction.getFirst().unexploredTransitions--;
        if(!stateAction.getSecond().isControllable())
            stateAction.getFirst().uncontrollableUnexploredTransitions--;

        return stateAction;
    }

    private void printFeatures(Pair<Compostate<State, Action>, HAction<State, Action>> stateAction){
        Compostate<State, Action> state = stateAction.getFirst();
        HAction<State, Action> action = stateAction.getSecond();

        System.out.println(action.isControllable() ? 1 : 0);
        Compostate<State, Action> child = dcs.compostates.get(dcs.getChildStates(state, action));
        System.out.println((child == null) ? 1 : 0);
        if(child != null){
            System.out.println(child.isStatus(Status.GOAL) ? 1 : -1);
            System.out.println(child.isStatus(Status.ERROR) ? 1 : -1);
            System.out.println(child.isStatus(Status.NONE) ? 1 : -1);
            System.out.println(child.marked ? 1 : -1);
            System.out.println(child.getTransitions().size());
            if(child.getTransitions().size() > 0){
                System.out.println(child.uncontrollableTransitions / child.getTransitions().size());
                System.out.println(child.unexploredTransitions / child.getTransitions().size());
            } else {
                System.out.println(0);
                System.out.println(0);
            }
        } else {
            System.out.println(0);
            System.out.println(0);
            System.out.println(0);
            System.out.println(0);
            System.out.println(0); // si no está explorado, asumimos 0 transiciones
            System.out.println(1); // asumimos todas no controlables
            System.out.println(1); // todas no exploradas
        }
        System.out.println(state.unexploredTransitions / state.getTransitions().size());
    }
}
