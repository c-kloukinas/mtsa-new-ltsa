package ltsa.lts;

import java.util.BitSet;
import java.util.Map;

public class ModelExplorerContext {
	public int Nmach;											// number of machines to be composed
	public boolean canTerminate;								// alpha(nonTerm) subset alpha(term)
	public CompactState[] sm;									// array of state machines to be composed
	public PartialOrder partial;
	public int asteriskEvent = -1; 								// number of asterisk event
	public int[] actionCount;									// number of machines which share this action;
	public BitSet highAction = null;							// actions with high priority
	public int acceptEvent = -1;								// number of acceptance label @NAME
	public BitSet visible;										// BitSet of visible actions
	public int endSequence = LTSConstants.NO_SEQUENCE_FOUND;
	public int stateCount = 0;									// number of states analysed
	public MyList compTrans;									// list of transitions
	public boolean[] violated;									// true if this property already violated
	public String[] actionName;

	// information for ROLES feature for ML //TODO refactor
	// here component refers to the Plant's submachines and
	// submachines refers to the Process' names on the specification for each machine
	// ex. Philosopher = IDLE, ... (IDLE would be a "submachine" and the Philosopher one of the Plant's components)
	public Map<Integer, String[]> statesToComponentsSubmachines = new java.util.HashMap<>();
	// plant state numbers to component state numbers
	public Map<Integer, int[]> statesToComponentStates = new java.util.HashMap<>();
	public void addStateToComponentSubmachines(int state, int[] componentStates, CompactState[] components) {
		// the last index of componentStates is the action number so we don't want to include it
		componentStates = java.util.Arrays.copyOf(componentStates, componentStates.length - 1);
		if (!statesToComponentStates.containsKey(state)){
			statesToComponentStates.put(state, componentStates);

			String[] submachineNames = new String[components.length];
			for (int i = 0; i < componentStates.length; i++) {
				CompactState component = components[i];
				submachineNames[i] = component.stateToSubmachine.get(componentStates[i]);
			}
			statesToComponentsSubmachines.put(state, submachineNames);
		}
	}

	public String[] legalityActions;
}
