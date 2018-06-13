package MTSExploration.Strategy;

import MTSExploration.MTSExplorer;
import MTSExploration.Strategy.ExplorationStrategy;
import MTSExploration.Knowledge.MTSKnowledge;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;

import javax.websocket.Decoder;
import java.util.*;

public class NewActionStrategy extends ExplorationStrategy{

    private MTSKnowledge knowledge;

    public NewActionStrategy(MTSKnowledge knowledge, GRControllerGoal<String> goal)
    {
        this.knowledge = knowledge;
    }


    //Changes were made because an action is considered not executed when it hasnt been executed in at least one state
    public Set<String> chooseControllableActions(MTSExplorer explorer) {

        Set<String> unexecutedActions = this.knowledge.getUnexecutedActions();
        Set<String> availableControllableActions = explorer.getAvailableControllableActions();
        unexecutedActions.retainAll(availableControllableActions);
        if(unexecutedActions.isEmpty())
            return availableControllableActions;
        else
            return unexecutedActions;

        /*
        Set<String> executedActions = this.knowledge.getExecutedActionsFromCurrentState();

        Set<String> availableControllableActions = explorer.getAvailableControllableActions();
        Set<String> notYetExecuted = new HashSet<>(availableControllableActions);
        notYetExecuted.removeIf(a -> executedActions.contains(a));
        //If there is an available action that hasn't been executed before, choose that one. If not, choose the first available one
        if(!notYetExecuted.isEmpty())
            return notYetExecuted;
        else
            return availableControllableActions;

        */
    }



}
