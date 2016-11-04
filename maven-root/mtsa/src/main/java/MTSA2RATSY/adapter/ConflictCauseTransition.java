package MTSA2RATSY.adapter;

public class ConflictCauseTransition {
	protected String action;
	protected Long toState;
	
	public String getAction(){ return action; }
	public Long getToState(){ return toState; }
	
	public ConflictCauseTransition(String action, Long toState){
		this.action		= action;
		this.toState	= toState;
	}
	
	@Override
	protected Object clone(){
		return new ConflictCauseTransition(action, toState);
	}
	
	@Override
	public String toString() {
		return action + ">" + toState.toString();
	}
	
}
