package MTSExploration.Knowledge;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.MapSetBinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;

import java.util.*;

public class ActionKnowledge {

    //For each machine, we have a binary relation where a state is associated with a set of executed actions from said state
    private Map<Integer, Map<Long, Set<String>>> executedActions;
    private Map<Integer, Map<Long, Set<String>>> unexecutedActions;

    public ActionKnowledge(int numOfMachines)
    {
        this.executedActions = new HashMap<>();
        this.unexecutedActions = new HashMap<>();
        for(int i=0; i < numOfMachines; i++) {
            executedActions.put(i, new HashMap<>());
            unexecutedActions.put(i, new HashMap<>());
        }
    }

    public void addExecutedAction(int machineIdx, Long state, String action)
    {
        if(!this.executedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Executed actions have not been properly updated");
        else if(!this.unexecutedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Unexecuted actions have not been properly updated");
        this.executedActions.get(machineIdx).get(state).add(action);
        this.unexecutedActions.get(machineIdx).get(state).remove(action);
    }

    public Set<String> getExecutedActions(int machineIdx, Long state) {
        if(!this.executedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Executed actions have not been properly updated");
        return executedActions.get(machineIdx).get(state);
    }

    public Set<String> getUnexecutedActions(int machineIdx, Long state) {
        if(!this.unexecutedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Unexecuted actions have not been properly updated");
        return unexecutedActions.get(machineIdx).get(state);
    }

    /**
     * When we see a state for the first time, we set remaining actions as all the available actions from that state,
     * and executed actions as an empty set
     */
    public void setUnexecutedActions(int machineIdx, Long state, BinaryRelation<String, Long> transitions) {
        if(this.executedActions.get(machineIdx).containsKey(state) && this.unexecutedActions.get(machineIdx).containsKey(state))
            return;
        else if(this.executedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("An action has been executed from state " + state + "but remaining actions had not been set");
        else if(this.unexecutedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Unexecuted actions were set in state " + state + "but not executed actions");

        this.executedActions.get(machineIdx).put(state, new HashSet<>());

        Set<String> unexecuted = new HashSet<>();
        for(Pair<String, Long> pair : transitions)
            unexecuted.add(pair.getFirst());

        this.unexecutedActions.get(machineIdx).put(state, unexecuted);
    }

    public void setUnexecutedActions(int machineIdx, Long state, Set<String> unexecuted) {
        if(this.executedActions.get(machineIdx).containsKey(state) && this.unexecutedActions.get(machineIdx).containsKey(state))
            return;
        else if(this.executedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("An action has been executed from state " + state + "but remaining actions had not been set");
        else if(this.unexecutedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Unexecuted actions were set in state " + state + "but not executed actions");

        this.executedActions.get(machineIdx).put(state, new HashSet<>());
        this.unexecutedActions.get(machineIdx).put(state, unexecuted);
    }


}
