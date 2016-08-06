package MTSA2RATSY.util;

import java.util.HashSet;
import java.util.Set;

import MTSA2RATSY.adapter.FormulaBuilder;
import MTSA2RATSY.model.formula.FormulaNode;
import MTSA2RATSY.model.formula.SignalNode;
import MTSA2RATSY.model.signal.Signal;
import MTSSynthesis.ar.dc.uba.model.condition.AndFormula;
import MTSSynthesis.ar.dc.uba.model.condition.FluentPropositionalVariable;
import MTSSynthesis.ar.dc.uba.model.condition.NotFormula;
import MTSSynthesis.ar.dc.uba.model.condition.OrFormula;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;

public class MTSAFormulaAdapter {
	protected FormulaBuilder formulaBuilder;
	protected boolean expandFluents;
	
	public boolean getExpandFluents(){
		return expandFluents;
	}
	
	public MTSAFormulaAdapter(){
		this(false);
	}
	
	public MTSAFormulaAdapter(boolean expandFluents){
		
		formulaBuilder	= new FormulaBuilder();
		
		this.expandFluents	= expandFluents;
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
		if(!expandFluents){
			SignalNode signalNode	=  new SignalNode(new Signal(RATSYFormulaConstants.FLUENT_PREFIX + fluentFormula.getName(), true));
			return formulaBuilder.initializeSignal(signalNode, true);
		}else{
			Set<SignalNode>	fluentActionSignals	= new HashSet<SignalNode>();
			for(Symbol symbol : fluentFormula.getFluent().getInitiatingActions()){
				fluentActionSignals.add(new SignalNode(new Signal(symbol.toString(), true)));
			}
			return formulaBuilder.disjunctSignals(fluentActionSignals, true);	
		}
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
