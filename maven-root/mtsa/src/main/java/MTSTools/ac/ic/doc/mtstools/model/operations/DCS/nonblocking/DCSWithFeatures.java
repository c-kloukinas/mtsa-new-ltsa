package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.io.File;
import java.io.FileNotFoundException;
import java.nio.FloatBuffer;
import java.util.*;

import static org.junit.Assert.assertTrue;

public class DCSWithFeatures<State, Action> {

    public static boolean using_ra_feature = true;
    public static boolean using_context_features = true;
    public static int state_labels_n = 0;
    public static boolean using_je_feature = true;
    public static boolean using_nk_feature = true;
    public static boolean using_prop_feature = true;
    public static boolean using_visits_feature = true;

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
    List<HashMap<State, Integer>> visitCounts;
    public float explorationPercentage = 0;

    public static void set_features(){
        ActionWithFeatures.context_idx = DCSWithFeatures.using_ra_feature ? 3 : 0;
        ActionWithFeatures.statelabels_idx = ActionWithFeatures.context_idx + (DCSWithFeatures.using_context_features ? 4 : 0);
        int nfeatures_state_labels = 0;
        if(DCSWithFeatures.state_labels_n > 0){
            nfeatures_state_labels = (int) Math.pow(DCSWithFeatures.labels_idx.size(), DCSWithFeatures.state_labels_n);
        }
        ActionWithFeatures.labelsf_idx = ActionWithFeatures.statelabels_idx + nfeatures_state_labels;
        ActionWithFeatures.controllable_idx = ActionWithFeatures.labelsf_idx + DCSWithFeatures.labels_idx.size();
        ActionWithFeatures.nk_idx = ActionWithFeatures.controllable_idx + 12 + (DCSWithFeatures.using_je_feature ? 2 : 0);
        ActionWithFeatures.prop_idx = ActionWithFeatures.nk_idx + (DCSWithFeatures.using_nk_feature ? 2 : 0);
        ActionWithFeatures.visits_idx = ActionWithFeatures.prop_idx + (DCSWithFeatures.using_prop_feature ? 7 : 0);
        ActionWithFeatures.nfeatures = ActionWithFeatures.visits_idx + (DCSWithFeatures.using_visits_feature ? 3 : 0);

    }

    DCSWithFeatures(DirectedControllerSynthesisNonBlocking<State, Action> dcs, FeatureBasedExplorationHeuristic<State, Action> heuristic){
        DCSWithFeatures.set_features();
        this.dcs = dcs;
        this.heuristic = heuristic;
        this.visitCounts = new ArrayList<>();
        for(int i = 0; i < dcs.ltssSize; i++) this.visitCounts.add(new HashMap<>());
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
        assertTrue("Frontier is empty. The synthesis algorithm has failed.",
                heuristic.explorationFrontier.size() > 0);
        assertTrue("Frontier did not fit in the buffer. Size was "+heuristic.explorationFrontier.size(),
                heuristic.explorationFrontier.size() <= FeatureBasedExplorationHeuristic.max_frontier);

        heuristic.explorationFrontier.parallelStream().forEach(ActionWithFeatures::updateFeatures);
        clearBuffer();

        for(ActionWithFeatures<State, Action> action : heuristic.explorationFrontier){
            this.input_buffer.put(action.feature_vector);
        }

        if(FeatureBasedExplorationHeuristic.debugging) heuristic.printFeatures();

    }

    public FloatBuffer getActionsAt(int start, int n){
        this.input_buffer.position(start);
        this.input_buffer.limit(n*ActionWithFeatures.nfeatures);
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

    private void parentPathAdded(LinkedList<Integer> path, HAction<State, Action> action, Compostate<State, Action> state){
        String label = action.toString().replaceAll("[^a-zA-Z]", "");
        int a_idx = DCSWithFeatures.labels_idx.get(label);
        LinkedList<Integer> childp = new LinkedList<>(path);
        childp.addLast(a_idx);
        if(childp.size() > state_labels_n) childp.removeFirst();
        boolean new_path = state.arrivingPaths.add(childp);
        if(new_path){
            for(Pair<HAction<State, Action>, Compostate<State, Action>> child : state.getExploredChildren()){
                parentPathAdded(childp, child.getFirst(), child.getSecond());
            }
        }
    }

    private void updatePaths(Compostate<State, Action> state, HAction<State, Action> action, Compostate<State, Action> child){
        String label = action.toString().replaceAll("[^a-zA-Z]", "");
        int a_idx = DCSWithFeatures.labels_idx.get(label);
        boolean fixed = false;
        while(!fixed) {
            List<LinkedList<Integer>> new_paths = new LinkedList<>();
            for (List<Integer> p : state.arrivingPaths) {
                LinkedList<Integer> childp = new LinkedList<>(p);
                childp.addLast(a_idx);
                if (childp.size() > state_labels_n) childp.removeFirst();
                if (!child.arrivingPaths.contains(childp)) {
                    new_paths.add(childp);
                }
            }
            fixed = new_paths.isEmpty();
            for (LinkedList<Integer> path : new_paths) {
                child.arrivingPaths.add(path);
                for (Pair<HAction<State, Action>, Compostate<State, Action>> child2 : child.getExploredChildren()) {
                    parentPathAdded(path, child2.getFirst(), child2.getSecond());
                }
            }
        }
    }

    public void addActionLabelToState(Compostate<State, Action> state, HAction<State, Action> action, Compostate<State, Action> parent) {
        if(state_labels_n > 0){
            String label = action.toString().replaceAll("[^a-zA-Z]", "");
            int a_idx = DCSWithFeatures.labels_idx.get(label);
            if(parent.arrivingPaths.isEmpty()) {
                LinkedList<Integer> new_path = new LinkedList<>();
                new_path.add(a_idx);
                state.arrivingPaths.add(new_path);
            } else {
                updatePaths(parent, action, state);
            }
        }
    }

    public void addVisit(Compostate<State, Action> s) {
        List<State> states = s.getStates();
        this.explorationPercentage = 0;
        int totalStates = 0;
        for(int i = 0; i < dcs.ltssSize; i++){
            int c = this.visitCounts.get(i).getOrDefault(states.get(i), 0);
            this.visitCounts.get(i).put(states.get(i), c+1);
            this.explorationPercentage += this.visitCounts.get(i).size();
            totalStates += dcs.ltss.get(i).getStates().size();
        }
        this.explorationPercentage /= totalStates;
    }
}
