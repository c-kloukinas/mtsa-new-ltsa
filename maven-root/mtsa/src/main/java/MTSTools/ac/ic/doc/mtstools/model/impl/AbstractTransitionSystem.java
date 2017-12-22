package MTSTools.ac.ic.doc.mtstools.model.impl;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.MapSetBinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import org.apache.commons.collections15.CollectionUtils;
import org.apache.commons.lang.Validate;

import java.util.*;

abstract class AbstractTransitionSystem<State, Action> implements MTSTools.ac.ic.doc.mtstools.model.TransitionSystem<State,Action> {

	private Set<Action> actions;
	private State initialState;
	private Set<State> states;

	protected AbstractTransitionSystem(){
		this.actions = new HashSet<Action>();
		this.states = new HashSet<State>();
	}
	protected AbstractTransitionSystem(State initialState) {
		this();
		this.initialState = initialState;
		this.addState(initialState);
	}

	protected abstract BinaryRelation<Action, State> getTransitionsFrom(State toProcess);

	public boolean addAction(Action action) {
		return this.getInternalActions().add(action);
	}

	public boolean addActions(Collection<? extends Action> actions) {
		boolean result = false;
		for (Action action : actions) {
			result |= this.addAction(action);
		}
		return result;
	}

	public boolean addState(State state) {
		return this.getInternalState().add(state);
	}

	public boolean addStates(Collection<? extends State> states) {
		boolean result = false;
		for (State state : states) {
			result |= this.addState(state);
		}
		return result;
	}

	public Set<Action> getActions() {
		return Collections.unmodifiableSet(this.getInternalActions());
	}


	public State getInitialState() {
		return initialState;
	}

	protected Set<Action> getInternalActions() {
		return this.actions;
	}

	protected Set<State> getInternalState() {
		return this.states;
	}

	public Set<State> getStates() {
		return Collections.unmodifiableSet(this.getInternalState());
	}

	protected BinaryRelation<Action, State> newRelation() {
		return new MapSetBinaryRelation<Action, State>();
	}

	protected void validateNewTransition(State from, Action label, State to) {
		Validate.isTrue(this.actions.contains(label), "Action: " + label + " is not in the alphabet");
		Validate.isTrue(this.states.contains(from), "State: " + from + " doesn't exists.");
		Validate.isTrue(this.states.contains(to), "State: " + to + " doesn't exists.");

	}
	
	protected boolean removeInternalState(State state) {
		return getInternalState().remove(state);
	}

	public boolean removeUnreachableStates() {
		
		State state = getInitialState();
		Collection<State> reachableStates = getReachableStatesBy(state);
		Collection<State> unreachable = CollectionUtils.subtract(getInternalState(), reachableStates);
		this.removeStates(unreachable);
		return !unreachable.isEmpty();
		
	}
	
	protected Collection<State> getReachableStatesBy(State state) {
		Collection<State> reachableStates = new HashSet<State>((int)(this.getStates().size()/.75f + 1),0.75f);
		Queue<State> toProcess = new LinkedList<State>();
		toProcess.offer(state);
		reachableStates.add(state);
		while(!toProcess.isEmpty()) {
			for (Pair<Action, State> transition : getTransitionsFrom(toProcess.poll())) {
				if (!reachableStates.contains(transition.getSecond())) {
					toProcess.offer(transition.getSecond());
					reachableStates.add(transition.getSecond());
				}
			}
		}
		return reachableStates;
	}

	protected void removeStates(Collection<State> unreachableStates) {
		this.removeTransitions(unreachableStates);
		this.getInternalState().removeAll(unreachableStates);
	}
	
	protected void removeTransitions(Map<State, BinaryRelation<Action, State>> transitions, Collection<State> unreachableStates) {
		transitions.keySet().removeAll(unreachableStates);
		for (BinaryRelation<Action, State> rel : transitions.values()) {
			for (Iterator<Pair<Action, State>> iter = rel.iterator(); iter.hasNext();) {
				State state = iter.next().getSecond();
				if (unreachableStates.contains(state)) {
					iter.remove();
				}				
			}			
		}
	}

	/**
	 * removes all transitions, which has one of the passesed states as source or target.
	 * @param unreachableStates
	 */
	abstract protected void removeTransitions(Collection<State> unreachableStates);

	public void setInitialState(State state)
	{
	  initialState = state;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) {
			return true;
		}
		if (o == null || getClass() != o.getClass()) {
			return false;
		}

		AbstractTransitionSystem<?, ?> that = (AbstractTransitionSystem<?, ?>) o;

		if (actions != null ? !actions.equals(that.actions) : that.actions != null) {
			return false;
		}
		return !(states != null ? !states.equals(that.states) : that.states != null);

	}

	@Override
	public int hashCode() {
		int result = actions != null ? actions.hashCode() : 0;
		result = 31 * result + (states != null ? states.hashCode() : 0);
		return result;
	}

	@Override
	public String toString() {
		com.sun.org.apache.xalan.internal.xsltc.runtime.Hashtable dict = new com.sun.org.apache.xalan.internal.xsltc.runtime.Hashtable();
		int i = 0;
		String stateName = "";

		for(State state : getStates()){
			if(state instanceof Collection){
				if(state.equals(this.getInitialState())){
					stateName = "M";
				}else{
					stateName = String.format("E_%d",i);
					i++;
				}
				dict.put(state,stateName);
			}else{
			    dict.put(state, String.valueOf(state));
			}
		}

		String result = String.format("%s = (%s)", "M", getStateValues(dict, getInitialState()));

		for(State state : getStates()){
			if(!state.equals(this.getInitialState())){
				result += ",\n";
				String stateValues = getStateValues(dict, state);
				result += String.format("%s = (%s)", dict.get(state), stateValues);
			}
		}
		result += ".\n";
		return result;
	}

	private String getStateValues(com.sun.org.apache.xalan.internal.xsltc.runtime.Hashtable dict, State state) {
		String stateValues;
		boolean firstAction;
		int j;
		stateValues = "";
		firstAction = true;
		j = 0;
		for (Pair<Action, State> transition: getTransitionsFrom(state)) {
			j++;
			if(firstAction){
				firstAction = false;
			}else{
				stateValues += " | ";
			}
			try{
				stateValues += String.format("%s -> %s", transition.getFirst(), dict.get(transition.getSecond()));
			}catch(Exception e){
				stateValues += String.format("action_%d -> %s", j, dict.get(transition.getSecond()));
			}
		}
		return stateValues;
	}
}
