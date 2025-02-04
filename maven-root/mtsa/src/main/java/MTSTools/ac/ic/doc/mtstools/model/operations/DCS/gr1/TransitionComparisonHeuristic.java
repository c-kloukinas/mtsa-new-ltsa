package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.*;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;

import java.util.*;

public class TransitionComparisonHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {
    private final DirectedControllerSynthesisGR1<State, Action> dcs;
    private MLPairwiseModelAbstraction<State, Action> model;

    private ArrayList<Transition<State, Action>> transitions = new ArrayList<>();

    private Set<Compostate<State, Action>> evaluatedStates = new HashSet<>();
    private Set<Compostate<State, Action>> knownStates = new HashSet<>();
    // evaluatedStates + knownStates = all states
    // evaluatedStates = states that have been expanded, their transitions are in the list
    // knownStates = states that have been created but not expanded yet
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
        transitions.clear();
        newState(initial);
    }

    private void addTransition(Compostate<State, Action> initial, HAction<Action> action, Compostate<State, Action> child) {
        Transition<State, Action> transition = new Transition<>(initial, action, child);

        // if the child is an error, add the transition to the end of the list
        if (dcs.isError(child)) {
            transitions.add(transition);
            return;
        }

        // otherwise, compare transitions using the model to leave them ordered
        int index = 0;
        for (Transition<State, Action> t : transitions) {
            if (model.compare(transition, t) < 0) {
                break;
            }
            index++;
        }
        transitions.add(index, transition);
    }

    @Override
    public boolean somethingLeftToExplore() {
        return !transitions.isEmpty();
    }

    @Override
    public void expansionDone(Compostate<State, Action> state, HAction<Action> action, Compostate<State, Action> child) {
        // nothing to do (all the state transitions are already in the list)
    }

    @Override
    public Pair<Compostate<State, Action>, HAction<Action>> getNextStep() {
        Transition<State, Action> transition = transitions.remove(0);
        return new Pair<>(transition.getState(), transition.getAction());
    }

    @Override
    public void notifyStateIsNone(Compostate<State, Action> state) {
        // nothing to do (all the state transitions are already in the list)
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
            knownStates.add(state);
        } else {
            if (!evaluatedStates.contains(state)) {
                openingAState = true;
                knownStates.remove(state);
                state.setupRecommendations();

                // if it's an error, do not open its transitions
                if (!dcs.isError(state)) {
                    Set<HAction<Action>> actions = state.getTransitions();

                    for (HAction<Action> action : actions) {
                        Compostate<State, Action> child = dcs.buildCompostate(state, action);
                        knownStates.add(child);
                        addTransition(state, action, child); // TODO NEXT add the transitions (ordered) as Recommendations of the state
                        state.addRecommendation(action, new HEstimate(0, new HDist(0, 0)));
                        // TODO remove the need of HEstimate, Recommendations should be able to receive an int/float
                    }
                }

                evaluatedStates.add(state);
                openingAState = false;
            }
        }
    }

    @Override
    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<Action> action, Compostate<State, Action> child) {
        // nothing to do (all the state transitions are already in the list)
    }

    @Override
    public boolean fullyExplored(Compostate<State, Action> state) {
        // if it has a transition in the list it is not fully explored
        return transitions.stream().noneMatch(t -> t.getState().equals(state)); // TODO make this more efficient
    }
}
