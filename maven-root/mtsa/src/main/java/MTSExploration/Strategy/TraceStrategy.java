package MTSExploration.Strategy;

import MTSExploration.MTSExplorer;
import MTSExploration.Strategy.ExplorationStrategy;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class TraceStrategy extends ExplorationStrategy {

    private String[] trace;
    private int currentIdx;

    public TraceStrategy(String[] trace)
    {
        this.trace = trace;
        this.currentIdx = 0;
    }

    @Override
    public Set<String> chooseControllableActions(MTSExplorer explorer)
    {
        Set<String> availableControllableActions = explorer.getAvailableControllableActions();
        if(availableControllableActions.contains(trace[currentIdx]))
        {
            String action = trace[currentIdx];
            currentIdx++;
            if(currentIdx >= trace.length)
                currentIdx = 0;
            Set<String> set = new HashSet<>();
            set.add(action);
            return set;
        }
        else
            return availableControllableActions ;


    }
}
