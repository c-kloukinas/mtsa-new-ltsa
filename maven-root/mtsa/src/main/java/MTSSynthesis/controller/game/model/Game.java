package MTSSynthesis.controller.game.model;

import java.util.Set;

import MTSSynthesis.controller.model.Goal;

public interface Game<State> {

	boolean isUncontrollable(State state);

	Set<State> getUncontrollableSuccessors(State state);

	Set<State> getControllableSuccessors(State state);
	
	Set<State> getSuccessors(State state);

	Set<State> getPredecessors(State state);

	Set<State> getStates();

	void addControllableSuccessor(State state1, State state2);

	void addUncontrollableSuccessor(State predecessor, State successor);
	
	Set<State> getInitialStates();
	
	Goal getGoal();

}