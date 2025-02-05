package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.*;
import ai.onnxruntime.OrtException;

import java.util.*;

public class TransitionComparisonHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {
    private final DirectedControllerSynthesisGR1<State, Action> dcs;
    private MLPairwiseModelAbstraction<State, Action> model;

    private ArrayList<Transition<State, Action>> transitions = new ArrayList<>();

    private Set<Compostate<State, Action>> evaluatedStates = new HashSet<>();
    private Set<Compostate<State, Action>> notEvaluatedStates = new HashSet<>();
    // evaluatedStates + notEvaluatedStates = all states
    // evaluatedStates = states that have been expanded, their transitions are in the list
    // notEvaluatedStates = states that have been created but not expanded yet
    private Boolean openingAState = false;

    public TransitionComparisonHeuristic(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        this.dcs = dcs;

        try {
            model = new MLPairwiseModelAbstraction<>(dcs, modelPath);
        } catch (OrtException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public void setInitialState(Compostate<State, Action> initial) {
        // initial state is created with newState, nothing to do here
    }

    private void addTransitionsToExplore(ArrayList<Transition<State, Action>> newTransitions){
        // transitions are already ordered by the model, we need to merge them with the current list
        int index = 0;
        ArrayList<Transition<State, Action>> leadingToErrors = new ArrayList<>();
        for (Transition<State, Action> transition : newTransitions) {
            if (dcs.isError(transition.getChild())) {
                // if the child is an error, add the transition to the end of the list // TODO this is meta-heuristic
                leadingToErrors.add(transition);
            } else {
                // otherwise, compare transitions using the model to leave them ordered
                while (index < this.transitions.size() && model.compare(transition, this.transitions.get(index)) > 0) {
                    index++;
                }
                this.transitions.add(index, transition);
            }
        }
        this.transitions.addAll(leadingToErrors); // adding errors at the end
        // TODO there could be a meta-heuristic to "fail fast" using this transitions
    }

    @Override
    public boolean somethingLeftToExplore() {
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
        Transition<State, Action> transition = transitions.remove(0);
        // advance the recommendations of the state
        transition.getState().nextRecommendation();
        return new Pair<>(transition.getState(), transition.getAction());
    }

    @Override
    public void notifyStateIsNone(Compostate<State, Action> state) {
        // if it's in notEvaluatedStates, we need to expand its transitions
        if (notEvaluatedStates.contains(state)) {
            notEvaluatedStates.remove(state);
            expandStateTransitions(state);
            evaluatedStates.add(state);
        }
    }

    @Override
    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        // remove all transitions from this state
        transitions.removeIf(t -> t.getState().equals(state));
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

    private void expandStateTransitions(Compostate<State, Action> state) {
        openingAState = true;

        state.setupRecommendations();
        ArrayList<Transition<State, Action>> stateTransitions = new ArrayList<>();
        Set<HAction<Action>> actions = state.getTransitions();

        for (HAction<Action> action : actions) {
            Compostate<State, Action> child = dcs.buildCompostate(state, action);
            notEvaluatedStates.add(child);
            stateTransitions.add(new Transition<>(state, action, child));
        }

        //the model returns -1 if t1 < t2 else (1 if t1 > t2 else 0)

        //stateTransitions.sort((t1, t2) -> model.compare(t1, t2)); // TODO should work
        selectionSort(stateTransitions);

        // add the transitions as recommendations to the state, ordered, with index as the estimate
        for (int i = 0; i < stateTransitions.size(); i++) {
            Transition<State, Action> transition = stateTransitions.get(i);
            state.addRecommendation(new Recommendation<>(transition.getAction(), i));
        }

        state.initRecommendations();
        addTransitionsToExplore(stateTransitions);
        openingAState = false;
    }

    public void selectionSort(List<Transition<State, Action>> list) {
        int n = list.size();

        for (int i = 0; i < n - 1; i++) {
            int minIndex = i;

            // Find the minimum element in the remaining unsorted part of the list
            for (int j = i + 1; j < n; j++) {
                if (model.compare(list.get(j), list.get(minIndex)) < 0) {
                    minIndex = j;
                }
            }

            // Swap the found minimum element with the first element
            Transition<State, Action> temp = list.get(i);
            list.set(i, list.get(minIndex));
            list.set(minIndex, temp);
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
}
