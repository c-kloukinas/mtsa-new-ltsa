package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.io.File;
import java.io.FileNotFoundException;
import java.nio.FloatBuffer;
import java.util.*;

public class DCSWithFeatures<State, Action> {

    public static boolean using_ra_feature = true;
    public static boolean using_context_features = true;
    public static boolean using_state_labels = false;
    public static boolean using_je_feature = true;
    public static boolean using_nk_feature = true;
    public static boolean using_prop_feature = true;

    public static HashMap<String, Integer> labels_idx = new HashMap<>();
    public static int problem_n;
    public static int problem_k;

    FloatBuffer input_buffer;
    DirectedControllerSynthesisNonBlocking<State, Action> dcs;
    FeatureBasedExplorationHeuristic<State, Action> heuristic;

    public int goals_found = 0;
    public int marked_states_found = 0;
    public int known_transitions = 0;
    public int closed_potentially_winning_loops = 0;
    public Compostate<State, Action> lastExpandedTo = null;
    public Compostate<State, Action> lastExpandedFrom = null;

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

    public boolean isFinished(){
        return this.dcs.isFinished();
    }

    public void computeFeatures(){
        double time = System.currentTimeMillis();
        heuristic.explorationFrontier.parallelStream().forEach(ActionWithFeatures::updateFeatures);
        clearBuffer();
        double time2 = System.currentTimeMillis();
        FeatureBasedExplorationHeuristic.compfeatures_time += time2 - time;

        for(ActionWithFeatures<State, Action> action : heuristic.explorationFrontier){
            this.input_buffer.put(action.feature_vector);
        }
        FeatureBasedExplorationHeuristic.featuresCopy_time += System.currentTimeMillis() - time;

        if(FeatureBasedExplorationHeuristic.debugging) heuristic.printFeatures();

    }

    public FloatBuffer getActionsAt(int start, int n){
        this.input_buffer.position(start);
        this.input_buffer.limit(n*ActionWithFeatures.nfeatures());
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

    public void addActionLabelToState(Compostate<State, Action> state, HAction<State, Action> action) {
        if(using_state_labels){
            String label = action.toString().replaceAll("[^a-zA-Z]", "");
            for(ActionWithFeatures<State, Action> actionWF : state.actionsWithFeatures.values()){
                actionWF.setStateLabel(DCSWithFeatures.labels_idx.get(label));
            }
        }
    }
}
