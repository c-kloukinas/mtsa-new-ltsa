package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSExploration.World.LTSWorld;
import MTSExploration.World.World;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;

public class Prueba {

    public static void main(String[] args)
    {
        Long zero = new Long(0);
        MTSImpl<Long, String> machine = new MTSImpl<Long, String>(zero);
        machine.addAction("hola");
        machine.addAction("chau");
        machine.addPossible(zero, "hola", zero);
        machine.addRequired(zero, "chau", zero);

        System.out.println(machine.toString());
        MTSImpl<Long, String>[] lista = new MTSImpl[1];
        lista[0] = machine;
        MTSKnowledge MTSKnowledge = new MTSKnowledge(lista);
        GRControllerGoal<String> goal = new GRControllerGoal();
        MTSModel model = new MTSModel(lista);

        LTSImpl<Long, String> lts = new LTSImpl<>(0L);
        lts.addState(1L);
        lts.addAction("chau");
        lts.addTransition(0L, "chau", 1L);

        LTSImpl<Long, String>[] lista1 = new LTSImpl[1];
        lista1[0] = lts;
        World world = new LTSWorld(lista1);
        MTSExplorer MTSExplorer = new MTSExplorer(world, MTSKnowledge, goal, model);
    }
}
