package MTSSynthesis.controller.game.model;

import java.util.Set;

/**
 * Created by ezecastellano on 1/25/17.
 * The name of this class probably needs to be refactored.
 */
public interface Arena<State> extends Graph<State>{

    boolean isUncontrollable(State state);

    Set<State> getUncontrollableSuccessors(State state);

    Set<State> getControllableSuccessors(State state);

}
