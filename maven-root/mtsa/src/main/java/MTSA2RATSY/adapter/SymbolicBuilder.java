package MTSA2RATSY.adapter;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import MTSA2RATSY.model.ControllableType;
import MTSA2RATSY.model.SymbolicSpecification;
import MTSA2RATSY.model.formula.BinaryNode;
import MTSA2RATSY.model.formula.Formula;
import MTSA2RATSY.model.formula.FormulaNode;
import MTSA2RATSY.model.formula.Operator;
import MTSA2RATSY.model.formula.SignalNode;
import MTSA2RATSY.model.signal.Signal;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

public class SymbolicBuilder {
	public static String STATE_PREFIX		= "s_";
	public static String FLUENT_PREFIX		= "f_";
	
	protected MTSAWrapper 			wrapper;
	protected SymbolicSpecification specification;
	
	public MTSAWrapper getWrapper(){
		return wrapper;
	}
	
	public SymbolicSpecification getSpecification(){
		return specification;
	}
	
	public SymbolicBuilder(MTSAWrapper wrapper){
		this.wrapper		= wrapper;
		this.specification	= new SymbolicSpecification();
		
		buildSpecification();
	}
	
	protected void buildSpecification(){
		Map<String, LTS<Long, String>> ltss		= wrapper.getAllLTSs();
		Map<String, LTS<Long, String>> safety	= wrapper.getSafetyProcesses();
		Set<Fluent> fluentValues				= wrapper.getFluents();
		Set<Signal> signals						= new HashSet<Signal>();
		Set<String> controllableActions			= wrapper.getControllableActions();
		Set<String> nonControllableActions		= new HashSet<String>();
		Set<String> actions						= wrapper.getActions();
		//mapping-bookkeeping
		Map<String, Fluent> fluents				= new HashMap<String, Fluent>();
		Map<String, Signal> actionSignals		= new HashMap<String, Signal>();
		Map<String, Signal> fluentSignals		= new HashMap<String, Signal>();
		Map<String, Signal> stateSignals		= new HashMap<String, Signal>();
		
		for(Fluent fluent : fluentValues){
			fluents.put(fluent.getName(), fluent);
		}
		
		boolean controllable;
		
		//add action signals
		Signal currentSignal	= null;
		for(String action : actions){
			controllable	= controllableActions.contains(action);
			currentSignal	= new Signal(action, controllable);
			actionSignals.put(action, currentSignal);
			
			if(controllable){
				specification.addSystemSignal(currentSignal);
			}else{
				nonControllableActions.add(action);
				specification.addEnvironmentSignal(currentSignal);
			}
		}
		
		//add states signals
		for(String key:ltss.keySet()){
			LTS<Long, String> lts	= ltss.get(key);
			int stateCount	= lts.getStates().size();
			currentSignal	= new Signal(STATE_PREFIX + key, true, 1, stateCount);
			stateSignals.put(STATE_PREFIX + key, currentSignal);
			specification.addSystemSignal(currentSignal);
		}
		
		//add fluents states
		for(String key: fluents.keySet()){
			Fluent fluent	= fluents.get(key);
			currentSignal	= new Signal(FLUENT_PREFIX + fluent.getName(), true);
			stateSignals.put(FLUENT_PREFIX + fluent.getName(), currentSignal);			
			specification.addSystemSignal(currentSignal);
		}
		
		//dummy signals
		Signal trueSignal		= new Signal("1", true);
		Signal falseSignal		= new Signal("0", true);
		
		//operators
		Operator equalOperator	= new Operator("=");
		Operator andOperator	= new Operator("&amp;&amp;");
		Operator orOperator		= new Operator("||");

		BinaryNode leftNode		= null;
		BinaryNode currentNode	= null;
		
		//add initial formulas
		for(String key:fluents.keySet()){
			Fluent fluent	= fluents.get(key);
			currentNode	= new BinaryNode(equalOperator, new SignalNode(stateSignals.get(FLUENT_PREFIX + fluent.getName()))
					, new SignalNode(fluent.isInitialValue() ? trueSignal : falseSignal));
			if(leftNode == null){
				leftNode	= currentNode;
			}else{
				leftNode 	= new BinaryNode(andOperator, leftNode, currentNode);
			}
		}
		
		specification.addSystemInitialFormula(new Formula("init sys fluent formula", leftNode, new ControllableType(true)));		
		
		leftNode = null;
		
		for(String key:ltss.keySet()){
			currentNode	= new BinaryNode(equalOperator, new SignalNode(stateSignals.get(STATE_PREFIX + key)), new SignalNode(falseSignal));
			if(leftNode == null){
				leftNode	= currentNode;
			}else{
				leftNode 	= new BinaryNode(andOperator, leftNode, currentNode);
			}
		}		
		
		specification.addSystemInitialFormula(new Formula("init sys automata formula", leftNode, new ControllableType(true)));
		
		//add transition formulas
		for(String key:fluents.keySet()){
			Fluent fluent	= fluents.get(key);
			currentNode	= new BinaryNode(equalOperator, new SignalNode(stateSignals.get(FLUENT_PREFIX + fluent.getName()))
					, new SignalNode(fluent.isInitialValue() ? trueSignal : falseSignal));
			if(leftNode == null){
				leftNode	= currentNode;
			}else{
				leftNode 	= new BinaryNode(andOperator, leftNode, currentNode);
			}
		}
		
		specification.addSystemInitialFormula(new Formula("init sys fluent formula", leftNode, new ControllableType(true)));		
		
		leftNode = null;
		
		for(String key:ltss.keySet()){
			currentNode	= new BinaryNode(equalOperator, new SignalNode(stateSignals.get(STATE_PREFIX + key)), new SignalNode(falseSignal));
			if(leftNode == null){
				leftNode	= currentNode;
			}else{
				leftNode 	= new BinaryNode(andOperator, leftNode, currentNode);
			}
		}		
	
		
		//local/global alphabet
		//
		/*
		for(LTS<Long, String> lts : ltss){
		}
		*/
	}
	
}
