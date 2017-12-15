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

    public int size()
    {
        return this.machines.length;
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
    public String[] getNames() { return this.names;}
    public void execute(String action, int machineNumber, BinaryRelation<String, Long> transitions)
    {
        //TODO: implement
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
