package MTSA2RATSY.adapter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Set;

import MTSA2RATSY.model.formula.Formula;

public class ConflictCause {
	protected Long fromState;
	protected List<ConflictCauseTransition> outgoingTransitions;
	protected ConflictCauseType type;
	
	public Long getFromState(){ return fromState; }
	public List<ConflictCauseTransition> getOutgoingTransitions(){ return outgoingTransitions; }
	public ConflictCauseType getType(){ return type; }

	protected <A> List<A> copyList(List<A> originalSet){
		List<A> newList	= new LinkedList<A>();
		
		for(A a : originalSet){
			newList.add(a);
		}
		
		return newList;
	}
	
	protected <A> boolean listRemove(List<A> originalList, A element){
		if(!originalList.contains(element))
			return false;
		originalList.remove(element);
		return true;
	}
	
	protected <A> boolean listAdd(List<A> originalList, A element){
		if(originalList.contains(element))
			return false;
		originalList.add(element);
		return true;
	}
	
	public List<ConflictCauseTransition> getOutgoingTransitionsCopy(){ return copyList(outgoingTransitions);}
	public boolean containsOutgoingTransition(ConflictCauseTransition transition){ return outgoingTransitions.contains(transition);}
	public boolean addOutgoingTransition(ConflictCauseTransition transition){ return listAdd(outgoingTransitions, transition);}
	public boolean removeOutgoingTransition(ConflictCauseTransition transition){ return listRemove(outgoingTransitions, transition);}	

	public ConflictCause(Long fromState, ConflictCauseType type){
		this.fromState				= fromState;
		this.outgoingTransitions	= new ArrayList<ConflictCauseTransition>();
		this.type					= type;
	}
	
	public ConflictCause(Long fromState, ConflictCauseType type, List<ConflictCauseTransition> outgoingTransitions){
		this(fromState, type);
		this.outgoingTransitions	= copyList(outgoingTransitions);
	}	
	
	@Override
	public String toString() {
		String typeString			= "Type:";
		switch(this.type){
			case DEADLOCK_INDUCING: typeString += "deadlock inducing"; break;
			case CONTROLLABLE_EXIT_BLOCKING: typeString += "Ccontrollable exit blocking"; break;
			default : typeString += "undefined"; break;
		}
		
		String transitionsString	= "[";
		
		boolean firstTransition		= true;
		for(ConflictCauseTransition transition : outgoingTransitions){
			if(firstTransition){
				firstTransition		= false;
			}else{
				transitionsString	+= ",";
			}
			transitionsString 		+= transition.toString();
		}
		transitionsString			+= "]";
		return typeString + " | " + fromState.toString() + transitionsString;
	}
}
