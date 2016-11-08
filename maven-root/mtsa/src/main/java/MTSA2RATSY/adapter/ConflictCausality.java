package MTSA2RATSY.adapter;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

public class ConflictCausality {
	protected ConflictCause	cause;
	protected List<ConflictCauseParticipation> participations;
	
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
	
	
	public List<ConflictCauseParticipation> getParticipations(){ return copyList(participations);}
	public boolean containsParticipation(ConflictCauseParticipation participation){ return participations.contains(participation);}
	public boolean addParticipation(ConflictCauseParticipation participation){ return listAdd(participations, participation);}
	public boolean removeParticipation(ConflictCauseParticipation participation){ return listRemove(participations, participation);}	
	
	
	public ConflictCausality(ConflictCause cause){
		this.cause						= cause;
		this.participations				= new ArrayList<ConflictCauseParticipation>();
	}
	
	public ConflictCausality(ConflictCause cause, List<ConflictCauseParticipation> participations){
		this(cause);
		
		this.participations				= copyList(participations);
	}
	
	@Override
	public String toString() {
		String causalityString			= "";//cause.toString() + "\n";
		boolean firstParticipation		= true;
		for(ConflictCauseParticipation participation : participations){
			if(firstParticipation){
				firstParticipation		= false;
			}else{
				causalityString			+= "\n";
			}
			causalityString				+= participation.toString();
		}
		return causalityString;
	}
}
