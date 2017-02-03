package MTSSynthesis.controller.game.model;

import java.util.Set;

/**
 * Created by ezecastellano on 1/25/17.
 */
public interface Graph<State> {
    Set<State> getSuccessors(State state);

    Set<State> getStates();

    Set<State> getPredecessors(State state);

    Set<State> getInitialStates();
}
