package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.*;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.rankers.DefaultRanker;

import java.util.Comparator;

public class DebuggingAbstraction<State, Action>  implements OneCompostateAbstraction<State, Action> {
    /**
     * This is a mock Abstraction, we only want to make the compostates usable
     * But we don't want to have a good heuristic, we want to order the recommendations as we see fit.
     * Everything else the other Abstractions have, we are omitting it here
     */
    public DebuggingAbstraction() {

    }

    @Override
    public void eval(Compostate<State, Action> compostate) {
        //this needs to set "recommendations", "recommendations", "recommendit" so the compostate can work as usual
        if (!compostate.isEvaluated()) {
            compostate.setupRecommendations(); //initiliazing recommendations, necesary for compostates
            for (HAction<Action> action : compostate.getAvailableActions()) {
                //the estimates are the first 1 or 3 chars of the action name, so it is easy to order them!
                String characters = action.toString();
                int priorityOfAction = characters.charAt(0);
                if (characters.length() >= 3) {
                    priorityOfAction = characters.charAt(0) + characters.charAt(1) + characters.charAt(2);
                }
                HEstimate estimate = new HEstimate(1, new HDist(priorityOfAction, 1));
                compostate.addRecommendation(new Recommendation<>(action, estimate));
            }
            //compostate.rankRecommendations(); //we dont use the regular rankRecommendations because the ranker is
            //smarter than what we want.
            if (!compostate.recommendations.isEmpty()) {
                compostate.recommendations.sort(new DefaultRanker<>());
            }

            //We still have to give a way in the FSPs to enable or disable the DebuggingAbstraction
            compostate.initRecommendations(); //initializing recommendit and recommendation, necesary for compostates
        }
    }
}
