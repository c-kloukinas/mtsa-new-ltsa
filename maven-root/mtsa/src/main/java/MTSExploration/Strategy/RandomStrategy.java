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
        int idx = random.nextInt();
        Set<String> controllableActions = mtsExplorer.getAvailableControllableActions();

        int i = 0;
        for(String controllableAction : controllableActions) {
            if(i == idx) {
                Set<String> res = new HashSet<>();
                res.add(controllableAction);
                return res;
            }
            i++;
        }
        return new HashSet<>();
    }

}
