package MTSSynthesis.controller.game.model;

import java.util.Set;

import MTSSynthesis.controller.model.Goal;

public interface Game<State> extends Arena<State>{

	Goal getGoal();

	void addControllableSuccessor(State state1, State state2);

	void addUncontrollableSuccessor(State predecessor, State successor);

}