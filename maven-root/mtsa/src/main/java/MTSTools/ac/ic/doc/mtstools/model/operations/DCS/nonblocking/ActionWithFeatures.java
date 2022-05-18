package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HDist;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

public class ActionWithFeatures<State, Action> {
    HAction<State, Action> action;
    Compostate<State, Action> state;
    Compostate<State, Action> child;
    List<State> childStates;
    DCSWithFeatures<State, Action> dcs;
    boolean childMarked;

    static final int context_idx = DCSWithFeatures.using_ra_feature ? 3 : 0;
    static final int statelabels_idx = context_idx + (DCSWithFeatures.using_context_features ? 4 : 0);
    static final int labelsf_idx = statelabels_idx + (DCSWithFeatures.using_state_labels ? DCSWithFeatures.labels_idx.size() : 0);
    static final int controllable_idx = labelsf_idx + DCSWithFeatures.labels_idx.size();

    float[] feature_vector;

    private static float toFloat(boolean b) {
        return b ? 1.0f : 0.0f;
    }

    ActionWithFeatures(Compostate<State, Action> state, HAction<State, Action> action, DCSWithFeatures<State, Action> dcs){
        /*System.out.println(context_idx);
        System.out.println(statelabels_idx);
        System.out.println(labelsf_idx);
        System.out.println(controllable_idx);*/

        feature_vector = new float[DCSWithFeatures.getNumberOfFeatures()];
        this.dcs = dcs;
        this.state = state;
        this.childStates = state.actionChildStates.get(action);
        this.child = this.dcs.dcs.compostates.get(childStates);
        this.action = action;

        childMarked = true;
        for (int lts = 0; childMarked && lts < this.dcs.dcs.ltssSize; ++lts)
            childMarked = this.dcs.dcs.defaultTargets.get(lts).contains(childStates.get(lts));

        if(DCSWithFeatures.using_ra_feature) addRAFeature();

        if(DCSWithFeatures.using_state_labels) addStateLabelsFeatures();

        if(!DCSWithFeatures.labels_idx.isEmpty()) addActionLabelFeature();

        feature_vector[controllable_idx] = toFloat(action.isControllable());

        feature_vector[controllable_idx+4] = toFloat(state.marked);

        feature_vector[controllable_idx+5] = toFloat(childMarked);

        /* setting non constant features */
        updateFeatures();

        // System.out.println(Arrays.toString(feature_vector));
    }

    public void updateFeatures(){
        this.child = this.dcs.dcs.compostates.get(childStates);

        if(DCSWithFeatures.using_ra_feature) addRAFeature();

        if(DCSWithFeatures.using_context_features) addContextFeatures();

        if(DCSWithFeatures.using_state_labels) addStateLabelsFeatures();

        feature_vector[controllable_idx+1] = 1.0f / ((float) state.getDepth() + 1);

        addExploredFeature(state, controllable_idx+2);

        addUncontrollableFeature(state, controllable_idx+3);

        feature_vector[controllable_idx+6] = toFloat(child != null && child.isStatus(Status.GOAL));

        feature_vector[controllable_idx+7] = toFloat(child != null && child.isStatus(Status.ERROR));

        feature_vector[controllable_idx+8] = toFloat(child != null && child.isStatus(Status.NONE));

        feature_vector[controllable_idx+9] = toFloat(child != null && (child.getTransitions().size() == 0));

        addUncontrollableFeature(child, controllable_idx+10);

        addExploredFeature(child, controllable_idx+11);

    }

    private void addStateLabelsFeatures() {
        for(int i = 0; i < state.arrivingTransitions.size(); i++){
            feature_vector[statelabels_idx+i] = (toFloat(state.arrivingTransitions.get(i)));
        }
    }

    private void addActionLabelFeature(){
        String label = action.toString().replaceAll("[^a-zA-Z]", "");
        int idx;
        try {
            idx = DCSWithFeatures.labels_idx.get(label);
        } catch(Exception e) {
            System.out.println("Unknown action label found! "+action);
            throw e;
        }
        // assertFalse(idx == null, "Unknown action label found! "+action);
        for(int i = 0; i < DCSWithFeatures.labels_idx.size(); i++) {
            feature_vector[labelsf_idx+i] = (toFloat(i == idx));
        }
    }

    private void addRAFeature() {
        HDist firstEstimate = state.getEstimate(action).get(0);
        feature_vector[0] = ((float) firstEstimate.getFirst());
        feature_vector[1] = (1.0f / ((float) firstEstimate.getSecond()));
        feature_vector[2] = (toFloat(state.inOpen));
    }

    private void addUncontrollableFeature(Compostate<State, Action> state, int idx){
        float v = 0.05f;
        if(state != null){
            if(state.getTransitions().size() == 0) v = 1.0f;
            else v = 1.0f - (float) state.uncontrollableTransitions / state.getTransitions().size();
        }
        feature_vector[idx] = v;
    }

    private void addExploredFeature(Compostate<State, Action> state, int idx){
        float v = 0.0f;
        if(state != null){
            if(state.getTransitions().size() == 0) v = 1.0f;
            else v = 1.0f - (float) state.unexploredTransitions / state.getTransitions().size();
        }
        feature_vector[idx] = v;
    }

    private float toCategory(int n){
        if(n == 0) return 0.0f;
        else if(n > 100) return 1.0f;
        else if(n > 10) return 0.66f;
        else return 0.33f;
    }

    private void addContextFeatures() {
        feature_vector[context_idx] = (toCategory(dcs.goals_found));
        feature_vector[context_idx+1] = (toCategory(dcs.marked_states_found));
        feature_vector[context_idx+2] = (toCategory(dcs.closed_potentially_winning_loops));
        feature_vector[context_idx+3] = ((float) dcs.heuristic.frontierSize() / (float) dcs.known_transitions);
    }
}
