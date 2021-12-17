package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.nonblocking.abstraction.HAction;

import java.util.Random;

public class RandomExplorationHeuristic<State, Action> extends FrontierListExplorationHeuristic<State, Action> {

    RandomExplorationHeuristic() {
        super();
    }

    public Pair<Compostate<State, Action>, HAction<State, Action>> getNextAction() {
        explorationFrontier.removeIf(stateAction -> !stateAction.getFirst().isStatus(Status.NONE));
        assert explorationFrontier.size() > 0;
        float maxActionValue = 0;
        int maxAction = 0;
        Random rand = new Random();
        long seed = rand.nextLong();
        rand.setSeed(seed);
        // System.out.println("Random seed for heuristic: "+seed);

        for(int i = 0; i < explorationFrontier.size(); i++){
            float val = rand.nextFloat();
            if(val > maxActionValue){
                maxActionValue = val;
                maxAction = i;
            }
        }
        Pair<Compostate<State, Action>, HAction<State, Action>> stateAction = explorationFrontier.remove(maxAction);

        stateAction.getFirst().unexploredTransitions--;
        if(!stateAction.getSecond().isControllable())
            stateAction.getFirst().uncontrollableUnexploredTransitions--;

        return stateAction;
    }
}
