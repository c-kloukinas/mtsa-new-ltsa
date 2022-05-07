package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HDist;

import java.io.File;
import java.io.FileNotFoundException;
import java.nio.FloatBuffer;
import java.util.*;

import static org.junit.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.fail;

public class DCSWithFeatures<State, Action> {

    public static boolean using_ra_feature = true;
    public static boolean using_context_features = true;
    public static boolean using_state_labels = false;
    public static HashMap<String, Integer> labels_idx = new HashMap<>();

    FloatBuffer input_buffer;
    DirectedControllerSynthesisNonBlocking<State, Action> dcs;
    FeatureBasedExplorationHeuristic<State, Action> heuristic;

    public int goals_found = 0;
    public int marked_states_found = 0;
    public int known_transitions = 0;
    public int closed_potentially_winning_loops = 0;

    DCSWithFeatures(DirectedControllerSynthesisNonBlocking<State, Action> dcs, FeatureBasedExplorationHeuristic<State, Action> heuristic){
        this.dcs = dcs;
        this.heuristic = heuristic;
    }

    public void setFeaturesBuffer(FloatBuffer featuresBuffer){
        this.input_buffer = featuresBuffer;
    }

    public void clearBuffer(){
        this.input_buffer.clear();
    }

    private static float toFloat(boolean b) {
        return b ? 1.0f : 0.0f;
    }

    public boolean isFinished(){
        return this.dcs.isFinished();
    }

    public static int getNumberOfFeatures(){
        return 12 + (using_context_features ? 4 : 0) +  labels_idx.size() + (using_ra_feature ? 3 : 0) + (using_state_labels ? labels_idx.size() : 0);
    }

    public void getActionFeatures(Pair<Compostate<State, Action>, HAction<State, Action>> stateAction){
        Compostate<State, Action> state = stateAction.getFirst();
        HAction<State, Action> action = stateAction.getSecond();

        List<State> childStates = this.dcs.getChildStates(state, action);
        Compostate<State, Action> child = this.dcs.compostates.get(childStates);

        boolean childMarked = true;
        for (int lts = 0; childMarked && lts < this.dcs.ltssSize; ++lts)
            childMarked = this.dcs.defaultTargets.get(lts).contains(childStates.get(lts));

        /* RA feature */
        if(using_ra_feature) addRAFeature(state, action);

        /* Context features */
        if(using_context_features) addContextFeatures();

        /* Context features */
        if(using_state_labels) addStateLabelsFeatures(state);

        /* Action labels feature */
        addActionLabelFeature(action);

        /* Controllable action feature */
        this.input_buffer.put(toFloat(action.isControllable()));

        /* State depth feature */
        this.input_buffer.put(1.0f / ((float) state.getDepth() + 1));

        /* Explored transitions feature */
        addExploredFeature(state);

        /* Uncontrollable transitions feature */
        addUncontrollableFeature(state);

        /*  Marked state feature */
        this.input_buffer.put(toFloat(state.marked));

        /* Child marked feature */
        this.input_buffer.put(toFloat(childMarked));

        /* Child goal feature */
        this.input_buffer.put(toFloat(child != null && child.isStatus(Status.GOAL)));

        /* Child error feature */
        this.input_buffer.put(toFloat(child != null && child.isStatus(Status.ERROR)));

        /* Child none feature */
        this.input_buffer.put(toFloat(child != null && child.isStatus(Status.NONE)));

        /* Child deadlock feature */
        this.input_buffer.put(toFloat(child != null && (child.getTransitions().size() == 0)));

        /* Child controllable feature */
        addUncontrollableFeature(child);

        /* Child explored feature */
        addExploredFeature(child);
    }

    private void addStateLabelsFeatures(Compostate<State,Action> state) {
        for(int i = 0; i < state.arrivingTransitions.size(); i++){
            this.input_buffer.put(toFloat(state.arrivingTransitions.get(i)));
        }
    }

    private float toCategory(int n){
        if(n == 0) return 0.0f;
        else if(n > 100) return 1.0f;
        else if(n > 10) return 0.66f;
        else return 0.33f;
    }

    private void addContextFeatures() {
        this.input_buffer.put(toCategory(this.goals_found));
        this.input_buffer.put(toCategory(this.marked_states_found));
        this.input_buffer.put(toCategory(this.closed_potentially_winning_loops));
        this.input_buffer.put((float) this.heuristic.frontierSize() / (float) this.known_transitions);
    }

    private void addUncontrollableFeature(Compostate<State, Action> state){
        float v = 0.05f;
        if(state != null){
            if(state.getTransitions().size() == 0) v = 1.0f;
            else v = 1.0f - (float) state.uncontrollableTransitions / state.getTransitions().size();
        }
        this.input_buffer.put(v);
    }

    private void addExploredFeature(Compostate<State, Action> state){
        float v = 0.0f;
        if(state != null){
            if(state.getTransitions().size() == 0) v = 1.0f;
            else v = 1.0f - (float) state.unexploredTransitions / state.getTransitions().size();
        }
        this.input_buffer.put(v);
    }

    private void addActionLabelFeature(HAction<State, Action> action){
        if(!labels_idx.isEmpty()){
            String label = action.toString().replaceAll("[^a-zA-Z]", "");
            int idx;
            try {
                idx = labels_idx.get(label);
            } catch(Exception e) {
                System.out.println("Unknown action label found! "+action);
                throw e;
            }
            // assertFalse(idx == null, "Unknown action label found! "+action);
            for(int i = 0; i < labels_idx.size(); i++){
                this.input_buffer.put(toFloat(i == idx));
            }
        }
    }

    private void addRAFeature(Compostate<State, Action> state, HAction<State, Action> action) {
        HDist firstEstimate = state.getEstimate(action).get(0);
        this.input_buffer.put((float) firstEstimate.getFirst());
        this.input_buffer.put(1.0f / ((float) firstEstimate.getSecond()));
        this.input_buffer.put(toFloat(state.inOpen));
    }

    public FloatBuffer getAvailableActions(int n){
        this.input_buffer.position(0);
        this.input_buffer.limit(n*getNumberOfFeatures());
        return this.input_buffer.slice();
    }

    public static void readLabels(String labels_path){
        LinkedList<String> action_labels = new LinkedList<>();
        if(!Objects.equals(labels_path, "mock")){
            try {
                Scanner reader = new Scanner(new File(labels_path));
                while (reader.hasNextLine()) {
                    String data = reader.nextLine();
                    action_labels.add(data);
                }
                reader.close();
            } catch (FileNotFoundException e) {
                System.out.println("Could not open labels file.");
                e.printStackTrace();
            }
        }

        labels_idx = new HashMap<>();

        int idx = 0;
        for(String action : action_labels){
            labels_idx.put(action, idx);
            idx += 1;
        }
    }
}
