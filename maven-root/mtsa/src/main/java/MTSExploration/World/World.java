package MTSExploration.World;

import MTSExploration.ActionSelector;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;

import java.util.*;

public class World {

    private LTSImpl<Long, String>[] machines;
    private Long[] currentStates;
    private Random random;
    private String[] names;
    private Set<String> controllableActions;
    private ActionSelector[] actionSelectors;


    public World(LTSImpl<Long, String>[] machines, String[] names, Set<String> controllableActions,
                 ActionSelector[] actionSelectors)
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
        this.actionSelectors = actionSelectors;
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
        ArrayList<Set<String>> availableActionsByMachine = new ArrayList<>();
        for(int i = 0; i < machines.length; i++)
            availableActionsByMachine.add(i, getAvailableActions(i));

        Set<String> availableActions = new HashSet<>();
        for(int i=0; i < this.machines.length; i++)
        {
            availableActions.addAll(availableActionsByMachine.get(i));
        }

        for (Iterator<String> it = availableActions.iterator(); it.hasNext();)
        {
            String action = it.next();
            for(int i=0; i < this.machines.length; i++)
            {
                if(inAlphabet(action, i) && !availableActionsByMachine.get(i).contains(action))
                    it.remove();
            }
        }

        return availableActions;

    }

    public boolean inAlphabet(String action, int machineIdx)
    {
        return machines[machineIdx].getActions().contains(action);
    }

    public Long[] getCurrentStates()
    {
        return currentStates;
    }

    public Long getCurrentState(int machineIdx)
    {
        return currentStates[machineIdx];
    }

    public LTSImpl[] getMachines()
    {
        return machines;
    }
}
