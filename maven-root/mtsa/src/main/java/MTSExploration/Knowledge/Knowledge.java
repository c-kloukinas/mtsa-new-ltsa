package MTSExploration.Knowledge;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;

import java.util.Iterator;
import java.util.Set;


public class Knowledge {

    private MTSImpl<Long, String>[] machines;
    private Long[] currentStates;
    private StateMapping stateMapping;
    //private ActionKnowledge executedActions;
    private int[] originalMachineSize;

    public Knowledge(MTSImpl<Long, String>[] machines)
    {

        this.machines = new MTSImpl[machines.length];
        this.currentStates = new Long[machines.length];
        //Maps knowledge states to view states to be able to represent cycles correctly
        this.stateMapping = new StateMapping(machines.length);


        for (int i = 0; i < machines.length; i++)
        {
            this.machines[i] = machines[i];
            MTSImpl<Long, String> currentMachine = this.machines[i];

            //Adding a new state and setting it as the current one
            currentMachine.addState((long) currentMachine.getStates().size());
            this.currentStates[i] = (long) (currentMachine.getStates().size() -1);
            Long currentState = this.currentStates[i];
            //HAY PROBLEMA CON PASARLE A TODOS EL MISMO LONG??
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

    public void execute(String action)
    {

    }
}
