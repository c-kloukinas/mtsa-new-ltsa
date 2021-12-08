package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.util.LinkedList;

public class BFSExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    private final DirectedControllerSynthesisNonBlocking<State,Action> dcs;

    LinkedList<Pair<Compostate<State, Action>, HAction<State, Action>>> explorationFrontier;

    BFSExplorationHeuristic(DirectedControllerSynthesisNonBlocking<State,Action> dcs) {
        this.dcs = dcs;
        this.explorationFrontier = new LinkedList<>();
    }

    public void setInitialState(Compostate<State, Action> initial) {
    }

    public boolean nothingLeftToExplore() {
        return explorationFrontier.isEmpty();
    }


    public void expansionDone(Compostate<State, Action> first, HAction<State, Action> second, Compostate<State, Action> child) {

    }


    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        Pair<Compostate<State, Action>, HAction<State, Action>> stateAction = explorationFrontier.pop();
        while (!stateAction.getFirst().isStatus(Status.NONE)) {
            stateAction = explorationFrontier.pop();
        }
        return stateAction;
    }

    public void addActionsToFrontier(Compostate<State, Action> state) {
        for (HAction<State, Action> action : state.unexploredTransitions)
            explorationFrontier.add(new Pair<>(state, action));
    }


    public void notifyExpandingState(Compostate<State, Action> compostate, HAction<State, Action> action, Compostate<State, Action> childCompostate) {

    }


    public void notifyStateIsNone(Compostate<State, Action> compostate) {

    }


    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {

    }


    public void newState(Compostate<State, Action> state) {
        addActionsToFrontier(state);
    }
}
