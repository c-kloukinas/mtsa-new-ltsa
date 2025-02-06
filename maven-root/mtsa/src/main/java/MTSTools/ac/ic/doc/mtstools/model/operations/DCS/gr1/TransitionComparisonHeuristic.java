package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.*;

import java.util.*;

public class TransitionComparisonHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {
    private final DirectedControllerSynthesisGR1<State, Action> dcs;
    private MLPairwiseModelAbstraction<State, Action> model;

    private ArrayList<Compostate<State, Action>> statesToExplore = new ArrayList<>();

    private Set<Compostate<State, Action>> evaluatedStates = new HashSet<>();
    private Set<Compostate<State, Action>> notEvaluatedStates = new HashSet<>();
    // evaluatedStates + notEvaluatedStates = all states
    // evaluatedStates = states that have been expanded, their transitions are in the list
    // notEvaluatedStates = states that have been created but not expanded yet
    private Boolean openingAState = false;

    public TransitionComparisonHeuristic(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        this.dcs = dcs;
        model = new MLPairwiseModelAbstraction<>(dcs, modelPath);
    }

    @Override
    public void setInitialState(Compostate<State, Action> initial) {
        // initial state is created with newState, nothing to do here
    }

    private void addStateToExplore(Compostate<State, Action> state) {
        // compare this state's best transition with the other states to explore and insert it in the right place
        int i = 0;
        boolean positionFound = false;
        while (i < statesToExplore.size() && !positionFound) {

            Compostate<State, Action> otherState = statesToExplore.get(i);

            if (model.compare(state.getBestTransition(), otherState.getBestTransition()) == 1) {
                statesToExplore.add(i, state);
                positionFound = true;
            }
            i++;
        }
    }

    @Override
    public boolean somethingLeftToExplore() {
        // remove all transitions that come from states that are not NONE
        while (!transitions.isEmpty() && !transitions.get(0).getState().isStatus(Status.NONE)) {
            transitions.remove(0);
        }
        return !transitions.isEmpty();
    }

    @Override
    public void expansionDone(Compostate<State, Action> state, HAction<Action> action, Compostate<State, Action> child) {
        if (child.isStatus(Status.NONE)) {
            notifyStateIsNone(child);
        }
    }

    @Override
    public Pair<Compostate<State, Action>, HAction<Action>> getNextStep() {
        Compostate<State, Action> state = statesToExplore.remove(0);
        // advance the recommendations of the state
        Recommendation<Action> recommendation = state.nextRecommendation();
        return new Pair<>(state, recommendation.getAction());
    }

    @Override
    public void notifyStateIsNone(Compostate<State, Action> state) {
        // if it's in notEvaluatedStates, we need to expand its transitions
        if (notEvaluatedStates.contains(state)) {
            notEvaluatedStates.remove(state);
            expandStateTransitions(state);
            evaluatedStates.add(state);
        } else {
            // if it's in evaluatedStates, we need to add it to the list of states to explore
            statesToExplore.add(state);
        }
    }

    @Override
    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.live = false;
        state.clearRecommendations();
    }

    @Override
    public void newState(Compostate<State, Action> state) {
        // openingAState is used to avoid adding the complete chain of children of a state to 'transitions'
        // because dcs.buildCompostate calls newState, so we need to "cut" the recursion at the first level
        if (openingAState) {
            notEvaluatedStates.add(state);
        } else {
            if (!evaluatedStates.contains(state)) {
                notEvaluatedStates.remove(state);

                // only evaluate the state transitions if it is not an error
                if (!dcs.isError(state)) {
                    expandStateTransitions(state);
                }

                evaluatedStates.add(state);
            }
        }
    }

    @Override
    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<Action> action, Compostate<State, Action> child) {
        if (child.isStatus(Status.NONE)) {
            notifyStateIsNone(child);
        }
    }

    @Override
    public boolean fullyExplored(Compostate<State, Action> state) {
        assert evaluatedStates.contains(state) || notEvaluatedStates.contains(state);
        // if the state is in notEvaluatedStates, it has not been expanded yet, otherwise we need to check if it has a valid recommendation
        boolean fullyExplored = !notEvaluatedStates.contains(state) && !state.hasValidRecommendation();
        return fullyExplored;
    }

    private void expandStateTransitions(Compostate<State, Action> state) {
        openingAState = true;

        state.setupRecommendations();
        ArrayList<Transition<State, Action>> stateTransitions = new ArrayList<>();
        Set<HAction<Action>> actions = state.getAvailableActions();

        for (HAction<Action> action : actions) {
            Compostate<State, Action> child = dcs.buildCompostate(state, action);
            notEvaluatedStates.add(child);
            stateTransitions.add(new Transition<>(state, action, child));
        }

        selectionSort(stateTransitions);

        // add the transitions as recommendations to the state, ordered, with index as the estimate
        for (int i = 0; i < stateTransitions.size(); i++) {
            Transition<State, Action> transition = stateTransitions.get(i);
            state.addRecommendation(new Recommendation<>(transition.getAction(), transition.getChild(), i));
        }

        state.initRecommendations();
        addStateToExplore(state);
        openingAState = false;
    }

    public void selectionSort(List<Transition<State, Action>> list) {
        int n = list.size();

        for (int i = 0; i < n - 1; i++) {
            int minIndex = i;

            // Find the minimum element in the remaining unsorted part of the list
            for (int j = i + 1; j < n; j++) {
                // The model returns 1 if t1 > t2, and 0 otherwise
                if (model.compare(list.get(minIndex), list.get(j)) == 0) {
                    minIndex = j;
                }
            }

            // Swap the found minimum element with the i element
            Transition<State, Action> temp = list.get(i);
            list.set(i, list.get(minIndex));
            list.set(minIndex, temp);
        }
    }
}
