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
        Compostate<State, Action> state = getNextState();
        while (fullyExplored(state) || !state.isLive()/* || state.getStates() == null */) {
            state = getNextState();
        }
        Recommendation<State, Action> recommendation = state.nextRecommendation();
        // System.out.println(recommendation.getEstimate());
        return new Pair<>(state, recommendation.getAction());
    }

    private Compostate<State, Action> getNextState() {
        Compostate<State, Action> state = states.remove();
        state.inOpen = false;
        return state;
    }

    public boolean somethingLeftToExplore() {
        return !states.isEmpty();
    }

    /**
     * Adds this state to the states queue (reopening it if was previously closed).
     */
    private boolean states(Compostate<State, Action> state) {
        // System.err.println("opening" + state);
        boolean result = false;
        state.live = true;
        if (!state.inOpen) {
            if (!state.hasStatusChild(Status.NONE)) {
                result = addToOpen(state);
            } else { // we are reopening a state, thus we reestablish it's exploredChildren instead
                for (Pair<HAction<State, Action>, Compostate<State, Action>> transition : state.getExploredChildren()) {
                    Compostate<State, Action> child = transition.getSecond();
                    if (!child.isLive() && child.isStatus(Status.NONE) && !fullyExplored(child)) // !isGoal(child)
                        result |= states(child);
                }
                if (!result || state.isControlled()) {
                    result = addToOpen(state);
                }
            }
        }
        return result;
    }

    private boolean addToOpen(Compostate<State, Action> state) {
        state.inOpen = true;
        return states.add(state);
    }

    public void setInitialState(Compostate<State, Action> state) {
        states(state);
        newState(state, null);
    }

    public void newState(Compostate<State, Action> state, Compostate<State, Action> parent) {
        if (parent != null) {
            state.setTargets(parent.getTargets());
        }
        if (state.marked)
            state.addTargets(state);
        abstraction.eval(state);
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
        if (!fullyExplored(state))
            states(state);
    }

    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.live = false;
        state.clearRecommendations();
    }

    public void expansionDone(Compostate<State, Action> state, HAction<State, Action> action,
            Compostate<State, Action> child) {
        if (state.isControlled() && state.isStatus(Status.NONE) && !fullyExplored(state)) {
            states(state);
        }
    }

    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<State, Action> action,
            Compostate<State, Action> child) {
        if (!child.isLive() && !fullyExplored(child)) {
            states(child);
        }
    }

    public boolean fullyExplored(Compostate<State, Action> state) {
        return state.recommendations == null || state.recommendation == null;
    }

    public boolean hasUncontrollableUnexplored(Compostate<State, Action> state) {
        return state.recommendation != null && !state.recommendation.getAction().isControllable();
    }

    public void initialize(Compostate<State, Action> state) {
        state.live = false;
        state.inOpen = false;
        state.controlled = true; // we assume the state is controlled until an uncontrollable recommendation is
                                 // obtained
        state.targets = emptyList();
    }
}
