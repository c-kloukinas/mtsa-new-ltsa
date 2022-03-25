package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import java.util.Comparator;
import java.util.PriorityQueue;
import java.util.Queue;

public class LexicographicExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {
    Queue<Pair<Compostate<State, Action>, HAction<Action>>> explorationFrontier;

    public static class LexicographicCompostateRanker<State, Action> implements Comparator<Pair<Compostate<State, Action>, HAction<Action>>> {
        @Override
        public int compare(Pair<Compostate<State, Action>, HAction<Action>> o1, Pair<Compostate<State, Action>, HAction<Action>> o2) {
            return o1.getSecond().getAction().toString().compareTo(o2.getSecond().getAction().toString());
        }
    }

    public LexicographicExplorationHeuristic() {
        this.explorationFrontier = new PriorityQueue<Pair<Compostate<State, Action>, HAction<Action>>>(new LexicographicCompostateRanker<>());
    }

    public void setInitialState(Compostate<State, Action> initial) {
    }

    public boolean somethingLeftToExplore() {
        return !explorationFrontier.isEmpty();
    }

    public void expansionDone(Compostate<State, Action> first, HAction<Action> second, Compostate<State, Action> child) {
    }

    public Pair<Compostate<State, Action>, HAction<Action>> getNextAction() {
        Pair<Compostate<State, Action>, HAction<Action>> stateAction = explorationFrontier.remove();
        while (!stateAction.getFirst().isStatus(Status.NONE)) {
            stateAction = explorationFrontier.remove();
        }
        stateAction.getFirst().unexploredTransitions--;
        if(!stateAction.getSecond().isControllable())
            stateAction.getFirst().uncontrollableUnexploredTransitions--;
        return stateAction;
    }

    public void addActionsToFrontier(Compostate<State, Action> state) {
        for (HAction<Action> action : state.transitions)
            explorationFrontier.add(new Pair<>(state, action));
    }

    public void notifyExpandingState(Compostate<State, Action> state, HAction<Action> action, Compostate<State, Action> child) {
    }

    public void notifyStateIsNone(Compostate<State, Action> state) {
    }

    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
    }

    public void newState(Compostate<State, Action> state, Compostate<State, Action> parent) {
        addActionsToFrontier(state);
    }

    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<Action> action, Compostate<State, Action> child) {
    }

    public boolean fullyExplored(Compostate<State, Action> state) {
        return state.unexploredTransitions == 0;
    }

    public boolean hasUncontrollableUnexplored(Compostate<State, Action> state) {
        return state.uncontrollableUnexploredTransitions > 0;
    }

    public void initialize(Compostate<State, Action> state) {
        state.unexploredTransitions = state.transitions.size();

        state.uncontrollableUnexploredTransitions = 0;
        for(HAction<Action> action : state.transitions)
            if(!action.isControllable()) state.uncontrollableUnexploredTransitions ++;
        state.uncontrollableTransitions = state.uncontrollableUnexploredTransitions;
    }
}
