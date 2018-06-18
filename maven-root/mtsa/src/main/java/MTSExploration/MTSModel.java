package MTSExploration;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.Transition;

import java.util.HashSet;
import java.util.Set;

public class MTSModel {

    private MTS<Long, String>[] machines;
    private Long[] currentStates;

    public MTSModel(MTS<Long, String>[] machines, int idxSafety)
    {
        this.machines = machines;
        this.currentStates = new Long[machines.length];
        Set<String> alphabet = new HashSet<>();
        for(int i=0; i < machines.length; i++) {
            Set<String> machineAlphabet = new HashSet<>(machines[i].getActions());
            alphabet.addAll(machineAlphabet);
            currentStates[i] = machines[i].getInitialState();
        }

        SafetyMachineConverter converter = SafetyMachineConverter.getInstance();
        for(int i = idxSafety; i < machines.length; i++)
            this.machines[i] = converter.convert(this.machines[i], alphabet);

    }

    public boolean inAlphabet(String action, int machineNumber)
    {
        return this.machines[machineNumber].getActions().contains(action);
    }

    /**
     * We assume that the action is in the alphabet and available in the current state
     * @param action
     * @param machineIdx
     * @return
     */
    public void execute(String action, int machineIdx)
    {
        MTS<Long, String> machine = this.machines[machineIdx];
        Long currentState = currentStates[machineIdx];
        //All transitions without type distinction
        BinaryRelation<String, Long> possibleTransitions = machine.getTransitions(currentState, MTS.TransitionType.POSSIBLE);
        //This would be a set only if the MTS is non deterministic. We're going to assume it has only one element
        Set<Long> toStates = possibleTransitions.getImage(action);
        for (Long newState: toStates)
            this.currentStates[machineIdx] = newState;
    }

    public BinaryRelation<String, Long> getCurrentStateTransitions(int machineIdx, MTS.TransitionType type)
    {
        MTS<Long, String> machine = this.machines[machineIdx];
        Long currentState = this.currentStates[machineIdx];
        return machine.getTransitions(currentState, type);
    }

    public void reset()
    {
        for(int i=0; i < machines.length; i++)
            currentStates[i] = machines[i].getInitialState();
    }

}
