package MTSA2RATSY.adapter;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import MTSA2RATSY.model.formula.TransitionFormula;
import MTSA2RATSY.util.RATSYSanitizer;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

public class SymbolicSynchronousFragmentBuilder extends SymbolicSynchronousBuilder {
	public SymbolicSynchronousFragmentBuilder(MTSAWrapper wrapper){
		super(wrapper);
	}
	
	@Override
	public void primitiveBuildSpecification(String outputFileLocation, String simplifiedOutputFileLocation) {
		// TODO Auto-generated method stub
		super.primitiveBuildSpecification(outputFileLocation, simplifiedOutputFileLocation);
		
		//add controllable blocks tags to specification
		writeControllableBlocks();

		//add non deadlock nodes tags to specification
		writeNonDeadlockNodes();
		
		//add controllable blocks tags to specification
		writeNodesToReqsMap();		
	}

	protected void writeControllableBlocks(){
		Set<Long> controllableStates;
		
		for(String key : ltss.keySet()){
			LTS<Long, String> lts	= ltss.get(key);
			
			controllableStates		= new HashSet<Long>();
			//get controllableStates
			for(Long state : lts.getStates()){
				boolean isControllable	= true;
				if(lts.getTransitions(state).size() > 0){
					Iterator<Pair<String, Long>> it	= lts.getTransitions(state).iterator();
					while(it.hasNext()){
						if(!controllableActions.contains(it.next().getFirst())){
							isControllable = false;
							break;
						}
					}
					if(isControllable){
						controllableStates.add(state);
					}
				}
			}
			
			//get controllable blocks
			//set each state as a potential block
			List<Set<Long>> controllableBlocks	= new ArrayList<Set<Long>>();
			Set<Long> controllableBlock;
			for(Long state : controllableStates){
				controllableBlock	= new HashSet<Long>();
				controllableBlock.add(state);
				controllableBlocks.add(controllableBlock);
			}
			
			boolean shouldMergeBlocks	= true;
			
			//keep merging blocks if any two states are related through a transition
			while(shouldMergeBlocks){
				shouldMergeBlocks	= false;
				for(int i = 0; i < controllableBlocks.size() && !shouldMergeBlocks; i++){
					for(int j = 0; j < controllableBlocks.size() && !shouldMergeBlocks; j++){
						if(i != j){
							
							for(Long s_i : controllableBlocks.get(i)){
								for(Long s_j : controllableBlocks.get(j)){
									for(Pair<String,Long> trans : lts.getTransitions(s_i)){
										if(trans.getSecond() == s_j)
											shouldMergeBlocks	= true;
									}
									for(Pair<String,Long> trans : lts.getTransitions(s_j)){
										if(trans.getSecond() == s_i)
											shouldMergeBlocks	= true;
									}								
									
									if(shouldMergeBlocks){
										controllableBlocks.get(i).addAll(controllableBlocks.get(j));
										controllableBlocks.remove(j);
										break;
									}
								}
								if(shouldMergeBlocks)
									break;
							}
						}
					}
				}
			}
			String ltsBlockEntry	= "";
			boolean firstEntry		= true;
			for(int i = 0; i < controllableBlocks.size(); i++){
				if(!firstEntry){
					ltsBlockEntry += ";";
				}
				firstEntry			= false;
				
				ltsBlockEntry 		+= ""; 
				
				controllableBlock	= controllableBlocks.get(i);
				
				boolean firstState	= true;
				for(Long state : controllableBlock){
					if(!firstState){
						ltsBlockEntry 	+= ",";
					}
					firstState			= false;
					
					ltsBlockEntry 		+= String.valueOf(state);	
				}
				ltsBlockEntry		+= "";
			}
			specification.addControllableBlock(key + ":" + ltsBlockEntry);
		}
	}
	
	protected void writeNonDeadlockNodes(){
		String nonDeadLockStates;
		
		for(String key : ltss.keySet()){
			LTS<Long, String> lts	= ltss.get(key);
			
			nonDeadLockStates		= "";
			
			boolean firstState		= true;
			//get controllableStates
			for(Long state : lts.getStates()){
				if(lts.getTransitions(state).size() > 0){
					if(!firstState){
						nonDeadLockStates 	+= ",";
					}
					firstState			= false;					
					nonDeadLockStates	+= String.valueOf(state);
				}
			}
			
			specification.addNonDeadlockStates(key + ":" + nonDeadLockStates);
		}		
	}
	
	protected void writeNodesToReqsMap(){
		String nodesToReqsMap;
		
		for(String key : ltss.keySet()){
			LTS<Long, String> lts	= ltss.get(key);
			
			nodesToReqsMap		= "";
			
			boolean firstState		= true;
			//get controllableStates
			for(Long state : lts.getStates()){
				if(!firstState){
					nodesToReqsMap 	+= ";";
				}
				firstState			= false;			
				
				boolean firstIncoming	= true;
				
				List<Integer> incomingTransitionIndexes	= 
						specification.getIncomingTransitionRequirementIndexesForState(state);
				List<TransitionFormula> incomingTransitions	= 
						specification.getIncomingTransitionRequirementsForState(state);

				nodesToReqsMap 	+=  String.valueOf(state) + "=";
				
				for(int i = 0; i < incomingTransitionIndexes.size(); i++){
					Integer index	= incomingTransitionIndexes.get(i);
					if(!firstIncoming){
						nodesToReqsMap 	+= ",";
					}
					firstIncoming			= false;
					
					nodesToReqsMap 	+= String.valueOf(index) + "|" + RATSYSanitizer.getInstance().sanitize(incomingTransitions.get(i).getAction());
				}
				
				nodesToReqsMap 	+= ".";
				
				boolean firstOutgoing	= true;				

				List<Integer> outgoingTransitionIndexes	= 
						specification.getOutgoingTransitionRequirementIndexesForState(state);
				List<TransitionFormula> outgoingTransitions =
						specification.getOutgoingTransitionRequirementsForState(state);
				
				for(int i = 0; i < outgoingTransitionIndexes.size(); i++){
					Integer index	= outgoingTransitionIndexes.get(i);
					if(!firstOutgoing){
						nodesToReqsMap 	+= ",";
					}
					firstOutgoing			= false;
					
					nodesToReqsMap 	+= String.valueOf(index) + "|" + RATSYSanitizer.getInstance().sanitize(outgoingTransitions.get(i).getAction());
				}
				
				nodesToReqsMap 	+= "";
			}
			
			specification.addStatesToTransMap(key + ":" + nodesToReqsMap );
		}		
	}

}
