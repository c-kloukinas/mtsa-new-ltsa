package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.rankers.DefaultRanker;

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

            // explore HAction and successors
            for(HAction<Action> action :compostate.getAvailableActions()){
                Compostate<State, Action> successor = dcs.buildCompostate(compostate, action);

                Transition<State, Action> transition = new Transition<>(compostate, action, successor);
                int predicted_rank = this.predictRanking(transition);

                // esto es bastante horrible
                HEstimate estimate = new HEstimate(1, new HDist(predicted_rank, 1));
                compostate.addRecommendation(new Recommendation<>(action, estimate));
            }
            compostate.rankRecommendations(new DefaultRanker<>());
            compostate.initRecommendations();
        }
    }

    private int predictRanking(Transition<State, Action> transition){
        String transitionRep = transition.toString();

        // if ranking was already predicted, return it
        if(transitionsRanking.containsKey(transitionRep)){
            return transitionsRanking.get(transitionRep);
        }

        // predict ranking
        LinkedHashMap<String, Float> featuresMap = featureCalculator.extractTransitionFeatures(transition);
        float[][] features = getFeatureVector(featuresMap);

        // call the model
        float predictedRankingFloat = callModel(features, transition);
        // TODO check this, it's mostly because HDist uses integers
        // convert from a float between 0 and 1 to an int between 0 and 100000
        int predictedRanking = (int) (predictedRankingFloat * 100000);

        transitionsRanking.put(transitionRep, predictedRanking);
        return predictedRanking;
    }
}
