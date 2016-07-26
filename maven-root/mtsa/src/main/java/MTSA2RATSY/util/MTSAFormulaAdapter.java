package MTSA2RATSY.util;

import MTSA2RATSY.adapter.FormulaBuilder;
import MTSA2RATSY.model.ControllableType;
import MTSA2RATSY.model.formula.Formula;
import MTSA2RATSY.model.formula.FormulaNode;
import MTSA2RATSY.model.formula.SignalNode;
import MTSA2RATSY.model.signal.Signal;
import MTSSynthesis.ar.dc.uba.model.condition.AndFormula;
import MTSSynthesis.ar.dc.uba.model.condition.FluentPropositionalVariable;
import MTSSynthesis.ar.dc.uba.model.condition.NotFormula;
import MTSSynthesis.ar.dc.uba.model.condition.OrFormula;

public class MTSAFormulaAdapter {
	protected FormulaBuilder formulaBuilder;
	
	public MTSAFormulaAdapter(){
		
		formulaBuilder	= new FormulaBuilder();
	}
	
	public FormulaNode getRATSYFormula(MTSSynthesis.ar.dc.uba.model.condition.Formula mtsaFormula){
		return translate(mtsaFormula);
	}
	
	public FormulaNode translate(NotFormula notFormula){
		return formulaBuilder.negate(translate(notFormula.getInnerFormula()));
	}
	
	public FormulaNode translate(OrFormula orFormula){
		return formulaBuilder.disjunct(translate(orFormula.getLeftFormula()), translate(orFormula.getRightFormula()));
	}
	
	public FormulaNode translate(AndFormula andFormula){
		return formulaBuilder.conjunct(translate(andFormula.getLeftFormula()), translate(andFormula.getRightFormula()));
	} 
	
	public FormulaNode translate(FluentPropositionalVariable fluentFormula){
		SignalNode signalNode	=  new SignalNode(new Signal(RATSYFormulaConstants.FLUENT_PREFIX + fluentFormula.getName(), true));
		
		return formulaBuilder.initializeSignal(signalNode, true);
	}
	
	public FormulaNode translate(MTSSynthesis.ar.dc.uba.model.condition.Formula formula){
		if(formula == MTSSynthesis.ar.dc.uba.model.condition.Formula.FALSE_FORMULA)
			return new SignalNode(RATSYFormulaConstants.FALSE_SIGNAL);
		if(formula == MTSSynthesis.ar.dc.uba.model.condition.Formula.TRUE_FORMULA)
			return new SignalNode(RATSYFormulaConstants.TRUE_SIGNAL);
		if(formula instanceof NotFormula)
			return translate((NotFormula)formula);
		if(formula instanceof OrFormula)
			return translate((OrFormula)formula);
		if(formula instanceof AndFormula)
			return translate((AndFormula)formula);
		if(formula instanceof FluentPropositionalVariable)
			return translate((FluentPropositionalVariable)formula);		
		return new SignalNode(new Signal(formula.toString(),true));
	}
}
