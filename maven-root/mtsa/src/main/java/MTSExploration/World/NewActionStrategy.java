package MTSExploration.World;

import MTSExploration.ExplorationStrategy;
import MTSExploration.Knowledge.MTSKnowledge;
import MTSSynthesis.controller.model.gr.GRControllerGoal;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class NewActionStrategy extends ExplorationStrategy{

    private MTSKnowledge knowledge;
    private GRControllerGoal<String> goal;

    public NewActionStrategy(MTSKnowledge knowledge, GRControllerGoal<String> goal)
    {
        this.knowledge = knowledge;
        this.goal = goal;
    }

    public Set<String> chooseControllableActions(Set<String> availableActions, ArrayList<String> currentTrace) {

        Set<String> controllableActions = goal.getControllableActions();
        Set<String> availableControllableActions = availableActions;

        //TODO: VER SUGERENCIA DE USAR REMOVEIF
        for(Iterator<String> iterator = availableControllableActions.iterator(); iterator.hasNext();)
        {
            String action = iterator.next();
            if(!controllableActions.contains(action))
                iterator.remove();
        }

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
