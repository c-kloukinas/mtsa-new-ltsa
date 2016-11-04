package MTSA2RATSY.adapter;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class ConflictCauseParticipation {
	protected int involvedAutomatonIndex;
	protected long localFromState;
	protected List<ConflictCauseTransition> participation;
	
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
	
	
	public List<ConflictCauseTransition> getParticipationTransitions(){ return copyList(participation);}
	public boolean containsParticipationTransition(ConflictCauseTransition transition){ return participation.contains(transition);}
	public boolean addParticipationTransition(ConflictCauseTransition transition){ return listAdd(participation, transition);}
	public boolean removeParticipationTransition(ConflictCauseTransition transition){ return listRemove(participation, transition);}	
		
	
	public int getInvolvedAutomatonIndex(){ return involvedAutomatonIndex; }
	
	public long getLocalFromState(){ return localFromState; }
	
	public ConflictCauseParticipation(int involvedAutomatonIndex, long localFromState){
		this.involvedAutomatonIndex	= involvedAutomatonIndex;
		this.localFromState			= localFromState;
		this.participation			= new ArrayList<ConflictCauseTransition>();
	}
	
	public ConflictCauseParticipation(int involvedAutomatonIndex, long localFromState
			,ArrayList<ConflictCauseTransition> participation){
		this(involvedAutomatonIndex, localFromState);
		this.participation			= copyList(participation);
		
	}
}
