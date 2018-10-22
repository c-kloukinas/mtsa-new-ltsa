package MTSExploration.Knowledge;

import MTSExploration.SafetyMachineConverter;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.MapSetBinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.CompositionRuleApplier;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSComposer;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSMultipleComposer;
import ltsa.control.util.ControllerUtils;

import javax.websocket.Decoder;
import java.util.*;


public class MTSKnowledge {

    private MTS<Long, String>[] machines;
    private Long[] currentStates;
    private StateMapping stateMapping;
    private Map<String, Integer> names;
    private ActionKnowledge actionKnowledge;
    private Long[] initialStates;

    public static final String ANSI_GREEN = "\u001B[32m";
    public static final String ANSI_RESET = "\u001B[0m";

    public MTSKnowledge(MTS<Long, String>[] machines, Map<String, Integer> names, Long[] worldInitialStates, int idxSafety)
    {

        this.machines = machines;
        this.currentStates = new Long[machines.length];
        //Maps knowledge states to view states to be able to represent cycles correctly
        this.stateMapping = new StateMapping(machines.length);
        this.names = names;
        //Action knowledge will only be used for debugging purposes: delete afterwards. It should be useful to understand when a new action has been executed
        this.actionKnowledge = new ActionKnowledge(machines.length);
        this.initialStates = new Long[machines.length];

        Set<String> alphabet = new HashSet<>();
        for (int i = 0; i < machines.length; i++)
        {
            MTS<Long, String> currentMachine = this.machines[i];
            //Adding a new state and setting it as the current one
            currentMachine.addState((long) currentMachine.getStates().size());
            this.currentStates[i] = (long) (currentMachine.getStates().size() -1);
            Long currentState = this.currentStates[i];

            //The new state will be a copy of the initial state
            BinaryRelation<String, Long> requiredTransitions = currentMachine.getTransitions(currentMachine.getInitialState(), MTS.TransitionType.REQUIRED);
            BinaryRelation<String, Long> maybeTransitions = currentMachine.getTransitions(currentMachine.getInitialState(), MTS.TransitionType.MAYBE);

            Set<String> allActions = new HashSet<>();
            for(Iterator<Pair<String, Long>> requiredIterator = requiredTransitions.iterator(); requiredIterator.hasNext();)
            {
                Pair<String, Long> transition = requiredIterator.next();
                currentMachine.addRequired(currentState, transition.getFirst(), transition.getSecond());
                allActions.add(transition.getFirst());
            }

            for(Iterator<Pair<String, Long>> maybeIterator = maybeTransitions.iterator(); maybeIterator.hasNext();)
            {
                Pair<String, Long> transition = maybeIterator.next();
                currentMachine.addPossible(currentState, transition.getFirst(), transition.getSecond());
                allActions.add(transition.getFirst());
            }
            stateMapping.add(i, currentState, worldInitialStates[i]);
            //At this point, the current state is a copy of the model's first state and it is mapped to the world's first state
            //When exploration begins, its transitions will be updated to match those of the world's corresponding state

            actionKnowledge.setUnexecutedActions(i, currentState, allActions);
            //This is so that reset can be done correctly
            initialStates[i] = currentState;

            Set<String> machineAlphabet = new HashSet<>(currentMachine.getActions());
            alphabet.addAll(machineAlphabet);
        }

        SafetyMachineConverter converter = SafetyMachineConverter.getInstance();
        for(int i = idxSafety; i < machines.length; i++) {
            this.machines[i] = converter.convert(this.machines[i], alphabet);
        }

    }

    //I don't think this method is necessary anymore
    /**
     * Only called when a new state is created
     * @param machineIdx
     */
    public void updateCurrentStateActions(int machineIdx)
    {
        MTS<Long, String> machine = this.machines[machineIdx];
        Long currentState = this.currentStates[machineIdx];

        Iterator<Pair<String, Long>> maybeIterator = machine.getTransitions(currentState, MTS.TransitionType.MAYBE).iterator();
        while( maybeIterator.hasNext() )
        {
            Pair<String, Long> pair = maybeIterator.next();
            String action = pair.getFirst();
            Long to = pair.getSecond();
            machine.addTransition(currentState, action, to, MTS.TransitionType.MAYBE);
        }
    }

    /**
     * Only called when no action has been executed. Deletes all controllable actions that were chosen, and also the uncontrollable ones
     * @param machineIdx
     */
    public boolean deleteActions(int machineIdx, Set<String> notImplementedControllableActions, Set<String> controllableActions)
    {
        MTS<Long, String> machine = this.machines[machineIdx];
        Long currentState = this.currentStates[machineIdx];
        boolean removedFromMachine = false;
        boolean removedFromActionKnowledge = false;

        for(Pair<String, Long> pair : machine.getTransitions(currentState, MTS.TransitionType.MAYBE))
        {
            String action = pair.getFirst();
            Long to = pair.getSecond();
            if(notImplementedControllableActions.contains(action) || !controllableActions.contains(action))
                if(machine.removeTransition(currentState, action, to, MTS.TransitionType.MAYBE))
                    removedFromMachine = true;
        }

        Set<String> prevUnexecutedActions = actionKnowledge.getUnexecutedActions(machineIdx, currentState);
        removedFromActionKnowledge = prevUnexecutedActions.removeAll(notImplementedControllableActions);
        actionKnowledge.setUnexecutedActions(machineIdx, currentState, prevUnexecutedActions);
        if(removedFromActionKnowledge != removedFromMachine)
            throw new RuntimeException("Actions " + notImplementedControllableActions.toString() + " were removed from machine " + machineIdx + " but not from its action knowledge or viceversa");
        return removedFromActionKnowledge;
    }

    /**
     * Returns true if a new state was created
     */
    public boolean execute(String action, int machineIdx, Long worldState, BinaryRelation<String, Long> maybeTransitions, BinaryRelation<String, Long> requiredTransitions)
    {
        Long fromState = this.currentStates[machineIdx];
        MTS<Long, String> machine = this.machines[machineIdx];
        BinaryRelation<String, Long> transitionsFromState = machine.getTransitions(fromState, MTS.TransitionType.POSSIBLE);

        Set<Long> oldToStates = transitionsFromState.getImage(action);

        Long newState;
        boolean newStateCreated = false;
        Long knowledgeState = this.stateMapping.getKnowledgeState(machineIdx, worldState);
        if(knowledgeState != null)
        {
            currentStates[machineIdx] = knowledgeState;
            newState = knowledgeState;
        }
        else
        {
            //There is no mapping for the specified world state, so we need to create a new knowledge state
            //as a copy of the corresponding model state
            //States are numbered, so the new one corresponds to the current size of the states set
            newState = (long) machine.getStates().size();
            machine.addState(newState);
            this.currentStates[machineIdx] = newState;
            //Create transitions for new state
            Set<String> allActions = new HashSet<>();
            for (Pair<String, Long> maybeTransition : maybeTransitions) {
                String maybeAction = maybeTransition.getFirst();
                Long toState = maybeTransition.getSecond();
                machine.addPossible(newState, maybeAction, toState);
                allActions.add(maybeAction);
            }

            for (Pair<String, Long> requiredTransition : requiredTransitions) {
                String requiredAction = requiredTransition.getFirst();
                Long toState = requiredTransition.getSecond();
                machine.addRequired(newState, requiredAction, toState);
                allActions.add(requiredAction);
            }

            //We need to add the mapping of the worldState to this new knowledge state
            this.stateMapping.add(machineIdx, newState, worldState);
            actionKnowledge.setUnexecutedActions(machineIdx, newState, allActions);
            newStateCreated = true;

        }
        //We need to delete the transition that led to the "cloud"
        for (Long oldState : oldToStates)
            machine.removePossible(fromState, action, oldState);

        //We need to add the transition that leads from fromState to newState
        machine.addRequired(fromState, action, newState);
        this.actionKnowledge.addExecutedAction(machineIdx, fromState, action);
        return newStateCreated;
    }

    public boolean isNewAction(int machineIdx, String action)
    {
        if(!actionKnowledge.getExecutedActions(machineIdx, currentStates[machineIdx]).contains(action)) {
            System.out.println(ANSI_GREEN + action + " is a new action for machine " + machineIdx + ANSI_RESET);
            return true;
        }
        return false;
    }

    public MTS<Long, String> composeFromInitialState()
    {
        /*
        List<MTS<Long, String>> toCompose = new ArrayList<MTS<Long, String>>();
        for (MTS<Long, String> machine: machines) {
           MTS<Long, String> clone = this.copy(machine);
           toCompose.add(clone);
        }
        for(int i=0; i < toCompose.size(); i++)
            toCompose.get(i).setInitialState(initialStates[i]);

        CompositionRuleApplier compositionRuleApplier = new CompositionRuleApplier();
        return new MTSMultipleComposer<Long, String>(compositionRuleApplier).compose(toCompose);
        */

        MTSComposer composer = new MTSComposer();
        List<MTS<Long, String>> collection = new ArrayList<>();

        for (MTS<Long, String> machine: machines)
            collection.add(this.copy(machine));

        for(int i=0; i < collection.size(); i++)
            collection.get(i).setInitialState(initialStates[i]);

        return composer.compose(collection);

    }

    //Hice este metodo aca asi eliminaba tener que pedir el tipo MTSImpl
    public MTS<Long, String> copy(MTS<Long, String> machine)
    {
        Collection<String> actions = new HashSet<>(machine.getActions());
        Collection<Long> states = new HashSet<>(machine.getStates());
        MTS<Long, String> clone = new MTSImpl(machine.getInitialState());
        clone.addActions(actions);
        clone.addStates(states);
        Map<Long, BinaryRelation<String, Long>> mapMaybe = machine.getTransitions(MTS.TransitionType.MAYBE);
        Map<Long, BinaryRelation<String, Long>> mapRequired = machine.getTransitions(MTS.TransitionType.REQUIRED);
        for(Long state : mapMaybe.keySet()) {
            for (Pair<String, Long> maybeTransition : mapMaybe.get(state)) {
                clone.addTransition(state, maybeTransition.getFirst(), maybeTransition.getSecond(), MTS.TransitionType.MAYBE);
            }
        }
        for(Long state : mapRequired.keySet()) {
            for (Pair<String, Long> requiredTransition : mapRequired.get(state)){
                clone.addTransition(state, requiredTransition.getFirst(), requiredTransition.getSecond(), MTS.TransitionType.REQUIRED);
            }
        }
        return clone;
    }

    public void removeUnreachableStates()
    {
        for(int i = 0; i < machines.length; i++)
        {
            machines[i].setInitialState(initialStates[i]);
            machines[i].removeUnreachableStates();
            currentStates[i] = currentStates[i] - initialStates[i];
        }

    }

    public void reset()
    {
        for(int i = 0; i < machines.length; i++)
            currentStates[i] = initialStates[i];
    }

    public Long[] getCurrentStates()
    {
        return this.currentStates;
    }

    public Long getCurrentState(String machineName) {
        Integer idx = names.get(machineName);
        if(idx != null)
            return currentStates[idx];
        return null;
    }

    public Map<String, Integer> getNames()
    {
        return this.names;
    }

    public MTS[] getMachines() { return this.machines; }


}
