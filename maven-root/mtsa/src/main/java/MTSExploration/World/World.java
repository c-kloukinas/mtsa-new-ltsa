package MTSExploration.World;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Random;
import java.util.Set;

public class World {

    private LTSImpl<Long, String>[] machines;
    private Long[] currentStates;
    private Random random;
    private String[] names;

    public World(LTSImpl<Long, String>[] machines, String[] names)
    {
        Long zero = 0L;
        this.machines = new LTSImpl[machines.length];
        currentStates = new Long[machines.length];
        for(int i = 0; i < machines.length; i++)
        {
            this.machines[i] = machines[i];
            currentStates[i] = zero;
        }
        this.random = new Random();
        this.names = names;
    }

    public Set<String> getAvailableActions(int machineNumber) {
        BinaryRelation<String, Long> transitionsFromCurrentState = machines[machineNumber].getTransitions(currentStates[machineNumber]);
        Set<String> availableActions = new HashSet<>();
        Iterator<Pair<String, Long>> iterator = transitionsFromCurrentState.iterator();

        while(iterator.hasNext())
        {
            String action = iterator.next().getFirst();
            availableActions.add(action);
        }
        return availableActions;
    }

    /**
     *
     * @return decides if it is the turn of the controller or the environment
     */
    public boolean controllersTurn()
    {
        return random.nextBoolean();
    }

    public String[] getNames() { return this.names; }

    public void executeControllable(String action)
    {

    }

    public String executeUncontrollable()
    {
        return "";
    }

    public Long[] getCurrentStates()
    {
        return currentStates;
    }

    public void removeUnreachableStates()
    {
        for (LTSImpl<Long, String> machine: machines)
            machine.removeUnreachableStates();
    }

    public LTSImpl[] getMachines()
    {
        return machines;
    }
}
