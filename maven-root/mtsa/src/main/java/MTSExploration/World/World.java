package MTSExploration.World;

import MTSExploration.Knowledge.ActionKnowledge;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.*;

public class World {

    private LTS<Long, String>[] machines;
    private Long[] currentStates;
    private Random random;
    private String[] names;
    private Set<String> controllableActions;
    private ActionKnowledge actionKnowledge;


    /**
     * Creates a world
     * @param machines
     * @param names
     * @param controllableActions
     * @param safetyIdx represents the start of safety machines
     */
    public World(LTS<Long, String>[] machines, String[] names, Set<String> controllableActions, int safetyIdx)
    {
        Set<String> alphabet = new HashSet<>();
        this.machines = new LTS[machines.length];
        currentStates = new Long[machines.length];
        this.actionKnowledge = new ActionKnowledge(machines.length);

        for(int i = 0; i < machines.length; i++)
        {
            this.machines[i] = machines[i];
            currentStates[i] = 0L;
            Set<String> machineAlphabet = new HashSet<>(machines[i].getActions());
            alphabet.addAll(machineAlphabet);
            actionKnowledge.setUnexecutedActions(i, currentStates[i], machines[i].getTransitions(currentStates[i]));
        }
        this.random = new Random();
        this.names = names;
        this.controllableActions = controllableActions;


        for(int i = safetyIdx; i < machines.length; i++ )
            transformSafetyMachine(machines[i], alphabet);

    }

    /**
     * This method transforms safety machines into deadlocking machines
     * I need them to be LTSImpl to use method changeState
     * @param currentMachine
     * @param alphabet
     */
    private void transformSafetyMachine(LTS<Long, String> currentMachine, Set<String> alphabet) {
        Set<String> missingActions = new HashSet<>(alphabet);
        missingActions.removeIf(a->currentMachine.getActions().contains(a));

        currentMachine.addActions(missingActions);

        for(Long state: currentMachine.getStates())
        {
            if(state != -1 ) {
                for(String action : missingActions) {
                    currentMachine.addTransition(state, action, state);
                }
            }
        }

        int numOfStates = currentMachine.getStates().size();
        Long newState = 0L;
        while(currentMachine.getStates().contains(newState))
            newState++;
        //Si no habia estado -1, newState va a ser igual a numOfStates y por lo tanto no va a ser agregado
        if(newState < numOfStates)
            currentMachine.changeState(-1L, newState);

    }

    public Set<String> getAvailableActions()
    {
        Map<Integer, Set<String>> availableActionsByMachine = new HashMap<>();
        for(int i = 0; i < machines.length; i++)
            availableActionsByMachine.put(i, getAvailableActions(i));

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
                if(inAlphabet(i, action) && !availableActionsByMachine.get(i).contains(action))
                {
                    it.remove();
                    break;
                }
            }
        }

        return availableActions;
    }

    public Set<String> getAvailableActions(int machineNumber) {
        BinaryRelation<String, Long> transitionsFromCurrentState = machines[machineNumber].getTransitions(currentStates[machineNumber]);
        Set<String> availableActions = new HashSet<>();

        for (Iterator<Pair<String, Long>> iterator = transitionsFromCurrentState.iterator(); iterator.hasNext();)
        {
            String action = iterator.next().getFirst();
            availableActions.add(action);
        }
        return availableActions;
    }


    public String[] getNames() { return this.names; }

    public void execute(String action) {
        for(int i=0; i < machines.length; i++)
        {
            actionKnowledge.addExecutedAction(i, currentStates[i], action);
            execute(i, action);
            actionKnowledge.setUnexecutedActions(i, currentStates[i], machines[i].getTransitions(currentStates[i]));
        }

    }


    /**
     * Assumes the action is available
     * @param action
     */
    public void execute(int machineIdx, String action) {
        Long currentState = this.currentStates[machineIdx];
        LTS<Long, String> machine = this.machines[machineIdx];
        BinaryRelation<String, Long> transitions = machine.getTransitions(currentState);
        if(!transitions.getImage(action).isEmpty())
        {
            //It should have only one element (deterministic machine)
            Set<Long> to = transitions.getImage(action);
            currentStates[machineIdx] = to.iterator().next();
        }
    }

    /**
     * Decides if it is the turn of the controller or the environment.
     * @return
     */
    private boolean controllersTurn(Set<String> controllableActions, Set<String> uncontrollableActions)
    {
        if(!controllableActions.isEmpty() && !uncontrollableActions.isEmpty())
            return random.nextBoolean();
        else if(!controllableActions.isEmpty())
            return true;
        else if(!uncontrollableActions.isEmpty())
            return false;
        else
            throw new RuntimeException("No available actions for execution");
    }


    private String chooseAction(Set<String> controllableActions, Set<String> uncontrollableActions)
    {
        if(controllersTurn(controllableActions, uncontrollableActions))
        {
            int idx = random.nextInt(controllableActions.size());
            Iterator<String> iterator = controllableActions.iterator();
            for (int i = 0; i < idx; i++) {
                iterator.next();
            }
            return iterator.next();
        }
        else
        {
            int idx = random.nextInt(uncontrollableActions.size());
            Iterator<String> iterator = uncontrollableActions.iterator();
            for (int i = 0; i < idx; i++) {
                iterator.next();
            }
            return iterator.next();

        }
    }

    /**
     * Returns true if any actions were filtered
     * @param uncontrollableActions
     * @return
     */
    private boolean filterExecutedUncontrollableActions(Set<String> uncontrollableActions)
    {
        Set<String> remainingActions = new HashSet<>();
        for(int i = 0; i < machines.length; i++)
            remainingActions.addAll(actionKnowledge.getUnexecutedActions(i, currentStates[i]));

        System.out.println("REMAINING ACTIONS BEFORE RETAIN ALL" + remainingActions.toString());
        //We should only filter actions when some of them havent been executed
        for(String unexecutedAction : remainingActions) {
            if(uncontrollableActions.contains(unexecutedAction)) {
                uncontrollableActions.retainAll(remainingActions);
                System.out.println("REMAINING ACTIONS AFTER RETAINALL");
                return true;
            }
        }

        return false;
    }

    public String chooseAndExecuteAction(Set<String> chosenControllableActions)
    {
        Set<String> availableUncontrollableActions = getAvailableActions();
        availableUncontrollableActions.removeAll(this.controllableActions);
        /*
        System.out.println("CONTROLLABLE ACTIONS: " + chosenControllableActions.toString());
        System.out.println("UNCONTROLLABLE ACTIONS: " + availableUncontrollableActions.toString());
        */

        //If we are in a mixed state and we haven't executed all uncontrollable actions,
        //we yield the turn to the world
        if(!availableUncontrollableActions.isEmpty() && !chosenControllableActions.isEmpty())
        {
            if(filterExecutedUncontrollableActions(availableUncontrollableActions))
                    chosenControllableActions = new HashSet<>();
        }
        /*

        System.out.println("FILTERED CONTROLLABLE ACTIONS: " + chosenControllableActions.toString());
        System.out.println("FILTERED UNCONTROLLABLE ACTIONS: " + availableUncontrollableActions.toString());
        System.out.println("");
        */
        String chosenAction = chooseAction(chosenControllableActions, availableUncontrollableActions);
        execute(chosenAction);
        return chosenAction;
    }

    public boolean inAlphabet(int machineIdx, String action)
    {
        return machines[machineIdx].getActions().contains(action);
    }

    public Long[] getCurrentStates()
    {
        return this.currentStates;
    }

    public Long getCurrentState(String machineName)
    {
        for(int i = 0; i < this.names.length; i++) {
            if(this.names[i].equals(machineName))
                return currentStates[i];
        }
        return null;
    }

    public Long getCurrentState(int machineIdx)
    {
        return currentStates[machineIdx];
    }

    public LTS[] getMachines()
    {
        return this.machines;
    }

    public void reset()
    {
        for(int i = 0; i < this.machines.length; i++)
            this.currentStates[i] = this.machines[i].getInitialState();
    }

    public Long[] getInitialStates()
    {
        return this.currentStates;
    }
}
