package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.*;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Queue;

public class OpenSetExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    /** Queue of open states, the most promising state should be expanded first. */
    Queue<Compostate<State, Action>> open;

    /** Abstraction used to rank the transitions from a state. */
    Abstraction<State,Action> abstraction;

    DirectedControllerSynthesisNonBlocking<State,Action> dcs;

    public OpenSetExplorationHeuristic(
            DirectedControllerSynthesisNonBlocking<State,Action> dcs,
            DirectedControllerSynthesisNonBlocking.HeuristicMode mode) {

        Comparator<Compostate<State, Action>> compostateRanker = new DefaultCompostateRanker<>();
        this.dcs = dcs;

        //FIXME, this is only done here until it can be chosen from the FSP instead of hardcoded
        switch (mode){
            case Monotonic:
                abstraction = new MonotonicAbstraction<>(dcs);
                System.err.println("Heuristic mode: MA");
                break;
            case Ready:
                abstraction = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);
                compostateRanker = new ReadyAbstraction.CompostateRanker<>();
                System.err.println("Heuristic mode: RA");
                break;
            case BFS:
                abstraction = new BFSAbstraction<>();
                System.err.println("Heuristic mode: BFS");
                break;
            case Debugging:
                abstraction = new DebuggingAbstraction<>();
                System.err.println("Heuristic mode: Debugging");
                break;
        }

        open = new PriorityQueue<>(compostateRanker);
    }

    public Pair<Compostate<State,Action>, HAction<State,Action>> getNextAction() {
        Compostate<State,Action> state = getNextState();
        while(state.fullyExplored() || !state.isLive()/* || state.getStates() == null*/){
            state = getNextState();
        }
        return new Pair<>(state, state.nextRecommendation().getAction());
    }

    public Compostate<State,Action> getNextState() {
        Compostate<State,Action> state = open.remove();
        state.inOpen = false;
        return state;
    }

    public boolean somethingLeftToExplore() {
        return !open.isEmpty();
    }

    /** Adds this state to the open queue (reopening it if was previously closed). */
    public boolean open(Compostate<State,Action> state) {
        boolean result = false;
        state.live = true;
        if (!state.inOpen) {
            if (!state.hasStatusChild(Status.NONE)) {
                result = addToOpen(state);
            } else { // we are reopening a state, thus we reestablish it's exploredChildren instead
                for (Pair<HAction<State, Action>,Compostate<State, Action>> transition : state.getExploredChildren()) {
                    Compostate<State, Action> child = transition.getSecond();
                    if (!child.isLive() && child.isStatus(Status.NONE) && child.recommendation != null) // !isGoal(child)
                        result |= open(child);
                }
                if (!result || state.isControlled()){
                    result = addToOpen(state);
                }
            }
        }
        return result;
    }

    public boolean addToOpen(Compostate<State, Action> state) {
        state.inOpen = true;
        return open.add(state);
    }

    public void expansionDone(Compostate<State, Action> state, HAction<State, Action> action, Compostate<State, Action> child) {
        if (!child.isLive() && child.isStatus(Status.NONE))
            notifyStateIsNone(child);
    }

    public void setInitialState(Compostate<State, Action> state) {
        if (state.marked)
            state.addTargets(state);
        newState(state);
        open(state);
    }

    public void notifyStateIsNone(Compostate<State, Action> state) {
        if(state.recommendation != null)
            open(state);
    }

    public void newState(Compostate<State, Action> state) {
        abstraction.eval(state);
    }

    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.live = false;
        state.clearRecommendations();
    }

    public void notifyExpandingState(Compostate<State, Action> compostate, HAction<State, Action> action, Compostate<State, Action> childCompostate) {
        childCompostate.setTargets(compostate.getTargets());
        if (childCompostate.marked)
            childCompostate.addTargets(childCompostate);
    }

}
