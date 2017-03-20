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

	@Override
	public boolean equals(Object o) {
	    if (o == this) {
	        return true;
	    }

	    if (!(o instanceof ConflictTransition)) {
	        return false;
	    }
	     
	    // typecast o to Complex so that we can compare data members 
	    ConflictTransition t = (ConflictTransition) o;
	     
	    return t.toString().equals(this.toString());
	}
	
}