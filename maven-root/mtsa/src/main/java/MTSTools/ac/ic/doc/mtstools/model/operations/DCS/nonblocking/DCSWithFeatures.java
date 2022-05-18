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

    public void computeFeatures(){
        clearBuffer();
        heuristic.explorationFrontier.parallelStream().forEach(ActionWithFeatures::updateFeatures);

        for(ActionWithFeatures<State, Action> action : heuristic.explorationFrontier){
            this.input_buffer.put(action.feature_vector);
        }

        if(FeatureBasedExplorationHeuristic.debugging) heuristic.printFeatures();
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
