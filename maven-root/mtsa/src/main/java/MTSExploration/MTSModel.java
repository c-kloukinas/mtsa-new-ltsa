package MTSExploration;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;

import java.util.Set;

public class MTSModel {

    private MTS<Long, String>[] machines;
    private Long[] currentStates;

    public MTSModel(MTS<Long, String>[] machines)
    {
        this.machines = machines;
        this.currentStates = new Long[machines.length];
        for(int i=0; i < machines.length; i++)
            currentStates[i] = 0L;

    }

    public boolean inAlphabet(String action, int machineNumber)
    {
        return this.machines[machineNumber].getActions().contains(action);
    }

    /**
     * We assume that the action is in the alphabet and available in the current state
     * @param action
     * @param machineNumber
     * @return
     */
    public BinaryRelation<String, Long> execute(String action, int machineNumber)
    {
        MTS<Long, String> machine = this.machines[machineNumber];
        Long currentState = currentStates[machineNumber];
        //All transitions without type distinction
        BinaryRelation<String, Long> possibleTransitions = machine.getTransitions(currentState, MTS.TransitionType.POSSIBLE);
        //This would be a set only if the MTS is non deterministic. We're going to assume it has only one element
        Set<Long> toStates = possibleTransitions.getImage(action);
        for (Long newState: toStates)
            this.currentStates[machineNumber] = newState;

        currentState = currentStates[machineNumber];
        return machine.getTransitions(currentState, MTS.TransitionType.POSSIBLE);
    }

}
