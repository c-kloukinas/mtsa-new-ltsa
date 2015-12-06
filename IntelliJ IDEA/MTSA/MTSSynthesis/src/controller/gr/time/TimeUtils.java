package controller.gr.time;

import ac.ic.doc.commons.relations.Pair;
import ac.ic.doc.mtstools.model.MTS;
import ac.ic.doc.mtstools.model.MTS.TransitionType;
import controller.game.gr.StrategyState;

public abstract class TimeUtils {
	
	public static boolean isEnding(String action) {
		String actionNoId = removeInicialIds(action);
		return actionNoId.startsWith("e");
	}
	
	public static boolean isStarting(String action) {
		String actionNoId = removeInicialIds(action);
		return actionNoId.startsWith("s");
	}


	public static String getTimeLabel(String action){
		if(isEnding(action))
			return "T" + action.replaceFirst("e", "").replace(".", "");
		else 
			return "T" + action.replaceFirst("s", "").replace(".", "");
	}

	 public static <A,S> boolean isNotTransient(Pair<A, StrategyState<S, Integer>> a, MTS<StrategyState<S, Integer>, A> result){
		 	 for (Pair<A, StrategyState<S, Integer>> pair : result.getTransitions(a.getSecond(), TransitionType.REQUIRED)) {
		 		String action = ((String) pair.getFirst());
				 if(!isEnding(action))
					 return false;
			 }
		 return true;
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

	private static String removeInicialIds(String string) {
		return string.replaceFirst("\\d+.", "");
	}


}
