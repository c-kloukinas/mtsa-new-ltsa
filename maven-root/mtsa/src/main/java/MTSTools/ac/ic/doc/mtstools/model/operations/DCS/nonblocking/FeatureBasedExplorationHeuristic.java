package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.*;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.*;

import static java.util.Collections.emptyList;


public class FeatureBasedExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    /** Wrapper of DCS NonBlocking with feature calculation **/
    private final DCSWithFeatures<State, Action> dcs;

    /** List of actions available for expanding **/
    private final ArrayList<Pair<Compostate<State, Action>, HAction<State, Action>>> explorationFrontier;

    ReadyAbstraction<State, Action> ra;

    /** Environment for running the neural network of the agent **/
    OrtSession session;
    OrtEnvironment ortEnv;

    /** Path to the saved neural network **/
    public static String model_path = "mock";
    // public static String model_path = "../../../learningsynthesis/experiments/results/AT_2_2/ra_feature/3.onnx";

    public static boolean debugging = false;

    FeatureBasedExplorationHeuristic(DirectedControllerSynthesisNonBlocking<State, Action> dcs) {

        this.dcs = new DCSWithFeatures<>(dcs);
        this.ra = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);

        if(model_path == null){ // for using the class from python
            this.session = null;
            this.ortEnv = null;
        } else {
            ByteBuffer bb = ByteBuffer.allocateDirect(getNumberOfFeatures()*4*100000);
            bb.order(ByteOrder.nativeOrder());
            this.dcs.setFeaturesBuffer(bb.asFloatBuffer());

            if(!model_path.equals("mock")) {
                this.ortEnv = OrtEnvironment.getEnvironment();
                try {
                    OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
                    opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT);
                    this.session = ortEnv.createSession(model_path, opts);
                } catch (OrtException e) {
                    e.printStackTrace();
                }
            }
        }
        this.explorationFrontier = new ArrayList<>();
    }

    public int frontierSize(){
        return explorationFrontier.size();
    }

    void filterFrontier(){
        for(int i = 0; i < explorationFrontier.size();) {
            if (!explorationFrontier.get(i).getFirst().isStatus(Status.NONE)) {
                removeFromFrontier(i);
            } else {
                i++;
            }
        }
    }

    public void setFeaturesBuffer(FloatBuffer input_buffer){
        this.dcs.setFeaturesBuffer(input_buffer);
    }

    private void printFeatures(){
        System.out.println("--------------------------");
        System.out.println(explorationFrontier.size()+" "+getNumberOfFeatures());
        FloatBuffer availableActions = dcs.getAvailableActions(explorationFrontier.size());
        for (Pair<Compostate<State, Action>, HAction<State, Action>> stateAction : explorationFrontier) {
            System.out.print(stateAction.getSecond() + " ");
            for (int j = 0; j < getNumberOfFeatures(); j++) {
                System.out.print(availableActions.get() + " ");
            }
            System.out.println();
        }
    }

    void printFrontier(){
        System.out.println("Frontier: ");
        for(Pair<Compostate<State, Action>, HAction<State, Action>> action : explorationFrontier){
            System.out.println(action);
        }
    }

    void printValues(float[][] values){
        for(int i = 0; i < explorationFrontier.size(); i++){
            System.out.println(values[i][0]);
        }
    }

    public void computeFeatures(){
        filterFrontier();

        dcs.clearBuffer();
        for (Pair<Compostate<State, Action>, HAction<State, Action>> stateAction : explorationFrontier) {
            dcs.getActionFeatures(stateAction);
        }

        if(debugging) printFeatures();
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        assert explorationFrontier.size() > 0;
        // printFrontier();
        computeFeatures();

        FloatBuffer availableActions = dcs.getAvailableActions(explorationFrontier.size());

        if(model_path == "mock"){
            Random rand = new Random();
            int selected = rand.nextInt(explorationFrontier.size());
            // System.out.println("Action selected: "+ selected);
            return removeFromFrontier(selected);
        } else {
            float[][] values = null;
            try {
                OnnxTensor t = OnnxTensor.createTensor(this.ortEnv, availableActions, new long[]{explorationFrontier.size(), getNumberOfFeatures()});

                OrtSession.Result results = session.run(Collections.singletonMap("X", t));
                values = (float[][]) results.get(0).getValue();
            } catch (OrtException e) {
                e.printStackTrace();
            }
            if(debugging) printValues(values);

            int best = 0;
            for(int i = 0; i < explorationFrontier.size(); i++){
                assert values != null;
                if(values[i][0] > values[best][0]){
                    best = i;
                }
            }
            if(debugging) System.out.println(best);
            return removeFromFrontier(best);
        }
    }

    public void setInitialState(Compostate<State, Action> state) {
    }

    public void newState(Compostate<State, Action> state, Compostate<State, Action> parent) {
        if (parent != null) {
            state.setTargets(parent.getTargets());
        }
        if (state.marked)
            state.addTargets(state);
        ra.evalForHeuristic(state, this);
    }

    public void notifyExpandingState(Compostate<State, Action> parent, HAction<State, Action> action, Compostate<State, Action> state) {
        if(state.wasExpanded()){ // todo: understand this, i am copying the behavior of the code pre refactor
            state.setTargets(parent.getTargets());
            if (state.marked)
                state.addTargets(state);
        }
    }

    public boolean somethingLeftToExplore() {
        return !explorationFrontier.isEmpty();
    }

    public void expansionDone(Compostate<State, Action> first, HAction<State, Action> second, Compostate<State, Action> child) {
    }

    public void updateUnexploredTransitions(Compostate<State, Action> state, HAction<State, Action> action) {
        state.unexploredTransitions--;
        if(!action.isControllable())
            state.uncontrollableUnexploredTransitions--;
    }

    public void notifyStateIsNone(Compostate<State, Action> state) {
    }


    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.uncontrollableUnexploredTransitions = 0;
        state.unexploredTransitions = 0;
    }

    public void notifyExpansionDidntFindAnything(Compostate<State, Action> parent, HAction<State, Action> action, Compostate<State, Action> child) {
    }

    public boolean fullyExplored(Compostate<State, Action> state) {
        return state.unexploredTransitions == 0;
    }

    public boolean hasUncontrollableUnexplored(Compostate<State, Action> state) {
        return state.uncontrollableUnexploredTransitions > 0;
    }

    public void initialize(Compostate<State, Action> state) {
        state.unexploredTransitions = state.transitions.size();

        state.uncontrollableUnexploredTransitions = 0;
        for(HAction<State,Action> action : state.transitions)
            if(!action.isControllable()) state.uncontrollableUnexploredTransitions ++;

        state.estimates = new HashMap<>();
        state.uncontrollableTransitions = state.uncontrollableUnexploredTransitions;
        state.targets = emptyList();
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> removeFromFrontier(int idx) {
        // removing last element is more efficient

        Pair<Compostate<State, Action>, HAction<State, Action>> stateAction = efficientRemove(idx);

        if(stateAction.getFirst().isStatus(Status.NONE))
            this.updateUnexploredTransitions(stateAction.getFirst(), stateAction.getSecond());

        assert stateAction.getFirst().unexploredTransitions >= 0;

        return stateAction;
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> efficientRemove(int idx) {
        Pair<Compostate<State, Action>, HAction<State, Action>> stateAction = explorationFrontier.get(idx);
        explorationFrontier.set(idx, explorationFrontier.get(explorationFrontier.size()-1));
        explorationFrontier.remove(explorationFrontier.size()-1);
        return stateAction;
    }

    public void addRecommendation(Pair<Compostate<State, Action>, HAction<State, Action>> stateAction, HEstimate<State, Action> estimate) {
        boolean controllableAction = stateAction.getSecond().isControllable();

        if(!controllableAction && estimate.isConflict()){
            stateAction.getFirst().heuristicStronglySuggestsIsError = true;
        }
        if(stateAction.getFirst().isStatus(Status.NONE)){
            explorationFrontier.add(stateAction);
        }
        stateAction.getFirst().addEstimate(stateAction.getSecond(), estimate);
    }

    public int getNumberOfFeatures(){
        return DCSWithFeatures.getNumberOfFeatures();
    }
}

