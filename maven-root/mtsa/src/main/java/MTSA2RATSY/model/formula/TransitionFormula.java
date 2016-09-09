package MTSA2RATSY.model.formula;

import MTSA2RATSY.model.ControllableType;

public class TransitionFormula extends Formula {
	protected Long fromState;
	protected Long toState;
	protected String action;
	
	public Long getFromState()	{	return fromState;	}
	public Long getToState()	{	return toState; 	}
	public String getAction()	{	return action;		}
	
	public TransitionFormula(String id, FormulaNode rootNode
			, Long fromState, String action, Long toState){
		super(id, rootNode, new ControllableType(true));
		
		this.fromState	= fromState;
		this.toState	= toState;
		this.action		= action;
	}
	
	public boolean involvesState(Long state){ return fromState == state || toState == state; }
}
