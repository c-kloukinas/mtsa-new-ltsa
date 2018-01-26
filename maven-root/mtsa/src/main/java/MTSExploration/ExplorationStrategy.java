package MTSExploration;



import MTSExploration.Knowledge.MTSKnowledge;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.EmptyLTSOuput;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public class ExplorationStrategy {
    private MTSKnowledge knowledge;
    private GRControllerGoal<String> goal;

    public ExplorationStrategy(MTSKnowledge knowledge, GRControllerGoal<String> goal)
    {
        this.knowledge = knowledge;
        this.goal = goal;
    }

    public HashSet<String> getControllerActions()
    {
        MTS<Long, String> composedMTS = this.knowledge.compose();
        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();
        HashSet<String> actions = synthesizer.getControllerActions(composedMTS, this.goal.copy(), new EmptyLTSOuput());
        return actions;
    }

//TODO: pensar un ejemplo en el que elija un conjunto vacio de acciones
    public Set<String> chooseControllableActions(Set<String> availableControllableActions)
    {
        if(!goal.getControllableActions().containsAll(availableControllableActions))
            throw new UnsupportedOperationException("Controller is choosing uncontrollable actions");

        Set<String> controllerActions = getControllerActions();
        controllerActions.retainAll(availableControllableActions);
        return controllerActions;
    }
    //Podria servirme esto para poder despues buscar estados no explorados
    /**
     * Assumes input actions are controllable
     */
    /*
    public String chooseAction(Set<String> availableActions)
    {
        //TODO: que excepcion deberia crear?
        if(!goal.getControllableActions().containsAll(availableActions))
            throw new UnsupportedOperationException("Controller is choosing uncontrollable actions");

        Set<String> controllerAvailableActions = getControllerAvailableActions();
        controllerAvailableActions.retainAll(availableActions);
        if (controllerAvailableActions.isEmpty())
            controllerAvailableActions = availableActions;
        return chooseNewAction(controllerAvailableActions);
    }

    public String chooseNewAction(Set<String> availableControllableActions)
    {

        Set<String> executedActions = this.knowledge.getExecutedActionsFromCurrentState();

        ArrayList<String> notYetExecuted = new ArrayList<>(availableControllableActions);
        notYetExecuted.removeAll(executedActions);
        Random random = new Random();
        //If there is an available action that hasn't been executed before, choose that one. If not, choose the first available one
        if(!notYetExecuted.isEmpty())
            return notYetExecuted.get(random.nextInt(notYetExecuted.size()));
        else
        {
            //Using notYetExecuted purely to be able to get a random item
            notYetExecuted.addAll(availableControllableActions);
            return notYetExecuted.get(random.nextInt(availableControllableActions.size()));
        }
    }
    */

}
