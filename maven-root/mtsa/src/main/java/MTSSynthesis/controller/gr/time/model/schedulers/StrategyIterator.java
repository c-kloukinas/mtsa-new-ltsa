package MTSSynthesis.controller.gr.time.model.schedulers;

import MTSSynthesis.controller.gr.time.model.Choice;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.*;
/**
 * @author ezecastellano
 * This class generates a set of ControllerChoosers that will be applied on the controller to get the different
 * "sub-controllers" of each Controller.
 * All the alternatives are generated at the moment of creating the object.
 * @see StrategyIterator#generate(LTS) for the details about how the LTS's states are explored.
 * @see ControllerChoicesBuilder for details about how choices are made.
 * */
public class StrategyIterator<S,A>{
	private Set<ControllerChooser<S,A>> schedulers;
	private Set<S> finalStates;
	private Set<A> controllableActions;
	private Set<A> uncontrollableActions;
	private Map<S , List<Choice<A>>>  choices;
	private Iterator<ControllerChooser<S,A>> iterator;
	private ControllerChooser<S,A> current;

	public StrategyIterator(LTS<S, A> mts, Set<A> controllableActions, Set<S> finalStates) {
		this.controllableActions = controllableActions;
		this.choices =  new SolutionsChoicesBuilder<S,A>(mts, controllableActions, finalStates).getAllChoices();
		this.uncontrollableActions = new HashSet<A>();
		this.finalStates = finalStates;
		for(A action : mts.getActions()){
			if(!this.controllableActions.contains(action))
				this.uncontrollableActions.add(action);
		}
		this.schedulers = this.generate(mts);
		this.iterator = this.schedulers.iterator();
		this.current = null;
	}

	private  Set<ControllerChooser<S,A>> generate(LTS<S, A> mts){
		return this.generate(mts, mts.getInitialState(), new HashSet<S>());
	}

	private Set<ControllerChooser<S,A>> generate(LTS<S, A> mts, S st, Set<S> visited) {
		Set<ControllerChooser<S, A>> res = new HashSet<ControllerChooser<S,A>>();
		if(!finalStates.contains(st)){
			BinaryRelation<A, S> transitions = mts.getTransitions(st);
			for(Choice<A> c: this.getChoices(st)){
				Map<A, Set<ControllerChooser<S,A>>> Ss =  new HashMap<A, Set<ControllerChooser<S,A>>>();
				for (A l: c.getAvailableLabels()){
					Set<S> succs = transitions.getImage(l);
					for (S succ : succs) {
						//TODO: Avoid revisiting states
						if(!st.equals(succ) && !visited.contains(succ)){
							Set<S> newVisited = new HashSet<S>(visited);
							newVisited.add(succ);
							Set<ControllerChooser<S,A>> scheds = generate(mts, succ, newVisited);
							if(!Ss.containsKey(l))
								Ss.put(l, scheds);
							else 
								Ss.put(l, mergeSchedullers(Ss.get(l),scheds));
						}else{
							Set<ControllerChooser<S, A>> sub_res = new HashSet<>();
							ControllerChooser<S, A> s = new ControllerChooser<S, A>(this.controllableActions);
							s.setChoice(st, new Choice<A>());
							sub_res.add(s);
							Ss.put(l, sub_res);
						}
					}
				}
				Set<ControllerChooser<S,A>> cs = cartesiano(Ss,new HashSet<A>(Ss.keySet()));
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

	private List<Choice<A>> getChoices(S st) {
		return choices.get(st);
	}

	private Set<ControllerChooser<S, A>> cartesiano(Map<A, Set<ControllerChooser<S, A>>> ss, Set<A> ks) {
		if(ks.isEmpty())
			return new HashSet<ControllerChooser<S,A>>();
		A k =  ks.iterator().next();
		ks.remove(k);
		return mergeSchedullers(ss.get(k),cartesiano(ss, new HashSet<A>(ks)));
	}

	private Set<ControllerChooser<S, A>> mergeSchedullers(Set<ControllerChooser<S, A>> k_list, Set<ControllerChooser<S, A>> c_list) {
		if(c_list.isEmpty())
			return k_list;
		else{
			Set<ControllerChooser<S, A>> res = new HashSet<>();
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
		 return iterator.hasNext();
	}
	
	public ControllerChooser<S, A> next(){
		if(this.hasNext()){
			this.current = this.iterator.next();
		}else{
			current = null;
		}
		return current;
	}

	public ControllerChooser<S, A> peek(){
		return current;
	}

	public void reset() {
		this.iterator = this.schedulers.iterator();
		this.current = null;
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
