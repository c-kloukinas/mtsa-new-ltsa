package MTSA2RATSY.model.formula;

import MTSA2RATSY.model.ControllableType;

public class EnablingFormula extends Formula {
	protected String automatonName;
	protected Long fromState;
	protected Long toState;	
	protected String action;
	
	public String getAutomatonName()	{	return automatonName;	}
	public Long getFromState()	{	return fromState;	}
	public Long getToState()	{	return toState;	}	
	public String getAction()	{	return action;		}
	
	public EnablingFormula(String id, FormulaNode rootNode, ControllableType isControllable
			, String automatonName, Long fromState, Long toState, String action){
		super(id, rootNode, isControllable);
		
		this.automatonName	= automatonName;
		this.fromState	= fromState;
		this.toState	= toState;
		this.action		= action;
	}
	
	public boolean involvesState(Long state){ return fromState == state || toState == state; }
}
