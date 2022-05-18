package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HDist;

import java.io.File;
import java.io.FileNotFoundException;
import java.nio.FloatBuffer;
import java.util.*;
import java.util.stream.IntStream;

import static org.junit.Assert.assertTrue;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.fail;

public class DCSWithFeatures<State, Action> {

    public static boolean using_ra_feature = true;
    public static boolean using_context_features = true;
    public static boolean using_state_labels = false;
    public static HashMap<String, Integer> labels_idx = new HashMap<>();

    FloatBuffer input_buffer;
    float[] buffer;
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
        this.buffer = new float[featuresBuffer.limit()];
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

    public void computeFeatures(){
        clearBuffer();
        if(true) {
            IntStream.range(0, heuristic.frontierSize()).parallel().forEach(i -> {
                getActionFeatures(heuristic.explorationFrontier.get(i), i*getNumberOfFeatures());
            });
        } else {
            for(int i = 0; i < heuristic.frontierSize(); i++){
                getActionFeatures(heuristic.explorationFrontier.get(i), i*getNumberOfFeatures());
            }
        }
        this.input_buffer.put(buffer, 0, heuristic.frontierSize()*getNumberOfFeatures());

        if(FeatureBasedExplorationHeuristic.debugging) heuristic.printFeatures();
    }

    public void getActionFeatures(Pair<Compostate<State, Action>, HAction<State, Action>> stateAction, int start){
        Compostate<State, Action> state = stateAction.getFirst();
        HAction<State, Action> action = stateAction.getSecond();

        double time = System.currentTimeMillis();
        List<State> childStates = state.actionChildStates.get(action);
        Compostate<State, Action> child = this.dcs.compostates.get(childStates);
        FeatureBasedExplorationHeuristic.getchild_time += System.currentTimeMillis() - time;

        boolean childMarked = true;
        for (int lts = 0; childMarked && lts < this.dcs.ltssSize; ++lts)
            childMarked = this.dcs.defaultTargets.get(lts).contains(childStates.get(lts));

        /* RA feature */
        if(using_ra_feature) start = addRAFeature(state, action, start);

        /* Context features */
        if(using_context_features) start = addContextFeatures(start);

        /* Context features */
        if(using_state_labels) start = addStateLabelsFeatures(state, start);

        /* Action labels feature */
        start = addActionLabelFeature(action, start);

        /* Controllable action feature */
        buffer[start] = toFloat(action.isControllable());
        start++;

        /* State depth feature */
        buffer[start] = 1.0f / ((float) state.getDepth() + 1);
        start++;

        /* Explored transitions feature */
        start = addExploredFeature(state, start);

        /* Uncontrollable transitions feature */
        start = addUncontrollableFeature(state, start);

        /*  Marked state feature */
        buffer[start] = toFloat(state.marked);
        start++;

        /* Child marked feature */
        buffer[start] = toFloat(childMarked);
        start++;

        /* Child goal feature */
        buffer[start] = toFloat(child != null && child.isStatus(Status.GOAL));
        start++;

        /* Child error feature */
        buffer[start] = toFloat(child != null && child.isStatus(Status.ERROR));
        start++;

        /* Child none feature */
        buffer[start] = toFloat(child != null && child.isStatus(Status.NONE));
        start++;

        /* Child deadlock feature */
        buffer[start] = toFloat(child != null && (child.getTransitions().size() == 0));
        start++;

        /* Child controllable feature */
        start = addUncontrollableFeature(child, start);

        /* Child explored feature */
        start = addExploredFeature(child, start);
    }

    private int addStateLabelsFeatures(Compostate<State, Action> state, int start) {
        for(int i = 0; i < state.arrivingTransitions.size(); i++){
            buffer[start] = (toFloat(state.arrivingTransitions.get(i)));
            start++;
        }
        return start;
    }

    private float toCategory(int n){
        if(n == 0) return 0.0f;
        else if(n > 100) return 1.0f;
        else if(n > 10) return 0.66f;
        else return 0.33f;
    }

    private int addContextFeatures(int start) {
        buffer[start] = (toCategory(this.goals_found));
        start++;
        buffer[start] = (toCategory(this.marked_states_found));
        start++;
        buffer[start] = (toCategory(this.closed_potentially_winning_loops));
        start++;
        buffer[start] = ((float) this.heuristic.frontierSize() / (float) this.known_transitions);
        start++;
        return start;
    }

    private int addUncontrollableFeature(Compostate<State, Action> state, int start){
        float v = 0.05f;
        if(state != null){
            if(state.getTransitions().size() == 0) v = 1.0f;
            else v = 1.0f - (float) state.uncontrollableTransitions / state.getTransitions().size();
        }
        buffer[start] = v;
        return start+1;
    }

    private int addExploredFeature(Compostate<State, Action> state, int start){
        float v = 0.0f;
        if(state != null){
            if(state.getTransitions().size() == 0) v = 1.0f;
            else v = 1.0f - (float) state.unexploredTransitions / state.getTransitions().size();
        }
        buffer[start] = v;
        return start+1;
    }

    private int addActionLabelFeature(HAction<State, Action> action, int start){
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
            for(int i = 0; i < labels_idx.size(); i++) {
                buffer[start] = (toFloat(i == idx));
                start++;
            }
        }
        return start;
    }

    private int addRAFeature(Compostate<State, Action> state, HAction<State, Action> action, int start) {
        HDist firstEstimate = state.getEstimate(action).get(0);
        buffer[start] = ((float) firstEstimate.getFirst());
        start++;
        buffer[start] = (1.0f / ((float) firstEstimate.getSecond()));
        start++;
        buffer[start] = (toFloat(state.inOpen));
        start++;
        return start;
    }

    public FloatBuffer getActionsAt(int start, int n){
        this.input_buffer.position(start);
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
