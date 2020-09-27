package MTSExploration.World;

import MTSExploration.Knowledge.ActionKnowledge;
import MTSExploration.SafetyMachineConverter;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelationImpl;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.LTSOutput;

import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.util.*;

public class World {

    private LTS<Long, String>[] machines;
    private Long[] currentStates;
    private Random random;
    private Map<String, Integer> names;
    private Set<String> controllableActions;
    private ActionKnowledge actionKnowledge;
    private int safetyIndex;
    private String behavior;

    private static final String ANSI_RED = "\u001B[31m";
    private static final String ANSI_GREEN = "\u001B[32m";
    private static final String ANSI_RESET = "\u001B[0m";
    private static final String ANSI_BOLD_UNDERLINED = "\033[0;1m";



    /**
     * Creates a world
     * @param machines
     * @param names
     * @param controllableActions
     * @param safetyIdx represents the start of safety machines
     */
    public World(LTS<Long, String>[] machines, Map<String, Integer> names, Set<String> controllableActions, int safetyIdx, String worldBehavior) {
        Set<String> alphabet = new HashSet<>();
        this.machines = new LTS[machines.length];
        currentStates = new Long[machines.length];
        this.safetyIndex = safetyIdx;

        for(int i = 0; i < machines.length; i++) {
            this.machines[i] = machines[i];
            currentStates[i] = 0L;
            Set<String> machineAlphabet = new HashSet<>(machines[i].getActions());
            alphabet.addAll(machineAlphabet);
        }
        this.random = new Random();
        this.names = names;
        this.controllableActions = controllableActions;

        SafetyMachineConverter converter = SafetyMachineConverter.getInstance();
        for(int i = safetyIdx; i < machines.length; i++ )
            this.machines[i] = converter.convert(this.machines[i], alphabet);

        Map<Integer, Set<Long>> statesToInitialize = new HashMap<>();
        for(int i=0; i < this.machines.length; i++)
            statesToInitialize.put(i, this.machines[i].getStates());
        System.out.println(statesToInitialize.toString());
        this.actionKnowledge = new ActionKnowledge(this.machines, statesToInitialize);
        this.behavior = worldBehavior;

    }

    public Set<String> getAvailableActions() {
        Map<Integer, Set<String>> availableActionsByMachine = new HashMap<>();
        for(int i = 0; i < machines.length; i++)
            availableActionsByMachine.put(i, getAvailableActions(i));

        Set<String> availableActions = new HashSet<>();
        for(int i=0; i < this.machines.length; i++)
            availableActions.addAll(availableActionsByMachine.get(i));

        for (Iterator<String> it = availableActions.iterator(); it.hasNext();) {
            String action = it.next();
            for(int i=0; i < this.machines.length; i++) {
                if(inAlphabet(i, action) && !availableActionsByMachine.get(i).contains(action))
                {
                    it.remove();
                    break;
                }
            }
        }

        return availableActions;
    }

    private Set<String> getAvailableActions(int machineNumber) {
        BinaryRelation<String, Long> transitionsFromCurrentState = machines[machineNumber].getTransitions(currentStates[machineNumber]);
        Set<String> availableActions = new HashSet<>();

        for (Pair<String, Long> aTransitionsFromCurrentState : transitionsFromCurrentState) {
            String action = aTransitionsFromCurrentState.getFirst();
            availableActions.add(action);
        }
        return availableActions;
    }

    public void execute(String action) {
        if(action == null)
            return;

        for(int i=0; i < this.machines.length; i++) {
            this.actionKnowledge.addExecutedAction(i, currentStates[i], action);
            execute(i, action);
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
            return true;
    }


    private String chooseAction(Set<String> controllableActions, Set<String> uncontrollableActions)
    {
        if(controllableActions.isEmpty() && uncontrollableActions.isEmpty())
            return null;

        switch (this.behavior){
            case "COLLABORATIVE":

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
                    //****************************************************************************************************
                    //Implemento ejecucion de acciones no controlables que aun no han sido ejecutadas

                    Set<String> remainingActions = new HashSet<>();
                    for(int i = 0; i < this.machines.length; i++)
                        remainingActions.addAll(this.actionKnowledge.getRemainingActions(i, this.currentStates[i]));

                    Set<String> remainingUncontrollable = new HashSet<>(uncontrollableActions);
                    remainingUncontrollable.retainAll(remainingActions);
                    if(!remainingUncontrollable.isEmpty())
                        uncontrollableActions = remainingUncontrollable;
                    //****************************************************************************************************
                    int idx = random.nextInt(uncontrollableActions.size());
                    Iterator<String> iterator = uncontrollableActions.iterator();
                    for (int i = 0; i < idx; i++) {
                        iterator.next();
                    }
                    return iterator.next();

                }
            case "HINDERING":

                if(controllersTurn(controllableActions, uncontrollableActions))
                {
                    Set<String> executedActions = new HashSet<>();
                    for(int i = 0; i < this.machines.length; i++)
                        executedActions.addAll(this.actionKnowledge.getExecutedActions(i, this.currentStates[i]));

                    Set<String> executedControllable = new HashSet<>(controllableActions);
                    executedControllable.retainAll(executedActions);
                    //If any controllable actions have been executed, then those are selected
                    if(!executedControllable.isEmpty())
                        controllableActions = executedControllable;

                    //Otherwise a random one is selected
                    int idx = random.nextInt(controllableActions.size());
                    Iterator<String> iterator = controllableActions.iterator();
                    for (int i = 0; i < idx; i++) {
                        iterator.next();
                    }
                    return iterator.next();
                }
                else
                {

                    Set<String> executedActions = new HashSet<>();
                    for(int i = 0; i < this.machines.length; i++)
                        executedActions.addAll(this.actionKnowledge.getExecutedActions(i, this.currentStates[i]));

                    Set<String> executedUncontrollable = new HashSet<>(uncontrollableActions);
                    executedUncontrollable.retainAll(executedActions);
                    //If any uncontrollable actions have been executed, then those are selected
                    if(!executedUncontrollable.isEmpty())
                        uncontrollableActions = executedUncontrollable;

                    //Otherwise a random one is selected
                    int idx = random.nextInt(uncontrollableActions.size());
                    Iterator<String> iterator = uncontrollableActions.iterator();
                    for (int i = 0; i < idx; i++) {
                        iterator.next();
                    }
                    return iterator.next();
                }
            case "RANDOM":
            {
                if(controllersTurn(controllableActions, uncontrollableActions))
                {
                    Set<String> executedActions = new HashSet<>();
                    for(int i = 0; i < this.machines.length; i++)
                        executedActions.addAll(this.actionKnowledge.getExecutedActions(i, this.currentStates[i]));

                    Set<String> executedControllable = new HashSet<>(controllableActions);
                    executedControllable.retainAll(executedActions);
                    //If any controllable actions have been executed, then those are selected
                    if(!executedControllable.isEmpty())
                        controllableActions = executedControllable;

                    //Otherwise a random one is selected
                    int idx = random.nextInt(controllableActions.size());
                    Iterator<String> iterator = controllableActions.iterator();
                    for (int i = 0; i < idx; i++) {
                        iterator.next();
                    }
                    return iterator.next();
                }
                else
                {

                    Set<String> executedActions = new HashSet<>();
                    for(int i = 0; i < this.machines.length; i++)
                        executedActions.addAll(this.actionKnowledge.getExecutedActions(i, this.currentStates[i]));

                    Set<String> executedUncontrollable = new HashSet<>(uncontrollableActions);
                    executedUncontrollable.retainAll(executedActions);
                    //If any uncontrollable actions have been executed, then those are selected
                    if(!executedUncontrollable.isEmpty())
                        uncontrollableActions = executedUncontrollable;

                    //Otherwise a random one is selected
                    int idx = random.nextInt(uncontrollableActions.size());
                    Iterator<String> iterator = uncontrollableActions.iterator();
                    for (int i = 0; i < idx; i++) {
                        iterator.next();
                    }
                    return iterator.next();
                }
            }
        }
        throw new RuntimeException("Unexpected world behavior: "+ this.behavior);
    }

    public String chooseAndExecuteAction(Set<String> chosenControllableActions)
    {
        Set<String> availableActions = getAvailableActions();
        Set<String> availableUncontrollableActions = new HashSet<>(availableActions);
        availableUncontrollableActions.removeAll(this.controllableActions);

        Set<String> availableControllableActions = new HashSet<>(availableActions);
        availableControllableActions.retainAll(this.controllableActions);

        //chooseAction should use the intersection between the chosen actions and the available ones
        availableControllableActions.retainAll(chosenControllableActions);

        String chosenAction = chooseAction(availableControllableActions, availableUncontrollableActions);
        execute(chosenAction);
        return chosenAction;
    }

    private boolean inAlphabet(int machineIdx, String action)
    {
        return machines[machineIdx].getActions().contains(action);
    }

    public Long getCurrentState(String machineName) {

        if(this.names.containsKey(machineName))
            return currentStates[this.names.get(machineName)];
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

    public void reset() {
        for(int i = 0; i < this.machines.length; i++)
            this.currentStates[i] = this.machines[i].getInitialState();
    }

    public Long[] getInitialStates()
    {
        return this.currentStates;
    }

    //TODO: refactor operations printCoverage and getCoverages
    public void printCoverage(LTSOutput output, List<String> orderedNames){

        for(String name : orderedNames)
        {
            if(this.names.containsKey(name)) { //orderedNames contains all machines, so we need to check if they are World machines
                int idx = this.names.get(name);
                if(idx >= safetyIndex) //No quiero el coverage de las maquinas de safety
                    continue;
                int machine_total_executed_actions = 0;
                int machine_total_remaining_actions = 0;
                int machine_states_visited = 0; //We count a state as visited if an action has been executed from it
                for(Long state : this.machines[idx].getStates())
                {
                    int state_executed_actions = this.actionKnowledge.getExecutedActions(idx, state).size();
                    machine_total_executed_actions += state_executed_actions;
                    machine_total_remaining_actions += this.actionKnowledge.getRemainingActions(idx, state).size();
                    if(state_executed_actions > 0)
                        machine_states_visited +=1;
                }
                int machine_total_actions = machine_total_executed_actions + machine_total_remaining_actions;
                double actionPercentage = machine_total_executed_actions*100 /(double)machine_total_actions;
                double statePercentage = machine_states_visited*100 /(double)(this.machines[idx].getStates().size());
                DecimalFormat df = new DecimalFormat("#.##");
                df.setRoundingMode(RoundingMode.DOWN);
                String actionString = df.format(actionPercentage);
                String stateString = df.format(statePercentage);
                output.outln(actionString + "% of " + name + "'s actions have been executed, and " + stateString + "% of its states have been visited.");
            }
        }
    }

    public String getCoverages(List<String> orderedNames)
    {
        Map<String, Pair<String, String>> map = new HashMap<>();
        for(String name : orderedNames)
        {
            if(this.names.containsKey(name)) { //orderedNames contains all machines, so we need to check if they are World machines
                int idx = this.names.get(name);
                if(idx >= safetyIndex) //No quiero el coverage de las maquinas de safety
                    continue;
                int machine_total_executed_actions = 0;
                int machine_total_remaining_actions = 0;
                int machine_states_visited = 0; //We count a state as visited if an action has been executed from it
                for(Long state : this.machines[idx].getStates())
                {
                    int state_executed_actions = this.actionKnowledge.getExecutedActions(idx, state).size();
                    machine_total_executed_actions += state_executed_actions;
                    machine_total_remaining_actions += this.actionKnowledge.getRemainingActions(idx, state).size();
                    if(state_executed_actions > 0)
                        machine_states_visited +=1;
                }
                int machine_total_actions = machine_total_executed_actions + machine_total_remaining_actions;
                double actionPercentage = machine_total_executed_actions*100 /(double)machine_total_actions;
                double statePercentage = machine_states_visited*100 /(double)(this.machines[idx].getStates().size());
                DecimalFormat df = new DecimalFormat("#.##");
                df.setRoundingMode(RoundingMode.DOWN);
                String actionString = df.format(actionPercentage);
                String stateString = df.format(statePercentage);
                map.put(name, new Pair<>(actionString, stateString));
            }
        }
        return map.toString();
    }
    public void printRemainingActions(LTSOutput output, List<String> orderedNames){

        for(String name : orderedNames)
        {
            if(this.names.containsKey(name)) { //orderedNames contains all machines, so we need to check if they are World machines
                int idx = this.names.get(name);
                if(idx >= safetyIndex) //No quiero el coverage de las maquinas de safety
                    continue;
                System.out.println(ANSI_BOLD_UNDERLINED + name + ANSI_RESET);
                for(Long state : this.machines[idx].getStates())
                {
                    Set<String> remaining = this.actionKnowledge.getRemainingActions(idx, state);
                    if(!remaining.isEmpty()){
                        BinaryRelation<String, Long> transitions = this.machines[idx].getTransitions(state);
                        transitions.removeIf(t->!remaining.contains(t.getFirst()));

                        System.out.println("State " + state);
                        System.out.println(transitions.toString());
                        System.out.println();
                        /*
                        BinaryRelation<String, Long> controllableTransitions = new BinaryRelationImpl<>();
                        controllableTransitions.addAll(transitions);
                        BinaryRelation<String, Long> uncontrollableTransitions = new BinaryRelationImpl<>();
                        uncontrollableTransitions.addAll(transitions);

                        controllableTransitions.removeIf(t->!this.controllableActions.contains(t.getFirst()));
                        uncontrollableTransitions.removeIf(t->this.controllableActions.contains(t.getFirst()));

                        System.out.println();
                        System.out.println(ANSI_GREEN + controllableTransitions.toString() + ANSI_RESET);
                        System.out.println(ANSI_RED + uncontrollableTransitions.toString() + ANSI_RESET);
                        System.out.println();
                        */
                    }
                }
            }
        }
    }




}
