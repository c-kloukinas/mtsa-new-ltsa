package MTSExploration.Knowledge;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.MapSetBinaryRelation;

import java.util.ArrayList;
import java.util.Set;

public class ActionKnowledge {

    //For each machine, we have a binary relation where a state is associated with a set of executed actions from said state
    private ArrayList<BinaryRelation<Long, String>> executedActions;

    public ActionKnowledge(int numberOfMachines)
    {
        executedActions = new ArrayList<>(numberOfMachines);
        for(int i=0; i < numberOfMachines; i++)
            executedActions.add(new MapSetBinaryRelation<>());
    }
    public void addExecutedAction(int machineIdx, Long state, String action)
    {
        executedActions.get(machineIdx).addPair(state, action);
    }

    public Set<String> getExecutedActions(int machineIdx, Long state)
    {
        return executedActions.get(machineIdx).getImage(state);
    }
}
