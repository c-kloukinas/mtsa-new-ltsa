package MTSTools.ac.ic.doc.mtstools.model;

import java.util.Collection;
import java.util.Set;

public interface TransitionSystem<State, Action> {
	
	Set<State> getStates();
	Set<Action> getActions();
	State getInitialState();
	boolean addState(State state);
	boolean addStates(Collection<? extends State> states);
	boolean addAction(Action action);
	boolean addActions(Collection<? extends Action> actions);
	void removeAction(Action action);
	
	boolean removeUnreachableStates();
	
	void setInitialState(State state);
}
