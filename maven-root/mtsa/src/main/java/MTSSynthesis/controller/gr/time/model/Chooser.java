package MTSSynthesis.controller.gr.time.model;

import MTSSynthesis.controller.gr.time.GenericChooser;
import MTSSynthesis.controller.gr.time.StrategyIterator;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public abstract class Chooser<S,A> extends GenericChooser<S,A,S> {
	
	StrategyIterator<S,A> iterator;
//	Map<S, Choice<A>> choices;

	public Chooser(StrategyIterator<S, A> strategyIterator){
		super();
		this.iterator = strategyIterator;
	}

	@Override
	protected S getKey(S s) {
		return s;
	}

//	public Choice<A> getChoice(S s){
//		return this.choices.get(s);
//	}
//
//	public boolean isDefined(S s){
//		return this.choices.keySet().contains(s) && this.choices.get(s)!=null;
//	}
//
//	public Set<S> getStates(){
//		return this.choices.keySet();
//	}
	
	protected Set<A> getControllableActions(){
		return this.iterator.getControllableActions();
	}

}
