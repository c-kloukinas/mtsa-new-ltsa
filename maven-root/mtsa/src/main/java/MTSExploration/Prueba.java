package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.World.World;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.ac.ic.doc.mtstools.util.fsp.LTSToAutomataConverter;
import ltsa.lts.CompactState;

import java.util.HashSet;

public class Prueba {

    public static void main(String[] args)
    {
        Long zero = new Long(0);
        MTSImpl<Long, String> machine = new MTSImpl<Long, String>(zero);
        machine.addAction("hola");
        machine.addAction("chau");
        machine.addPossible(zero, "hola", zero);
        machine.addRequired(zero, "chau", zero);
        String[] names = new String[1];
        System.out.println(machine.toString());
        MTSImpl<Long, String>[] lista = new MTSImpl[1];
        lista[0] = machine;
        MTSKnowledge MTSKnowledge = new MTSKnowledge(lista, names);
        GRControllerGoal<String> goal = new GRControllerGoal();
        HashSet<String> controllableActions = new HashSet<String>();
        controllableActions.add("chau");
        MTSModel model = new MTSModel(lista);

        LTSImpl<Long, String> lts = new LTSImpl<>(0L);
        lts.addState(1L);
        lts.addAction("chau");
        lts.addTransition(0L, "chau", 1L);

        LTSImpl<Long, String>[] lista1 = new LTSImpl[1];
        lista1[0] = lts;
        World world = new World(lista1, names, controllableActions);
        ExplorationStrategy strategy = new ExplorationStrategy(MTSKnowledge, goal);
        MTSExplorer MTSExplorer = new MTSExplorer(world, MTSKnowledge, goal, model, strategy);


        LTSImpl<Long, String> lts1 = new LTSImpl<>(0L);
        lts1.addState(1L);
        lts1.addState(2L);
        lts1.addAction("a");
        lts1.addAction("b");
        lts1.addAction("c");
        lts1.addAction("d");

        lts1.addTransition(0L, "b", 0L);
        lts1.addTransition(0L, "a", 1L);
        lts1.addTransition(0L, "d", 2L);

        lts1.addTransition(1L, "a", 2L);
        lts1.addTransition(1L, "b", 2L);
        lts1.addTransition(1L, "c", 2L);
        lts1.addTransition(1L, "d", 2L);

        CompactState cw = LTSToAutomataConverter.getInstance().convert(lts1, "");
    }
}
