package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.rankers.PrioritizeUncontrollableRanker;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import java.util.*;

public class MLCompostateConcrete<State, Action> implements OneCompostateAbstraction<State, Action> {
    private final DirectedControllerSynthesisGR1<State, Action> dcs;
    private final DCSFeatureCalculator<State, Action> featureCalculator;
    private final String modelName;
    private final HashMap<String, Integer> actionEncoder;
    private final HashMap<Integer, String> actionDecoder;

    private OrtEnvironment ortEnv;
    private OrtSession.SessionOptions opts;
    private OrtSession session;

    public MLCompostateConcrete(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        ortEnv = null;
        opts = null;
        session = null;
        modelName = modelPath.substring(modelPath.lastIndexOf("/") + 1);
        loadModelFromPath(modelPath);

        this.dcs = dcs;
        this.featureCalculator = new DCSFeatureCalculator<>(dcs, session, modelName);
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

    private ArrayList<Integer> encodeActions(Set<HAction<Action>> actions) {
        ArrayList<Integer> encodedActions = new ArrayList<>();
        for (HAction<Action> action : actions) {
            String actionName = action.getAction().toString();
            encodedActions.add(actionEncoder.get(actionName));
        }
        return encodedActions;
    }

    private void loadModelFromPath(String modelPath) {
        if(!modelPath.isEmpty()) {
            ortEnv = OrtEnvironment.getEnvironment();
            opts = new OrtSession.SessionOptions();
            try {
                opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT);
                session = ortEnv.createSession(modelPath);
            } catch (OrtException e) {
                throw new RuntimeException(e);
            }
        }
    }

    @Override
    public void eval(Compostate<State, Action> compostate) {
        if (!compostate.isEvaluated()) {
            compostate.setupRecommendations(); //initiliazing recommendations, necesary for compostates

            HashMap<String, Float> actionRewards = getActionRewards(compostate);

            // add all uncontrollable actions with probability 1
            for (HAction<Action> uncontrollableAction : compostate.getUncontrollableActions()) {
                Integer pseudo_ranking = 0; // uncontrollable actions "ranking" is 0 so we see them first
                compostate.addRecommendation(new Recommendation<>(uncontrollableAction,
                        new HEstimate(1, new HDist(pseudo_ranking, 1))));
            }

            // add all controllable actions with their predicted rewards
            for (HAction<Action> controllableAction : compostate.getControllableActions()) {
                String actionName = controllableAction.toString();
                float reward = actionRewards.getOrDefault(actionName, 0.0f);
                int predicted_ranking = - Math.round(reward); // high rewards are better so they need to go to lower rankings
                compostate.addRecommendation(new Recommendation<>(controllableAction,
                        new HEstimate(1, new HDist(predicted_ranking, 1))));
            }
            compostate.rankRecommendations(new PrioritizeUncontrollableRanker<>());
            compostate.initRecommendations();
        }
    }

    private HashMap<String, Float> getActionRewards(Compostate<State, Action> compostate) {
        HashMap<String, Float> rewards = new HashMap<>();
        // get the available controllable actions and encode them
        ArrayList<Integer> encodedControllableActions = encodeActions(compostate.getControllableActions());
        // this was made to be used with RL, concrete state component, that only sees and chooses actions that
        // are controllable and tries to follow what a (specific/trained by) controller would do

        // state encoding = concrete state
        List<State> componentStates = compostate.getStates();
        ArrayList<Float> stateEncoded = new ArrayList<>();

        for (State state : componentStates) {
            if (state instanceof Number) {
                stateEncoded.add(((Number) state).floatValue());
            } else {
                throw new IllegalArgumentException("State is not a Number: " + state);
            }
        }

        try{
            //convert to tensor and call the model
            OnnxTensor inputTensor = OnnxTensor.createTensor(this.ortEnv, stateEncoded);
            OnnxTensor tRes = (OnnxTensor)session.run(Collections.singletonMap("input", inputTensor)).get(0);
            float[][] res = (float[][])tRes.getValue();
            float[] predictedRewards = res[0];

            // for each encodedControllableAction, get the corresponding probability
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
