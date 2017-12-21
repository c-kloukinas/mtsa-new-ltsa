package MTSExploration.World;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Random;
import java.util.Set;

public class World {

    private LTSImpl<Long, String>[] machines;
    private Long[] currentStates;
    private Random random;
    private String[] names;
    private Set<String> controllableActions;

    public World(LTSImpl<Long, String>[] machines, String[] names, Set<String> controllableActions)
    {
        Long zero = 0L;
        this.machines = new LTSImpl[machines.length];
        currentStates = new Long[machines.length];
        for(int i = 0; i < machines.length; i++)
        {
            this.machines[i] = machines[i];
            currentStates[i] = zero;
        }
        this.random = new Random();
        this.names = names;
        this.controllableActions = controllableActions;
    }

    public Set<String> getAvailableActions(int machineNumber) {
        BinaryRelation<String, Long> transitionsFromCurrentState = machines[machineNumber].getTransitions(currentStates[machineNumber]);
        Set<String> availableActions = new HashSet<>();
        Iterator<Pair<String, Long>> iterator = transitionsFromCurrentState.iterator();

        while(iterator.hasNext())
        {
            String action = iterator.next().getFirst();
            availableActions.add(action);
        }
        return availableActions;
    }

    /**
     * Decides if it is the turn of the controller or the environment.
     * @return
     */
    public boolean controllersTurn()
    {
        return random.nextBoolean();
    }

    public String[] getNames() { return this.names; }

    public void executeControllable(String action)
    {
        for(int i=0; i < machines.length; i++)
            execute(action, i);
    }

    /**
     * Answers if there are uncontrollable actions available for execution
     * @return
     */
    public boolean canExecuteUncontrollable()
    {
        Set<String> availableUncontrollableActions = getAvailableActions();
        availableUncontrollableActions.removeAll(this.controllableActions);
        return !availableUncontrollableActions.isEmpty();
    }

    /**
     * Answers if there are controllable actions available for execution
     * @return
     */
    public boolean canExecuteControllable()
    {
        Set<String> availableControllableActions = getAvailableActions();
        availableControllableActions.retainAll(this.controllableActions);
        return !availableControllableActions.isEmpty();
    }

    /**
     * Executes an uncontrollable action in world and returns it
     * @return
     */
    public String executeUncontrollable()
    {
        Set<String> availableUncontrollableActions = getAvailableActions();
        availableUncontrollableActions.removeAll(this.controllableActions);
        //We have to choose one available uncontrollable action
        //For now we just choose the first one the iterator gives us
        String action = availableUncontrollableActions.iterator().next();
        for(int i=0; i< machines.length; i++)
            execute(action, i);
        return action;
    }

    /**
     * Assumes the action is available
     * @param action
     */
    public void execute(String action, int machineIdx)
    {
        Long currentState = this.currentStates[machineIdx];
        LTSImpl<Long, String> machine = this.machines[machineIdx];
        BinaryRelation<String, Long> transitions = machine.getTransitions(currentState);
        if(!transitions.getImage(action).isEmpty())
        {
            //It should have only one element (deterministic machine)
            Set<Long> to = transitions.getImage(action);
            currentStates[machineIdx] = to.iterator().next();
        }
    }

    public Set<String> getAvailableActions()
    {
        //Finds the intersection between the available actions of all machines
        Set<String> availableActions = new HashSet<>();
        availableActions = this.getAvailableActions(0);
        for(int i = 1; i < machines.length; i++)
        {
            //No es exactamente esto porque la accion podria no estar en el alfabeto de la maquina
            for (String action: availableActions)
            {
                //if the action is shared between machines and is not avaiable for one of them
                if(this.machines[i].getActions().contains(action) && !this.getAvailableActions(i).contains(action))
                    availableActions.remove(action);
            }
        }
        return availableActions;
    }


    public Long[] getCurrentStates()
    {
        return currentStates;
    }

    public Long getCurrentState(int machineIdx)
    {
        return currentStates[machineIdx];
    }

    public void removeUnreachableStates()
    {
        for (LTSImpl<Long, String> machine: machines)
            machine.removeUnreachableStates();
    }

    public LTSImpl[] getMachines()
    {
        return machines;
    }
}
