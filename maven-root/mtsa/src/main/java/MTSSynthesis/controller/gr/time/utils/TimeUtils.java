package MTSSynthesis.controller.gr.time.utils;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.Set;

public abstract class TimeUtils {

	public static String getTimeLabel(String label){
			return "T" + label;
	}
	
	public static <S> String getLabelFromState(S state){
		if(state instanceof Pair){
			return "ST"+((Pair<?,?>)state).getFirst().toString();
		}
		return "ST"+state.toString();
	}

	public static <A,S> boolean isTransient(S s, LTS<S, A> result, Set<A> controllableActions){
		for (Pair<A, S> pair : result.getTransitions(s)) {
			A transition = pair.getFirst();
			if(controllableActions.contains(transition)){
				return true;
			}
		}
		return false;
	}

	public static <A,S> boolean isFinal(LTS<S, A> result, S s){
		return result.getTransitions(s).isEmpty();
	}
	
	public static String getTimer(String action){
		return getTimeLabel(action).replaceFirst("T", "t");
	}
	
	public static String getTimeFromTimer(String timer){
		return timer.replaceFirst("t","T");
	}
	
	public static String getTimerFromTime(String timer){
		return timer.replaceFirst("T","t");
	}
	
}
