package MTSExploration.World;

import MTSExploration.Knowledge.ActionKnowledge;
import MTSExploration.SafetyMachineConverter;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.*;
import ltsa.lts.LTSCompiler;
import ltsa.lts.util.LTSUtils;

import java.util.*;

public class World {

    private LTS<Long, String>[] machines;
    private Long[] currentStates;
    private Random random;
    private String[] names;
    private Set<String> controllableActions;
    private ActionKnowledge actionKnowledge;

    public static final String ANSI_RESET = "\u001B[0m";
    public static final String ANSI_BLACK = "\u001B[30m";
    public static final String ANSI_RED = "\u001B[31m";
    public static final String ANSI_GREEN = "\u001B[32m";
    public static final String ANSI_YELLOW = "\u001B[33m";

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

        SafetyMachineConverter converter = SafetyMachineConverter.getInstance();
        for(int i = safetyIdx; i < machines.length; i++ )
            this.machines[i] = converter.convert(this.machines[i], alphabet);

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

    public String chooseAndExecuteAction(Set<String> chosenControllableActions)
    {
        Set<String> availableUncontrollableActions = getAvailableActions();
        availableUncontrollableActions.removeAll(this.controllableActions);

        filterActions(chosenControllableActions, availableUncontrollableActions);


        String chosenAction = chooseAction(chosenControllableActions, availableUncontrollableActions);

        Set<String> unexecutedActions = new HashSet<>();
        boolean newAction = false;
        ArrayList<String> newInMachines = new ArrayList<>();
        for(int i = 0; i < this.machines.length; i++){
            if(this.actionKnowledge.getUnexecutedActions(i, this.currentStates[i]).contains(chosenAction))
            {
                newAction = true;
                newInMachines.add(this.names[i]);

            }
        }
        if(newAction)
            System.out.println(ANSI_GREEN + "new action" + ANSI_RESET + " in machine(s): " + newInMachines);
        else
            System.out.println("old action");
        execute(chosenAction);

        return chosenAction;
    }

    private void filterActions(Set<String> chosenControllableActions, Set<String> uncontrollableActions){
        Set<String> remainingActions = new HashSet<>();
        boolean filter = false;
        for(int i = 0; i < this.machines.length; i++) {
            Set<String> unexecutedActions = this.actionKnowledge.getUnexecutedActions(i, this.currentStates[i]);
            remainingActions.addAll(unexecutedActions);

            for (String unexecutedAction : unexecutedActions) {
                if(uncontrollableActions.contains(unexecutedAction)) {
                    //System.out.println("MACHINE "+ i + " STATE " + currentStates[i] + " ACTION " + unexecutedAction );
                    //There are uncontrollable actions that haven't been executed yet
                    filter = true;
                    if(!uncontrollableActions.isEmpty() && !chosenControllableActions.isEmpty()) {
                        chosenControllableActions.retainAll(new HashSet<>());
                    }
                }
            }
        }

        if(filter)
            uncontrollableActions.retainAll(remainingActions);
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
