package MTSExploration.World;

import java.util.Set;

public interface World {

    Set<String> getAvailableActions(int i);

    boolean controllersTurn();

    void executeControllable(String action);

    String executeUncontrollable();

    //NO QUIERO QUE ESTO ESTE ACA PORQUE ROMPE EL ENCAPSULAMIENTO PERO NO PUEDO DIBUJAR LAS MAQUINAS SIN ASUMIR
    //QUE WORLD ES UN LTS
    Long[] getCurrentStates();

    public void removeUnreachableStates();
}
