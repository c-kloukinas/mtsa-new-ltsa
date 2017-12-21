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
    //private ActionKnowledge executedActions;

    public MTSKnowledge(MTSImpl<Long, String>[] machines, String[] names)
    {

        this.machines = machines;
        this.currentStates = new Long[machines.length];
        //Maps knowledge states to view states to be able to represent cycles correctly
        this.stateMapping = new StateMapping(machines.length);
        this.names = names;

        for (int i = 0; i < machines.length; i++)
        {
            MTSImpl<Long, String> currentMachine = this.machines[i];

            //Adding a new state and setting it as the current one
            currentMachine.addState((long) currentMachine.getStates().size());
            this.currentStates[i] = (long) (currentMachine.getStates().size() -1);
            Long currentState = this.currentStates[i];

            Long zero = 0L;

            //The new state will be a copy of state zero
            BinaryRelation<String, Long> requiredTransitions = currentMachine.getTransitions(zero, MTS.TransitionType.REQUIRED);
            BinaryRelation<String, Long> maybeTransitions = currentMachine.getTransitions(zero, MTS.TransitionType.MAYBE);

            Iterator<Pair<String,Long>> requiredIterator = requiredTransitions.iterator();
            Iterator<Pair<String, Long>> maybeIterator = maybeTransitions.iterator();
            while(requiredIterator.hasNext())
            {
                Pair<String, Long> transition = requiredIterator.next();
                currentMachine.addRequired(currentState, transition.getFirst(), transition.getSecond());
            }
            while(maybeIterator.hasNext())
            {
                Pair<String, Long> transition = maybeIterator.next();
                currentMachine.addPossible(currentState, transition.getFirst(), transition.getSecond());
            }
            stateMapping.add(i, currentState, zero);
            //At this point, the current state is a copy of the model's first state and it is mapped to the world's first state
            //When exploration begins, its transitions will be updated to match those of the world's corresponding state
        }
    }


    public void updateCurrentStateActions(int machineNumber, Set<String> worldActions)
    {
        //Assuming world actions are the actions available in the corresponding world machine
        MTSImpl<Long, String> machine = this.machines[machineNumber];
        Long currentState = this.currentStates[machineNumber];

        //Assuming the world is an implementation of the model, all of the required transitions should be included in worldActions
        Iterator<Pair<String, Long>> requiredIterator = machine.getTransitions(currentState, MTS.TransitionType.REQUIRED).iterator();
        while( requiredIterator.hasNext() )
        {
            String action = requiredIterator.next().getFirst();
            if(!worldActions.contains(action))
            {
                //TODO throwException;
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

    public Long[] getCurrentStates()
    {
        return currentStates;
    }

    public String[] getNames()
    {
        return this.names;
    }

    public void execute(String action, int machineIdx, Long worldState, BinaryRelation<String, Long> maybeTransitions, BinaryRelation<String, Long> requiredTransitions)
    {

        Long fromState = this.currentStates[machineIdx];
        MTSImpl<Long, String> machine = this.machines[machineIdx];

        Long knowledgeState = this.stateMapping.getKnowledgeState(machineIdx, worldState);
        if(knowledgeState != null)
            currentStates[machineIdx] = knowledgeState;
        else
        {
            //There is no mapping for the specified world state, so we need to create a new knowledge state
            //States are numbered, so the new one corresponds to the current size of the states set
            this.currentStates[machineIdx] = (long) machine.getStates().size();
            machine.addState((long) machine.getStates().size());

            //TODO RECORRER MAYBE Y REQUIRED Y ASIGNARLAS A LA NUEVA MAQUINA
            Iterator maybeIterator = maybeTransitions.iterator();
            while(maybeIterator.hasNext())
            {
                maybeIterator.next();
            }

        }
        /*
        CompactState component = this.components[componentNumber];
        String nextActionPossible = nextAction + "?";
        int nextActionEvent = component.getEvent(nextAction);
        int nextActionEventPossible = component.getEvent(nextActionPossible);
        //Changes state in knowledge. If it's a new state, it creates one as a copy of modelNewEventState
        this.changeState(componentNumber, modelNewEventState, nextViewState);
        //Updates the transitions of fromState
        //Replaces the next of fromState to the new knowledge state
        this.confirmAction(componentNumber, nextActionEvent, nextActionEvent, fromState, this.currentStates[componentNumber]);
        //Replaces the maybe action with the required action, and updates the next as the new knowledge state
        this.confirmAction(componentNumber, nextActionEventPossible, nextActionEvent, fromState, this.currentStates[componentNumber]);
        }
         */

        /*
     * Changes state in knowledge. If the new state already exists in knowledge it simply moves to it. Otherwise it creates a new state
     * as a copy of the corresponding model state and adds it to stateEquivalence.
     * @param componentNumber
     * @param modelNewEventState
     * @param nextViewState
        private void changeState(Integer componentNumber, EventState modelNewEventState, Integer nextViewState) {
        Integer nextKnowledgeState = null;
        for (int i = 0; i < this.stateEquivalence.get(componentNumber).size(); i++)
            if(this.stateEquivalence.get(componentNumber).get(i).getViewStateNumber().equals(nextViewState))
                nextKnowledgeState = this.stateEquivalence.get(componentNumber).get(i).getKnowledgeStateNumber();

        if(nextKnowledgeState != null)
            this.currentStates[componentNumber] = nextKnowledgeState;
        else {
            //this is a new state for knowledge
            this.currentStates[componentNumber] = this.components[componentNumber].states.length;
            this.stateEquivalence.get(componentNumber).add(new StateEquivalence(nextViewState, this.currentStates[componentNumber]));
            this.addState(componentNumber, this.currentStates[componentNumber], modelNewEventState);

        }
    }
         */
    }

    public MTS<Long, String> compose()
    {
        MTSComposer composer = new MTSComposer();
        Collection<MTS<Long, String>> collection = new HashSet<>();
        Collections.addAll(collection, this.machines);
        return composer.compose(collection);
    }

    public void removeUnreachableStates()
    {
        for (MTSImpl<Long, String> machine: machines)
            machine.removeUnreachableStates();
    }

    public MTSImpl[] getMachines()
    {
        return machines;
    }


}
