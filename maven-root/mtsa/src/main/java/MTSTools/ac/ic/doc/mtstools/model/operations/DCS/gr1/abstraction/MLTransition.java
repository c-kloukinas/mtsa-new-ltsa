package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.rankers.DefaultRanker;
import ai.onnxruntime.*;

import java.util.*;

public class MLTransition<State, Action> extends ML_Abstraction<State, Action> {
    private HashMap<String, Integer> transitionsRanking;
    private boolean evaluatingAState = false;

    public MLTransition(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        super(dcs, modelPath);
        transitionsRanking = new HashMap<>();
    }

    @Override
    public void eval(Compostate<State, Action> compostate) {
        if (!compostate.isEvaluated() && !evaluatingAState) {
            evaluatingAState = true;
            compostate.setupRecommendations(); //initiliazing recommendations, necesary for compostates

            // explore HAction and successors
            for(HAction<Action> action :compostate.getAvailableActions()){
                Compostate<State, Action> successor = dcs.buildCompostate(compostate, action);
                compostate.addSuccessor(action, successor);

                Transition<State, Action> transition = new Transition<>(compostate, action, successor);
                int predicted_rank = this.predictRanking(transition);

                // esto es bastante horrible
                HEstimate estimate = new HEstimate(1, new HDist(predicted_rank, 1));
                compostate.addRecommendation(new Recommendation<>(action, estimate, successor));
            }
            compostate.rankRecommendations(new DefaultRanker<>());
            compostate.initRecommendations();
            evaluatingAState = false;
        }
    }

    @Override
    protected float callModel(float[][] features, Transition<State, Action> transition) {
        float predictedValue = 0f;

        try {
            OnnxTensor inputTensor = OnnxTensor.createTensor(this.ortEnv, features);
            OrtSession.Result result = session.run(Collections.singletonMap("input", inputTensor));

            // Predicted label (equivalent to .predict())
//            OnnxTensor labelTensor = (OnnxTensor) result.get("output_label").get();
//            long[] predictedLabel = (long[]) labelTensor.getValue();

            // Probabilities (equivalent to .predict_proba())
            OnnxSequence probSeq = (OnnxSequence) result.get("output_probability").get();
            OnnxMap probMap = (OnnxMap) probSeq.getValue().get(0);

            // Now probMap is essentially Map<Long, Float> (class index → probability)
            @SuppressWarnings("unchecked")
            Map<Long, Float> probabilities = (Map<Long, Float>) probMap.getValue();

            // Since we want to behave like "ranking" (bigger is worse) we return the probability of class 0,
            // if it's bigger then there's more chance this transition is not part of the controller
            predictedValue = probabilities.get(0L);
        } catch (OrtException e) {
            System.err.println("Error: " + e.getMessage() + "\npredicting ranking for transition '" + transition + "'");
            e.printStackTrace();
        }

        return predictedValue;
    }

    public int predictRanking(Transition<State, Action> transition){
        String transitionRep = transition.toString();

        // if ranking was already predicted, return it
        if(transitionsRanking.containsKey(transitionRep)){
            return transitionsRanking.get(transitionRep);
        }

        // predict ranking
        LinkedHashMap<String, Float> featuresMap = featureCalculator.extractTransitionFeatures(transition);
        float[][] features = getFeatureVector(featuresMap);

        // call the model
        float predictedValue = callModel(features, transition);
        // TODO check this, it's mostly because HDist uses integers
        // convert from a float between 0 and 1 to an int between 0 and 10000
        int predictedRanking = (int) (predictedValue * 10000);

        transitionsRanking.put(transitionRep, predictedRanking);
        return predictedRanking;
    }

    public float getInControllerProbability(Transition<State, Action> transition){
        // the transition should be in the cache, if not something went wrong
        String transitionRep = transition.toString();
        if(!transitionsRanking.containsKey(transitionRep)){
            System.err.println("Warning: Trying to get the predicted probability of a transition that was not predicted before: " + transition);
//            throw new IllegalStateException("Trying to get the predicted probability of a transition that was not predicted before: " + transition);
            predictRanking(transition);
        }
        int predictedRanking = transitionsRanking.get(transitionRep);
        float predictedProba = 1f - (predictedRanking / 10000f);
        return predictedProba;
    }
}
