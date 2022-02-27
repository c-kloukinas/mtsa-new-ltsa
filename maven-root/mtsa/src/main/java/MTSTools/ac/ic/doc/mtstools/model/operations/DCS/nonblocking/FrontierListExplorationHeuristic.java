package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;

/** Exploration heuristic with minimal behavior */
public class FrontierListExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    public DirectedControllerSynthesisNonBlocking<State,Action> dcs;
    ArrayList<Pair<Compostate<State, Action>, HAction<State, Action>>> explorationFrontier;

    public FrontierListExplorationHeuristic(DirectedControllerSynthesisNonBlocking<State, Action> dcs) {
        this.explorationFrontier = new ArrayList<>();
        this.dcs = dcs;
    }

    public FrontierListExplorationHeuristic() {}

    public void setInitialState(Compostate<State, Action> initial) {
    }

    public boolean somethingLeftToExplore() {
        return !explorationFrontier.isEmpty();
    }


    public void expansionDone(Compostate<State, Action> first, HAction<State, Action> second, Compostate<State, Action> child) {
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        Pair<Compostate<State, Action>, HAction<State, Action>> stateAction = removeFromFrontier(explorationFrontier.size()-1);

        while (!stateAction.getFirst().isStatus(Status.NONE)) {
            stateAction = removeFromFrontier(explorationFrontier.size()-1);
        }
        return stateAction;
    }

    public void updateUnexploredTransitions(Compostate<State, Action> state, HAction<State, Action> action) {
        state.unexploredTransitions--;
        if(!action.isControllable())
            state.uncontrollableUnexploredTransitions--;
    }

    public void addActionsToFrontier(Compostate<State, Action> state) {
        for (HAction<State, Action> action : state.transitions)
            if(state.isStatus(Status.NONE)) explorationFrontier.add(new Pair<>(state, action));
    }


    public void notifyExpandingState(Compostate<State, Action> state, HAction<State, Action> action, Compostate<State, Action> child) {

    }


    public void notifyStateIsNone(Compostate<State, Action> state) {

    }


    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.uncontrollableUnexploredTransitions = 0;
        state.unexploredTransitions = 0;
    }

    public void newState(Compostate<State, Action> state) {
        addActionsToFrontier(state);
    }

    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<State, Action> action, Compostate<State, Action> child) {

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
        for(HAction<State,Action> action : state.transitions)
            if(!action.isControllable()) state.uncontrollableUnexploredTransitions ++;

        state.uncontrollableTransitions = state.uncontrollableUnexploredTransitions;
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> removeFromFrontier(int idx) {
        // removing last element is more efficient

        Pair<Compostate<State, Action>, HAction<State, Action>> stateAction = efficientRemove(idx);

        if(stateAction.getFirst().isStatus(Status.NONE))
            this.updateUnexploredTransitions(stateAction.getFirst(), stateAction.getSecond());

        assert stateAction.getFirst().unexploredTransitions >= 0;
        return stateAction;
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> efficientRemove(int idx) {
        Pair<Compostate<State, Action>, HAction<State, Action>> stateAction = explorationFrontier.get(idx);
        explorationFrontier.set(idx, explorationFrontier.get(explorationFrontier.size()-1));
        explorationFrontier.remove(explorationFrontier.size()-1);
        return stateAction;
    }
}
