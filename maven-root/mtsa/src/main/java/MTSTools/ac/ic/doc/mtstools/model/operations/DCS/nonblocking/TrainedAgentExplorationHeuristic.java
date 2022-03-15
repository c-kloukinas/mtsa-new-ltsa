package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.ReadyAbstraction;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;

import static java.util.Collections.emptyList;


public class TrainedAgentExplorationHeuristic<State, Action> implements ExplorationHeuristic<State, Action> {

    ArrayList<Pair<Compostate<State, Action>, HAction<State, Action>>> explorationFrontier;

    OrtSession session;

    OrtEnvironment ortEnv;
    DCSWithFeatures<State, Action> dcs;

    ReadyAbstraction<State, Action> ra;

    TrainedAgentExplorationHeuristic(DirectedControllerSynthesisNonBlocking<State, Action> dcs, String model_path) {
        this.dcs = new DCSWithFeatures<>(dcs);
        this.ra = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);
        if(model_path == null){
            this.session = null;
            this.ortEnv = null;
        } else {
            this.ortEnv = OrtEnvironment.getEnvironment();
            ByteBuffer bb = ByteBuffer.allocateDirect(11*4*100000);
            bb.order(ByteOrder.nativeOrder());
            this.dcs.setFeaturesBuffer(bb.asFloatBuffer());

            try {
                OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
                opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT);
                this.session = ortEnv.createSession(model_path, opts);
            } catch (OrtException e) {
                e.printStackTrace();
            }
        }
        this.explorationFrontier = new ArrayList<>();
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

    public void computeFeatures(){
        filterFrontier();
        assert explorationFrontier.size() > 0;

        dcs.clear_buffer();
        for (Pair<Compostate<State, Action>, HAction<State, Action>> stateAction : explorationFrontier) {
            dcs.getActionFeatures(stateAction);
        }
        /*FloatBuffer availableActions = dcs.getAvailableActions(explorationFrontier.size());
        for(int i = 0; i < explorationFrontier.size(); i++){
            for(int j = 0; j < DCSWithFeatures.getNumberOfFeatures(); j++){
                System.out.print(availableActions.get()+" ");
            }
            System.out.println();
        }
        System.out.println("--------------------------");*/
    }


    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        computeFeatures();

        FloatBuffer availableActions = dcs.getAvailableActions(explorationFrontier.size());

        float[][] values = null;
        try {
            OnnxTensor t = OnnxTensor.createTensor(this.ortEnv, availableActions, new long[]{explorationFrontier.size(), 11});

            OrtSession.Result results = session.run(Collections.singletonMap("X", t));
            values = (float[][]) results.get(0).getValue();
        } catch (OrtException e) {
            e.printStackTrace();
        }

        int best = 0;
        for(int i = 0; i < explorationFrontier.size(); i++){
            assert values != null;
            if(values[i][0] > values[best][0]){
                best = i;
            }
        }
        // System.out.println(best);
        return removeFromFrontier(best);
    }


    public void setInitialState(Compostate<State, Action> initial) {
        if (initial.marked)
            initial.addTargets(initial);
        ra.evalWithoutRecommendations(initial);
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

    public void addActionsToFrontier(Compostate<State, Action> state) {
        for (HAction<State, Action> action : state.transitions)
            if(state.isStatus(Status.NONE)) explorationFrontier.add(new Pair<>(state, action));
    }


    public void notifyExpandingState(Compostate<State, Action> compostate, HAction<State, Action> action, Compostate<State, Action> childCompostate) {
        childCompostate.setTargets(compostate.getTargets());
        if (childCompostate.marked)
            childCompostate.addTargets(childCompostate);
    }


    public void notifyStateIsNone(Compostate<State, Action> state) {

    }


    public void notifyStateSetErrorOrGoal(Compostate<State, Action> state) {
        state.uncontrollableUnexploredTransitions = 0;
        state.unexploredTransitions = 0;
    }

    public void newState(Compostate<State, Action> state) {
        addActionsToFrontier(state);
        ra.evalWithoutRecommendations(state);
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

        state.uncontrollableTransitions = state.uncontrollableUnexploredTransitions;

        state.estimates = new HashMap<>();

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
}

