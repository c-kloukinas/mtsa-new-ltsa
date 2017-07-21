package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.gr.time.model.Choice;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.*;

public class StrategyIterator<S,A>{
	protected List<ControllerChooser<S,A>> schedulers;
	protected Set<S> finalStates;
	protected Set<A> controllableActions;
	protected Set<A> uncontrollableActions;
	protected Map<S , List<Choice<A>>>  choices;
	int iter;
	
	public int getIter() {
		return iter;
	}

	public StrategyIterator(LTS<S, A> mts, Set<A> controllableActions, Set<S> finalStates) {
		iter = 0;
		this.controllableActions = controllableActions;
		this.choices =  new ControllerChoicesBuilder<S,A>(mts, controllableActions, finalStates).getAllChoices();
		this.uncontrollableActions = new HashSet<A>();
		this.finalStates = finalStates;
		for(A action : mts.getActions()){
			if(!this.controllableActions.contains(action))
				this.uncontrollableActions.add(action);
		}
		this.schedulers = this.generate(mts);	}


	protected  List<ControllerChooser<S,A>> generate(LTS<S, A> mts){
		return this.generate(mts, mts.getInitialState(), new HashSet<S>());
	}
	
	protected List<ControllerChooser<S,A>> generate(LTS<S, A> mts, S st, Set<S> visited) {
		List<ControllerChooser<S, A>> res = new ArrayList<ControllerChooser<S,A>>();
		if(!finalStates.contains(st)){
			BinaryRelation<A, S> transitions = mts.getTransitions(st);
			for(Choice<A> c: this.getChoices(st)){
				Map<A, List<ControllerChooser<S,A>>> Ss =  new HashMap<A, List<ControllerChooser<S,A>>>();
				for (A l: c.getAvailableLabels()){
					Set<S> succs = transitions.getImage(l);
					for (S succ : succs) {
						//TODO: Avoid revisiting states
						if(!st.equals(succ) && !visited.contains(succ)){
							Set<S> newVisited = new HashSet<S>(visited);
							newVisited.add(succ);
							List<ControllerChooser<S,A>> scheds = generate(mts, succ, newVisited);
							if(!Ss.containsKey(l))
								Ss.put(l, scheds);
							else 
								Ss.put(l, mergeSchedullers(Ss.get(l),scheds));
						}else{
							List<ControllerChooser<S, A>> sub_res = new ArrayList<ControllerChooser<S,A>>();
							ControllerChooser<S, A> s = new ControllerChooser<S, A>(this.controllableActions);
							s.setChoice(st, new Choice<A>());
							sub_res.add(s);
							Ss.put(l, sub_res);
						}
					}
				}
				List<ControllerChooser<S,A>> cs = cartesiano(Ss,new HashSet<A>(Ss.keySet()));
				for (ControllerChooser<S, A> scheduler : cs) {
					scheduler.setChoice(st, c);
					res.add(scheduler);
				}
			}
			return res;
		}else{
			ControllerChooser<S, A> s = new ControllerChooser<S, A>(this.controllableActions);
			s.setChoice(st, new Choice<A>());
			res.add(s);
		}
		return res;
	}

	protected List<Choice<A>> getChoices(S st) {
		return choices.get(st);
	}

	private List<ControllerChooser<S, A>> cartesiano(Map<A, List<ControllerChooser<S, A>>> ss, Set<A> ks) {
		if(ks.isEmpty())
			return new ArrayList<ControllerChooser<S,A>>();
		A k =  ks.iterator().next();
		ks.remove(k);
		return mergeSchedullers(ss.get(k),cartesiano(ss, new HashSet<A>(ks)));
	}

	private List<ControllerChooser<S, A>> mergeSchedullers(List<ControllerChooser<S, A>> k_list, List<ControllerChooser<S, A>> c_list) {
		if(c_list.isEmpty())
			return k_list;
		else{
			List<ControllerChooser<S, A>> res = new ArrayList<ControllerChooser<S,A>>();
			for (ControllerChooser<S, A> sl: k_list) {
				for (ControllerChooser<S, A> sc: c_list) {
					if(compatible(sl,sc))
						res.add(merge(sl,sc));
				}
			}
			return res;
		}
	}

	protected boolean compatible(ControllerChooser<S, A> sl, ControllerChooser<S, A> sc) {
		for (S s1: sl.getStates()) {
			if(sc.isDefined(s1) && !sc.getChoice(s1).equals(sl.getChoice(s1))){
				return false;
			}
		}
		return true;
	}

	private ControllerChooser<S, A> merge(ControllerChooser<S, A> sl, ControllerChooser<S, A> sc) {
		ControllerChooser<S, A> sched = new ControllerChooser<S,A>(this.controllableActions);
		for (S s : sl.getStates()) {
			sched.setChoice(s, sl.getChoice(s));
		}
		for (S s : sc.getStates()) {
			sched.setChoice(s, sc.getChoice(s));
		}
		return sched;
	}

	public boolean hasNext(){
		 return  iter < this.schedulers.size(); 
	}
	
	public ControllerChooser<S, A> next(){
		return this.schedulers.get(iter++);
	}
	
	public ControllerChooser<S, A> peek(){
		return this.schedulers.get(iter);
	}

	public void reset() {
		this.iter = 0;
	}
	
	public Integer getSize(){
		if(schedulers!=null){
			return schedulers.size();
		}else{
			return 0;
		}
	}

	public Set<A> getUncontrollableActions() {
		return uncontrollableActions;
	}

	public Set<A> getControllableActions() {
		return controllableActions;
	}
}
