package MTSTools.ac.ic.doc.mtstools.model;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;

import java.util.Map;

public interface LTS<State, Action> extends TransitionSystem<State, Action> {

	Map<State, BinaryRelation<Action, State> >getTransitions();
	BinaryRelation<Action, State> getTransitions(State state);
	boolean addTransition(State from, Action label, State to);
	boolean removeTransition(State from, Action label, State to);
}
