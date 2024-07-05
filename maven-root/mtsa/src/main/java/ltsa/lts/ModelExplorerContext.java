package ltsa.lts;

import java.util.BitSet;
import java.util.HashMap;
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
	public HashMap<Integer, String[]> statesToComponentsSubmachines = new HashMap<>();
	// plant state numbers to component state numbers
	public HashMap<Integer, int[]> statesToComponentStates = new HashMap<>();
	public void addStateToComponentSubmachines(int state, int[] componentStates, CompactState[] components) {
		// the last index of componentStates is the action number so we don't want to include it
		componentStates = java.util.Arrays.copyOf(componentStates, componentStates.length - 1);

		if (components.length == 1 && components[0].statesToComponentStates != null) {
			// this is already a composition, the information of statesToComponentStates is already there
			return;
		}
		if(components.length>0 && components[0].name.equals(" ")){
			// this is composition with fluents from ltsa.control.util.ControllerUtils.embedFluents
			// TODO here is where we need to add the goal hints?
			return;
		}

		if (!statesToComponentStates.containsKey(state)){
			statesToComponentStates.put(state, componentStates);

			String[] submachineNames = new String[components.length];
			for (int i = 0; i < componentStates.length; i++) {
				CompactState component = components[i];
				if(component.getStateToSubmachine() != null) {
					submachineNames[i] = component.getStateToSubmachine().get(componentStates[i]);
				} else if (component.statesToComponentsSubmachines != null) {
					// this is a composition
					String[] submachines = component.statesToComponentsSubmachines.get(componentStates[i]);
					// TODO resolver para cuando es una composicion de mas de 2 maquinas
					if (submachines != null) {
						submachineNames[i] = submachines[0];
					}
				}
				else {
//					System.err.println("WARNING: stateToSubmachine for component " + component.name + " is null.");
				}
			}
			statesToComponentsSubmachines.put(state, submachineNames);
		}
	}

	public String[] legalityActions;
}
