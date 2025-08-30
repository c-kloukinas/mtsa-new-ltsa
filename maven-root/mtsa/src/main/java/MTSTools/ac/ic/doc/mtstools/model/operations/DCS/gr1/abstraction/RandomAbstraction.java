package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Alphabet;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public class RandomAbstraction<State, Action> implements OneCompostateAbstraction<State, Action> {
    java.util.Random random;

    public RandomAbstraction(Long seed) {
        this.random = new java.util.Random(seed);
    }

    @Override
    public void eval(Compostate<State, Action> compostate) {
        //this needs to set "recommendations", "recommendations", "recommendit" so the compostate can work as usual
        if(!compostate.isEvaluated()) {
            compostate.setupRecommendations(); //initiliazing recommendations, necesary for compostates
            Set<HAction<Action>> availableActions = compostate.getAvailableActions();
            //shuffle them
            ArrayList<HAction<Action>> actionsList = new ArrayList<>(availableActions);
            java.util.Collections.shuffle(actionsList, random);
            //add them to the compostate as recommendations
            for(int i=0; i<actionsList.size(); i++) {
                HAction<Action> action = actionsList.get(i);
                HEstimate estimate = new HEstimate(1, new HDist(i, 1));
                compostate.addRecommendation(new Recommendation<>(action, estimate));
            }
            compostate.initRecommendations();
        }
    }
}
