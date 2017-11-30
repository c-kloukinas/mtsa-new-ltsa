package MTSExploration;

import MTSExploration.Knowledge.Knowledge;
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
        Knowledge knowledge = new Knowledge(lista);
    }
}
