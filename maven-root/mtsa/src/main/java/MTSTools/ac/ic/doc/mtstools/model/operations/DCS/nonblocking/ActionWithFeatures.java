package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HDist;

import java.util.List;

public class ActionWithFeatures<State, Action> {
    HAction<State, Action> action;
    Compostate<State, Action> state;
    Compostate<State, Action> child;
    List<State> childStates;
    DCSWithFeatures<State, Action> dcs;

    static int context_idx() { return DCSWithFeatures.using_ra_feature ? 3 : 0; }
    static int statelabels_idx() { return context_idx() + (DCSWithFeatures.using_context_features ? 4 : 0); }
    static int labelsf_idx() { return statelabels_idx() + (DCSWithFeatures.using_state_labels ? DCSWithFeatures.labels_idx.size() : 0); }
    static int controllable_idx() { return labelsf_idx() + DCSWithFeatures.labels_idx.size(); }
    static int nk_idx() {return controllable_idx() + 12 + (DCSWithFeatures.using_je_feature ? 2 : 0); }
    static int prop_idx() {return nk_idx() + (DCSWithFeatures.using_nk_feature ? 2 : 0); }
    static int nfeatures() { return prop_idx() + (DCSWithFeatures.using_prop_feature ? 4 : 0); }

    float[] feature_vector;

    private static float toFloat(boolean b) {
        return b ? 1.0f : 0.0f;
    }

    ActionWithFeatures(Compostate<State, Action> state, HAction<State, Action> action, DCSWithFeatures<State, Action> dcs){
        feature_vector = new float[nfeatures()];
        this.dcs = dcs;
        this.state = state;
        this.childStates = state.actionChildStates.get(action);
        this.child = this.dcs.dcs.compostates.get(childStates);
        this.action = action;

        boolean childMarked = true;
        for (int lts = 0; childMarked && lts < this.dcs.dcs.ltssSize; ++lts)
            childMarked = this.dcs.dcs.defaultTargets.get(lts).contains(childStates.get(lts));

        if(DCSWithFeatures.using_ra_feature){
            HDist firstEstimate = state.getEstimate(action).get(0);
            feature_vector[0] = ((float) firstEstimate.getFirst());
            feature_vector[1] = (1.0f / ((float) firstEstimate.getSecond()));
            setOpen(0.0f);
        }

        for(int i = 0; i < DCSWithFeatures.labels_idx.size(); i++){
            feature_vector[statelabels_idx()+i] = 0.0f;
        }

        if(!DCSWithFeatures.labels_idx.isEmpty()) addActionLabelFeature();

        feature_vector[controllable_idx()] = toFloat(action.isControllable());

        feature_vector[controllable_idx()+4] = toFloat(state.marked);

        feature_vector[controllable_idx()+5] = toFloat(childMarked);

        if(DCSWithFeatures.using_nk_feature){
            feature_vector[nk_idx()] = DCSWithFeatures.problem_n;
            feature_vector[nk_idx()+1] = DCSWithFeatures.problem_k;
        }

        // Setting non constant features
        updateFeatures();

        // System.out.println(Arrays.toString(feature_vector));
    }

    public void setOpen(float b){
        feature_vector[2] = b;
    }

    public void setStateLabel(int i){
        feature_vector[statelabels_idx()+i] = 1.0f;
    }

    private void setContextFeatures() {
        feature_vector[context_idx()] = (toCategory(dcs.goals_found));
        feature_vector[context_idx()+1] = (toCategory(dcs.marked_states_found));
        feature_vector[context_idx()+2] = (toCategory(dcs.closed_potentially_winning_loops));
        feature_vector[context_idx()+3] = ((float) dcs.heuristic.frontierSize() / (float) dcs.known_transitions);
    }

    public float normalizeStep(int s){
        if(s == -1) return 0;
        else return 1.0f / (dcs.dcs.getStatistics().getExpandedTransitions() - s + 1);
    }

    public void updateFeatures(){
        if(DCSWithFeatures.using_context_features) setContextFeatures();

        feature_vector[controllable_idx()+1] = 1.0f / ((float) state.getDepth() + 1);

        setExploredFeature(state, controllable_idx()+2);

        setUncontrollableFeature(state, controllable_idx()+3);

        feature_vector[controllable_idx()+6] = toFloat(child != null && child.isStatus(Status.GOAL));

        feature_vector[controllable_idx()+7] = toFloat(child != null && child.isStatus(Status.ERROR));

        feature_vector[controllable_idx()+8] = toFloat(child != null && child.isStatus(Status.NONE));

        feature_vector[controllable_idx()+9] = toFloat(child != null && (child.getTransitions().size() == 0));

        setUncontrollableFeature(child, controllable_idx()+10);

        setExploredFeature(child, controllable_idx()+11);

        if(DCSWithFeatures.using_je_feature){
            feature_vector[controllable_idx()+12] = toFloat(state == dcs.lastExpandedTo);
            feature_vector[controllable_idx()+13] = toFloat(state == dcs.lastExpandedFrom);
        }

        if(DCSWithFeatures.using_prop_feature){
            feature_vector[prop_idx()] = normalizeStep(state.inLoop);
            feature_vector[prop_idx()+1] = normalizeStep(state.forcedToLeaveInFindNewGoals);
            feature_vector[prop_idx()+2] = normalizeStep(state.inPropagateGoalAncestors);
            feature_vector[prop_idx()+3] = normalizeStep(state.forcedToLeavePropagatingLoop);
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
        for(int i = 0; i < DCSWithFeatures.labels_idx.size(); i++) {
            feature_vector[labelsf_idx()+i] = (toFloat(i == idx));
        }
    }

    private void setUncontrollableFeature(Compostate<State, Action> state, int idx){
        float v = 0.05f;
        if(state != null){
            if(state.getTransitions().size() == 0) v = 1.0f;
            else v = 1.0f - (float) state.uncontrollableTransitions / state.getTransitions().size();
        }
        feature_vector[idx] = v;
    }

    private void setExploredFeature(Compostate<State, Action> state, int idx){
        float v = 0.0f;
        if(state != null){
            if(state.getTransitions().size() == 0) v = 1.0f;
            else v = 1.0f - (float) state.unexploredTransitions / state.getTransitions().size();
        }
        feature_vector[idx] = v;
    }

    private static float toCategory(int n){
        if(n == 0) return 0.0f;
        else if(n > 100) return 1.0f;
        else if(n > 10) return 0.66f;
        else return 0.33f;
    }

    public String toString(){
        StringBuilder r = new StringBuilder(action.toString());
        for(float f : feature_vector){
            r.append(" ").append(f);
        }
        /*for(int i = labelsf_idx(); i < controllable_idx(); i++){
            r.append(" ").append(feature_vector[i]);
        }*/
        return r.toString();
    }
}
