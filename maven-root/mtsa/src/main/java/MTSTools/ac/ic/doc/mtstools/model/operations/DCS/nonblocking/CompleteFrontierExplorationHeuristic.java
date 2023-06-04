package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.*;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Queue;

import static java.util.Collections.emptyList;

public class CompleteFrontierExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    Queue<Compostate<State, Action>> frontier;
    /** Abstraction used to rank the transitions from a state. */
    Abstraction<State,Action> abstraction;

    DirectedControllerSynthesisNonBlocking<State,Action> dcs;

    public CompleteFrontierExplorationHeuristic(
            DirectedControllerSynthesisNonBlocking<State,Action> dcs,
            DirectedControllerSynthesisNonBlocking.HeuristicMode mode) {

        Comparator<Compostate<State, Action>> compostateRanker = new DefaultCompostateRanker<>();
        this.dcs = dcs;

        switch (mode){
            case Monotonic:
                abstraction = new MonotonicAbstraction<>(dcs);
                break;
            case Ready:
                abstraction = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);
                compostateRanker = new ReadyAbstraction.CompostateRanker<>();
                break;
            case BFS:
                abstraction = new BFSAbstraction<>();
                break;
            case Debugging:
                abstraction = new DebuggingAbstraction<>();
                break;
        }

        frontier = new PriorityQueue<>(compostateRanker);
    }

    public Pair<Compostate<State,Action>, HAction<State,Action>> getNextAction() {

        Compostate<State,Action> state = getNextState();
        Recommendation<State, Action> recommendation = state.nextRecommendation();
        return new Pair<>(state, recommendation.getAction());
    }

    public Compostate<State,Action> getNextState() {
        removeNotLive();
        Compostate<State,Action> state = frontier.remove();
        state.inOpen = false;
        return state;
    }

    private void removeNotLive() {
        while (!frontier.isEmpty() && (
            !frontier.peek().isStatus(Status.NONE) ||
            fullyExplored(frontier.peek()) ||
            !frontier.peek().isLive()
        )) {
            frontier.remove();
        }
    }
    private void maybeAddToFrontier(Compostate<State, Action> state) {
        if (state.isStatus(Status.NONE) && !fullyExplored(state) && !state.inOpen) {
            state.inOpen = true;
            state.live = true;
            this.frontier.add(state);
        }
    }

    public boolean somethingLeftToExplore() {
        removeNotLive();
        return !frontier.isEmpty();
    }

    public void setInitialState(Compostate<State, Action> state) {
        newState(state, null);
        maybeAddToFrontier(state);
    }

    public void newState(Compostate<State, Action> state, Compostate<State, Action> parent) {
        if(parent != null){
            state.setTargets(parent.getTargets());
        }
        if (state.marked)
            state.addTargets(state);

        abstraction.eval(state);
    }

    public void notifyExpandingState(Compostate<State, Action> parent, HAction<State, Action> action, Compostate<State, Action> state) {
        if(state.wasExpanded()){ // todo: understand this, i am copying the behavior of the code pre refactor
            state.setTargets(parent.getTargets());
            if (state.marked)
                state.addTargets(state);
        }
    }



    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.live = false;
        state.clearRecommendations();
    }

    public void expansionDone(Compostate<State, Action> state, HAction<State, Action> action, Compostate<State, Action> child) {
        maybeAddToFrontier(state);
        maybeAddToFrontier(child);
    }
    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<State, Action> action, Compostate<State, Action> child) {
    }
    public void notifyStateIsNone(Compostate<State, Action> state) {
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
        state.controlled = true; // we assume the state is controlled until an uncontrollable recommendation is obtained
        state.targets = emptyList();
    }
}
