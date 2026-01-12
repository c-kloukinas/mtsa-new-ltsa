package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.rankers.DefaultRanker;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtException;

import java.util.*;

public class MLTransition<State, Action> extends ML_Abstraction<State, Action> {
    private HashMap<String, Integer> transitionsRanking;

    public MLTransition(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        super(dcs, modelPath);
        transitionsRanking = new HashMap<>();
    }

    @Override
    public void eval(Compostate<State, Action> compostate) {
        if (!compostate.isEvaluated()) {
            compostate.setupRecommendations(); //initiliazing recommendations, necesary for compostates

            // explore HAction and children
            for(HAction<Action> action :compostate.getAvailableActions()){
                Compostate<State, Action> child = dcs.buildCompostate(compostate, action);

                int predicted_child_rank = this.predictRanking(compostate, action, child);

                // esto es bastante horrible
                HEstimate estimate = new HEstimate(1, new HDist(predicted_child_rank, 1));
                compostate.addRecommendation(new Recommendation<>(action, estimate));
            }
            compostate.rankRecommendations(new DefaultRanker<>());
            compostate.initRecommendations();
        }
    }

    private int predictRanking(Compostate<State, Action> compostate,
                                HAction<Action> action,
                                Compostate<State, Action> child){
        String transitionRep = compostate.toString() + " -- " + action.toString() + " --> " + child.toString();
        // if ranking was already predicted, return it
        if(transitionsRanking.containsKey(transitionRep)){
            return transitionsRanking.get(transitionRep);
        }

        int predictedRanking = 1; // Ranking is between 0 (best) and 1 (worst) (both inclusive)

        try {
            // predict ranking
            Transition<State, Action> transition = new Transition<>(compostate, action, child);
            LinkedHashMap<String, Float> featuresMap = featureCalculator.extractTransitionFeatures(transition);
            float[][] features = getFeatureVector(featuresMap);

            // call the model
            OnnxTensor inputTensor = OnnxTensor.createTensor(this.ortEnv, features);
            OnnxTensor tRes = (OnnxTensor)session.run(Collections.singletonMap("input", inputTensor)).get(0);
            float[][] res = (float[][])tRes.getValue();
            float predictedRankingFloat = res[0][0];
            // TODO check this, it's mostly because HDist uses integers
            // convert from a float between 0 and 1 to an int between 0 and 100000
            predictedRanking = (int) (predictedRankingFloat * 100000);

        } catch (OrtException e) {
            System.err.println("Error: " + e.getMessage() + "\npredicting ranking for transition '" + action
                    + "' from compostate '" + compostate + "' to compostate '" + child + "'");
            e.printStackTrace();
        }

        transitionsRanking.put(transitionRep, predictedRanking);
        return predictedRanking;
    }
}
