package MTSExploration.World;

import java.util.Set;

public interface World {

    Set<String> getAvailableActions(int i);

    boolean controllersTurn();

    void executeControllable(String action);

    String executeUncontrollable();
}
