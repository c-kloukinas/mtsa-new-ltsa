package MTSSynthesis.controller.gr.time.model;

import org.apache.commons.lang.Validate;
import java.util.Set;

public class TimedState<S,A> {
	
	Boolean urgent;
	S id;
	Set<Activity<A>> runningActivities;
	TimedAutomata<S,A> automata;

	public TimedState(S id, Boolean urgent, Set<Activity<A>> runningActivities, TimedAutomata<S,A> automata) {
		Validate.notNull(id, "Id can't be null.");
		Validate.notNull(urgent,  "Urgent can't be null.");
		Validate.notNull(runningActivities, "Running Activities can't be null." );
		Validate.notNull(automata, "The automaton can't be null." );
		this.id = id;
		this.urgent = urgent;
		this.runningActivities = runningActivities;
		this.automata = automata;
	}

	public boolean isUrgent(){
		return urgent;
	}

	public boolean hasRunningActivities(){
		return !this.runningActivities.isEmpty();
	}

	public final Set<Activity<A>> getRunningActivities(){
		return this.runningActivities;
	}

	public boolean isFinal(){
		return this.automata.getFinalStates().contains(this);
	}

	public final S getId() {
		return id;
	}

	@Override
	public String toString() {
		StringBuffer sb = new StringBuffer();
		sb.append("[Id: ");
		sb.append(this.id);
		sb.append(", Urgent:(" );
		sb.append(this.urgent?"Yes" : "No");
		sb.append("),");
		sb.append("Running Activities:{");
		for (Activity<A> activity : runningActivities) {
			sb.append(activity.toString() + ", ");
		}
		sb.append("}]");
		return sb.toString();
	}

	@Override
	public int hashCode() {
		int result = urgent.hashCode();
		result = 31 * result + id.hashCode();
		result = 31 * result + runningActivities.hashCode();
		return result;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;

		TimedState<?, ?> that = (TimedState<?, ?>) o;

		if (!urgent.equals(that.urgent)) return false;
		if (!id.equals(that.id)) return false;
		return runningActivities.equals(that.runningActivities);
	}
}
