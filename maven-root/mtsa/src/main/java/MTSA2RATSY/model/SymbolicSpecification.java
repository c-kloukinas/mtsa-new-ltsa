package MTSA2RATSY.model;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import MTSA2RATSY.model.formula.EnablingFormula;
import MTSA2RATSY.model.formula.Formula;
import MTSA2RATSY.model.formula.TransitionFormula;
import MTSA2RATSY.model.signal.Signal;
import ltsa.lts.Transition;

public class SymbolicSpecification implements IRATSYSpecification {

	
	protected List<Signal> environmentSignals;
	protected List<Signal> systemSignals;
	
	protected List<Formula> environmentInitialFormulas;
	protected List<Formula> systemInitialFormulas;	
	
	protected List<Formula> environmentSafetyFormulas;
	protected List<Formula> systemSafetyFormulas;
	
	protected List<EnablingFormula> environmentEnablingFormulas;
	protected List<EnablingFormula> systemEnablingFormulas;
	
	protected List<TransitionFormula> systemTransitionFormulas;
	
	protected List<Formula> environmentLivenessFormulas;
	protected List<Formula> systemLivenessFormulas;	
	
	protected List<String> controllableBlocks;
	protected List<String> nonDeadlockStates;
	protected List<String> statesToTransMap;
	
	protected List<MTSAAction> actions;
	
	protected List<String> transitionLists;
	protected List<String> stateLists;
	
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
	
	protected int getTransitionsOffset(){
		return environmentInitialFormulas.size() + systemInitialFormulas.size();
	}

	protected int getSystemEnablingOffset(){
		return getTransitionsOffset() + systemTransitionFormulas.size();
	}
	
	protected int getEnvironmentEnablingOffset(){
		return getSystemEnablingOffset() + systemEnablingFormulas.size();
	}		
	
	public List<Signal> getEnvironmentSignalsCopy(){ return copyList(environmentSignals);}
	public boolean containsEnvironmentSignal(Signal signal){ if(signal.getType().isControllable())return false; return environmentSignals.contains(signal);}
	public boolean addEnvironmentSignal(Signal signal){ if(signal.getType().isControllable())return false; return listAdd(environmentSignals, signal);}
	public boolean removeEnvironmentSignal(Signal signal){ if(signal.getType().isControllable())return false; return listRemove(environmentSignals, signal);}

	public List<Formula> getEnvironmentInitialFormulasCopy(){ return copyList(environmentInitialFormulas);}
	public boolean containsEnvironmentInitialFormula(Formula formula){ if(formula.getType().isControllable())return false; return environmentInitialFormulas.contains(formula);}
	public boolean addEnvironmentInitialFormula(Formula formula){ if(formula.getType().isControllable())return false; return listAdd(environmentInitialFormulas, formula);}
	public boolean removeEnvironmentInitialFormula(Formula formula){ if(formula.getType().isControllable())return false; return listRemove(environmentInitialFormulas, formula);}

	public List<Formula> getEnvironmentSafetyFormulasCopy(){ return copyList(environmentSafetyFormulas);}
	public boolean containsEnvironmentSafetyFormula(Formula formula){ if(formula.getType().isControllable())return false; return environmentSafetyFormulas.contains(formula);}
	public boolean addEnvironmentSafetyFormula(Formula formula){ if(formula.getType().isControllable())return false; return listAdd(environmentSafetyFormulas, formula);}
	public boolean removeEnvironmentSafetyFormula(Formula formula){ if(formula.getType().isControllable())return false; return listRemove(environmentSafetyFormulas, formula);}

	public List<EnablingFormula> getEnvironmentEnablingFormulasCopy(){ return copyList(environmentEnablingFormulas);}
	public boolean containsEnvironmentEnablingFormula(EnablingFormula formula){ if(formula.getType().isControllable())return false; return environmentEnablingFormulas.contains(formula);}
	public boolean addEnvironmentEnablingFormula(EnablingFormula formula){ if(formula.getType().isControllable())return false; return listAdd(environmentEnablingFormulas, formula);}
	public boolean removeEnvironmentEnablingFormula(EnablingFormula formula){ if(formula.getType().isControllable())return false; return listRemove(environmentEnablingFormulas, formula);}	
	
	public List<Formula> getEnvironmentLivenessFormulasCopy(){ return copyList(environmentLivenessFormulas);}
	public boolean containsEnvironmentLivenessFormula(Formula formula){ if(formula.getType().isControllable())return false; return environmentLivenessFormulas.contains(formula);}
	public boolean addEnvironmentLivenessFormula(Formula formula){ if(formula.getType().isControllable())return false; return listAdd(environmentLivenessFormulas, formula);}
	public boolean removeEnvironmentLivenessFormula(Formula formula){ if(formula.getType().isControllable())return false; return listRemove(environmentLivenessFormulas, formula);}

	public List<Signal> getSystemSignalsCopy(){ return copyList(systemSignals);}
	public boolean containsSystemSignal(Signal signal){ if(!signal.getType().isControllable())return false; return systemSignals.contains(signal);}
	public boolean addSystemSignal(Signal signal){ if(!signal.getType().isControllable())return false; return listAdd(systemSignals, signal);}
	public boolean removeSystemSignal(Signal signal){ if(!signal.getType().isControllable())return false; return listRemove(systemSignals, signal);}

	public List<Formula> getSystemInitialFormulasCopy(){ return copyList(systemInitialFormulas);}
	public boolean containsSystemInitialFormula(Formula formula){ if(!formula.getType().isControllable())return false; return systemInitialFormulas.contains(formula);}
	public boolean addSystemInitialFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listAdd(systemInitialFormulas, formula);}
	public boolean removeSystemInitialFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listRemove(systemInitialFormulas, formula);}

	public List<Formula> getSystemSafetyFormulasCopy(){ return copyList(systemSafetyFormulas);}
	public boolean containsSystemSafetyFormula(Formula formula){ if(!formula.getType().isControllable())return false; return systemSafetyFormulas.contains(formula);}
	public boolean addSystemSafetyFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listAdd(systemSafetyFormulas, formula);}
	public boolean removeSystemSafetyFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listRemove(systemSafetyFormulas, formula);}

	public List<EnablingFormula> getSystemEnablingFormulasCopy(){ return copyList(systemEnablingFormulas);}
	public boolean containsSystemEnablingFormula(EnablingFormula formula){ if(!formula.getType().isControllable())return false; return systemEnablingFormulas.contains(formula);}
	public boolean addSystemEnablingFormula(EnablingFormula formula){ if(!formula.getType().isControllable())return false; return listAdd(systemEnablingFormulas, formula);}
	public boolean removeSystemEnablingFormula(EnablingFormula formula){ if(!formula.getType().isControllable())return false; return listRemove(systemEnablingFormulas, formula);}	
	
	public List<TransitionFormula> getSystemTransitionFormulasCopy(){ return copyList(systemTransitionFormulas);}
	public boolean containsSystemTransitionFormula(TransitionFormula formula){ if(!formula.getType().isControllable())return false; return systemTransitionFormulas.contains(formula);}
	public boolean addSystemTransitionFormula(TransitionFormula formula){ if(!formula.getType().isControllable())return false; return listAdd(systemTransitionFormulas, formula);}
	public boolean removeSystemTransitionFormula(TransitionFormula formula){ if(!formula.getType().isControllable())return false; return listRemove(systemTransitionFormulas, formula);}	
	
	public List<Formula> getSystemLivenessFormulasCopy(){ return copyList(systemLivenessFormulas);}
	public boolean containsSystemLivenessFormula(Formula formula){ if(!formula.getType().isControllable())return false; return systemLivenessFormulas.contains(formula);}
	public boolean addSystemLivenessFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listAdd(systemLivenessFormulas, formula);}
	public boolean removeSystemLivenessFormula(Formula formula){ if(!formula.getType().isControllable())return false; return listRemove(systemLivenessFormulas, formula);}
	
	public List<String> getControllableBlocksCopy(){ return copyList(controllableBlocks);}
	public boolean containsControllableBlock(String block){ return controllableBlocks.contains(block);}
	public boolean addControllableBlock(String block){ return listAdd(controllableBlocks, block);}
	public boolean removeControllableBlock(String block){ return listRemove(controllableBlocks, block);}	

	public List<String> getNonDeadlockStatesCopy(){ return copyList(nonDeadlockStates);}
	public boolean containsNonDeadlockStates(String states){ return nonDeadlockStates.contains(states);}
	public boolean addNonDeadlockStates(String states){ return listAdd(nonDeadlockStates, states);}
	public boolean removeNonDeadlockStates(String states){ return listRemove(nonDeadlockStates, states);}		
	
	public List<String> getStatesToTransMapCopy(){ return copyList(statesToTransMap);}
	public boolean containsStatesToTransMap(String maps){ return statesToTransMap.contains(maps);}
	public boolean addStatesToTransMap(String maps){ return listAdd(statesToTransMap, maps);}
	public boolean removeStatesToTransMap(String maps){ return listRemove(statesToTransMap, maps);}
	
	public List<MTSAAction> getActionsCopy(){ return copyList(actions);}
	public boolean containsAction(MTSAAction action){ return actions.contains(action);}
	public boolean addAction(MTSAAction action){ return listAdd(actions, action);}
	public boolean removeAction(MTSAAction action){ return listRemove(actions, action);}	
	
	public List<String> getTransitionsListCopy(){ return copyList(transitionLists);}
	public boolean containsTransitionList(String transitionList){ return transitionLists.contains(transitionList);}
	public boolean addTransitionList(String transitionList){ return listAdd(transitionLists, transitionList);}
	public boolean removeTransitionList(String transitionList){ return listRemove(transitionLists, transitionList);}	

	public List<String> getStatesListCopy(){ return copyList(stateLists);}
	public boolean containsStatesList(String statesList){ return stateLists.contains(statesList);}
	public boolean addStatesList(String statesList){ return listAdd(stateLists, statesList);}
	public boolean removeStatesList(String statesList){ return listRemove(stateLists, statesList);}		
	
	public SymbolicSpecification() {
		environmentSignals		= new LinkedList<Signal>();
		systemSignals			= new LinkedList<Signal>();
		
		environmentInitialFormulas	= new LinkedList<Formula>();
		systemInitialFormulas		= new LinkedList<Formula>();
		environmentSafetyFormulas	= new LinkedList<Formula>();
		systemSafetyFormulas		= new LinkedList<Formula>();
		
		environmentEnablingFormulas	= new LinkedList<EnablingFormula>();
		systemEnablingFormulas		= new LinkedList<EnablingFormula>();
		systemTransitionFormulas	= new LinkedList<TransitionFormula>();
		
		environmentLivenessFormulas	= new LinkedList<Formula>();
		systemLivenessFormulas		= new LinkedList<Formula>();
		
		controllableBlocks			= new LinkedList<String>();
		nonDeadlockStates			= new LinkedList<String>();
		statesToTransMap			= new LinkedList<String>();
		
		actions						= new LinkedList<MTSAAction>();
		transitionLists				= new LinkedList<String>();
		stateLists					= new LinkedList<String>();
	}
	
	@Override
	public String getDescription() {
		String content	= "[signals]\n";
		
		for(Signal signal : environmentSignals){
			content += signal.getDescription() + "\n";
		}

		for(Signal signal : systemSignals){
			content += signal.getDescription() + "\n";
		}		
		
		content +="[requirements]\n";
		content +="[initial]\n";
		for(Formula formula : environmentInitialFormulas){
			content += formula.getDescription() + "\n";
		}
		for(Formula formula : systemInitialFormulas){
			content += formula.getDescription() + "\n";
		}
		content +="[safety]\n";			
		for(Formula formula : environmentSafetyFormulas){
			content += formula.getDescription() + "\n";
		}
		for(Formula formula : systemSafetyFormulas){
			content += formula.getDescription() + "\n";
		}
		content +="[enabling]\n";			
		for(Formula formula : environmentEnablingFormulas){
			content += formula.getDescription() + "\n";
		}
		for(Formula formula : systemEnablingFormulas){
			content += formula.getDescription() + "\n";
		}		
		content +="[transition]\n";			
		for(TransitionFormula formula : systemTransitionFormulas){
			content += formula.getDescription() + "\n";
		}		
		content +="[liveness]\n";		
		for(Formula formula : environmentLivenessFormulas){
			content += formula.getDescription() + "\n";
		}
		for(Formula formula : systemLivenessFormulas){
			content += formula.getDescription() + "\n";
		}	
		
		content +="[actions]\n";
		boolean firstAction = true;
		for(MTSAAction action : actions){
			if(firstAction){
				firstAction = false;
			}else{
				content += ";";
			}
				
			content += action.getName() + ":" + (action.isControllable() ? "C" : "U");
		}		
		content += "\n";

		content +="[states]\n";		
		for(String stateList : stateLists){
			content += stateList + "\n";
		}
		
		content +="[transitions]\n";		
		for(String transitionList : transitionLists){
			content += transitionList + "\n";
		}
		
		
		
		content +="[controllable blocks]\n";		
		for(String block : controllableBlocks){
			content += block + "\n";
		}
		
		content +="[non deadlock states]\n";		
		for(String states : nonDeadlockStates){
			content += states + "\n";
		}
		
		content +="[states to trans maps]\n";		
		for(String map : statesToTransMap){
			content += map + "\n";
		}
		
		/*
		content +="[trans to states maps]\n";		
		for(String map : transToStatesMap){
			content += map + "\n";
		}		
		*/
		
		return content;
	}

	@Override
	public String getXMLDescription() {
		String content	= "<project>\n\t<signals>\n";
		
		for(Signal signal : environmentSignals){
			content += signal.getXMLDescription();
		}

		for(Signal signal : systemSignals){
			content += signal.getXMLDescription();
		}		
		
		content +="\t</signals>\n\t<requirements>\n";

		for(Formula formula : environmentInitialFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : systemInitialFormulas){
			content += formula.getXMLDescription();
		}		
		for(Formula formula : systemTransitionFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : systemEnablingFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : environmentEnablingFormulas){
			content += formula.getXMLDescription();
		}						
		for(Formula formula : environmentSafetyFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : systemSafetyFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : environmentLivenessFormulas){
			content += formula.getXMLDescription();
		}
		for(Formula formula : systemLivenessFormulas){
			content += formula.getXMLDescription();
		}
		
		content += "\t</requirements>\n";
		
		content += "<property_assurance><possibilities/><assertions/></property_assurance><property_simulation/>"
				+ "<categories><category><name>New</name><editable>no</editable><notes>This is the category of those "
				+ "traces that have been just created</notes></category><category><name>Default</name>"
				+ "<editable>no</editable><notes>This is the default category for traces</notes></category><category>"
				+ "<name>Out of Date</name><editable>no</editable><notes>Contains the traces whose dependencies might "
				+ "be no longer consistent</notes></category><category><name>Trash</name><editable>no</editable><notes>"
				+ "Contains the traces that have been deleted</notes></category></categories><automata/>"
				+ "<active_view>ga</active_view>\n\t<notes>\n";		


		content +="\t\t<actions>\n";
		boolean firstAction = true;
		for(MTSAAction action : actions){
			if(firstAction){
				firstAction = false;
			}else{
				content += ";";
			}
				
			content += action.getName() + ":" + (action.isControllable() ? "C" : "U");
		}
		content +="\t\t</actions>\n";			
		
		content +="\t\t<state_lists>\n";		
		for(String stateList : stateLists){
			content += "\t\t\t<state_list>" + stateList + "</state_list>\n";
		}		
		content +="\t\t</state_lists>\n";		
		
		content +="\t\t<transition_lists>\n";		
		for(String transitionList : transitionLists){
			content += "\t\t\t<transition_list>" + transitionList + "</transition_list>\n";
		}		
		content +="\t\t</transition_lists>\n";
		
		content +="\t\t<controllable_blocks>\n";		
		for(String block : controllableBlocks){
			content += "\t\t\t<controllable_block>" + block + "</controllable_block>\n";
		}
		content +="\t\t</controllable_blocks>\n";		
		
		content +="\t\t<non_deadlock_states>\n";		
		for(String state : nonDeadlockStates){
			content += "\t\t\t<non_deadlock_state>" + state + "</non_deadlock_state>\n";
		}
		content +="\t\t</non_deadlock_states>\n";


		content +="\t\t<states_to_trans_maps>\n";		
		for(String map : statesToTransMap){
			content += "\t\t\t<states_to_trans_map>" + map + "</states_to_trans_map>\n";
		}
		content +="\t\t</states_to_trans_maps>\n";
	
		Map<String, String> transitionsByAutomaton	= new HashMap<String, String>();
		for(int i = 0; i < systemTransitionFormulas.size(); i++){
			TransitionFormula trans	= systemTransitionFormulas.get(i);
			String automatonKey		= trans.getAutomatonName();
			
			if(!transitionsByAutomaton.containsKey(automatonKey)){
				transitionsByAutomaton.put(automatonKey, "");
			}
			String currentAutomatonValue	= transitionsByAutomaton.get(automatonKey);
			
			if(currentAutomatonValue.length() > 0){
				currentAutomatonValue 		+= ";";
			}
			
			currentAutomatonValue			+= "" + (i + getTransitionsOffset()) + "=" 
					+ String.valueOf(trans.getFromState()) + "," + String.valueOf(trans.getToState()) + "";
			
			transitionsByAutomaton.put(automatonKey, currentAutomatonValue);
		}
		content +="\t\t<trans_to_states_maps>\n";
		for(String automatonKey : transitionsByAutomaton.keySet()){
			content += "\t\t\t<trans_to_states_map>" + automatonKey + ":" + 
					transitionsByAutomaton.get(automatonKey) + "</trans_to_states_map>\n";
		}		
		content +="\t\t</trans_to_states_maps>\n";
		
		Map<String, String> requirementsByAutomaton	= new HashMap<String, String>();		
		for(int i = 0; i < systemEnablingFormulas.size(); i++){
			EnablingFormula enabling= systemEnablingFormulas.get(i);
			String automatonKey		= enabling.getAutomatonName();
			
			if(!requirementsByAutomaton.containsKey(automatonKey)){
				requirementsByAutomaton.put(automatonKey, "");
			}
			String currentAutomatonValue	= requirementsByAutomaton.get(automatonKey);
			
			if(currentAutomatonValue.length() > 0){
				currentAutomatonValue 		+= ";";
			}
			
			currentAutomatonValue			+= "" + (i + getSystemEnablingOffset()) + "=" 
					+ String.valueOf(enabling.getFromState());
			
			requirementsByAutomaton.put(automatonKey, currentAutomatonValue);
		}		
		for(int i = 0; i < environmentEnablingFormulas.size(); i++){
			EnablingFormula enabling= environmentEnablingFormulas.get(i);
			String automatonKey		= enabling.getAutomatonName();
			
			if(!requirementsByAutomaton.containsKey(automatonKey)){
				requirementsByAutomaton.put(automatonKey, "");
			}
			String currentAutomatonValue	= requirementsByAutomaton.get(automatonKey);
			
			if(currentAutomatonValue.length() > 0){
				currentAutomatonValue 		+= ";";
			}
			
			currentAutomatonValue			+= "" + (i + getEnvironmentEnablingOffset()) + "=" 
					+ String.valueOf(enabling.getFromState());
			
			requirementsByAutomaton.put(automatonKey, currentAutomatonValue);
		}		
		content +="\t\t<reqs_to_states_maps>\n";
		for(String automatonKey : requirementsByAutomaton.keySet()){
			content += "\t\t\t<reqs_to_states_map>" + automatonKey + ":" + 
					requirementsByAutomaton.get(automatonKey) + "</reqs_to_states_map>\n";
		}		
		content +="\t\t</reqs_to_states_maps>\n";
		

		content += "\t</notes>\n</project>";	
		
		return content;
	}

	public List<Integer> getOutgoingTransitionRequirementIndexesForState(Long state){
		List<Integer> requirementIndexes	= new LinkedList<Integer>();
		
		for(int i = 0 ; i < systemTransitionFormulas.size(); i++){
			TransitionFormula formula	= systemTransitionFormulas.get(i);
			if(formula.getFromState() == state)
				requirementIndexes.add(i + getTransitionsOffset());
		}
		
		return requirementIndexes;
	}		
	
	public List<TransitionFormula> getOutgoingTransitionRequirementsForState(Long state){
		List<TransitionFormula> requirementIndexes	= new LinkedList<TransitionFormula>();
		
		for(int i = 0 ; i < systemTransitionFormulas.size(); i++){
			TransitionFormula formula	= systemTransitionFormulas.get(i);
			if(formula.getFromState() == state)
				requirementIndexes.add(formula);
		}
		
		return requirementIndexes;
	}	
	
	public List<Integer> getIncomingTransitionRequirementIndexesForState(Long state){
		List<Integer> requirementIndexes	= new LinkedList<Integer>();
		
		for(int i = 0 ; i < systemTransitionFormulas.size(); i++){
			TransitionFormula formula	= systemTransitionFormulas.get(i);
			if(formula.getToState() == state)
				requirementIndexes.add(i + getTransitionsOffset());
		}
		
		return requirementIndexes;
	}	
	
	public List<TransitionFormula> getIncomingTransitionRequirementsForState(Long state){
		List<TransitionFormula> requirementIndexes	= new LinkedList<TransitionFormula>();
		
		for(int i = 0 ; i < systemTransitionFormulas.size(); i++){
			TransitionFormula formula	= systemTransitionFormulas.get(i);
			if(formula.getToState() == state)
				requirementIndexes.add(formula);
		}
		
		return requirementIndexes;
	}		
	
	public Set<Integer> getTransitionRequirementIndexesForState(Long state){
		Set<Integer> requirementIndexes	= new HashSet<Integer>();
		
		for(int i = 0 ; i < systemTransitionFormulas.size(); i++){
			TransitionFormula formula	= systemTransitionFormulas.get(i);
			if(formula.involvesState(state))
				requirementIndexes.add(i + getTransitionsOffset());
		}
		
		return requirementIndexes;
	}
}

