package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.rankers.PrioritizeUncontrollableRanker;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import java.util.*;

public class MLCompostateConcrete<State, Action> extends MLCompostateFeatures<State, Action> {
    public MLCompostateConcrete(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        super(dcs, modelPath);
    }

    @Override
    public void eval(Compostate<State, Action> compostate) {
        if (!compostate.isEvaluated()) {
            compostate.setupRecommendations();

            HashMap<String, Float> actionRewards = getActionRewards(compostate);

            for (HAction<Action> uncontrollableAction : compostate.getUncontrollableActions()) {
                Integer pseudo_ranking = 0;
                compostate.addRecommendation(new Recommendation<>(uncontrollableAction,
                        new HEstimate(1, new HDist(pseudo_ranking, 1))));
            }

            for (HAction<Action> controllableAction : compostate.getControllableActions()) {
                String actionName = controllableAction.toString();
                float reward = actionRewards.getOrDefault(actionName, 0.0f);
                int predicted_ranking = - Math.round(reward);
                compostate.addRecommendation(new Recommendation<>(controllableAction,
                        new HEstimate(1, new HDist(predicted_ranking, 1))));
            }
            compostate.rankRecommendations(new PrioritizeUncontrollableRanker<>());
            compostate.initRecommendations();
        }
    }

    private HashMap<String, Float> getActionRewards(Compostate<State, Action> compostate) {
        HashMap<String, Float> rewards = new HashMap<>();
        ArrayList<Integer> encodedControllableActions = encodeActions(compostate.getControllableActions());

        // concrete-state encoding
        java.util.List<State> componentStates = compostate.getStates();
        ArrayList<Float> stateEncoded = new ArrayList<>();
        for (State state : componentStates) {
            if (state instanceof Number) {
                stateEncoded.add(((Number) state).floatValue());
            } else {
                throw new IllegalArgumentException("State is not a Number: " + state);
            }
        }

        try {
            OnnxTensor inputTensor = OnnxTensor.createTensor(getOrtEnv(), stateEncoded);
            OnnxTensor tRes = (OnnxTensor) getSession().run(Collections.singletonMap("input", inputTensor)).get(0);
            float[][] res = (float[][]) tRes.getValue();
            float[] predictedRewards = res[0];

            for (int i = 0; i < encodedControllableActions.size(); i++) {
                int actionIndex = encodedControllableActions.get(i);
                String actionName = actionDecoder.get(actionIndex);
                rewards.put(actionName, predictedRewards[i]);
            }
        } catch (OrtException e) {
            System.err.println(e.getMessage());
            e.printStackTrace();
        }

        return rewards;
    }
}
