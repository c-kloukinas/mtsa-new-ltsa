package ltsa.lts;

public class ConflictTransition{
	public Long from;
	public String action;
	public Long to;
	
	public ConflictTransition(Long from, String action, Long to){
		this.from 	= from;
		this.action	= action;
		this.to		= to;
	}
	
	@Override
	public String toString() {
		return from.toString() + ">" + action + ">" + to.toString();
	}
}