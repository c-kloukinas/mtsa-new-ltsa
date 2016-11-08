package MTSA2RATSY.adapter;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class ConflictCauseParticipation {
	protected int involvedAutomatonIndex;
	protected String involvedAutomatonName;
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
	
	public String getInvolvedAutomatonName(){ return involvedAutomatonName; }
	
	public long getLocalFromState(){ return localFromState; }
	
	public ConflictCauseParticipation(int involvedAutomatonIndex, String involvedAutomatonName, long localFromState){
		this.involvedAutomatonIndex	= involvedAutomatonIndex;
		this.involvedAutomatonName	= involvedAutomatonName;
		this.localFromState			= localFromState;
		this.participation			= new ArrayList<ConflictCauseTransition>();
	}
	
	public ConflictCauseParticipation(int involvedAutomatonIndex, String involvedAutomatonName, long localFromState
			,ArrayList<ConflictCauseTransition> participation){
		this(involvedAutomatonIndex, involvedAutomatonName, localFromState);
		this.participation			= copyList(participation);
		
	}
	
	@Override
	public String toString() {
		String participationString	= involvedAutomatonName + " blocks from " + String.valueOf(localFromState) + ":";
		boolean firstParticipation	= true;
		for(ConflictCauseTransition transition : participation){
			if(firstParticipation){
				firstParticipation	= false;
			}else{
				participationString	+= ",";
			}
			participationString		+= transition.getAction() + ">" + String.valueOf(transition.getToState());
		}
		return participationString;
	}
}
