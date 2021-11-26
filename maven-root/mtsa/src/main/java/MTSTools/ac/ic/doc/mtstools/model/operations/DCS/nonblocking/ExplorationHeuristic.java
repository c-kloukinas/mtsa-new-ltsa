package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.*;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Queue;

public class ExplorationHeuristic<State, Action> {

    /** Queue of open states, the most promising state should be expanded first. */
    Queue<Compostate<State, Action>> open;

    /** Abstraction used to rank the transitions from a state. */
    Abstraction<State,Action> abstraction;

    DirectedControllerSynthesisNonBlocking<State,Action> dcs;

    public ExplorationHeuristic(
            DirectedControllerSynthesisNonBlocking<State,Action> dcs,
            DirectedControllerSynthesisNonBlocking.AbstractionMode mode) {
        Comparator<Compostate<State, Action>> compostateRanker = new DefaultCompostateRanker<>();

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
        return open.remove();
    }

    public boolean openState(Compostate<State, Action> compostate) {
        return open.add(compostate);
    }

    public boolean nothingLeftToExplore() {
        return open.isEmpty();
    }

    /** Adds this state to the open queue (reopening it if was previously closed). */
    public boolean open(Compostate<State,Action> compostate) {
        boolean result = false;
        compostate.live = true;
        if (!compostate.inOpen) {
            if (compostate.inOpen = !compostate.hasStatusChild(Status.NONE)) {
                result = openState(compostate);
            } else { // we are reopening a state, thus we reestablish it's exploredChildren instead
                for (Pair<HAction<State, Action>,Compostate<State, Action>> transition : compostate.getExploredChildren()) {
                    Compostate<State, Action> child = transition.getSecond();
                    if (!child.isLive() && child.status == Status.NONE && child.hasValidRecommendation()) // !isGoal(child)
                        result |= open(child);
                }
                if (compostate.inOpen = (!result || compostate.isControlled()))
                    result = openState(compostate);
            }
        }
        return result;
    }


    /** Closes this state to avoid further exploration. */
    public void close(Compostate<State,Action> compostate) {
        compostate.live = false;
    }
}
