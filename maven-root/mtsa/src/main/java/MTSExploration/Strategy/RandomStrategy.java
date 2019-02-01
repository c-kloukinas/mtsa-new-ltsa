package MTSExploration.Strategy;

import MTSExploration.MTSExplorer;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class RandomStrategy extends ExplorationStrategy{

    private Random random;

    public RandomStrategy(){
        random = new Random();
    }

    @Override
    public Set<String> chooseControllableActions(MTSExplorer mtsExplorer) {

        Set<String> controllableActions = mtsExplorer.getAvailableControllableActions();
        if(controllableActions.isEmpty())
            return controllableActions;
        else {
            int idx = random.nextInt(controllableActions.size()+1);
            if(idx == controllableActions.size()+1)
                return new HashSet<>();
            else {
                int i = 0;
                for(String action : controllableActions) {
                    if(i == idx) {
                        HashSet<String> set = new HashSet<>();
                        set.add(action);
                        return set;
                    }
                    i++;
                }
            }

        }
        //This statement is never reached
        return new HashSet<>();
    }

}
