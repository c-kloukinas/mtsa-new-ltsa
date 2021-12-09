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
            DirectedControllerSynthesisNonBlocking.AbstractionMode mode) {

        Comparator<Compostate<State, Action>> compostateRanker = new DefaultCompostateRanker<>();
        this.dcs = dcs;

        //FIXME, this is only done here until it can be chosen from the FSP instead of hardcoded
        switch (mode){
            case Monotonic:
                abstraction = new MonotonicAbstraction<State, Action>(dcs);
                System.err.println("Heuristic mode: MA");
                break;
            case Ready:
                abstraction = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);
                compostateRanker = new ReadyAbstraction.CompostateRanker<>();
                System.err.println("Heuristic mode: RA");
                break;
            case BFS:
                abstraction = new BFSAbstraction<State, Action>();
                System.err.println("Heuristic mode: BFS");
                break;
            case Debugging:
                abstraction = new DebuggingAbstraction<State, Action>();
                System.err.println("Heuristic mode: Debugging");
                break;
        }

        open = new PriorityQueue<>(compostateRanker);
    }

    public Compostate<State,Action> getNextState() {
        Compostate<State,Action> compostate = open.remove();
        compostate.inOpen = false;
        return compostate;
    }

    public boolean openState(Compostate<State, Action> compostate) {
        boolean alreadyInOpen = open.add(compostate);
        compostate.inOpen = true;
        return alreadyInOpen;
    }

    public boolean nothingLeftToExplore() {
        return open.isEmpty();
    }

    /** Adds this state to the open queue (reopening it if was previously closed). */
    public boolean open(Compostate<State,Action> compostate) {
        boolean result = false;
        compostate.live = true;
        if (!compostate.inOpen) {
            if (!compostate.hasStatusChild(Status.NONE)) {
                result = openState(compostate);
            } else { // we are reopening a state, thus we reestablish it's exploredChildren instead
                for (Pair<HAction<State, Action>,Compostate<State, Action>> transition : compostate.getExploredChildren()) {
                    Compostate<State, Action> child = transition.getSecond();
                    if (!child.isLive() && child.status == Status.NONE && !child.fullyExplored()) // !isGoal(child)
                        result |= open(child);
                }
                if (!result || compostate.isControlled()){
                    result = openState(compostate);
                }
            }
        }
        return result;
    }

    public void expansionDone(Compostate<State, Action> compostate, HAction<State, Action> action, Compostate<State, Action> child) {
        if (!child.isLive() && child.isStatus(Status.NONE))
            notifyStateIsNone(child);
        if (compostate.isControlled() && !compostate.fullyExplored() && !dcs.isGoal(compostate) && !dcs.isError(compostate))
            open(compostate);
    }

    public void setInitialState(Compostate<State, Action> state) {
        if (state.marked)
            state.addTargets(state);
        abstraction.eval(state);
        open(state);
    }

    public void notifyStateIsNone(Compostate<State, Action> compostate) {
        if(!compostate.fullyExplored()){
            open(compostate);
        }
    }

    public Pair<Compostate<State,Action>, HAction<State,Action>> getNextAction() {
        Compostate<State,Action> compostate = getNextState();
        while(compostate.fullyExplored() || !compostate.isLive() || compostate.getStates() == null){
            compostate = getNextState();
        }
        return new Pair<>(compostate, compostate.nextRecommendation().getAction());
    }

    public void newState(Compostate<State, Action> state) {
        abstraction.eval(state);
    }

    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.live = false;
        state.clearRecommendations();
        state.unexploredTransitions.clear();
    }

    public void notifyExpandingState(Compostate<State, Action> compostate, HAction<State, Action> action, Compostate<State, Action> childCompostate) {
        childCompostate.setTargets(compostate.getTargets());
        if (childCompostate.marked)
            childCompostate.addTargets(childCompostate);
    }
}
