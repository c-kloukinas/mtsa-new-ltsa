package MTSExploration.Knowledge;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.MapSetBinaryRelation;

import java.util.*;

public class ActionKnowledge {

    //TODO: IDEA, QUE PASA SI TENGO UN DICCIONARIO CON LAS ACCIONES EJECUTADAS, Y OTRO CON LAS QUE ME FALTAN?
    //PODRIA CALCULAR DESDE ACA LO QUE TENGA QUE VER CON LAS ACCIONES QUE FALTA EJECUTAR
    //SI TUVIERA EL ALFABETO DE LAS MAQUINAS PODRIA AHORRARME LOS CALCULOS DESDE WORLD Y KNOWLEDGE

    //For each machine, we have a binary relation where a state is associated with a set of executed actions from said state
    private Map<Integer, BinaryRelation<Long, String>> executedActions;

    public ActionKnowledge(int numberOfMachines)
    {
        executedActions = new HashMap<>();
        for(int i=0; i < numberOfMachines; i++)
            executedActions.put(i, new MapSetBinaryRelation<>());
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
