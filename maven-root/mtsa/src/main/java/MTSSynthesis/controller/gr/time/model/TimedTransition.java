package MTSSynthesis.controller.gr.time.model;

import org.apache.commons.lang.Validate;

public class TimedTransition<S,A> {
	A label;

	TimedState<S,A> source;
	TimedState<S,A> sink;
	TimedAutomata<S,A> automata;
	public TimedTransition(TimedState<S,A> source, A label, TimedState<S,A> sink , TimedAutomata<S,A> automata){
		Validate.notNull(source);
		Validate.notNull(label);
		Validate.notNull(sink);
		Validate.notNull(automata);
		this.label = label;
		this.source = source;
		this.sink = sink;
		this.automata = automata;
	}
	
	public final A getLabel() {
		return label;
	}

	public final TimedState<S, A> getSource() {
		return source;
	}

	public final TimedState<S, A> getSink() {
		return sink;
	}

	
	@Override
	public String toString() {
		return "[" + source.id + " -- " + label + " -> "+ sink.id + " | condition : ("+ (source.isUrgent() ? " urgent " : "" ) +  (this.isFinishing()? " X_"+  this.getAssociatedActivity().getName() + " ==P_" + this.getAssociatedActivity().getName() : "")+"), reset:" +  (sink.isUrgent()? " 	urgent ":"") + (this.isStarting()? this.getAssociatedActivity().getName():"") + " ]> ";
	}

	public Boolean isFinishing(){
		return automata.getActivityDefinitions().isTerminatingAction(label);
	}

	public Activity<A> getAssociatedActivity(){
		return automata.getActivityDefinitions().getAssociatedActivity(label);
	}

	public Boolean isStarting(){
		return automata.getActivityDefinitions().isIntitiatingAction(label);
	}


	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (o == null || getClass() != o.getClass()) return false;

		TimedTransition<?, ?> that = (TimedTransition<?, ?>) o;

		if (!label.equals(that.label)) return false;
		if (!source.equals(that.source)) return false;
		return sink.equals(that.sink);
	}

	@Override
	public int hashCode() {
		int result = label.hashCode();
		result = 31 * result + source.hashCode();
		result = 31 * result + sink.hashCode();
		return result;
	}
}
