package MTSA2RATSY.adapter;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.bytedeco.javacpp.FlyCapture2_C.fc2BusEventCallback;

import com.google.common.collect.Sets;

import MTSA2RATSY.model.formula.BinaryNode;
import MTSA2RATSY.model.formula.FormulaNode;
import MTSA2RATSY.model.formula.Operator;
import MTSA2RATSY.model.formula.SignalNode;
import MTSA2RATSY.model.formula.UnaryNode;
import MTSA2RATSY.model.signal.Signal;
import MTSA2RATSY.util.RATSYFormulaConstants;

public class FormulaBuilder {
	public static boolean USE_INT_VALUED_STATE = true;
	
	public FormulaBuilder(){}
	
	public FormulaNode getSystemTurn(boolean value){
		return initializeSignal(new SignalNode(RATSYFormulaConstants.SYSTEM_TURN_SIGNAL), value);
	}
	
	public Set<SignalNode> createSignalsFromActions(Set<String> actions, Map<String, SignalNode> actionSignals){
		Set<SignalNode> signalNodes	= new HashSet<SignalNode>();
				
		for(String action : actions){
			signalNodes.add(actionSignals.get(action));
		}
		
		return signalNodes;
	}
	
	//utility methods for formula handling
	public BinaryNode initializeSignal(SignalNode signalNode, boolean value){
		return new BinaryNode(RATSYFormulaConstants.EQUAL_OPERATOR, signalNode, new SignalNode(value? RATSYFormulaConstants.ONE_SIGNAL : RATSYFormulaConstants.ZERO_SIGNAL), false);
	}

	protected double log2(int value){
		return Math.ceil(Math.log(value) / Math.log(2));
	}
	
	public Set<Signal> initializeStateSignals(String automatonStateName, int stateCount){
		int signalCount	= (int)log2(stateCount);
	    Set<Signal> signals	= new HashSet<Signal>();
	    
	    for(int i = 0; i < signalCount; i++)
	    	signals.add(new Signal(automatonStateName + "_s" + String.valueOf(i), true));
	    
		return signals;
	}
	
	public int impossibleStatesCount(int stateCount){
		int signalCount	= (int)log2(stateCount);
		int totalStates	= (int)Math.pow(2, signalCount);
		int difference	= totalStates - stateCount;
		return difference;
	}
	
	public FormulaNode avoidImpossibleStates(String automatonStateName, int stateCount){
		int difference	= impossibleStatesCount(stateCount);
		
		Set<FormulaNode> stateFormulas	= new HashSet<FormulaNode>();
		
		for(int i = 0; i < difference; i++){
			stateFormulas.add(negate(initializeNumericSignal(automatonStateName,(new Integer(stateCount + i)).longValue(), stateCount)));
		}
	    	    
		return always(conjunct(stateFormulas));
	}	
	
	public FormulaNode initializeNumericSignal(String automatonStateName, Long value, int stateCount){
		if(USE_INT_VALUED_STATE)
			return initializeNumericSignal(new SignalNode(new Signal(automatonStateName + "_s", true)), value);
		
		int signalCount	= (int)log2(stateCount);
	    int binary[]= new int[signalCount];
	    int index 	= 0;
	    int num		= value.intValue();
	    int l		= 0;
	    while(num > 0){
			binary[index++] = num%2;
			num = num/2;
			l++;
	    }		
	    for(int i = l; i < signalCount; i++){
	    	binary[i]	= 0;
	    }
	    
	    Set<FormulaNode> signalFormulas	= new HashSet<FormulaNode>();
	    
	    for(int i = 0; i < signalCount; i++){
	    	signalFormulas.add(initializeSignal(new SignalNode(new Signal(automatonStateName + "_s" + String.valueOf(i), true))
	    			, binary[i] == 1));
	    }
	    
		return conjunct(signalFormulas);
	}	
	
	public BinaryNode initializeNumericSignal(SignalNode signalNode, Long value){
		return new BinaryNode(RATSYFormulaConstants.EQUAL_OPERATOR, signalNode, new SignalNode(new Signal(String.valueOf(value), true)), false);
	}	
	
	public FormulaNode imply(FormulaNode leftNode, FormulaNode rightNode){
		return new BinaryNode(RATSYFormulaConstants.IMPLIES_OPERATOR, enclose(leftNode), enclose(rightNode));
	}	
	
	public FormulaNode next(FormulaNode node){
		return new UnaryNode(RATSYFormulaConstants.NEXT_OPERATOR, node);
	}
	
	public FormulaNode negate(FormulaNode node){
		return new UnaryNode(RATSYFormulaConstants.NEGATION_OPERATOR, node);
	}	
	
	public FormulaNode always(FormulaNode node){
		return new UnaryNode(RATSYFormulaConstants.ALWAYS_OPERATOR, node);
	}

	public FormulaNode eventually(FormulaNode node){
		return new UnaryNode(RATSYFormulaConstants.EVENTUALLY_OPERATOR, node);
	}	
	
	public FormulaNode enclose(FormulaNode node){
		return new UnaryNode(RATSYFormulaConstants.EMPTY_OPERATOR, node);
	}

	public FormulaNode applySetFormula(Operator operator, Set<FormulaNode> nodes){
		return applySetFormula(operator, nodes, true);
	}	
	
	public FormulaNode applySetFormula(Operator operator, Set<FormulaNode> nodes, boolean encloseFormula){
		FormulaNode leftNode		= null;
		//add initial formulas
		for(FormulaNode node : nodes){
			if(leftNode == null){
				leftNode	= node;
			}else{
				leftNode 	= new BinaryNode(operator, leftNode, node, false);
			}
		}	
		
		if(leftNode == null)
			return null;
		
		if(!encloseFormula || nodes.size() < 2)
			return leftNode;
		
		return enclose(leftNode);
	}	
	
	public FormulaNode conjunct(FormulaNode leftNode, FormulaNode rightNode){
		return new BinaryNode(RATSYFormulaConstants.AND_OPERATOR, leftNode, rightNode, true);
	}
	
	public FormulaNode conjunct(Set<FormulaNode> nodes){
		return applySetFormula(RATSYFormulaConstants.AND_OPERATOR, nodes, true);
	}	
	
	public FormulaNode conjunct(Set<SignalNode> signalNodes, boolean nodesValue){
		Set<FormulaNode> currentSubFormula = new HashSet<FormulaNode>();
		
		for(SignalNode node: signalNodes){
			currentSubFormula.add(initializeSignal(node, nodesValue));	
		}
		
		return conjunct(currentSubFormula);
	}	
	
	public FormulaNode conjunctSignals(Set<SignalNode> signalNodes, boolean value){
		Set<FormulaNode> currentSubFormula = new HashSet<FormulaNode>();
		
		for(SignalNode node: signalNodes){
			currentSubFormula.add(initializeSignal(node, value));
		}
		
		return conjunct(currentSubFormula);		
	}	
	
	public FormulaNode disjunct(FormulaNode leftNode, FormulaNode rightNode){
		return new BinaryNode(RATSYFormulaConstants.OR_OPERATOR, leftNode, rightNode, true);
	}		
	
	public FormulaNode disjunct(Set<FormulaNode> nodes){
		return applySetFormula(RATSYFormulaConstants.OR_OPERATOR, nodes, true);
	}
	
	public FormulaNode disjunct(Set<SignalNode> signalNodes, boolean nodesValue){
		Set<FormulaNode> currentSubFormula = new HashSet<FormulaNode>();
		
		for(SignalNode node: signalNodes){
			currentSubFormula.add(initializeSignal(node, nodesValue));	
		}
		
		return disjunct(currentSubFormula);
	}	
	
	public FormulaNode disjunctSignals(Set<SignalNode> signalNodes, boolean value){
		Set<FormulaNode> currentSubFormula = new HashSet<FormulaNode>();
		
		for(SignalNode node: signalNodes){
			currentSubFormula.add(initializeSignal(node, value));
		}
		
		return disjunct(currentSubFormula);		
	}	
	
	public FormulaNode exclusiveDisjunctSignals(Set<SignalNode> signalNodes){
		Set<FormulaNode> formulaConjunction = new HashSet<FormulaNode>();
		
		Set<FormulaNode> currentSubFormula;
		
		for(SignalNode node: signalNodes){
			currentSubFormula	= new HashSet<FormulaNode>();
			currentSubFormula.add(initializeSignal(node, true));
			for(SignalNode node2: signalNodes){
				if(node2.getSignal().equals(node.getSignal()))
					continue;
				currentSubFormula.add(initializeSignal(node2, false));	
			}	
			formulaConjunction.add(conjunct(currentSubFormula));
		}
		
		return disjunct(formulaConjunction);
	}

	//s_0 && env_enabling(s_0) 
	public FormulaNode initialEnvironmentFormula(Set<SignalNode> enabledEnvironmentActions
			, Set<SignalNode> externalEnvironmentActions, Set<SignalNode> disabledEnvironmentActions){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(rightHandEnablingEnvironment(enabledEnvironmentActions, externalEnvironmentActions, disabledEnvironmentActions));
		return conjunct(leftSideNodes);
	}	
	
	//s_0 && sys_enabling(s_0)
	public FormulaNode initialSystemFormula(FormulaNode currentState, Set<SignalNode> environmentActions, Set<SignalNode> enabledSystemActions
			, Set<SignalNode> enabledAndExternalActions, Set<SignalNode> disabledSystemActions){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentState);
		if(enabledSystemActions.size() > 0 || disabledSystemActions.size() > 0)
			leftSideNodes.add(rightHandEnablingSystem(environmentActions, enabledSystemActions, enabledAndExternalActions, disabledSystemActions));
		return conjunct(leftSideNodes);
	}		
	
	//G(s_i && a -> X(s_j && env_enabling(s_j)))
	public FormulaNode enablingEnvironmentFormula(FormulaNode currentState, SignalNode outgoingAction
			, Set<SignalNode> nextStateEnabledEnvironmentActions
			, Set<SignalNode> nextStateExternalEnvironmentActions, Set<SignalNode> nextStateDisabledEnvironmentActions){
		Set<SignalNode> dummySet	= new HashSet<SignalNode>();
		dummySet.add(outgoingAction);
		return enablingEnvironmentFormula(currentState, dummySet, nextStateEnabledEnvironmentActions, nextStateExternalEnvironmentActions
				, nextStateDisabledEnvironmentActions);
	}	
	
	//G(s_i && a -> X(s_j && env_enabling(s_j)))
	public FormulaNode enablingEnvironmentFormula(FormulaNode currentState, Set<SignalNode> outgoingActions
			, Set<SignalNode> nextStateEnabledEnvironmentActions, Set<SignalNode> nextStateExternalEnvironmentActions
			, Set<SignalNode> nextStateDisabledEnvironmentActions){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentState);
		leftSideNodes.add(disjunctSignals(outgoingActions, true));
		FormulaNode rightSideNode		= next(rightHandEnablingEnvironment(nextStateEnabledEnvironmentActions, nextStateExternalEnvironmentActions
				, nextStateDisabledEnvironmentActions));
		
		return always(imply(conjunct(leftSideNodes), rightSideNode));
	}		

	//G(s_i -> X(env_disabling(s_j)))
	public FormulaNode disablingFormula(FormulaNode currentState, Set<SignalNode> nonControllableActions){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentState);
		FormulaNode rightSideNode		= next(conjunctSignals(nonControllableActions, false));
		
		return always(imply(conjunct(leftSideNodes), rightSideNode));
	}		
	
	//G(s_i && a -> X(s_j && sys_enabling(s_j)))
	public FormulaNode enablingSystemFormula(FormulaNode currentState, SignalNode outgoingAction, Set<SignalNode> nextStateEnvironmentActions
			, Set<SignalNode> nextStateEnabledSystemActions, Set<SignalNode> nextStateEnabledAndExternalActions, Set<SignalNode> nextStateDisabledSystemActions){
		Set<SignalNode> dummySet	= new HashSet<SignalNode>();
		dummySet.add(outgoingAction);
		
		return enablingSystemFormula(currentState, dummySet, nextStateEnvironmentActions
				, nextStateEnabledSystemActions, nextStateEnabledAndExternalActions, nextStateDisabledSystemActions);
	}
	
	//G(s_i && a -> X(s_j && sys_enabling(s_j)))
	public FormulaNode enablingSystemFormula(FormulaNode currentState, Set<SignalNode> outgoingActions, Set<SignalNode> nextStateEnvironmentActions
			, Set<SignalNode> nextStateEnabledSystemActions, Set<SignalNode> nextStateEnabledAndExternalActions, Set<SignalNode> nextStateDisabledSystemActions){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentState);
		leftSideNodes.add(disjunctSignals(outgoingActions, true));
		FormulaNode rightSideNode		= next(rightHandEnablingSystem(nextStateEnvironmentActions
				, nextStateEnabledSystemActions, nextStateEnabledAndExternalActions, nextStateDisabledSystemActions));
		
		return always(imply(conjunct(leftSideNodes), rightSideNode));
	}	
	
	
	protected FormulaNode rightHandEnablingEnvironment(Set<SignalNode> enabledEnvironmentActions, Set<SignalNode> externalEnvironmentActions
			, Set<SignalNode> disabledEnvironmentActions){
		//only one enabled local action
		FormulaNode E_e_i		= null;
		//no external action
		FormulaNode N_e_noti	= null;
		//no enabled local action
		FormulaNode N_e_i		= null;
		//at least one external action
		FormulaNode S_e_i		= null;
		//no disabled local action
		FormulaNode ND_e_i;

		FormulaNode localEvent		= null;		
		FormulaNode externalEvent 	= null;
		FormulaNode partialNode		= null;

		if(enabledEnvironmentActions.size() > 0){
			E_e_i		= exclusiveDisjunctSignals(enabledEnvironmentActions);
			N_e_i		= conjunctSignals(enabledEnvironmentActions, false);			
			if(externalEnvironmentActions.size() > 0){
				N_e_noti	= conjunctSignals(externalEnvironmentActions, false);
				localEvent	= conjunct(E_e_i, N_e_noti);
				S_e_i		= disjunctSignals(externalEnvironmentActions, true);
				externalEvent	= conjunct(N_e_i, S_e_i);
				partialNode	= disjunct(localEvent, externalEvent);
			}else{
				partialNode	= E_e_i;
			}
		}		

		/*
		if(allowSystemTurn){
			if(enabledEnvironmentActions.size() > 0){
				partialNode	= disjunct(partialNode, conjunct(N_e_i, getSystemTurn(true)));
			}else{
				partialNode	= getSystemTurn(true);			
			}
		}*/
		
		if(disabledEnvironmentActions.size() > 0){
			ND_e_i	= conjunctSignals(disabledEnvironmentActions, false);
			if(partialNode != null)
				partialNode = conjunct(partialNode, ND_e_i);
			else
				partialNode = ND_e_i;
		}

		return partialNode;
	}
	
	protected FormulaNode rightHandEnablingSystem(Set<SignalNode> environmentActions, Set<SignalNode> enabledSystemActions
			, Set<SignalNode> enabledAndExternalActions, Set<SignalNode> disabledSystemActions){
		//at least one environment action
		FormulaNode S_e		= null;
		//no enabled local action
		FormulaNode N_s_i	= conjunctSignals(enabledSystemActions, false);
		//no environment action
		FormulaNode N_e		= null;
		//only one enabled or external action
		FormulaNode EE_s_i	= exclusiveDisjunctSignals(enabledAndExternalActions);
		//no disabled local action
		FormulaNode ND_s_i	= null;
		
		FormulaNode envEvent		= null;
		FormulaNode localEvent		= null;
		FormulaNode externalEvent 	= null;
		FormulaNode sysEvent		= null;		
		FormulaNode partialNode		= null;
		
		if(enabledSystemActions.size() > 0){
			N_s_i	= conjunctSignals(enabledSystemActions, false);
			EE_s_i	= exclusiveDisjunctSignals(enabledAndExternalActions);		
		
			if(environmentActions.size()> 0){
				S_e		= disjunctSignals(environmentActions, true);
				N_e		= conjunctSignals(environmentActions, false);
				envEvent	= conjunct(S_e, N_s_i);
				sysEvent	= conjunct(N_e, EE_s_i);
				
				partialNode	= disjunct(envEvent, sysEvent);
			}else{
				partialNode	= EE_s_i;
			}
		}
			
		if(disabledSystemActions.size() > 0){
			ND_s_i	= conjunct(disabledSystemActions, false);
			if(partialNode == null)
				return ND_s_i;
			else
				return conjunct(partialNode, ND_s_i);
		}else{
			return partialNode;
		}
		
	}	
	
	//G(s_i -> X(s_i)) 	
	public FormulaNode deadlockKeepFormula(FormulaNode currentState){
		return always(imply(currentState, next(currentState)));
	}		
	
	//G(s_i && (at least one event to s_j up) -> X(s_j)) 
	public FormulaNode transitionFormula(FormulaNode currentState, Set<SignalNode> outgoingActions, FormulaNode nextState){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentState);
		leftSideNodes.add(disjunct(outgoingActions, true));
		return always(imply(conjunct(leftSideNodes), next(nextState)));
	}
	
	//G(s_i && one event to s_j up -> X(s_j)) 	
	public FormulaNode transitionFormula(FormulaNode currentState, SignalNode outgoingAction, FormulaNode nextState){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentState);
		leftSideNodes.add(initializeSignal(outgoingAction, true));
		return always(imply(conjunct(leftSideNodes), next(nextState)));
	}	
	
	// G(s_i && (at least one external up) -> X(s_i))
	public FormulaNode selfLoopFormula(FormulaNode currentState, Set<SignalNode> externalActions){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentState);
		if(externalActions.size() > 0)
			leftSideNodes.add(disjunct(externalActions, true));
		return always(imply(conjunct(leftSideNodes), next(currentState)));
	}	
}
