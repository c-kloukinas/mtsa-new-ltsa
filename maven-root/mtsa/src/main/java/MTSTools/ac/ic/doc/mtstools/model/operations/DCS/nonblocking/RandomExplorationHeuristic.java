package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.util.Random;

public class RandomExplorationHeuristic<State, Action> extends FrontierListExplorationHeuristic<State, Action> {

    private final Random rand;

    RandomExplorationHeuristic(DirectedControllerSynthesisNonBlocking<State, Action> dcs) {
        super(dcs);
        this.rand = new Random();
        long seed = rand.nextLong();
        rand.setSeed(seed);
        System.out.println("Random seed for heuristic: "+seed);
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        assert explorationFrontier.size() > 0;
        float maxActionValue = 0;
        int maxAction = 0;

        for(int i = 0; i < explorationFrontier.size(); i++){
            float val = rand.nextFloat();
            if(val > maxActionValue){
                maxActionValue = val;
                maxAction = i;
            }
        }

        return removeFromFrontier(maxAction);
    }
}
