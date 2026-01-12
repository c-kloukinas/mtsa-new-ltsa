package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.rankers.PrioritizeUncontrollableRanker;
import ai.onnxruntime.*;

import java.util.*;

public class MLCompostateFeatures<State, Action> extends ML_Abstraction<State, Action> {
    protected final HashMap<String, Integer> actionEncoder;
    protected final HashMap<Integer, String> actionDecoder;

    public MLCompostateFeatures(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        super(dcs, modelPath);
        this.actionEncoder = createActionEncoder();
        this.actionDecoder = new HashMap<>();
        for (Map.Entry<String, Integer> entry : actionEncoder.entrySet()) {
            actionDecoder.put(entry.getValue(), entry.getKey());
        }
    }

    private HashMap<String, Integer> createActionEncoder() {
        HashMap<String, Integer> actionEncoder = new HashMap<>();
        // get the set of controllable actions from dcs and sort them in alphabetical order
        ArrayList<Action> controllableSorted = new ArrayList<>(new TreeSet<>(dcs.controllable));

        for (int i = 0; i < controllableSorted.size(); i++) {
            Action action = controllableSorted.get(i);
            String actionName = action.toString();
            actionEncoder.put(actionName, i);
        }
        return actionEncoder;
    }

    ArrayList<Integer> encodeActions(Set<HAction<Action>> actions) {
        ArrayList<Integer> encodedActions = new ArrayList<>();
        for (HAction<Action> action : actions) {
            String actionName = action.getAction().toString();
            encodedActions.add(actionEncoder.get(actionName));
        }
        return encodedActions;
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

        LinkedHashMap<String, Float> featuresMap = getFeatureCalculator().getCompostateRolesAbstraction(compostate);
        float[][] features = getFeatureVector(featuresMap);

        try {
            OnnxTensor inputTensor = OnnxTensor.createTensor(getOrtEnv(), features);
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
