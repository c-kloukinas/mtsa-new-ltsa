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

    public HashSet<String> getControllerAvailableActions()
    {
        MTS<Long, String> composedMTS = this.knowledge.compose();
        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();
        HashSet<String> actions = synthesizer.getControllerAvailableActions(composedMTS, this.goal.copy(), new EmptyLTSOuput());
        return actions;
    }

    //Podria servirme esto para poder despues buscar estados no explorados

    public String chooseAction(Set<String> availableActions)
    {
        //TODO: POR AHORA NO PIDO LAS ACCIONES DEL CONTROLADOR PARA MEJORAR EL TIEMPO DE COMPUTO.
        //TODO: CONSIDERAR SI ES TAN NECESARIO TENERLO
        /*
        Set<String> controllerAvailableActions = getControllerAvailableActions();
        availableActions.retainAll(this.goal.getControllableActions());

        controllerAvailableActions.retainAll(availableActions);
        if (controllerAvailableActions.isEmpty())
            controllerAvailableActions = availableActions;
        */
        return chooseNewAction(availableActions);
    }

    public String chooseNewAction(Set<String> availableControllableActions)
    {

        //Checks that the actions are controllable
        availableControllableActions.retainAll(goal.getControllableActions());

        Set<String> executedActions = this.knowledge.getExecutedActionsFromCurrentState();

        ArrayList<String> notYetExecuted = new ArrayList<>();
        notYetExecuted.addAll(availableControllableActions);
        notYetExecuted.removeAll(executedActions);
        Random random = new Random();
        //If there is an available action that hasn't been executed before, choose that one. If not, choose the first available one
        if(!notYetExecuted.isEmpty())
            return notYetExecuted.get(random.nextInt(notYetExecuted.size()));
        else
        {
            //TODO: HERE I SHOULD IMPLEMENT THE METHOD GETCONTROLLERNEXTACTION FROM STRATEGYNEWACTION.
            // How do i do that with multiple machines?
            // Si copiara ese metodo tendria que recorrer todos los estados posibles de la composicion..
            // Quizas lo que podria hacer es buscar en el controlador el estado que tenga acciones sin ejecutar.

            //Using notYetExecuted purely to be able to get a random item
            notYetExecuted.addAll(availableControllableActions);
            return notYetExecuted.get(random.nextInt(availableControllableActions.size()));
        }
    }

}
