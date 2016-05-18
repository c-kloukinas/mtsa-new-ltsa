package MTSTools.ac.ic.doc.mtstools.model;

import java.util.Map;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;

public interface MTS<State, Action> extends TransitionSystem<State, Action>{

	Map<State, BinaryRelation<Action, State>> getTransitions(TransitionType type);

	BinaryRelation<Action, State> getTransitions(State state, TransitionType type);

	boolean addTransition(State from, Action label, State to, TransitionType type);
	
	boolean addRequired(State from, Action label, State to);
	boolean addPossible(State from, Action label, State to);
	
	boolean removeTransition(State from, Action label, State to, TransitionType type);
	boolean removePossible(State from, Action label, State to);
	boolean removeRequired(State from, Action label, State to);
	
//	public Set<State> getReachableStatesBy(State state, TransitionType transitionType);
	
	enum TransitionType {
		REQUIRED {
			public <State, Action> boolean addTransition(MTS<State, Action> mts, State from, Action label, State to ) {
				return mts.addRequired(from, label, to);
			}
			public <State, Action> boolean removeTransition(MTS<State, Action> mts, State from, Action label, State to ){
				return mts.removeRequired(from, label, to);
			}
		},
		POSSIBLE {
			public <State, Action> boolean addTransition(MTS<State, Action> mts, State from, Action label, State to ) {
				return mts.addPossible(from, label, to);
			}
			public <State, Action> boolean removeTransition(MTS<State, Action> mts, State from, Action label, State to ){
				return mts.removePossible(from, label, to);
			}
		},  
		MAYBE {
			public <State, Action> boolean addTransition(MTS<State, Action> mts, State from, Action label, State to ) {
				return mts.addPossible(from, label, to);
			}
			public <State, Action> boolean removeTransition(MTS<State, Action> mts, State from, Action label, State to ){
				return mts.removePossible(from, label, to);
			}
		};

		public abstract <State, Action> boolean addTransition(MTS<State, Action> mts, State from, Action label, State to );
		public abstract <State, Action> boolean removeTransition(MTS<State, Action> mts, State from, Action label, State to );
		
	}
}
