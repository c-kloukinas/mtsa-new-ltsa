package MTSExploration.World;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;

import java.util.*;

public class World {

    private LTS<Long, String>[] machines;
    private Long[] currentStates;
    private Random random;
    private String[] names;
    private Set<String> controllableActions;
    private int numOfMachines;


    /**
     * Creates a world
     * @param machines
     * @param names
     * @param controllableActions
     * @param numOfMachines represents the amount of non-safety machines
     */
    public World(LTS<Long, String>[] machines, String[] names, Set<String> controllableActions, int numOfMachines)
    {
        Set<String> alphabet = new HashSet<>();
        this.machines = new LTS[machines.length];
        currentStates = new Long[machines.length];
        for(int i = 0; i < machines.length; i++)
        {
            this.machines[i] = machines[i];
            currentStates[i] = 0L;
            Set<String> machineAlphabet = new HashSet<>(machines[i].getActions());
            alphabet.addAll(machineAlphabet);

        }
        this.random = new Random();
        this.names = names;
        this.controllableActions = controllableActions;
        this.numOfMachines = numOfMachines;


        for(int i = numOfMachines; i < machines.length; i++ )
            transformErrorIntoDeadlock(machines[i], alphabet);

    }

    /**
     * This method transforms safety machines into deadlocking machines
     * I need them to be LTSImpl to use method changeState
     * @param currentMachine
     * @param alphabet
     */
    private void transformErrorIntoDeadlock(LTS<Long, String> currentMachine, Set<String> alphabet) {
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
            execute(action, i);
    }


    /**
     * Assumes the action is available
     * @param action
     */
    public void execute(String action, int machineIdx) {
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
                {
                    it.remove();
                    break;
                }
            }
        }

        return availableActions;

    }
    /**
     * Decides if it is the turn of the controller or the environment.
     * @return
     */
    public boolean controllersTurn(Set<String> controllableActions, Set<String> uncontrollableActions)
    {
        if(!controllableActions.isEmpty() && !uncontrollableActions.isEmpty())
            return random.nextBoolean();
        else if(!controllableActions.isEmpty() && uncontrollableActions.isEmpty())
            return true;
        else if(controllableActions.isEmpty() && !uncontrollableActions.isEmpty())
            return false;
        else
            throw new RuntimeException("No available actions for execution");
    }


    public String chooseAction(Set<String> controllableActions, Set<String> uncontrollableActions)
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



    public String chooseAndExecuteAction(Set<String> chosenControllableActions)
    {
        Set<String> availableUncontrollableActions = getAvailableActions();
        System.out.print("AVAILABLE ACTIONS: " + availableUncontrollableActions);
        availableUncontrollableActions.removeIf(a->this.controllableActions.contains(a));

        String chosenAction = chooseAction(chosenControllableActions, availableUncontrollableActions);
        execute(chosenAction);
        return chosenAction;
    }

    public boolean inAlphabet(String action, int machineIdx)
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
