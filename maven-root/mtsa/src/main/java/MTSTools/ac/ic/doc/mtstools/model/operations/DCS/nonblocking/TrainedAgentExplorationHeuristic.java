package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class TrainedAgentExplorationHeuristic<State, Action> extends FrontierListExplorationHeuristic<State, Action> {

    OrtSession session;
    FloatBuffer input_buffer;
    OrtEnvironment ortEnv;

    TrainedAgentExplorationHeuristic(DirectedControllerSynthesisNonBlocking<State, Action> dcs, String model_path) {
        super(dcs);

        this.ortEnv = OrtEnvironment.getEnvironment();
        ByteBuffer bb = ByteBuffer.allocateDirect(11*4*100000);
        bb.order(ByteOrder.nativeOrder());
        this.input_buffer = bb.asFloatBuffer();

        try {
            OrtSession.SessionOptions opts = new OrtSession.SessionOptions();
            opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT);
            this.session = ortEnv.createSession(model_path, opts);
        } catch (OrtException e) {
            e.printStackTrace();
        }

    }

    private float toFloat(boolean b) {
        return b ? 1.0f : 0.0f;
    }

    private void getActionFeatures(Pair<Compostate<State, Action>, HAction<State, Action>> stateAction){
        Compostate<State, Action> state = stateAction.getFirst();
        HAction<State, Action> action = stateAction.getSecond();

        List<State> childStates = this.dcs.getChildStates(state, action);
        Compostate<State, Action> child = this.dcs.compostates.get(childStates);

        boolean childMarked = true;
        for (int lts = 0; childMarked && lts < this.dcs.ltssSize; ++lts)
            childMarked = this.dcs.defaultTargets.get(lts).contains(childStates.get(lts));

        this.input_buffer.put(toFloat(action.isControllable()));
        this.input_buffer.put(1.0f / ((float) state.getDepth() + 1));
        this.input_buffer.put(((float) state.unexploredTransitions) / state.getTransitions().size());
        this.input_buffer.put(toFloat(state.marked));
        this.input_buffer.put(toFloat(childMarked));

        if (child != null) {
            this.input_buffer.put(toFloat(child.isStatus(Status.GOAL)));
            this.input_buffer.put(toFloat(child.isStatus(Status.ERROR)));
            this.input_buffer.put(toFloat(child.isStatus(Status.NONE)));
            this.input_buffer.put(toFloat(child.getTransitions().size() == 0));
            this.input_buffer.put(((float) child.uncontrollableTransitions) / (child.getTransitions().size()+1));
            this.input_buffer.put(((float) child.unexploredTransitions) / (child.getTransitions().size()+1));
        } else {
            this.input_buffer.put(0.0f);
            this.input_buffer.put(0.0f);
            this.input_buffer.put(0.0f);
            this.input_buffer.put(0.0f); // we assume that it is not deadlock
            this.input_buffer.put(0.5f); // we assume that half of the actions are controllable
            this.input_buffer.put(1.0f); // all actions are unexplored
        }
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        assert explorationFrontier.size() > 0;

        for (int i = 0; i < explorationFrontier.size();) {
            if (!explorationFrontier.get(i).getFirst().isStatus(Status.NONE)) {
                removeFromFrontier(i);
            } else {
                i++;
            }
        }

        this.input_buffer.clear();
        for (Pair<Compostate<State, Action>, HAction<State, Action>> stateAction : explorationFrontier) {
            getActionFeatures(stateAction);
        }
        this.input_buffer.position(0);
        this.input_buffer.limit(explorationFrontier.size()*11);
        FloatBuffer availableActions = this.input_buffer.slice();

        float[][] values = null;
        long[] dim = new long[]{explorationFrontier.size(), 11};
        try {
            OnnxTensor t = OnnxTensor.createTensor(this.ortEnv, availableActions, dim);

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

        return removeFromFrontier(best);
    }
}

