package controller.gr.time;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import ac.ic.doc.commons.relations.BinaryRelation;
import ac.ic.doc.mtstools.model.MTS;
import ac.ic.doc.mtstools.model.MTS.TransitionType;
import ac.ic.doc.mtstools.model.impl.MTSImpl;
import controller.game.gr.StrategyState;

public class Scheduler<S,A> {
	
	Set<A> controllable;
	Map<StrategyState<S,Integer>, Choice<A>> choices;

	public Scheduler(Set<A> controllable){
		this.controllable = controllable;
		this.choices = new HashMap<StrategyState<S,Integer>, Choice<A>>();
	}
	
	public void setChoice(StrategyState<S,Integer> s,Choice<A> c){
		this.choices.put(s, c);
	}
	
	public Choice<A> getChoice(StrategyState<S, Integer> s){
		return this.choices.get(s);
	}
	
	public boolean isDefined(StrategyState<S,Integer> s){
		return this.choices.keySet().contains(s);
	}
	
	public Set<StrategyState<S, Integer>> getStates(){
		return this.choices.keySet();
	}

	public MTS<StrategyState<S, Integer>, A> applyTo(MTS<StrategyState<S, Integer>, A> mts){
		MTS<StrategyState<S, Integer>, A> result = new MTSImpl<StrategyState<S,Integer>, A>(mts.getInitialState());
		result.addStates(mts.getStates());
		result.addActions(mts.getActions());
		for (StrategyState<S, Integer> s : result.getStates()) {
			applyToState(s,mts,result);
		}
		return result;
	}
	
	
	private void applyToState(StrategyState<S, Integer> s, MTS<StrategyState<S, Integer>, A> mts,	MTS<StrategyState<S, Integer>, A> result) {
		BinaryRelation<A, StrategyState<S,Integer>> transitions = mts.getTransitions(s, TransitionType.REQUIRED);
		//TODO: If it's not defined means it's not reachable for this scheduller?.NO! It should be defined! I need to think about this again.  
		if(this.choices.containsKey(s)){
			Choice<A> c = this.choices.get(s);
			//If has alternative implies the choice is controllable. 
			if(!c.hasAlternative()){
				for(A label : c.getChoice()){
					addTransitions(s, result, transitions, label);
				}
			}
			else{
				//Controllable action may not be in the available actions
				for(A label : c.getChoice()){
					if(transitions.getImage(label).isEmpty()){
						boolean choosed = false;
						//Try to choose another controllable action.
						for(A k : this.controllable){
							if(!transitions.getImage(k).isEmpty()){
								addTransitions(s, result, transitions, k);
								choosed = true;
								break;
							}
						}
						//There is no controllable action available.
						if(!choosed){
							if(c.hasAlternative()){
								for(A alt : c.getAlternative()){
									addTransitions(s, result, transitions, alt);
								}
							}else{
								throw new RuntimeException("There is no action available after applying the scheduller.");
							}
						}
					}else{//The same controllable transition is available.
						addTransitions(s, result, transitions, label);
					}
				}
			}
		}else{
			System.out.println("Gerva es malo");
		}
		
	}

	private void addTransitions(StrategyState<S, Integer> s, MTS<StrategyState<S, Integer>, A> result, BinaryRelation<A, StrategyState<S, Integer>> transitions, A label) {
		for(StrategyState<S,Integer> to: transitions.getImage(label)){
			result.addTransition(s, label, to ,TransitionType.REQUIRED);
		}
	}

}
