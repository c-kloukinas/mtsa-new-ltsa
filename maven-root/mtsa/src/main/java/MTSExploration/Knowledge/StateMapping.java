package MTSExploration.Knowledge;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;

import java.util.ArrayList;


public class StateMapping {

    //For each machine, we keep a list of the mapping of its knowledge states to the world states
    private ArrayList<ArrayList<StatePair>> mapping;

    public StateMapping(int numberOfMachines)
    {
        mapping = new ArrayList<>();
        for(int i = 0; i < numberOfMachines; i++)
            mapping.add(new ArrayList<>());
    }

    public void add(int machineIdx, Long knowledgeState, Long worldState)
    {
        mapping.get(machineIdx).add(new StatePair(knowledgeState, worldState));
    }

    /**
     * If there is a mapping for the specified worldState, it returns it. Otherwise, it returns null
     * @param machineIdx
     * @param worldState
     * @return
     */
    public Long getKnowledgeState(int machineIdx, Long worldState)
    {
        ArrayList<StatePair> mappingForMachine = mapping.get(machineIdx);
        for(int i = 0; i < mappingForMachine.size(); i++)
        {
            if(mappingForMachine.get(i).getWorldState().equals(worldState))
                return mappingForMachine.get(i).getKnowledgeState();
        }
        return null;
    }


}
