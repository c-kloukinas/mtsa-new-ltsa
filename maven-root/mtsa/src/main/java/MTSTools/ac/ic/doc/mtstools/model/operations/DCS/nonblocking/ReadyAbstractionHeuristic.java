package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.*;

import java.util.PriorityQueue;
import java.util.Queue;

import static java.util.Collections.emptyList;

public class ReadyAbstractionHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    Queue<Compostate<State, Action>> states;
    ReadyAbstraction<State, Action> abstraction;

    DirectedControllerSynthesisNonBlocking<State, Action> dcs;

    public ReadyAbstractionHeuristic(DirectedControllerSynthesisNonBlocking<State, Action> dcs) {
        this.dcs = dcs;
        this.abstraction = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);
        this.states = new PriorityQueue<>(new ReadyAbstraction.CompostateRanker<>());
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        Compostate<State, Action> state = states.remove();
        while (fullyExplored(state) || !state.isLive()) {
            state = states.remove();
        }
        Recommendation<State, Action> recommendation = state.nextRecommendation();

        // Re-queue state
        if (!fullyExplored(state) && state.isLive()) {
            addToQueue(state);
        }

        return new Pair<>(state, recommendation.getAction());
    }

    public boolean somethingLeftToExplore() {
        return !states.isEmpty();
    }

    public void setInitialState(Compostate<State, Action> state) {
        newState(state, null);
    }

    public void newState(Compostate<State, Action> state, Compostate<State, Action> parent) {
        if (parent != null) {
            state.setTargets(parent.getTargets());
        }
        if (state.marked)
            state.addTargets(state);
        abstraction.eval(state);
        addToQueue(state);
    }

    public void notifyExpandingState(Compostate<State, Action> parent, HAction<State, Action> action,
            Compostate<State, Action> state) {
        if (state.wasExpanded()) { // todo: understand this, i am copying the behavior of the code pre refactor
            state.setTargets(parent.getTargets());
            if (state.marked)
                state.addTargets(state);
        }
    }

    public void notifyStateIsNone(Compostate<State, Action> state) {
        // NO-OP
    }

    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.live = false;
        state.clearRecommendations();
        while (!states.isEmpty() &&
            (fullyExplored(states.peek()) || !states.peek().isLive())) {
            states.remove();
        }
    }

    public void expansionDone(Compostate<State, Action> state, HAction<State, Action> action,
            Compostate<State, Action> child) {
        // NO-OP
    }

    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<State, Action> action,
            Compostate<State, Action> child) {
        // NO-OP
    }

    public boolean fullyExplored(Compostate<State, Action> state) {
        return state.recommendations == null || state.recommendation == null;
    }

    public boolean hasUncontrollableUnexplored(Compostate<State, Action> state) {
        return state.recommendation != null && !state.recommendation.getAction().isControllable();
    }

    public void initialize(Compostate<State, Action> state) {
        state.live = false;
        // we assume the state is controlled until an uncontrollable recommendation is
        // obtained
        state.controlled = true;
        state.targets = emptyList();
    }

    private boolean addToQueue(Compostate<State, Action> state) {
        state.live = true;  
        return states.add(state);
    }
}
