package MTSA2RATSY.adapter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import ltsa.lts.StateCodec;

public class CausesFinder {
	protected LTS<Long, String> conflictAutomaton;
	protected LTS<Long, String> originalAutomaton;
	protected List<Integer> componentAutomataIndexes;
	protected List<LTS<Long, String>> componentAutomata;
	protected Set<String> controllableActions;
	
	protected List<ConflictCause> causes;
	
	protected List<ConflictCausality> deadlockers;
	protected List<ConflictCausality> controllableBlockers;
	
	protected Map<Integer, int[]> stateDecomposition;
	
	public Set<String> getControllableActions(){ return controllableActions; }
	public LTS<Long, String> getConflictAutomaton(){ return conflictAutomaton; }
	public LTS<Long, String> getOriginalAutomaton(){ return originalAutomaton; }
	public List<Integer> getComponentAutomataIndexes(){ return componentAutomataIndexes; }
	public List<LTS<Long, String>> getComponentAutomata(){ return componentAutomata; }
	
	public CausesFinder(LTS<Long, String> conflictAutomaton, LTS<Long,String> originalAutomaton
			, List<LTS<Long, String>> componentAutomata, List<Integer> componentAutomataIndexes
			, Set<String> controllableActions, Map<Integer, int[]> stateDecomposition){
		this.conflictAutomaton	= conflictAutomaton;
		this.originalAutomaton	= originalAutomaton;
		this.stateDecomposition	= stateDecomposition;
		this.controllableActions= controllableActions;
		
		this.componentAutomata	= new ArrayList<LTS<Long, String>>();
		this.componentAutomataIndexes	= new ArrayList<Integer>();		
		
		for(int i = 0; i < componentAutomata.size(); i++){
			LTS<Long, String> component	= componentAutomata.get(i);
			this.componentAutomata.add(component);
			this.componentAutomataIndexes.add(componentAutomataIndexes.get(i));
		}
		
		
		this.causes					= new ArrayList<ConflictCause>();
		this.deadlockers			= new ArrayList<ConflictCausality>();
		this.controllableBlockers	= new ArrayList<ConflictCausality>();
		
		//get new deadlocks
		List<Long> newDeadlocks		= getNewDeadLocks();		
		
		getDeadlockers(newDeadlocks);
		
		getBlockers(newDeadlocks);
	}
	
	protected void getDeadlockers(List<Long> newDeadlocks){

		
		Map<Long, List<ConflictCauseTransition>> lockedTransitionsByState	
			= new HashMap<Long, List<ConflictCauseTransition>>();
		
		
		
		//get blocked transitions by deadlock
		for(Long deadlock : newDeadlocks){
			Map<Integer, ConflictCauseParticipation> causalityParticipations	= new HashMap<Integer, ConflictCauseParticipation>();
			List<ConflictCauseTransition> lockedTransitions	= getBlockedTransitions(deadlock, false);
			lockedTransitionsByState.put(deadlock, lockedTransitions);
			
			for(ConflictCauseTransition transition: lockedTransitions){
				for(int i = 0; i < componentAutomata.size(); i++){
					LTS<Long, String> component = componentAutomata.get(i);
					int projectionIndex			= componentAutomataIndexes.get(i);
					if(isParticipant(projectionIndex, component, deadlock, transition.getAction()
							, transition.getToState())){
						Long fromLocalState	= (long)(stateDecomposition.get(deadlock.intValue())[projectionIndex]);
						Long toLocalState	= (long)(stateDecomposition.get(transition.getToState().intValue())[projectionIndex]);						
						if(causalityParticipations.containsKey(projectionIndex)){
							causalityParticipations.get(projectionIndex).addParticipationTransition(
									new ConflictCauseTransition(transition.getAction(), toLocalState));
						}else{
							ConflictCauseParticipation currentParticipation	= new ConflictCauseParticipation(
									projectionIndex, fromLocalState);
							currentParticipation.addParticipationTransition(
									new ConflictCauseTransition(transition.getAction(), toLocalState));
							causalityParticipations.put(projectionIndex, currentParticipation);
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
	
	protected List<Long> getNewDeadLocks(){
		List<Long> newDeadlocks 	= new ArrayList<Long>();
		
		for(Long state : conflictAutomaton.getStates()){
			if(conflictAutomaton.getTransitions(state).size() <= 0){
				if(originalAutomaton.getTransitions(state).size() > 0){
					newDeadlocks.add(state);
				}
			}
		}
		
		return newDeadlocks;
	}

	protected void getBlockers(List<Long> deadlocks){
		//get new deadlocks
		List<Long> blockedStates		= getControllableBlockingStates(deadlocks);
		
		Map<Long, List<ConflictCauseTransition>> blockedTransitionsByState	
			= new HashMap<Long, List<ConflictCauseTransition>>();
		
		
		
		//get blocked transitions by deadlock
		for(Long blocked : blockedStates){
			Map<Integer, ConflictCauseParticipation> causalityParticipations	= new HashMap<Integer, ConflictCauseParticipation>();
			List<ConflictCauseTransition> lockedTransitions	= getBlockedTransitions(blocked, true);
			blockedTransitionsByState.put(blocked, lockedTransitions);
			
			for(ConflictCauseTransition transition: lockedTransitions){
				for(int i = 0; i < componentAutomata.size(); i++){
					LTS<Long, String> component = componentAutomata.get(i);
					int projectionIndex			= componentAutomataIndexes.get(i);
					if(isParticipant(projectionIndex, component, blocked, transition.getAction()
							, transition.getToState())){
						Long fromLocalState	= (long)(stateDecomposition.get(blocked.intValue())[projectionIndex]);
						Long toLocalState	= (long)(stateDecomposition.get(transition.getToState().intValue())[projectionIndex]);						
						if(causalityParticipations.containsKey(projectionIndex)){
							causalityParticipations.get(projectionIndex).addParticipationTransition(
									new ConflictCauseTransition(transition.getAction(), toLocalState));
						}else{
							ConflictCauseParticipation currentParticipation	= new ConflictCauseParticipation(
									projectionIndex, fromLocalState);
							currentParticipation.addParticipationTransition(
									new ConflictCauseTransition(transition.getAction(), toLocalState));
							causalityParticipations.put(projectionIndex, currentParticipation);
						}
					}
				}
			}
			ConflictCause currentCause			= new ConflictCause(blocked, ConflictCauseType.CONTROLLABLE_EXIT_BLOCKING);
			ConflictCausality currentCausality	= new ConflictCausality(currentCause);
			for(Integer key : causalityParticipations.keySet()){
				currentCausality.addParticipation(causalityParticipations.get(key));
			}
			controllableBlockers.add(currentCausality);			
		}
	}
	
	protected List<Long> getControllableBlockingStates(List<Long> deadlocks){
		List<Long> newBlockers 	= new ArrayList<Long>();
		
		for(Long state : conflictAutomaton.getStates()){
			if(deadlocks.contains(state))
				continue;
			//TODO: check state is controllable and d_out controllable has changed in the conflict
			/*
			if(conflictAutomaton.getTransitions(state).size() <= 0){
				if(originalAutomaton.getTransitions(state).size() > 0){
					newDeadlocks.add(state);
				}
			}*/
		}
		
		return newBlockers;
	}
	
	
	protected List<ConflictCauseTransition> getBlockedTransitions(Long state, boolean onlyControllable){
		List<ConflictCauseTransition> blockedTransitions 	= new ArrayList<ConflictCauseTransition>();
		
		BinaryRelation<String, Long> originalTransitions	= originalAutomaton.getTransitions(state);
		BinaryRelation<String, Long> conflictTransitions	= conflictAutomaton.getTransitions(state);
		
		for(Pair<String, Long> p : originalTransitions){
			String action 	= p.getFirst();
			Long toState	= p.getSecond();
			
			if(onlyControllable && !(controllableActions.contains(action)))
				continue;
			
			Set<Long> image	= conflictTransitions.getImage(action);
			
			if(image.size() == 0 || !(image.contains(toState))){
				blockedTransitions.add(new ConflictCauseTransition(action, toState));
			}
		}
		
		return blockedTransitions;
	}
	
	protected boolean isParticipant(int componentIndex, LTS<Long, String> component
			, Long fromState, String action, Long toState){
		
		Long fromLocalState	= (long)(stateDecomposition.get(fromState.intValue())[componentIndex]);
		Long toLocalState	= (long)(stateDecomposition.get(toState.intValue())[componentIndex]);
		
		BinaryRelation<String, Long> localTransitions	= component.getTransitions(fromLocalState);
		
		for(Pair<String, Long> p : localTransitions){
			String currentAction 	= p.getFirst();
			Long currentToState		= p.getSecond();
			
			if(currentAction == action && currentToState == toLocalState)
				return true;
		}
		return false;
	}
}
