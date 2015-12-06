package controller.gr.time;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import ac.ic.doc.commons.relations.BinaryRelation;
import ac.ic.doc.commons.relations.Pair;
import ac.ic.doc.mtstools.model.MTS;
import ac.ic.doc.mtstools.model.MTS.TransitionType;
import controller.game.gr.StrategyState;
import controller.game.model.Guarantee;
import controller.model.gr.GRControllerGoal;

public class SchedulerIterator<S,A>{
	

	Map<StrategyState<S,Integer>, Set<A>> controllable;
	Map<StrategyState<S,Integer>, Set<A>> uncontrollable;
	Map<StrategyState<S,Integer>, Set<A>> ends;
	List<Scheduler<S,A>> schedullers;
	Set<A> controllableActions;
	Map<StrategyState<S, Integer> , List<Choice<A>>>  choices;
	int iter;
	
	public SchedulerIterator(MTS<StrategyState<S, Integer>, A> mts, GRControllerGoal<A> goal, Guarantee<S> firstGuarantee) {
		this.controllable = new HashMap<StrategyState<S,Integer>, Set<A>>();
		this.uncontrollable = new HashMap<StrategyState<S,Integer>, Set<A>>();
		this.ends = new HashMap<StrategyState<S,Integer>, Set<A>>();
		iter = 0;
		for(StrategyState<S, Integer> state : mts.getStates()){
			Set<A> controllable = new HashSet<A>();
			Set<A> uncontrollable = new HashSet<A>();
			Set<A> ends = new HashSet<A>();
			for(Pair<A, StrategyState<S, Integer>> transition : mts.getTransitions(state, TransitionType.REQUIRED)){
				A label = transition.getFirst();
				ChoiceType type = getChoiceType(label, goal);
				if(type.equals(ChoiceType.CONTROLLABLE))
					controllable.add(label);
				else if(type.equals(ChoiceType.UNCONTROLLABLE))
					uncontrollable.add(label);
				else if(type.equals(ChoiceType.ENDS))
					ends.add(label);
				else 
					throw new RuntimeException();
			}
			this.controllableActions = goal.getControllableActions();
			this.controllable.put(state,controllable);
			this.uncontrollable.put(state,uncontrollable);
			this.ends.put(state,ends);
		}
		this.choices = getChoices(firstGuarantee);
		this.schedullers = generate(mts,mts.getInitialState());
	}

	private List<Scheduler<S,A>> generate(MTS<StrategyState<S, Integer>, A> mts, StrategyState<S, Integer> st) {
		List<Scheduler<S, A>> res = new ArrayList<Scheduler<S,A>>();
		//TODO: No there are not empty choices states. 
		if(!this.choices.get(st).isEmpty()){
			BinaryRelation<A, StrategyState<S, Integer>> transitions = mts.getTransitions(st, TransitionType.REQUIRED);
			for(Choice<A> c: choices.get(st)){
				Map<A, List<Scheduler<S,A>>> Ss =  new HashMap<A, List<Scheduler<S,A>>>();
				for (A l: c.getAvailableLabels()){
					Set<StrategyState<S, Integer>> succs = transitions.getImage(l);
					for (StrategyState<S, Integer> succ : succs) {
						//TODO: Avoid revisiting states 
						if(!st.equals(succ)){
							List<Scheduler<S,A>> scheds = generate(mts, succ);
							if(!Ss.containsKey(l))
								Ss.put(l, scheds);
							else 
								Ss.put(l, mergeSchedullers(Ss.get(l),scheds));
						}else{
							List<Scheduler<S, A>> sub_res = new ArrayList<Scheduler<S,A>>();
							Scheduler<S, A> s = new Scheduler<S, A>(controllableActions);
							s.setChoice(st, new Choice<A>());
							sub_res.add(s);
							Ss.put(l, sub_res);
						}
					}
				}
				List<Scheduler<S,A>> cs = cartesiano(Ss,new HashSet<A>(Ss.keySet()));
				for (Scheduler<S, A> scheduller : cs) {
					scheduller.setChoice(st, c);
					res.add(scheduller);
				}
			}
			return res;
		}else{
			Scheduler<S, A> s = new Scheduler<S, A>(controllableActions);
			s.setChoice(st, new Choice<A>());
			res.add(s);
		}
		return res;
	}

	private List<Scheduler<S, A>> cartesiano(Map<A, List<Scheduler<S, A>>> ss, Set<A> ks) {
		if(ks.isEmpty())
			return new ArrayList<Scheduler<S,A>>();
		A k =  ks.iterator().next();
		ks.remove(k);
		return mergeSchedullers(ss.get(k),cartesiano(ss, new HashSet<A>(ks)));
	}

	private List<Scheduler<S, A>> mergeSchedullers(List<Scheduler<S, A>> k_list, List<Scheduler<S, A>> c_list) {
		if(c_list.isEmpty())
			return k_list;
		else{
			List<Scheduler<S, A>> res = new ArrayList<Scheduler<S,A>>();
			for (Scheduler<S, A> sl: k_list) {
				for (Scheduler<S, A> sc: c_list) {
					if(compatible(sl,sc))
						res.add(merge(sl,sc));
				}
			}
			return res;
		}
	}

	private boolean compatible(Scheduler<S, A> sl, Scheduler<S, A> sc) {
		for (StrategyState<S,Integer> s1: sl.getStates()) {
			if(sc.isDefined(s1) && sc.getChoice(s1).equals(sl.getChoice(s1))){
				return false;
			}
		}
		return true;
	}

	private Scheduler<S, A> merge(Scheduler<S, A> sl, Scheduler<S, A> sc) {
		Scheduler<S, A> sched = new Scheduler<S,A>(controllableActions);
		for (StrategyState<S, Integer> s : sl.getStates()) {
			sched.setChoice(s, sl.getChoice(s));
		}
		for (StrategyState<S, Integer> s : sc.getStates()) {
			sched.setChoice(s, sl.getChoice(s));
		}
		return sched;
	}

	private Map<StrategyState<S, Integer> , List<Choice<A>>> getChoices(Guarantee<S> firstGuarantee) {
		Map<StrategyState<S, Integer> , List<Choice<A>>>  result = new HashMap<StrategyState<S, Integer> , List<Choice<A>>>();
		for (StrategyState<S, Integer> st : controllable.keySet()) {
			List<Choice<A>> choices = new ArrayList<Choice<A>>();
			if(!firstGuarantee.contains(st.getState())){
				for (A c : controllable.get(st)) {
					Set<A> choice  = new HashSet<A>();
					choice.add(c);
					if(uncontrollable.get(st).isEmpty() && ends.get(st).isEmpty()){
						choices.add(new Choice<A>(choice));
					}else{
						for (A u : uncontrollable.get(st)) {
							Set<A> alternative  = new HashSet<A>();
							alternative.add(u);
							choices.add(new Choice<A>(choice,alternative));
						}
						if(!ends.get(st).isEmpty()){
							choices.add(new Choice<A>(choice,ends.get(st)));
						}
					}
				}
				for (A u : uncontrollable.get(st)) {
					Set<A> choice  = new HashSet<A>();
					choice.add(u);
					choices.add(new Choice<A>(choice));
				}
				if(!ends.get(st).isEmpty()){
					choices.add(new Choice<A>(ends.get(st)));
				}
			}
			result.put(st, choices);
		}
		return result;
	}

	private ChoiceType getChoiceType(A label, GRControllerGoal<A> goal) {
		if(goal.getControllableActions().contains(label)){
			return ChoiceType.CONTROLLABLE;
		}else{
			if(TimeUtils.isEnding(label.toString())){
				///PARA PROBAR RANDOM
				return ChoiceType.ENDS;
			}else{
				return ChoiceType.UNCONTROLLABLE;
			}
		}
	}
	
	public boolean hasNext(){
		 return  iter < this.schedullers.size(); 
	}
	
	public Scheduler<S, A> next(){
		return this.schedullers.get(iter++);
	}

	public void reset() {
		this.iter = 0;
	}
	
}
