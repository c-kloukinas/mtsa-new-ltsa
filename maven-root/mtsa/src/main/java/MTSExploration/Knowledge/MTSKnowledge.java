package MTSExploration.Knowledge;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSComposer;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;

import java.util.*;


public class MTSKnowledge {

    private MTSImpl<Long, String>[] machines;
    private Long[] currentStates;
    private StateMapping stateMapping;
    private String[] names;
    private ActionKnowledge actionKnowledge;
    private Long[] initialStates;


    public MTSKnowledge(MTSImpl<Long, String>[] machines, String[] names, Long[] worldInitialStates, int numOfMachines)
    {

        this.machines = machines;
        this.currentStates = new Long[machines.length];
        //Maps knowledge states to view states to be able to represent cycles correctly
        this.stateMapping = new StateMapping(machines.length);
        this.names = names;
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

            for(Iterator<Pair<String, Long>> requiredIterator = requiredTransitions.iterator(); requiredIterator.hasNext();)
            {
                Pair<String, Long> transition = requiredIterator.next();
                currentMachine.addRequired(currentState, transition.getFirst(), transition.getSecond());
            }

            for(Iterator<Pair<String, Long>> maybeIterator = maybeTransitions.iterator(); maybeIterator.hasNext();)
            {
                Pair<String, Long> transition = maybeIterator.next();
                currentMachine.addPossible(currentState, transition.getFirst(), transition.getSecond());
            }
            stateMapping.add(i, currentState, worldInitialStates[i]);
            //At this point, the current state is a copy of the model's first state and it is mapped to the world's first state
            //When exploration begins, its transitions will be updated to match those of the world's corresponding state

            //This is so that reset can be done correctly
            initialStates[i] = currentState;

            Set<String> machineAlphabet = new HashSet<>(currentMachine.getActions());
            alphabet.addAll(machineAlphabet);
        }

        for(int i = numOfMachines; i < machines.length; i++) {
            System.out.println("ANTES DEL DEADLOCK FIX");
            System.out.println(machines[i].toString());
            transformErrorIntoDeadlock(machines[i], alphabet);
            System.out.println("DESPUES DEL DEADLOCK FIX");
            System.out.println(machines[i].toString());
        }
    }

    /**
     * Transforms safety machines into deadlocking machines (no error state)
     * @param currentMachine
     * @param alphabet
     */
    private void transformErrorIntoDeadlock(MTS<Long, String> currentMachine, Set<String> alphabet)
    {
        Set<String> missingActions = new HashSet<>(alphabet);
        missingActions.removeIf(a->currentMachine.getActions().contains(a));

        currentMachine.addActions(missingActions);

        for(Long state: currentMachine.getStates())
        {
            if(state != -1 ) {
                for(String action : missingActions) {
                    currentMachine.addTransition(state, action, state, MTS.TransitionType.REQUIRED);
                }
            }
        }

        //Agrego un nuevo estado que va a reemplazar al -1
        Long newState = (long)currentMachine.getStates().size();
        currentMachine.addState(newState);


        //Tengo que buscar todas las transiciones que me llevan al estado -1 (no hay transiciones maybe)
        for(Long from : currentMachine.getStates())
        {

            for(Pair<String, Long> transition : currentMachine.getTransitions(from, MTS.TransitionType.REQUIRED))
            {
                if(transition.getSecond() == -1)
                {
                    currentMachine.addTransition(from, transition.getFirst(), newState, MTS.TransitionType.REQUIRED);
                    currentMachine.removeTransition(from, transition.getFirst(), transition.getSecond(), MTS.TransitionType.REQUIRED);
                }

            }
            /*
            Iterator<Pair<String, Long>> it = currentMachine.getTransitions(from, MTS.TransitionType.REQUIRED).iterator();
            while(it.hasNext())
            {
                Pair<String, Long> transition = it.next();
                if(transition.getSecond() == -1)
                {
                    currentMachine.addTransition(from, transition.getFirst(), newState, MTS.TransitionType.REQUIRED);
                    currentMachine.removeTransition()
                }

            }
            */
        }

    }

    public void updateCurrentStateActions(int machineNumber, Set<String> worldActions)
    {
        //Assuming world actions are the actions available in the corresponding world machine
        MTS<Long, String> machine = this.machines[machineNumber];
        Long currentState = this.currentStates[machineNumber];

        //Assuming the world is an implementation of the model, all of the required transitions should be included in worldActions
        Iterator<Pair<String, Long>> requiredIterator = machine.getTransitions(currentState, MTS.TransitionType.REQUIRED).iterator();
        while( requiredIterator.hasNext() )
        {
            String action = requiredIterator.next().getFirst();
            if(!worldActions.contains(action))
            {
                //throw new RuntimeException("WORLD ISN'T AN IMPLEMENTATION OF MTS. WORLD ACTIONS: " + worldActions + "REQUIRED TRANSITIONS" + machine.getTransitions(currentState, MTS.TransitionType.REQUIRED));

            }
        }

        Iterator<Pair<String, Long>> maybeIterator = machine.getTransitions(currentState, MTS.TransitionType.MAYBE).iterator();
        while( maybeIterator.hasNext() )
        {
            Pair<String, Long> pair = maybeIterator.next();
            String action = pair.getFirst();
            Long to = pair.getSecond();
            if(!worldActions.contains(action))
                machine.removeTransition(currentState, action, to, MTS.TransitionType.MAYBE);
            else
                machine.addRequired(currentState, action, to);
        }
    }

    /**
     * Returns true if a new state was created
     */
    public boolean execute(String action, int machineIdx, Long worldState, BinaryRelation<String, Long> maybeTransitions, BinaryRelation<String, Long> requiredTransitions)
    {
        Long fromState = this.currentStates[machineIdx];
        MTS<Long, String> machine = this.machines[machineIdx];
        BinaryRelation<String, Long> transitionsFromState = machine.getTransitions(fromState, MTS.TransitionType.POSSIBLE);
        Set<Long> oldStates = transitionsFromState.getImage(action);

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

            for (Pair<String, Long> maybeTransition : maybeTransitions) {
                String maybeAction = maybeTransition.getFirst();
                Long toState = maybeTransition.getSecond();
                machine.addPossible(newState, maybeAction, toState);
            }

            for (Pair<String, Long> requiredTransition : requiredTransitions) {
                String requiredAction = requiredTransition.getFirst();
                Long toState = requiredTransition.getSecond();
                machine.addRequired(newState, requiredAction, toState);
            }

            //We need to add the mapping of the worldState to this new knowledge state
            this.stateMapping.add(machineIdx, newState, worldState);
            newStateCreated = true;

        }
        //We need to delete the transition that led to the "cloud"
        for (Long oldState : oldStates)
            machine.removePossible(fromState, action, oldState);

        //We need to add the transition that leads from fromState to newState
        machine.addRequired(fromState, action, newState);
        //We also need to mark this action as executed
        this.actionKnowledge.addExecutedAction(machineIdx, fromState, action);
        return newStateCreated;
    }

    public MTS<Long, String> composeFromInitialState()
    {
        MTSComposer composer = new MTSComposer();
        List<MTS<Long, String>> collection = new ArrayList<>();

        for (MTSImpl<Long, String> machine: machines)
            collection.add(machine.copy());

        for(int i=0; i < collection.size(); i++)
            collection.get(i).setInitialState(initialStates[i]);

        return composer.compose(collection);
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

    public String[] getNames()
    {
        return this.names;
    }

    public MTS[] getMachines() { return this.machines; }

    /**
     * Returns the set containing all of the executed actions from the current states of all machines
     * @return
     */
    public Set<String> getExecutedActionsFromCurrentState()
    {
        Set<String> executedActions = new HashSet<>();
        for(int i = 0; i < machines.length; i++)
        {
            executedActions.addAll(actionKnowledge.getExecutedActions(i, currentStates[i]));
        }
        return executedActions;
    }



}
