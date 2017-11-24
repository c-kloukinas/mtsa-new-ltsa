package MTSExploration;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;

import java.util.ArrayList;


public class StateMapping {

    //For each machine, we keep a list of the mapping of its knowledge states to the world states
    private ArrayList<ArrayList<StatePair>> mapping;

    public StateMapping(int numberOfMachines)
    {
        mapping = new ArrayList<>(numberOfMachines);
        for(int i = 0; i < mapping.size(); i++)
            mapping.add(new ArrayList<>());
    }

    public void newMapping(int machineNumber, Long knowledgeState, Long worldState)
    {
        mapping.get(machineNumber).add(new StatePair(knowledgeState, worldState));
    }


}
