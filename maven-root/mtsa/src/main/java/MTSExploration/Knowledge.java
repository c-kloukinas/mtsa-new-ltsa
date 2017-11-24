package MTSExploration;

import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;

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
        this.stateMapping = new StateMapping(machines.length);
        this.originalMachineSize = new int[machines.length];


        for (int i = 0; i < machines.length; i++)
        {

            this.machines[i] = machines[i];
            this.originalMachineSize[i] = this.machines[i].getStates().size();
            //Creo un nuevo estado y lo seteo como el actual
            this.machines[i].addState((long) this.machines[i].getStates().size());
            this.currentStates[i] = (long) (this.machines[i].getStates().size() -1);
            //Tengo que copiar el estado 0
            this.machines[i].getTransitions((long) 0, MTS.TransitionType.POSSIBLE);
            //TODO SEGUIRR
            /*
            this.machines[i].maxStates++;
            this.machines[i].states = Arrays.copyOf(machines[i].states, components[i].states.length + 1);
            this.components[i].states[this.components[i].states.length - 1] = EventState.copy(this.components[i].states[0]);
            this.currentStates[i] = this.components[i].states.length - 1;
            this.stateEquivalence.add(new ArrayList<StateEquivalence>(1));
            this.stateEquivalence.get(i).add(new StateEquivalence(0, this.components[i].states.length - 1));
            */
        }
    }

    public int size()
    {
        return this.machines.length;
    }

    public void updateCurrentStateActions(int machineNumber, Set<String> worldActions)
    {
        //TODO SEGUIR
        //this.machines[machineNumber].ad
    }
}
