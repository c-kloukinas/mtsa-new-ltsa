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
        return controllableActions;
    }

}
