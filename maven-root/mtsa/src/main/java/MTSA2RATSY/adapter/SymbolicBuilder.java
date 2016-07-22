package MTSA2RATSY.adapter;

import java.io.FileNotFoundException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerConfigurationException;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.TransformerFactoryConfigurationError;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import javax.xml.transform.stream.StreamSource;

import com.google.common.collect.Sets;

import MTSA2RATSY.model.ControllableType;
import MTSA2RATSY.model.SymbolicSpecification;
import MTSA2RATSY.model.formula.BinaryNode;
import MTSA2RATSY.model.formula.Formula;
import MTSA2RATSY.model.formula.FormulaNode;
import MTSA2RATSY.model.formula.Operator;
import MTSA2RATSY.model.formula.SignalNode;
import MTSA2RATSY.model.formula.UnaryNode;
import MTSA2RATSY.model.signal.Signal;
import MTSA2RATSY.util.MTSAFormulaAdapter;
import MTSA2RATSY.util.RATSYFormulaConstants;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.game.model.Assume;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSSynthesis.controller.model.gr.GRGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTSConstants;

public class SymbolicBuilder {
	
	protected MTSAWrapper 			wrapper;
	protected SymbolicSpecification specification;
	
	//controllableType
	protected ControllableType controllableType;
	protected ControllableType nonControllableType;
	
	protected FormulaBuilder formulaBuilder;
	
	public MTSAWrapper getWrapper(){
		return wrapper;
	}
	
	public SymbolicSpecification getSpecification(){
		return specification;
	}
	
	public SymbolicBuilder(MTSAWrapper wrapper){
		this.wrapper		= wrapper;
		this.specification	= new SymbolicSpecification();
		
		initializeOperators();
	}
	
	protected void initializeOperators(){

		//controllable types
		controllableType	= new ControllableType(true);
		nonControllableType	= new ControllableType(false);
		formulaBuilder		= new FormulaBuilder();
	}
	
	protected void saveSpecification(String outputFileLocation){
		PrintWriter out;

		
		try {
			out = new PrintWriter(outputFileLocation);
			String description	= getSpecification().getXMLDescription();
			/*
			Transformer transformer = TransformerFactory.newInstance().newTransformer();
			transformer.setOutputProperty(OutputKeys.INDENT, "yes");
			transformer.setOutputProperty("{http://xml.apache.org/xslt}indent-amount", "2");
			//initialize StreamResult with File object to save to file
			StreamResult result = new StreamResult(new StringWriter());
			StreamSource source = new StreamSource(new StringReader(description));
			transformer.transform(source, result);
			String xmlString = result.getWriter().toString();		
			out.println(xmlString);
			*/
			out.print(description);
			out.close();
		} catch (FileNotFoundException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (TransformerFactoryConfigurationError e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}/* catch (TransformerException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		} catch (TransformerConfigurationException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}*/
	
	}
	
	public void buildSpecification(String outputFileLocation){
		
		FormulaBuilder fb	= formulaBuilder;		
		
		Map<String, LTS<Long, String>> ltss		= wrapper.getAllLTSs();
		Map<String, LTS<Long, String>> safety	= wrapper.getSafetyProcesses();
		Set<Fluent> fluentValues				= wrapper.getFluents();
		Set<String> controllableActions			= wrapper.getControllableActions();
		Set<String> nonControllableActions		= new HashSet<String>();
		Set<String> actions						= wrapper.getActions();
		GRGoal<Long> grGoal						= wrapper.getGRGoal();
		GRControllerGoal<String> grControllerGoal	= wrapper.getGRControllerGoal();
		
		Set<SignalNode> signals;
		Set<SignalNode> controllableSignals;
		Set<SignalNode> nonControllableSignals;
		
		//mapping-bookkeeping
		Map<String, Fluent> fluents				= new HashMap<String, Fluent>();
		Map<String, SignalNode> actionSignals		= new HashMap<String, SignalNode>();
		Map<String, SignalNode> fluentSignals		= new HashMap<String, SignalNode>();
		Map<String, SignalNode> stateSignals		= new HashMap<String, SignalNode>();
		Map<String, Set<String>> automataAlphabet	= new HashMap<String, Set<String>>();
		Map<String, Set<SignalNode>> automataControllableAlphabet		= new HashMap<String, Set<SignalNode>>();
		Map<String, Set<SignalNode>> automataNonControllableAlphabet	= new HashMap<String, Set<SignalNode>>();
		Map<String, Set<String>> automataNAlphabet	= new HashMap<String, Set<String>>();
		Map<String, Set<String>> fluentAlphabet		= new HashMap<String, Set<String>>();
		Map<String, Set<String>> fluentNAlphabet	= new HashMap<String, Set<String>>();
		
		Map<String, Map<Long, Set<SignalNode>>> automataOutoingControllableActions		= new HashMap<String, Map<Long,Set<SignalNode>>>();
		Map<String, Map<Long, Set<SignalNode>>> automataOutoingNonControllableActions	= new HashMap<String, Map<Long,Set<SignalNode>>>();
		
		boolean controllable;		
		//add action signals
		Signal currentSignal	= null;
		for(String action : actions){
			controllable	= controllableActions.contains(action);
			currentSignal	= new Signal(action, controllable);
			actionSignals.put(action, new SignalNode(currentSignal));
			
			if(controllable){
				specification.addSystemSignal(currentSignal);
			}else{
				nonControllableActions.add(action);
				specification.addEnvironmentSignal(currentSignal);
			}
		}		
		
		signals				= fb.createSignalsFromActions(actions, actionSignals);
		controllableSignals		= fb.createSignalsFromActions(controllableActions, actionSignals);
		nonControllableSignals	= Sets.difference(signals,  controllableSignals);
		
		for(Fluent fluent : fluentValues){
			fluents.put(fluent.getName(), fluent);
		}
		
		
		//initialize automata-alphabet dictionaries
		for(String key:ltss.keySet()){
			LTS<Long, String> lts	= ltss.get(key);
			lts.removeAction(MTSConstants.TAU);
			automataAlphabet.put(key, lts.getActions());
			automataControllableAlphabet.put(key,  fb.createSignalsFromActions(Sets.intersection(controllableActions, lts.getActions()), actionSignals));
			automataNonControllableAlphabet.put(key, fb.createSignalsFromActions(Sets.difference(lts.getActions(), controllableActions), actionSignals));
			automataNAlphabet.put(key, Sets.difference(actions, lts.getActions()));
			
			automataOutoingControllableActions.put(key,  new HashMap<Long,Set<SignalNode>>());
			automataOutoingNonControllableActions.put(key,  new HashMap<Long,Set<SignalNode>>());
			
			//initialize outgoing actions structures
			for(Long fromState : lts.getTransitions().keySet()){
				Set<SignalNode> controllableOutgoingActions		= new HashSet<SignalNode>();
				Set<SignalNode> nonControllableOutgoingActions	= new HashSet<SignalNode>();
				
				//add next transitions
				Iterator<Pair<String, Long>> currentRelationIterator	= lts.getTransitions().get(fromState).iterator();
				Set<SignalNode> enabledLocalActions						= new HashSet<SignalNode>();
				
				while(currentRelationIterator.hasNext()){
					Pair<String,Long> currentPair	= currentRelationIterator.next();
					String currentAction			= currentPair.getFirst();
					
					if(controllableActions.contains(currentAction)){
						controllableOutgoingActions.add(actionSignals.get(currentAction));
					}else{
						nonControllableOutgoingActions.add(actionSignals.get(currentAction));
					}
				}

				automataOutoingControllableActions.get(key).put(fromState, controllableOutgoingActions);
				automataOutoingNonControllableActions.get(key).put(fromState, nonControllableOutgoingActions);
			}
		}		

		Set<String> fluentActions;
		
		//initialize fluent-alphabet dictionaries
		for(String key: fluents.keySet()){
			Fluent fluent	= fluents.get(key);
			fluentActions	= new HashSet<String>();
			for(Symbol symbol: fluent.getInitiatingActions()){
				
				fluentActions.add(symbol.toString());
			}
			for(Symbol symbol: fluent.getTerminatingActions()){
				fluentActions.add(symbol.toString());
			}			
			fluentAlphabet.put(key, fluentActions);
			
			fluentNAlphabet.put(key, Sets.difference(actions, fluentActions));
		}				
		
		//add states signals
		for(String key:ltss.keySet()){
			LTS<Long, String> lts	= ltss.get(key);
			int stateCount	= lts.getStates().size();
			currentSignal	= new Signal(RATSYFormulaConstants.STATE_PREFIX + key, true, 1, stateCount, true);
			stateSignals.put(RATSYFormulaConstants.STATE_PREFIX + key, new SignalNode(currentSignal));
			specification.addSystemSignal(currentSignal);
		}
		
		//add fluents states
		for(String key: fluents.keySet()){
			Fluent fluent	= fluents.get(key);
			currentSignal	= new Signal(RATSYFormulaConstants.FLUENT_PREFIX + fluent.getName(), true, true);
			stateSignals.put(RATSYFormulaConstants.FLUENT_PREFIX + fluent.getName(), new SignalNode(currentSignal));			
			specification.addSystemSignal(currentSignal);
		}
		
		BinaryNode leftNode		= null;
		BinaryNode currentNode	= null;
		BinaryNode nextNode		= null;
		SignalNode	currentSignalNode;

		//add fluent formulas
		for(String key:fluents.keySet()){
			Fluent fluent	= fluents.get(key);
			
			Set<SignalNode> initiatingSignals	= new HashSet<SignalNode>();
			Set<SignalNode> initiatingControllableSignals		= new HashSet<SignalNode>();
			Set<SignalNode> initiatingNonControllableSignals	= new HashSet<SignalNode>();
			Set<SignalNode> terminatingSignals	= new HashSet<SignalNode>();
			Set<SignalNode> terminatingControllableSignals		= new HashSet<SignalNode>();
			Set<SignalNode> terminatingNonControllableSignals	= new HashSet<SignalNode>();
			Set<SignalNode> fluentActionSignals	= new HashSet<SignalNode>();
			Set<SignalNode> externalSignals		= new HashSet<SignalNode>();
			
			//construct signalNode structs
			for(Symbol symbol: fluent.getInitiatingActions()){
				currentSignalNode	= actionSignals.get(symbol.toString());
				initiatingSignals.add(currentSignalNode);
				fluentActionSignals.add(currentSignalNode);
				if(controllableActions.contains(symbol.toString())){
					initiatingControllableSignals.add(currentSignalNode);
				}else{
					initiatingNonControllableSignals.add(currentSignalNode);
				}
			}
			
			for(Symbol symbol: fluent.getTerminatingActions()){
				currentSignalNode	= actionSignals.get(symbol.toString());
				terminatingSignals.add(currentSignalNode);
				fluentActionSignals.add(currentSignalNode);
				if(controllableActions.contains(symbol.toString())){
					terminatingControllableSignals.add(currentSignalNode);
				}else{
					terminatingNonControllableSignals.add(currentSignalNode);
				}
			}		
			
			for(String action: fluentNAlphabet.get(fluent.getName())){
				externalSignals.add(actionSignals.get(action));
			}
			
			//define current and next node (states)
			currentNode	= new BinaryNode(RATSYFormulaConstants.EQUAL_OPERATOR, stateSignals.get(RATSYFormulaConstants.FLUENT_PREFIX + fluent.getName())
					, new SignalNode(fluent.isInitialValue() ? RATSYFormulaConstants.TRUE_SIGNAL : RATSYFormulaConstants.FALSE_SIGNAL), false);
			nextNode	= new BinaryNode(RATSYFormulaConstants.EQUAL_OPERATOR, stateSignals.get(RATSYFormulaConstants.FLUENT_PREFIX + fluent.getName())
					, new SignalNode(fluent.isInitialValue() ? RATSYFormulaConstants.FALSE_SIGNAL : RATSYFormulaConstants.TRUE_SIGNAL), false);
			
			//add initial formulas
			specification.addSystemInitialFormula(new Formula("init sys fluent " + fluent.getName() + " formula", fb.initialFormula(currentNode, initiatingSignals, fluentActionSignals, externalSignals)
					, new ControllableType(true)));					
			
			//adding transition formulas
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " initiating sys trans", fb.transitionFormula(currentNode
					, initiatingSignals, nextNode), controllableType));
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " terminating sys trans",fb.transitionFormula(nextNode
					, terminatingSignals, currentNode), controllableType));
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " external event supressing trans",fb.selfLoopFormula(currentNode
					, externalSignals), controllableType));
			
			//adding enabling formulas
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " initiating env enabling", fb.enablingFormula(currentNode, initiatingSignals, terminatingNonControllableSignals
					, initiatingNonControllableSignals), nonControllableType));
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " initiating sys enabling", fb.enablingFormula(currentNode, initiatingSignals
					, terminatingNonControllableSignals, terminatingControllableSignals, initiatingControllableSignals), controllableType));			
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " terminating env enabling", fb.enablingFormula(nextNode, terminatingSignals, initiatingNonControllableSignals
					, terminatingNonControllableSignals), nonControllableType));
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " terminating sys enabling", fb.enablingFormula(nextNode, terminatingSignals
					, initiatingNonControllableSignals, initiatingControllableSignals, terminatingControllableSignals), controllableType));
		}
		
		//add automata transition formulas
		for(String key:ltss.keySet()){
			LTS<Long, String> lts			= ltss.get(key);
			SignalNode automatonSignalNode	= stateSignals.get(RATSYFormulaConstants.STATE_PREFIX + key);
			
			Set<SignalNode> automatonSignals	= new HashSet<SignalNode>();
			Set<SignalNode> externalSignals		= new HashSet<SignalNode>();			
			
			for(String action: automataAlphabet.get(key)){
				automatonSignals.add(actionSignals.get(action));
			}			

			for(String action: automataNAlphabet.get(key)){
				externalSignals.add(actionSignals.get(action));
			}						
			
			for(Long fromState : lts.getTransitions().keySet()){
				//add next transitions
				Iterator<Pair<String, Long>> currentRelationIterator	= lts.getTransitions().get(fromState).iterator();
				Set<SignalNode> enabledLocalActions						= new HashSet<SignalNode>();
				
				while(currentRelationIterator.hasNext()){
					Pair<String,Long> currentPair	= currentRelationIterator.next();
					String currentAction			= currentPair.getFirst();
					Long toState					= currentPair.getSecond();
					
					//Set<SignalNode> outgoingEnvActions	= automataOutoingNonControllableActions.get(key).get(toState);
					Set<SignalNode> exclusiveEnvActions	= Sets.difference(automataNonControllableAlphabet.get(key), automataOutoingNonControllableActions.get(key).get(toState));
					Set<SignalNode> disabledEnvActions	= Sets.difference(nonControllableSignals, exclusiveEnvActions);
					
					Set<SignalNode> exclusiveSysActions	= Sets.difference(automataControllableAlphabet.get(key), automataOutoingControllableActions.get(key).get(toState));
					Set<SignalNode> disabledSysActions	= Sets.difference(controllableSignals, exclusiveSysActions);
					
					
					currentNode	= fb.initializeNumericSignal(automatonSignalNode , fromState);
					nextNode	= fb.initializeNumericSignal(automatonSignalNode , toState);
					
					specification.addSystemSafetyFormula(new Formula(key + " " + String.valueOf(fromState) + " " + currentAction + " sys trans to " + 
							String.valueOf(toState), fb.transitionFormula(currentNode
							, actionSignals.get(currentAction), nextNode), controllableType));
					//add enabling transition
					specification.addSystemSafetyFormula(new Formula(key + " " + String.valueOf(fromState) + " " + currentAction + " sys trans to " + 
							String.valueOf(toState) + " env enabling", fb.enablingFormula(currentNode, actionSignals.get(currentAction)
							, exclusiveEnvActions
							, disabledEnvActions), nonControllableType));
					specification.addSystemSafetyFormula(new Formula(key + " " + String.valueOf(fromState) + " " + currentAction + " sys trans to " + 
							String.valueOf(toState) + " sys enabling", fb.enablingFormula(currentNode, actionSignals.get(currentAction)
							, exclusiveEnvActions, exclusiveSysActions, disabledSysActions), controllableType));					
				}
				//add self loop transition
				specification.addSystemSafetyFormula(new Formula(key + " " + String.valueOf(fromState) + " external event supressing trans",fb.selfLoopFormula(currentNode
						, externalSignals), controllableType));
			}
		}
		
		//add assumptions
		
		MTSAFormulaAdapter formulaAdapter	= new MTSAFormulaAdapter();
		
		Iterator<MTSSynthesis.ar.dc.uba.model.condition.Formula> assumeIterator	= grControllerGoal.getAssumptions().iterator();
		while(assumeIterator.hasNext()){
			MTSSynthesis.ar.dc.uba.model.condition.Formula assumption	= assumeIterator.next();
			specification.addEnvironmentLivenessFormula(new Formula("Assumption " + assumption.toString()
					, fb.always(fb.eventually(formulaAdapter.getRATSYFormula(assumption)))
					, nonControllableType));
		}
		
		Iterator<MTSSynthesis.ar.dc.uba.model.condition.Formula> guaranteesIterator = grControllerGoal.getGuarantees().iterator();
		while(guaranteesIterator.hasNext()){
			MTSSynthesis.ar.dc.uba.model.condition.Formula guarantee	= guaranteesIterator.next();
			specification.addSystemLivenessFormula(new Formula("Goal " + guarantee.toString()
			, fb.always(fb.eventually(formulaAdapter.getRATSYFormula(guarantee)))
			, controllableType));
		}
		
		
		//add goals
		
		saveSpecification(outputFileLocation);
	}
	

}
