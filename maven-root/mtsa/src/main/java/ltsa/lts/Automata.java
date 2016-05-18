package ltsa.lts;

import java.util.Vector;

/**
 *  This interface presents the common operations
 *  between composed automata & on-the-fly composition
 */
public interface Automata {
	
	//returns the alphabet
	String[] getAlphabet();
	
	//returns the transitions from a particular state
	MyList getTransitions(byte[] state);
	
	//returns name of violated property if ERROR found in getTransitions
	String getViolatedProperty();
	
	//returns shortest trace to  state (vector of Strings)
	Vector getTraceToState(byte[] from, byte[] to);
	
	//returns true if  END state
	boolean END(byte[] state);
	
	//returns true if Accepting state
	boolean isAccepting(byte[] state);
	
	//return the number of the START state
	byte[] START();
	
	//set the Stack Checker for partial order reduction
	void setStackChecker(StackCheck s);
	
	//returns true if partial order reduction
	boolean isPartialOrder();
	
	//diable partial order 
	void disablePartialOrder();
	
	//enable partial order 
	void enablePartialOrder();
		
}