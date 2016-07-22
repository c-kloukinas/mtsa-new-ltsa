package MTSA2RATSY.adapter;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.google.common.collect.Sets;

import MTSA2RATSY.model.formula.BinaryNode;
import MTSA2RATSY.model.formula.FormulaNode;
import MTSA2RATSY.model.formula.Operator;
import MTSA2RATSY.model.formula.SignalNode;
import MTSA2RATSY.model.formula.UnaryNode;
import MTSA2RATSY.model.signal.Signal;
import MTSA2RATSY.util.RATSYFormulaConstants;

public class FormulaBuilder {
	public FormulaBuilder(){}
	
	
	public Set<SignalNode> createSignalsFromActions(Set<String> actions, Map<String, SignalNode> actionSignals){
		Set<SignalNode> signalNodes	= new HashSet<SignalNode>();
				
		for(String action : actions){
			signalNodes.add(actionSignals.get(action));
		}
		
		return signalNodes;
	}
	
	//utility methods for formula handling
	public BinaryNode initializeSignal(SignalNode signalNode, boolean value){
		return new BinaryNode(RATSYFormulaConstants.EQUAL_OPERATOR, signalNode, new SignalNode(value? RATSYFormulaConstants.TRUE_SIGNAL : RATSYFormulaConstants.FALSE_SIGNAL), false);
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
		return new BinaryNode(RATSYFormulaConstants.AND_OPERATOR, leftNode, rightNode, false);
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
			currentSubFormula	= new HashSet<FormulaNode>();
			currentSubFormula.add(initializeSignal(node, value));
		}
		
		return conjunct(currentSubFormula);		
	}	
	
	public FormulaNode disjunct(FormulaNode leftNode, FormulaNode rightNode){
		return new BinaryNode(RATSYFormulaConstants.OR_OPERATOR, leftNode, rightNode, false);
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
			currentSubFormula	= new HashSet<FormulaNode>();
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
				if(node2.getSignal().getID().equals(node2.getSignal().getID()))
					continue;
				currentSubFormula.add(initializeSignal(node2, false));	
			}	
			formulaConjunction.add(conjunct(currentSubFormula));
		}
		
		return disjunct(formulaConjunction);
	}

	//(s_i && (only one outgoing event) && (none of the other local events) || (none local && at least one external) 
	public FormulaNode initialFormula(FormulaNode currentStateNode, Set<SignalNode> outgoingNodes, Set<SignalNode> completeNodes, Set<SignalNode> disabledNodes){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentStateNode);
		leftSideNodes.add(exclusiveDisjunctSignals(outgoingNodes));
		if(completeNodes.size() > 0)
			leftSideNodes.add(conjunctSignals(Sets.difference(completeNodes,  outgoingNodes), false));
		if(disabledNodes.size() > 0)
			return disjunct(conjunct(leftSideNodes), conjunct(disjunctSignals(disabledNodes,true),conjunctSignals(completeNodes, false)));
		else
			return conjunct(leftSideNodes);
	}	
	
	//G(s_i && one event to s_j up -> X(only one of the outgoing if there's anay and none of the others)) 	 FOR ENV THETA
	public FormulaNode enablingFormula(FormulaNode currentStateNode, SignalNode outgoingNode, Set<SignalNode> exclusiveEnvNodes, Set<SignalNode> disabledEnvNodes){
		Set<SignalNode> dummySet	= new HashSet<SignalNode>();
		dummySet.add(outgoingNode);
		return enablingFormula(currentStateNode, dummySet, exclusiveEnvNodes, disabledEnvNodes);
	}	
	
	//G(s_i && (at least one event to s_j up) -> X(only one of the outgoing if there's any and none of the others)) 	 FOR ENV THETA
	public FormulaNode enablingFormula(FormulaNode currentStateNode, Set<SignalNode> outgoingNodes, Set<SignalNode> exclusiveEnvNodes, Set<SignalNode> disabledEnvNodes){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentStateNode);
		leftSideNodes.add(disjunctSignals(outgoingNodes, true));
		
		FormulaNode rightSideNode		= null;
		if(exclusiveEnvNodes.size() > 0){//set one exclusive outgoing event
			if(disabledEnvNodes.size() > 0){
				rightSideNode				= next(conjunct(exclusiveDisjunctSignals(exclusiveEnvNodes), conjunctSignals(disabledEnvNodes, false)));
			}else{
				rightSideNode				= next(exclusiveDisjunctSignals(exclusiveEnvNodes));
			}
		}else{//if no outgoing event is enabled just let them down
			rightSideNode				= next(conjunctSignals(disabledEnvNodes, false));
		}
		
		return always(imply(conjunct(leftSideNodes), rightSideNode));
	}		

	//G(s_i && one event to s_j up -> X(only one of the outgoing while none of the others || at least one of the external others)) 	FOR SYS THETA
	public FormulaNode enablingFormula(FormulaNode currentStateNode, SignalNode outgoingNode, Set<SignalNode> envNodes
			, Set<SignalNode> exclusiveSysNodes, Set<SignalNode> disabledSysNodes){
		Set<SignalNode> dummySet	= new HashSet<SignalNode>();
		dummySet.add(outgoingNode);
		
		return enablingFormula(currentStateNode, dummySet, envNodes, exclusiveSysNodes, disabledSysNodes);
	}
	
	//G(s_i && (at least one event to s_j up) -> X(only one of the outgoing while none of the others || at least one of the external others)) 	FOR SYS THETA
	public FormulaNode enablingFormula(FormulaNode currentStateNode, Set<SignalNode> outgoingNodes, Set<SignalNode> envNodes
			, Set<SignalNode> exclusiveSysNodes, Set<SignalNode> disabledSysNodes){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();

		leftSideNodes.add(currentStateNode);
		leftSideNodes.add(disjunctSignals(outgoingNodes, true));
		
		FormulaNode rightSideNode		= null;
		if(exclusiveSysNodes.size() > 0){//set one exclusive outgoing event
			if(envNodes.size() > 0){
				if(disabledSysNodes.size() > 0){
					rightSideNode			= next(disjunct(imply(conjunctSignals(envNodes, false), exclusiveDisjunctSignals(exclusiveSysNodes))
							, conjunctSignals(disabledSysNodes, false)));
				}else{
					rightSideNode			= next(imply(conjunctSignals(envNodes, false), exclusiveDisjunctSignals(exclusiveSysNodes)));
				}
			}else{
				if(disabledSysNodes.size() > 0){
					rightSideNode			= next(disjunct(exclusiveDisjunctSignals(exclusiveSysNodes), conjunctSignals(disabledSysNodes, false)));
				}else{
					rightSideNode			= next(exclusiveDisjunctSignals(exclusiveSysNodes));
				}
			}
		}else{//if no outgoing event is enabled just let them down
			rightSideNode				= next(conjunctSignals(disabledSysNodes, false));
		}		
		
		return always(imply(conjunct(leftSideNodes), rightSideNode));
	}	
	
	
	//G(s_i && (at least one event to s_j up) -> X(s_j)) 
	public FormulaNode transitionFormula(FormulaNode currentStateNode, Set<SignalNode> outgoingNodes, FormulaNode nextStateNode){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentStateNode);
		leftSideNodes.add(disjunct(outgoingNodes, true));
		return always(imply(conjunct(leftSideNodes), next(nextStateNode)));
	}
	
	//G(s_i && one event to s_j up -> X(s_j)) 	
	public FormulaNode transitionFormula(FormulaNode currentStateNode, SignalNode outgoingNode, FormulaNode nextStateNode){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentStateNode);
		leftSideNodes.add(initializeSignal(outgoingNode, true));
		return always(imply(conjunct(leftSideNodes), next(nextStateNode)));
	}	
	
	// G(s_i && (at least one external up) -> X(s_i))
	public FormulaNode selfLoopFormula(FormulaNode currentStateNode, Set<SignalNode> externalNodes){
		Set<FormulaNode> leftSideNodes	= new HashSet<FormulaNode>();
		leftSideNodes.add(currentStateNode);
		if(externalNodes.size() > 0)
			leftSideNodes.add(disjunct(externalNodes, true));
		return always(imply(conjunct(leftSideNodes), next(currentStateNode)));
	}	
}
