package MTSExploration.Knowledge;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;

import java.util.*;

public class ActionKnowledge {

    //For each machine, we have a binary relation where a state is associated with a set of executed actions from said state
    private Map<Integer, Map<Long, Set<String>>> executedActions;
    private Map<Integer, Map<Long, Set<String>>> remainingActions;

    public ActionKnowledge(int numOfMachines)
    {
        this.executedActions = new HashMap<>();
        this.remainingActions = new HashMap<>();
        for(int i=0; i < numOfMachines; i++) {
            executedActions.put(i, new HashMap<>());
            remainingActions.put(i, new HashMap<>());
        }
    }

    //seria equivalente a la inicializacion que se hace en world, y para knowledge pasaria el conjunto vacio
    public ActionKnowledge(LTS<Long, String>[] machines, Map<Integer, Set<Long>> statesToInitialize)
    {
        this.executedActions = new HashMap<>();
        this.remainingActions = new HashMap<>();
        for(Integer i=0; i < machines.length; i++) {
            this.executedActions.put(i, new HashMap<>());
            this.remainingActions.put(i, new HashMap<>());
            //for each machine, initialize given states
            for(Long state : statesToInitialize.get(i))
                this.setRemainingActions(i, state, machines[i].getTransitions(state));
        }
    }

    public void addExecutedAction(int machineIdx, Long state, String action)
    {
        if(!this.executedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Executed actions have not been properly updated for machine " + machineIdx + " state " + state );
        else if(!this.remainingActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Unexecuted actions have not been properly updated");
        this.executedActions.get(machineIdx).get(state).add(action);
        this.remainingActions.get(machineIdx).get(state).remove(action);
    }

    public Set<String> getExecutedActions(int machineIdx, Long state) {
        if(!this.executedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Executed actions have not been properly updated for machine " + machineIdx + " state " + state);
        return executedActions.get(machineIdx).get(state);
    }

    public Set<String> getRemainingActions(int machineIdx, Long state) {
        if(!this.remainingActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Unexecuted actions have not been properly updated");
        return remainingActions.get(machineIdx).get(state);
    }

    /**
     * When we see a state for the first time, we set remaining actions as all the available actions from that state,
     * and executed actions as an empty set
     */
    public void setRemainingActions(int machineIdx, Long state, BinaryRelation<String, Long> transitions) {
        if(this.executedActions.get(machineIdx).containsKey(state) && this.remainingActions.get(machineIdx).containsKey(state))
            return;
        else if(this.executedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("An action has been executed from state " + state + "but remaining actions had not been set");
        else if(this.remainingActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Unexecuted actions were set in state " + state + "but not executed actions");

        this.executedActions.get(machineIdx).put(state, new HashSet<>());

        Set<String> unexecuted = new HashSet<>();
        for(Pair<String, Long> pair : transitions)
            unexecuted.add(pair.getFirst());

        this.remainingActions.get(machineIdx).put(state, unexecuted);
    }

    public void setRemainingActions(int machineIdx, Long state, Set<String> unexecuted) {
        if(this.executedActions.get(machineIdx).containsKey(state) && this.remainingActions.get(machineIdx).containsKey(state))
            return;
        else if(this.executedActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("An action has been executed from state " + state + "but remaining actions had not been set");
        else if(this.remainingActions.get(machineIdx).containsKey(state))
            throw new RuntimeException("Unexecuted actions were set in state " + state + "but not executed actions");

        this.executedActions.get(machineIdx).put(state, new HashSet<>());
        this.remainingActions.get(machineIdx).put(state, unexecuted);
    }
    
    public boolean removeAction(int machineIdx, Long state, String action){
        if(this.executedActions.get(machineIdx).get(state).contains(action))
            throw new RuntimeException("Action " + action + "is not implemented but has been executed");

        return this.remainingActions.get(machineIdx).get(state).remove(action);
    }


}
