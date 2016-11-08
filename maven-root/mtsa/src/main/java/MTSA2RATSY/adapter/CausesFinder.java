package MTSA2RATSY.adapter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.asm.commons.AnalyzerAdapter;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import ltsa.lts.Analyser;
import ltsa.lts.StateCodec;

public class CausesFinder {
	protected LTS<Long, String> conflictAutomaton;
	protected LTS<Long, String> originalAutomaton;
	protected Map<String, Integer> componentAutomataIndexes;
	protected Map<String, LTS<Long, String>> componentAutomata;
	protected Set<String> controllableActions;
	
	protected List<ConflictCause> causes;
	
	protected List<ConflictCausality> deadlockers;
	protected List<ConflictCausality> controllableBlockers;
	
	protected Map<Integer, int[]> stateDecomposition;
	
	protected Set<Long> controllableStates;
	protected Map<Long, Set<String>> enabledActions;
	protected Map<Long, Set<String>> disabledActions;
	protected List<Long> newDeadlocks;
	
	protected Set<LTS<Long, String>> lockingOrBlockingComponents;
	protected Set<LTS<Long, String>> silentComponents;
	
	public Set<String> getControllableActions(){ return controllableActions; }
	public LTS<Long, String> getConflictAutomaton(){ return conflictAutomaton; }
	public LTS<Long, String> getOriginalAutomaton(){ return originalAutomaton; }
	public Map<String, Integer> getComponentAutomataIndexes(){ return componentAutomataIndexes; }
	public Map<String, LTS<Long, String>> getComponentAutomata(){ return componentAutomata; }
	
	public CausesFinder(LTS<Long, String> conflictAutomaton, LTS<Long,String> originalAutomaton
			, Map<String, LTS<Long, String>> componentAutomata, Map<String, Integer> componentAutomataIndexes
			, Set<String> controllableActions, Map<Integer, int[]> stateDecomposition){
		this.conflictAutomaton	= conflictAutomaton;
		this.originalAutomaton	= originalAutomaton;
		this.stateDecomposition	= stateDecomposition;
		this.controllableActions= controllableActions;
		
		this.controllableStates	= new HashSet<Long>();
		
		this.componentAutomata	= new HashMap<String, LTS<Long, String>>();
		this.componentAutomataIndexes	= new HashMap<String, Integer>();		
		
		for(String key : componentAutomata.keySet()){
			this.componentAutomata.put(key, componentAutomata.get(key));
			this.componentAutomataIndexes.put(key, componentAutomataIndexes.get(key));
		}
		
		
		this.causes					= new ArrayList<ConflictCause>();
		this.deadlockers			= new ArrayList<ConflictCausality>();
		this.controllableBlockers	= new ArrayList<ConflictCausality>();
		
		this.lockingOrBlockingComponents	= new HashSet<LTS<Long,String>>();
		
		//get conflict new deadlocks
		newDeadlocks				= getNewDeadlocks();	
		//get conflictEnabledActions
		enabledActions				= getEnabledActions();
		disabledActions				= getDisabledActions();
		
		getDeadlockers(newDeadlocks);
		
		getBlockers(newDeadlocks);
		
		this.silentComponents		= getSilentComponents();
	}
	
	protected Set<Long> getOriginalControllableStates(){
		Set<Long> originalControllablestates	= new HashSet<Long>();
		for(Long state : originalAutomaton.getStates()){
			boolean hasNonControllable = false;
			for(Pair<String, Long> pair : originalAutomaton.getTransitions(state)){
				if(!(controllableActions.contains(pair.getFirst()))){
					hasNonControllable = true;
					break;
				}
			} 
			if(!hasNonControllable){
				originalControllablestates.add(state);
			}
		}
		
		return originalControllablestates;
	}
	
	protected void getDeadlockers(List<Long> newDeadlocks){

		
		Map<Long, List<ConflictCauseTransition>> lockedTransitionsByState	
			= new HashMap<Long, List<ConflictCauseTransition>>();
		
		
		
		//get blocked transitions by deadlock
		for(Long deadlock : newDeadlocks){
			Map<Integer, ConflictCauseParticipation> causalityParticipations	= new HashMap<Integer, ConflictCauseParticipation>();
			
			for(String disabledAction: disabledActions.get(deadlock)){
				for(String key : componentAutomata.keySet()){
					LTS<Long, String> component = componentAutomata.get(key);
					int projectionIndex			= componentAutomataIndexes.get(key);
					if(isParticipant(projectionIndex, component, deadlock, disabledAction)){
						if(!lockingOrBlockingComponents.contains(component))
							lockingOrBlockingComponents.add(component);
						Long fromLocalState		= (long)(this.stateDecomposition.get(deadlock.intValue())[projectionIndex]);
						Set<Long> toLocalStates	= component.getTransitions(fromLocalState).getImage(disabledAction);						
						if(!causalityParticipations.containsKey(projectionIndex)){
							ConflictCauseParticipation currentParticipation	= new ConflictCauseParticipation(
									projectionIndex, fromLocalState);
							causalityParticipations.put(projectionIndex, currentParticipation);
						}							
						for(Long toLocalState : toLocalStates){
							causalityParticipations.get(projectionIndex).addParticipationTransition(
									new ConflictCauseTransition(disabledAction, toLocalState));
						}
					}
				}
			}
			ConflictCause currentCause			= new ConflictCause(deadlock, ConflictCauseType.DEADLOCK_INDUCING);
			ConflictCausality currentCausality	= new ConflictCausality(currentCause);
			for(Integer key : causalityParticipations.keySet()){
				currentCausality.addParticipation(causalityParticipations.get(key));
			}
			deadlockers.add(currentCausality);
		}
	}
	
	protected List<Long> getNewDeadlocks(){
		List<Long> newDeadlocks 	= new ArrayList<Long>();
		
		for(Long state : conflictAutomaton.getStates()){
			if(conflictAutomaton.getTransitions(state).size() <= 0){
				for(String key : componentAutomata.keySet()){
					LTS<Long, String> component = componentAutomata.get(key);
					int projectionIndex			= componentAutomataIndexes.get(key);
					Long fromLocalState	= (long)(stateDecomposition.get(state.intValue())[projectionIndex]);
					if(component.getTransitions(fromLocalState).size() > 0){
						newDeadlocks.add(state);
						break;
					}
						
				}
			}
		}
		
		return newDeadlocks;
	}
	
	protected Map<Long, Set<String>> getEnabledActions(){
		Map<Long, Set<String>> enabledActions		= new HashMap<Long, Set<String>>();
		
		for(Long state : conflictAutomaton.getStates()){
			enabledActions.put(state, new HashSet<String>());			
			BinaryRelation<String, Long> conflictTransitions	= conflictAutomaton.getTransitions(state);
			boolean hasNonControllableAction	= false;
			for(Pair<String, Long> p : conflictTransitions){
				String action 	= p.getFirst();
				enabledActions.get(state).add(action);
				if(!controllableActions.contains(action))
					hasNonControllableAction	= true;
			}
			if(!hasNonControllableAction)
				controllableStates.add(state);
			
		}
		return enabledActions;
	}
	
	protected Map<Long, Set<String>> getDisabledActions(){
		Map<Long, Set<String>> disabledActions		= new HashMap<Long, Set<String>>();
		
		for(Long state : conflictAutomaton.getStates()){
			disabledActions.put(state, new HashSet<String>());
			Set<String> enabled		= this.enabledActions.get(state);
			for(String key : componentAutomata.keySet()){
				LTS<Long, String> component = componentAutomata.get(key);
				int projectionIndex			= componentAutomataIndexes.get(key);
				Long fromLocalState	= (long)(stateDecomposition.get(state.intValue())[projectionIndex]);
				for(Pair<String, Long> pair : component.getTransitions(fromLocalState)){
					if(!enabled.contains(pair.getFirst())){
						disabledActions.get(state).add(pair.getFirst());
					}
				}
			}
			if(controllableStates.contains(state))
				if(disabledActions.get(state).size() == 0)
					controllableStates.remove(state);
		}
		return disabledActions;
	}	

	protected void getBlockers(List<Long> deadlocks){
		Map<Long, List<ConflictCauseTransition>> blockedTransitionsByState	
		= new HashMap<Long, List<ConflictCauseTransition>>();
	
	
	
		//get blocked transitions by deadlock
		for(Long block : controllableStates){
			if(newDeadlocks.contains(block))
				continue;
			
			Map<Integer, ConflictCauseParticipation> causalityParticipations	= new HashMap<Integer, ConflictCauseParticipation>();
			boolean gotAtLeastOneParticipation	= false;
			for(String disabledAction: disabledActions.get(block)){
				if(!controllableActions.contains(disabledAction))
					continue;
				for(String key : componentAutomata.keySet()){
					LTS<Long, String> component = componentAutomata.get(key);
					int projectionIndex			= componentAutomataIndexes.get(key);
					if(isParticipant(projectionIndex, component, block, disabledAction)){
						if(!lockingOrBlockingComponents.contains(component))
							lockingOrBlockingComponents.add(component);
						gotAtLeastOneParticipation	= true;
						Long fromLocalState		= (long)(stateDecomposition.get(block.intValue())[projectionIndex]);
						Set<Long> toLocalStates	= component.getTransitions(fromLocalState).getImage(disabledAction);						
						if(!causalityParticipations.containsKey(projectionIndex)){
							ConflictCauseParticipation currentParticipation	= new ConflictCauseParticipation(
									projectionIndex, fromLocalState);
							causalityParticipations.put(projectionIndex, currentParticipation);
						}							
						for(Long toLocalState : toLocalStates){
							causalityParticipations.get(projectionIndex).addParticipationTransition(
									new ConflictCauseTransition(disabledAction, toLocalState));
						}
					}
				}
			}
			if(gotAtLeastOneParticipation){
				ConflictCause currentCause			= new ConflictCause(block, ConflictCauseType.CONTROLLABLE_EXIT_BLOCKING);
				ConflictCausality currentCausality	= new ConflictCausality(currentCause);
				for(Integer key : causalityParticipations.keySet()){
					currentCausality.addParticipation(causalityParticipations.get(key));
				}
				controllableBlockers.add(currentCausality);
			}
		}		
	}
	
	protected boolean isParticipant(int componentIndex, LTS<Long, String> component
			, Long fromState, String action){
		
		Long fromLocalState	= (long)(stateDecomposition.get(fromState.intValue())[componentIndex]);
		
		BinaryRelation<String, Long> localTransitions	= component.getTransitions(fromLocalState);
		
		for(Pair<String, Long> p : localTransitions){
			String currentAction 	= p.getFirst();
			
			if(currentAction == action)
				return true;
		}
		return false;
	}
	
	protected Set<LTS<Long, String>> getSilentComponents(){
		Set<LTS<Long, String>> silentComponents		= new HashSet<LTS<Long, String>>();
		
		for(String key : componentAutomata.keySet()){
			LTS<Long, String> component = componentAutomata.get(key);
			int projectionIndex			= componentAutomataIndexes.get(key);
			if(lockingOrBlockingComponents.contains(component))
				continue;
			boolean isSilent = true;
			for(Long state : conflictAutomaton.getStates()){
				Long fromLocalState	= (long)(stateDecomposition.get(state.intValue())[projectionIndex]);
				if(fromLocalState != component.getInitialState()){
					isSilent	= false;
					break;
				}
			}
			if(isSilent)
				silentComponents.add(component);
		}
		
		return silentComponents;
	}
}
