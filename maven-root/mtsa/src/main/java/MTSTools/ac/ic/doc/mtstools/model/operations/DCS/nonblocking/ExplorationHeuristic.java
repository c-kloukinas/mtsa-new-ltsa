package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.*;

import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Queue;

public class ExplorationHeuristic<State, Action> {
    Queue<Compostate<State, Action>> open;
    Abstraction<State,Action> abstraction;
    DirectedControllerSynthesisNonBlocking<State,Action> dcs;

    public ExplorationHeuristic(DirectedControllerSynthesisNonBlocking dcs, DirectedControllerSynthesisNonBlocking.AbstractionMode mode) {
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
}
