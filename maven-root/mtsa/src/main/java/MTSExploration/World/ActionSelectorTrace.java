package MTSExploration.World;

import MTSExploration.World.ActionSelector;

import java.util.List;
import java.util.Random;

public class ActionSelectorTrace extends ActionSelector {

    private String[] trace;
    private int currentIdx;
    private Random random;

    public ActionSelectorTrace(String[] trace)
    {
        this.trace = trace;
        currentIdx = 0;
        random = new Random();
    }

    public String choose(List<String> availableActions)
    {
        String chosenAction;
        if(availableActions.contains(trace[currentIdx]))
        {
            chosenAction = trace[currentIdx];
            currentIdx++;
            if(currentIdx==trace.length)
                currentIdx = 0;
            return chosenAction;
        }
        else
            return availableActions.get(random.nextInt(availableActions.size()));

    }
}
