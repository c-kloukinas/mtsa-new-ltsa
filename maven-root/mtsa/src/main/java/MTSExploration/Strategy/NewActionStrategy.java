package MTSExploration.Strategy;

import MTSExploration.Strategy.ExplorationStrategy;
import MTSExploration.Knowledge.MTSKnowledge;
import MTSSynthesis.controller.model.gr.GRControllerGoal;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class NewActionStrategy extends ExplorationStrategy{

    private MTSKnowledge knowledge;
    private String[] trace;
    private int traceIdx;

    public NewActionStrategy(MTSKnowledge knowledge, GRControllerGoal<String> goal)
    {
        this.knowledge = knowledge;
    }

    public Set<String> chooseControllableActions(Set<String> availableControllableActions, ArrayList<String> currentTrace) {


        Set<String> executedActions = this.knowledge.getExecutedActionsFromCurrentState();

        Set<String> notYetExecuted = new HashSet<>(availableControllableActions);
        for(Iterator<String> notExecutedIterator = notYetExecuted.iterator(); notExecutedIterator.hasNext();)
        {
            String availableAction = notExecutedIterator.next();
            if(executedActions.contains(availableAction))
                notExecutedIterator.remove();
        }
        //If there is an available action that hasn't been executed before, choose that one. If not, choose the first available one
        if(!notYetExecuted.isEmpty())
            return notYetExecuted;
        else {
            return availableControllableActions;
        }
    }
}
