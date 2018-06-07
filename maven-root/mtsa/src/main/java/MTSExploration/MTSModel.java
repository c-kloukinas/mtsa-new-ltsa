package MTSExploration;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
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

        for(int i = idxSafety; i < machines.length; i++)
            transformSafetyMachine(machines[i], alphabet);

    }

    private void transformSafetyMachine(MTS<Long, String> currentMachine, Set<String> alphabet)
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

        int numOfStates = currentMachine.getStates().size();
        Long newState = 0L;
        while(currentMachine.getStates().contains(newState))
            newState++;
        //Si no habia estado -1, newState va a ser igual a numOfStates y por lo tanto no va a ser agregado
        if(newState < numOfStates)
            currentMachine.changeState(-1L, newState);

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
