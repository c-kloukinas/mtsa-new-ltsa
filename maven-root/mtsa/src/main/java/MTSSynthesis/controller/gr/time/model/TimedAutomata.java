package MTSSynthesis.controller.gr.time.model;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.DoubleDictionary;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import org.apache.commons.lang.Validate;


import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class TimedAutomata<S,A> {
	private TimedState<S,A> initial;
	private Set<TimedState<S,A>> finalStates;
	private Set<TimedState<S,A>> states;
	private DoubleDictionary<TimedState<S,A>,TimedState<S,A>, Set<TimedTransition<S,A>>> transitions;
	private Map<TimedState<S,A>,Set<TimedState<S,A>>> predecessors;
	private ActivityDefinitions<A> activityDefinitions;
	private Map<S, TimedState<S,A>> statesById;


	public TimedAutomata(LTS<S,A> lts, ActivityDefinitions<A> activityDefinitions, Set<S> finalStates, Set<A> controllableActions, FluentStateValuation<S> valuation){
		statesById = new HashMap<>();
		Set<TimedState<S,A>> finalTimedStates = new HashSet<>();
		Set<TimedState<S,A>> states = new HashSet<>();
		Map<String, Activity<A>> activitiesByName = activitiesByName(activityDefinitions);
		for(S state: lts.getStates()){
			TimedState<S,A> timedState = new TimedState<>(state, isUrgent(lts, state, controllableActions, finalStates), getRunningActivities(valuation,state,activitiesByName), this);
			statesById.put(state,timedState);
			states.add(timedState);
			if(finalStates.contains(state)){
				finalTimedStates.add(timedState);
			}
		}
		this.initialize(statesById.get(lts.getInitialState()), states, finalTimedStates, activityDefinitions);
		for(S state : lts.getStates()){
			for(Pair<A,S> transition: lts.getTransitions(state)){
				this.addTransition(statesById.get(state),transition.getFirst(), statesById.get(transition.getSecond()));
			}
		}
	}


	public TimedState<S, A> getStatesById(S id) {
		return statesById.get(id);
	}

	private Map<String, Activity<A>> activitiesByName(ActivityDefinitions<A> activityDefinitions) {
		Map<String, Activity<A>> activityByName = new HashMap<String,Activity<A>>();
		for(Activity<A> activity: activityDefinitions.getActivities()){
			activityByName.put(activity.getName(),activity);
		}
		return activityByName;
	}


	private boolean isUrgent(LTS<S,A> lts, S state, Set<A> controllableActions, Set<S> finalStates){
		for(Pair<A,S> transition: lts.getTransitions(state)){
			if(controllableActions.contains(transition.getFirst())){
				return true;
			}
		}
		return finalStates.contains(state);
	}

	private Set<Activity<A>> getRunningActivities(FluentStateValuation<S> valuation, S state, Map<String, Activity<A>> activitiesByName){
		Set<Activity<A>> currentActivities = new HashSet<Activity<A>>();
		for(Fluent fluent: valuation.getStatesFromFluents().get(state)){
			currentActivities.add(activitiesByName.get(fluent.getName()));
		}
		return currentActivities;
	}

	private void initialize(TimedState<S,A> initial, Set<TimedState<S,A>> states, Set<TimedState<S,A>> finalStates, ActivityDefinitions<A> activityDefinitions) {
		Validate.notNull(states, "States can't be null");
		Validate.notNull(finalStates, "Final states can't be null");
		Validate.notNull(activityDefinitions, "Activity definitions can't be null");
		this.initial = initial;
		this.finalStates = finalStates;
		this.states = states;
		this.activityDefinitions = activityDefinitions;
		this.transitions = new DoubleDictionary<>();
		this.predecessors = new HashMap<>();

	}

	public final Integer getNumberOfTransitions(TimedState<S,A> state){
		Integer numberOfTransitions = 0;
		for(TimedState<S,A> successor: transitions.getRelatedElements(state)){
			numberOfTransitions+= transitions.get(state,successor).size();
		}
		return numberOfTransitions;
	}


	public void addTransition(TimedState<S,A> source, A label, TimedState<S,A> sink){
		TimedTransition<S,A> trace  = new TimedTransition<>(source, label, sink, this);
		Set<TimedTransition<S,A>> traces;
		if(!transitions.isDefined(source,sink)){
			traces = new HashSet<>();
		}else{
			traces = transitions.get(source,sink);
		}
		traces.add(trace);
		transitions.put(source,sink, traces);
		this.addPredecessor(source,sink);
	}

	private void addPredecessor(TimedState source, TimedState sink){
		Set<TimedState<S,A>> sinkPredecessors;
		if(predecessors.get(sink) != null){
			sinkPredecessors = predecessors.get(sink);
		}else{
			sinkPredecessors = new HashSet<>();
		}
		sinkPredecessors.add(source);
		predecessors.put(sink, sinkPredecessors);
		//TODO: Check if I do need to put the set back or keeps the reference in the case of being the same set.
	}


	public final Set<TimedTransition<S,A>> getTransitions(TimedState<S,A> source, TimedState<S,A> sink){
		return transitions.get(source,sink);
	}

	public final Set<TimedState<S,A>> getSuccessors(TimedState<S,A> state){
		return transitions.getRelatedElements(state);
	}
	public final Set<TimedState<S,A>> getPredecessors(TimedState<S,A> state){
		if(predecessors.containsKey(state)){
			return predecessors.get(state);
		}else{
			return new HashSet<>();
		}
	}

	public final Set<TimedState<S, A>> getStates() {
		return states;
	}

	public final ActivityDefinitions<A> getActivityDefinitions() {
		return activityDefinitions;
	}

	public final TimedState<S,A> getInitial() {
		return initial;
	}

	public final Set<TimedState<S,A>> getFinalStates() {
		return finalStates;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;

		TimedAutomata<?, ?> that = (TimedAutomata<?, ?>) o;

		if (!initial.equals(that.initial)) return false;
		if (!finalStates.equals(that.finalStates)) return false;
		if (!states.equals(that.states)) return false;
		if (!transitions.equals(that.transitions)) return false;
		return activityDefinitions.equals(that.activityDefinitions);
	}

	@Override
	public int hashCode() {
		int result = initial.hashCode();
		result = 31 * result + finalStates.hashCode();
		result = 31 * result + states.hashCode();
		result = 31 * result + transitions.hashCode();
		result = 31 * result + activityDefinitions.hashCode();
		return result;
	}


	@Override
	public String toString() {
		StringBuffer sb = new StringBuffer();
		for(TimedState<S,A> s: states){
			sb.append(s);
			sb.append(":\n");
			for(TimedState<S,A>  d : transitions.getRelatedElements(s)){
				sb.append("    " + d);
				sb.append(": "+ transitions.get(s,d) + "\n");
			}
		}
		return sb.toString();
	}
}
