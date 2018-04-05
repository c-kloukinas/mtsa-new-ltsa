package MTSExploration.World;

import MTSExploration.ExplorationStrategy;
import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.MTSControllerSynthesizer;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.EmptyLTSOuput;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class OptimisticControllerStrategy extends ExplorationStrategy{

    private MTSKnowledge knowledge;
    private GRControllerGoal<String> goal;

    public OptimisticControllerStrategy(MTSKnowledge knowledge, GRControllerGoal<String> goal) {
        this.knowledge = knowledge;
        this.goal = goal;
    }

    public HashSet<String> getControllerActions(ArrayList<String> currentTrace) {
        MTS<Long, String> composedMTS = this.knowledge.composeFromInitialState();
        MTSControllerSynthesizer synthesizer = new MTSControllerSynthesizer();
        HashSet<String> actions = synthesizer.getControllerActions(composedMTS, this.goal.copy(), new EmptyLTSOuput(), currentTrace);
        return actions;
    }

    public Set<String> chooseControllableActions(Set<String> availableActions, ArrayList<String> currentTrace) {

        Set<String> chosenActions = new HashSet<>(getControllerActions(currentTrace));
        Set<String> controllableActions = goal.getControllableActions();
        //TODO: REVISAR ACA TAMBIEN ESTE FOR
        for(Iterator<String> iterator = chosenActions.iterator(); iterator.hasNext();)
        {
            String action = iterator.next();
            if(!controllableActions.contains(action))
                iterator.remove();
        }
        return chosenActions;
    }


    //Podria servirme esto para poder despues buscar estados no explorados

    /**
     * Assumes input actions are controllable
     */
    /*
    public String chooseAction(Set<String> availableActions)
    {
        // que excepcion deberia crear?
        if(!goal.getControllableActions().containsAll(availableActions))
            throw new UnsupportedOperationException("Controller is choosing uncontrollable actions");

        Set<String> controllerAvailableActions = getControllerAvailableActions();
        controllerAvailableActions.retainAll(availableActions);
        if (controllerAvailableActions.isEmpty())
            controllerAvailableActions = availableActions;
        return chooseNewAction(controllerAvailableActions);
    }
*/

    /*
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
