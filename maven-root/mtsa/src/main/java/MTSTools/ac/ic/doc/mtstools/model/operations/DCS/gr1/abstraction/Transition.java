package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;

public class Transition<State, Action> {
    private Compostate<State, Action> state;
    private HAction<Action> action;
    private Compostate<State, Action> successor;

    public Transition(Compostate<State, Action> parent, HAction<Action> action, Compostate<State, Action> successor) {
        this.state = parent;
        this.action = action;
        this.successor = successor;
    }

    public Compostate<State, Action> getState() {
        return state;
    }

    public HAction<Action> getAction() {
        return action;
    }

    public Compostate<State, Action> getSuccessor() {
        return successor;
    }

    @Override
    public String toString() {
        return "Transition(" + state.toString() + " -- " + action.toString() + " --> " + successor.toString() + ")";
    }
}
