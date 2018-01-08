package MTSExploration.World;

import MTSExploration.World.ActionSelector;

import java.util.List;
import java.util.Random;

public class ActionSelectorRandom extends ActionSelector {

    private Random random;

    public ActionSelectorRandom()
    {
        random = new Random();
    }

    //Chooses a random action from the list
    public String choose(List<String> availableActions)
    {
        return availableActions.get(random.nextInt(availableActions.size()));
    }
}
