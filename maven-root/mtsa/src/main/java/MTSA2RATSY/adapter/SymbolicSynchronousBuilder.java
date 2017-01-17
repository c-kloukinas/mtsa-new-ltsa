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
import MTSA2RATSY.model.MTSAAction;
import MTSA2RATSY.model.SymbolicSpecification;
import MTSA2RATSY.model.formula.BinaryNode;
import MTSA2RATSY.model.formula.BooleanNode;
import MTSA2RATSY.model.formula.EnablingFormula;
import MTSA2RATSY.model.formula.Formula;
import MTSA2RATSY.model.formula.FormulaNode;
import MTSA2RATSY.model.formula.Operator;
import MTSA2RATSY.model.formula.SignalNode;
import MTSA2RATSY.model.formula.TransitionFormula;
import MTSA2RATSY.model.formula.UnaryNode;
import MTSA2RATSY.model.signal.Signal;
import MTSA2RATSY.util.MTSAFormulaAdapter;
import MTSA2RATSY.util.RATSYFormulaConstants;
import MTSA2RATSY.util.RATSYSanitizer;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.game.model.Assume;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSSynthesis.controller.model.gr.GRGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTSConstants;

public class SymbolicSynchronousBuilder extends SymbolicBuilder{
	public static String WHOLE_ENVIRONMENT_NAME		= "env";

	protected boolean useOnlyEnvironment;
	protected boolean expandFluents;
	
	
	protected Map<String, LTS<Long, String>> ltss;
	protected Map<String, LTS<Long, String>> safety;
	protected Set<Fluent> fluentValues;
	protected Set<String> controllableActions;
	protected Set<String> nonControllableActions;
	protected Set<String> actions;
	protected GRGoal<Long> grGoal;
	protected GRControllerGoal<String> grControllerGoal;	
	
	public SymbolicSynchronousBuilder(MTSAWrapper wrapper){
		this(wrapper, true, true);
	}
	
	public SymbolicSynchronousBuilder(MTSAWrapper wrapper, boolean useOnlyEnvironment, boolean expandFluents){
		super(wrapper);
		
		this.expandFluents			= expandFluents;
		this.useOnlyEnvironment		= useOnlyEnvironment;
		controllableActions			= wrapper.getControllableActions();
		nonControllableActions		= new HashSet<String>();
		actions						= wrapper.getActions();
		grGoal						= wrapper.getGRGoal();
		grControllerGoal			= wrapper.getGRControllerGoal();
		
		//could be removed for compositional approach
		
		ltss						= new HashMap<String, LTS<Long, String>>();
		ltss.put(WHOLE_ENVIRONMENT_NAME, wrapper.getEnvironment());
		safety						= new HashMap<String, LTS<Long, String>>();
		fluentValues				= new HashSet<Fluent>();
		
		/*
		if(useOnlyEnvironment){
			ltss		= new HashMap<String, LTS<Long, String>>();
			ltss.put(WHOLE_ENVIRONMENT_NAME, wrapper.getEnvironment());
			safety		= new HashMap<String, LTS<Long, String>>();
			fluentValues= new HashSet<Fluent>();
		}else{
			ltss		= wrapper.getAllLTSs();
			safety		= wrapper.getSafetyProcesses();
			fluentValues= wrapper.getFluents();		
		}	*/
		
	}
		
	public void primitiveBuildSpecification(String outputFileLocation, String simplifiedOutputFileLocation){
		int wholeEnvironmentStateCount	= 0;

		FormulaBuilder fb	= formulaBuilder;		
		
		Set<SignalNode> signals;
		Set<SignalNode> controllableSignals;
		Set<SignalNode> nonControllableSignals;
		
		//mapping-bookkeeping
		Map<String, Fluent> fluents				= new HashMap<String, Fluent>();
		Map<String, SignalNode> actionSignals		= new HashMap<String, SignalNode>();
		Map<String, SignalNode> controllableActionSignals				= new HashMap<String, SignalNode>();
		Map<String, SignalNode> nonControllableActionSignals			= new HashMap<String, SignalNode>();
		Map<String, SignalNode> fluentSignals		= new HashMap<String, SignalNode>();
		Map<String, SignalNode> stateSignals		= new HashMap<String, SignalNode>();
		Map<String, Set<String>> automataAlphabet	= new HashMap<String, Set<String>>();
		Map<String, Set<SignalNode>> automataControllableAlphabet		= new HashMap<String, Set<SignalNode>>();
		Map<String, Set<SignalNode>> automataNonControllableAlphabet	= new HashMap<String, Set<SignalNode>>();
		Map<String, Set<String>> automataExternalAlphabet				= new HashMap<String, Set<String>>();
		Map<String, Set<String>> automataExternalControllableAlphabet	= new HashMap<String, Set<String>>();
		Map<String, Set<String>> automataExternalNonControllableAlphabet= new HashMap<String, Set<String>>();
		Map<String, Set<SignalNode>> automataExternalSignals				= new HashMap<String, Set<SignalNode>>();
		Map<String, Set<SignalNode>> automataExternalControllableSignals	= new HashMap<String, Set<SignalNode>>();
		Map<String, Set<SignalNode>> automataExternalNonControllableSignals= new HashMap<String, Set<SignalNode>>();		
		Map<String, Set<String>> fluentAlphabet		= new HashMap<String, Set<String>>();
		Map<String, Set<String>> fluentNAlphabet	= new HashMap<String, Set<String>>();
		Map<String, Set<FormulaNode>> deadlockStates= new HashMap<String,Set<FormulaNode>>(); 
		
		Map<String, Map<Long, Set<SignalNode>>> automataOutoingControllableActions		= new HashMap<String, Map<Long,Set<SignalNode>>>();
		Map<String, Map<Long, Set<SignalNode>>> automataOutoingNonControllableActions	= new HashMap<String, Map<Long,Set<SignalNode>>>();
		
		boolean controllable;		
		//add action signals
		Signal currentSignal	= null;
		SignalNode	currentSignalNode	= null;
		
		for(String action : actions){
			controllable	= controllableActions.contains(action);
			currentSignal	= new Signal(action, controllable);
			currentSignalNode	= new SignalNode(currentSignal);
			actionSignals.put(action, currentSignalNode);
			
			if(controllable){
				controllableActions.add(action);
				controllableActionSignals.put(action, currentSignalNode);
				specification.addSystemSignal(currentSignal);
				
			}else{
				nonControllableActions.add(action);
				nonControllableActionSignals.put(action, currentSignalNode);
				specification.addEnvironmentSignal(currentSignal);
			}
		}		
		
		signals				= fb.createSignalsFromActions(actions, actionSignals);
		controllableSignals		= fb.createSignalsFromActions(controllableActions, actionSignals);
		nonControllableSignals	= Sets.difference(signals,  controllableSignals);

		/*
		//SYSTEM TURN MANAGEMENT
		specification.addEnvironmentSignal(RATSYFormulaConstants.SYSTEM_TURN_SIGNAL);
		specification.addEnvironmentInitialFormula(new Formula("init system turn", 
				fb.getSystemTurn(false), nonControllableType));		
		specification.addEnvironmentSafetyFormula(new Formula("system turn release", 
				fb.always(fb.imply(fb.getSystemTurn(true), fb.next(fb.getSystemTurn(false))))
				, nonControllableType));
		//CANT PULL TURN IF NO ENV ACTION TAKEN
		specification.addEnvironmentSafetyFormula(new Formula("system turn keep up", 
				fb.always(fb.imply(fb.conjunct(fb.getSystemTurn(true), fb.conjunctSignals(nonControllableSignals, false))
						, fb.next(fb.getSystemTurn(true))))
				, nonControllableType));		
		//CANT PUSH TURN IF ENV ACTION TAKEN
		specification.addEnvironmentSafetyFormula(new Formula("system turn keep down", 
				fb.always(fb.imply(fb.conjunct(fb.getSystemTurn(false), fb.disjunctSignals(nonControllableSignals, true))
						, fb.next(fb.getSystemTurn(false))))
				, nonControllableType));
		*/
		
		for(Fluent fluent : fluentValues){
			fluents.put(fluent.getName(), fluent);
		}
		
		//initialize automata-alphabet dictionaries
		for(String key:ltss.keySet()){
			LTS<Long, String> lts									= ltss.get(key);

			Set<String> actions										= lts.getActions();
			
			automataAlphabet.put(key, actions);
			automataControllableAlphabet.put(key,  fb.createSignalsFromActions(Sets.intersection(controllableActions, actions), actionSignals));
			automataNonControllableAlphabet.put(key, fb.createSignalsFromActions(Sets.difference(actions, controllableActions), actionSignals));
			Set<String> automatonExternalAlphabet					= Sets.difference(actions, actions);
			automataExternalAlphabet.put(key, automatonExternalAlphabet);
			Set<String> automatonControllableExternalAlphabet		= Sets.intersection(controllableActions, automatonExternalAlphabet);
			automataExternalControllableAlphabet.put(key, automatonControllableExternalAlphabet);
			Set<String> automatonNonControllableExternalAlphabet	= Sets.difference(automatonExternalAlphabet, controllableActions);
			automataExternalNonControllableAlphabet.put(key, automatonNonControllableExternalAlphabet);
			
			Set<SignalNode>	automatonExternalSignals				= new HashSet<SignalNode>();
			Set<SignalNode>	automatonControllableExternalSignals	= new HashSet<SignalNode>();
			Set<SignalNode>	automatonNonControllableExternalSignals	= new HashSet<SignalNode>();
			
			for(String action : automatonExternalAlphabet){
				automatonExternalSignals.add(actionSignals.get(action));
				if(controllableActions.contains(action)){
					automatonControllableExternalSignals.add(actionSignals.get(action));	
				}else{
					automatonNonControllableExternalSignals.add(actionSignals.get(action));
				}
			}
			automataExternalSignals.put(key, automatonExternalSignals);
			automataExternalControllableSignals.put(key, automatonControllableExternalSignals);
			automataExternalNonControllableSignals.put(key, automatonNonControllableExternalSignals);
			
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
					
					SignalNode actionSignal			= actionSignals.get(currentAction);
					
					if(actionSignal == null)
						continue;
					
					if(controllableActions.contains(currentAction)){
						controllableOutgoingActions.add(actionSignal);
					}else{
						nonControllableOutgoingActions.add(actionSignal);
					}
				}

				automataOutoingControllableActions.get(key).put(fromState, controllableOutgoingActions);
				automataOutoingNonControllableActions.get(key).put(fromState, nonControllableOutgoingActions);
			}
		}		
		
		for(String key : automataAlphabet.keySet()){
			for(String action : automataAlphabet.get(key)){
				specification.addAction(new MTSAAction(RATSYSanitizer.getInstance().sanitizeSignal(action), controllableActions.contains(action)));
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
			if(FormulaBuilder.USE_INT_VALUED_STATE){
				int stateCount	= lts.getStates().size();
				currentSignal	= new Signal(key + "_s", true, 0, stateCount-1, true);
				stateSignals.put(key + "_s", new SignalNode(currentSignal));
				specification.addSystemSignal(currentSignal);
			}else{
				int stateCount	= lts.getStates().size();
				currentSignal	= new Signal(RATSYFormulaConstants.STATE_PREFIX + key, true, 0, stateCount-1, true);
				stateSignals.put(RATSYFormulaConstants.STATE_PREFIX + key, new SignalNode(currentSignal));
				Set<Signal> automatonStateSignals	= formulaBuilder.initializeStateSignals(key, stateCount);
				
				for(Signal signal: automatonStateSignals){
					specification.addSystemSignal(signal);
				}
				
				if(formulaBuilder.impossibleStatesCount(stateCount) > 0){
					specification.addSystemSafetyFormula(new Formula("restrict forbidden states"
							, formulaBuilder.avoidImpossibleStates(key, stateCount)
							, controllableType));
				}
			}
		}
		
		//add fluents states
		for(String key: fluents.keySet()){
			Fluent fluent	= fluents.get(key);
			currentSignal	= new Signal(RATSYFormulaConstants.FLUENT_PREFIX + fluent.getName(), true, true);
			stateSignals.put(RATSYFormulaConstants.FLUENT_PREFIX + fluent.getName(), new SignalNode(currentSignal));
			specification.addSystemSignal(currentSignal);
		}
		
		FormulaNode leftNode		= null;
		FormulaNode currentNode	= null;
		FormulaNode nextNode		= null;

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
			Set<SignalNode> fluentNonControllableSignals		= new HashSet<SignalNode>();
			Set<SignalNode> externalSignals		= new HashSet<SignalNode>();
			Set<SignalNode> externalControllableSignals			= new HashSet<SignalNode>();
			Set<SignalNode> externalNonControllableSignals		= new HashSet<SignalNode>();
			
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
				currentSignalNode	= actionSignals.get(action);
				externalSignals.add(currentSignalNode);
				if(controllableActions.contains(action)){
					externalControllableSignals.add(currentSignalNode);
				}else{
					externalNonControllableSignals.add(currentSignalNode);
				}
			}
			
			fluentNonControllableSignals.addAll(initiatingNonControllableSignals);
			fluentNonControllableSignals.addAll(terminatingNonControllableSignals);
			
			Set<SignalNode> fluentEnabledAndExternalSystemSignals		= new HashSet<SignalNode>();			
			fluentEnabledAndExternalSystemSignals.addAll(initiatingControllableSignals);
			fluentEnabledAndExternalSystemSignals.addAll(terminatingControllableSignals);			
			fluentEnabledAndExternalSystemSignals.addAll(externalControllableSignals);
			
			//define current and next node (states)
			currentNode	= new BinaryNode(RATSYFormulaConstants.EQUAL_OPERATOR, stateSignals.get(RATSYFormulaConstants.FLUENT_PREFIX + fluent.getName())
					, new SignalNode(fluent.isInitialValue() ? RATSYFormulaConstants.ONE_SIGNAL : RATSYFormulaConstants.ZERO_SIGNAL), false);
			nextNode	= new BinaryNode(RATSYFormulaConstants.EQUAL_OPERATOR, stateSignals.get(RATSYFormulaConstants.FLUENT_PREFIX + fluent.getName())
					, new SignalNode(fluent.isInitialValue() ? RATSYFormulaConstants.ZERO_SIGNAL : RATSYFormulaConstants.ONE_SIGNAL), false);
			
			//add initial formulas
			//fb.initialEnvironmentFormula( enabledEnvironmentActions, externalEnvironmentActions, disabledEnvironmentActions)
			if(initiatingNonControllableSignals.size() > 0)
				specification.addEnvironmentInitialFormula(new Formula("init env fluent " + fluent.getName() + " formula"
						, fb.initialEnvironmentFormula(initiatingNonControllableSignals, externalNonControllableSignals
								,  terminatingNonControllableSignals)
						, nonControllableType));
			//fb.initialSystemFormula(currentState, environmentActions, enabledSystemActions, enabledAndExternalActions, disabledSystemActions)
			specification.addSystemInitialFormula(new Formula("init sys fluent " + fluent.getName() + " formula"
					, fb.initialSystemFormula(currentNode, nonControllableSignals, initiatingControllableSignals 
							, fluentEnabledAndExternalSystemSignals, terminatingControllableSignals), controllableType));			
			
			//adding transition formulas
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " initiating sys trans", fb.transitionFormula(currentNode
					, initiatingSignals, nextNode), controllableType));
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " terminating sys trans",fb.transitionFormula(nextNode
					, terminatingSignals, currentNode), controllableType));
			//add self loops to allow others to advance
			/*
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " terminating self loop trans", fb.transitionFormula(nextNode
					, initiatingSignals, nextNode), controllableType));
			specification.addSystemSafetyFormula(new Formula(fluent.getName() + " initiating self loop trans",fb.transitionFormula(currentNode
					, terminatingSignals, currentNode), controllableType));

			
			if(externalSignals.size() > 0)
				specification.addSystemSafetyFormula(new Formula(fluent.getName() + " external event supressing trans",fb.selfLoopFormula(currentNode
						, externalSignals), controllableType));


			fluentEnabledAndExternalSystemSignals		= new HashSet<SignalNode>();			
			fluentEnabledAndExternalSystemSignals.addAll(terminatingControllableSignals);
			fluentEnabledAndExternalSystemSignals.addAll(initiatingControllableSignals);
			fluentEnabledAndExternalSystemSignals.addAll(externalControllableSignals);			
			*/
			
			//adding enabling formulas
			//fb.enablingEnvironmentFormula(currentState, outgoingActions, nextStateEnabledEnvironmentActions, nextStateExternalEnvironmentActions, nextStateDisabledEnvironmentActions)
			if(terminatingNonControllableSignals.size() > 0){
				specification.addEnvironmentSafetyFormula(new Formula(fluent.getName() + " initiating env enabling"
						, fb.enablingEnvironmentFormula(currentNode, initiatingSignals, signalNodesUnion(terminatingNonControllableSignals, initiatingNonControllableSignals)
								,externalNonControllableSignals, new HashSet<SignalNode>()), nonControllableType));
			}
			//fb.enablingSystemFormula(currentState, outgoingActions, nextStateEnvironmentActions, nextStateEnabledSystemActions, nextStateEnabledAndExternalActions, nextStateDisabledSystemActions)
			if(terminatingControllableSignals.size() > 0){
				specification.addSystemSafetyFormula(new Formula(fluent.getName() + " initiating sys enabling" 
						, fb.enablingSystemFormula(currentNode, initiatingSignals
								, terminatingNonControllableSignals, signalNodesUnion(terminatingControllableSignals, initiatingControllableSignals), fluentEnabledAndExternalSystemSignals
								, new HashSet<SignalNode>()), controllableType));
			}
			
			/*
			fluentEnabledAndExternalSystemSignals		= new HashSet<SignalNode>();			
			fluentEnabledAndExternalSystemSignals.addAll(initiatingControllableSignals);
			fluentEnabledAndExternalSystemSignals.addAll(initiatingControllableSignals);
			fluentEnabledAndExternalSystemSignals.addAll(externalControllableSignals);			
			*/
			
			if(initiatingNonControllableSignals.size() > 0){
				specification.addEnvironmentSafetyFormula(new Formula(fluent.getName() + " terminating env enabling"
						, fb.enablingEnvironmentFormula(nextNode, terminatingSignals, signalNodesUnion(initiatingNonControllableSignals, terminatingNonControllableSignals)
								, externalNonControllableSignals, new HashSet<SignalNode>()), nonControllableType));
			}
			
			if(initiatingControllableSignals.size() > 0){
				specification.addSystemSafetyFormula(new Formula(fluent.getName() + " terminating sys enabling", 
						fb.enablingSystemFormula(nextNode, terminatingSignals
								,initiatingNonControllableSignals, signalNodesUnion(initiatingControllableSignals,terminatingControllableSignals), fluentEnabledAndExternalSystemSignals
								, new HashSet<SignalNode>()), controllableType));
			}
		}
		

		
		//add automata transition formulas
		for(String key:ltss.keySet()){
			LTS<Long, String> lts			= ltss.get(key);
			int statesCount					= lts.getStates().size();
			
			if(useOnlyEnvironment)
				wholeEnvironmentStateCount	= statesCount;
			
			//SignalNode automatonSignalNode	= stateSignals.get(RATSYFormulaConstants.STATE_PREFIX + key);
			
			Set<SignalNode> automatonSignals	= new HashSet<SignalNode>();
			Set<SignalNode> externalSignals		= new HashSet<SignalNode>();			
			
			for(String action: automataAlphabet.get(key)){
				automatonSignals.add(actionSignals.get(action));
			}			

			for(String action: automataExternalAlphabet.get(key)){
				externalSignals.add(actionSignals.get(action));
			}						
			
			Set<SignalNode> currentAutomataExternalSignals				= automataExternalSignals.get(key);
			Set<SignalNode> currentAutomataExternalControllableSignals	= automataExternalControllableSignals.get(key);
			Set<SignalNode> currentAutomataExternalNonControllableSignals	= automataExternalNonControllableSignals.get(key);
			Set<SignalNode> currentAutomatonControllableSignals			= automataControllableAlphabet.get(key);
			Set<SignalNode> currentAutomatonNonControllableSignals		= automataNonControllableAlphabet.get(key);
			
			//add initial formulas
			Long initialState	= lts.getInitialState();
			currentNode			= fb.initializeNumericSignal(key , initialState, statesCount);
			Set<SignalNode> currentStateOutgoingControllableSignals		= automataOutoingControllableActions.get(key).get(initialState);
			Set<SignalNode> currentStateOutgoingNonControllableSignals	= automataOutoingNonControllableActions.get(key).get(initialState);			
			Set<SignalNode> nextStateOutgoingControllableSignals;
			Set<SignalNode> nextStateOutgoingNonControllableSignals;			
			
			//add initial formulas
			//fb.initialEnvironmentFormula( enabledEnvironmentActions, externalEnvironmentActions, disabledEnvironmentActions)			
			if(currentStateOutgoingNonControllableSignals.size() > 0 || currentAutomatonNonControllableSignals.size() > 0)
				specification.addEnvironmentInitialFormula(new Formula("init env " + key + " formula"
						, fb.initialEnvironmentFormula(currentStateOutgoingNonControllableSignals, currentAutomataExternalNonControllableSignals
								, signalNodesDifference(currentAutomatonNonControllableSignals, currentStateOutgoingNonControllableSignals))
						, nonControllableType));
			//fb.initialSystemFormula(currentState, environmentActions, enabledSystemActions, enabledAndExternalActions, disabledSystemActions)
			specification.addSystemInitialFormula(new Formula("init sys " + key + " formula"
					, fb.initialSystemFormula(currentNode, nonControllableSignals, currentStateOutgoingControllableSignals 
							, signalNodesUnion(currentStateOutgoingControllableSignals, currentAutomataExternalControllableSignals)
							, signalNodesDifference(currentAutomatonControllableSignals, currentStateOutgoingControllableSignals)), controllableType));
			
			Set<FormulaNode> currentDeadlocks	= new HashSet<FormulaNode>();
			deadlockStates.put(key, currentDeadlocks);
			//add keep transition for deadlocks
			String stateListEntry = key + ":";
			boolean firstStateEntry = true;
			for(Long state : lts.getStates()){
				if(lts.getTransitions(state).isEmpty()){
					currentNode	= fb.initializeNumericSignal(key , state, statesCount);
					currentDeadlocks.add(currentNode);
					//TODO: review this
					if(state != -1l){
						specification.addSystemSafetyFormula(new Formula( key + " " + String.valueOf(state) + " deadlock keep trans"
								, fb.deadlockKeepFormula(currentNode), controllableType));
					}
					
					nextStateOutgoingNonControllableSignals = new HashSet<SignalNode>();
					nextStateOutgoingControllableSignals = new HashSet<SignalNode>();
					
					//TODO: review this
					if(state != -1l){
						specification.addEnvironmentEnablingFormula(new EnablingFormula(key + " " + String.valueOf(state) + " deadlock env disabling "
								, fb.disablingFormula(currentNode, currentAutomatonNonControllableSignals)
								, nonControllableType, key, state, state, ""));
						specification.addSystemEnablingFormula(new EnablingFormula(key + " " + String.valueOf(state) + " deadlock sys disabling "
								, fb.disablingFormula(currentNode, currentAutomatonControllableSignals)
								, controllableType, key, state, state, ""));
					}
										
				}
				
				if(firstStateEntry){
					firstStateEntry = false;
				}else{
					stateListEntry+= ",";
				}
				stateListEntry += String.valueOf(state);
			}
			
			specification.addStatesList(stateListEntry);
			
			String transitionListEntry = key + ":";
			int transitionIndex = 2;
			boolean firstTransitionEntry = true;
			
			for(Long fromState : lts.getTransitions().keySet()){
				
				//add next transitions
				Iterator<Pair<String, Long>> currentRelationIterator	= lts.getTransitions().get(fromState).iterator();
				Set<SignalNode> enabledLocalActions						= new HashSet<SignalNode>();
				
				while(currentRelationIterator.hasNext()){
					Pair<String,Long> currentPair	= currentRelationIterator.next();
					String currentAction			= currentPair.getFirst();
					Long toState					= currentPair.getSecond();

					currentStateOutgoingControllableSignals		= automataOutoingControllableActions.get(key).get(fromState);
					currentStateOutgoingNonControllableSignals	= automataOutoingNonControllableActions.get(key).get(fromState);						
					nextStateOutgoingControllableSignals	= automataOutoingControllableActions.get(key).get(toState);
					nextStateOutgoingNonControllableSignals	= automataOutoingNonControllableActions.get(key).get(toState);						
										
					
					currentNode	= fb.initializeNumericSignal(key , fromState, statesCount);
					nextNode	= fb.initializeNumericSignal(key , toState, statesCount);
					
					specification.addSystemTransitionFormula(new TransitionFormula("*[" + key + "," + String.valueOf(fromState) + "," + currentAction 
							+ "," + String.valueOf(toState) + "]" + key + " " + String.valueOf(fromState) + " " + currentAction + " sys trans to " + 
							String.valueOf(toState), fb.transitionFormula(currentNode
							, actionSignals.get(currentAction), nextNode), key, fromState, currentAction, toState));
					
					if(firstTransitionEntry){
						firstTransitionEntry = false;
					}else{
						transitionListEntry += ",";
					}
					
					transitionListEntry += String.valueOf(transitionIndex) + ";" + String.valueOf(fromState) + "|" + RATSYSanitizer.getInstance().sanitizeSignal(currentAction) + "|" + String.valueOf(toState);
					
					transitionIndex++;
					
					//fb.enablingEnvironmentFormula(currentState, outgoingActions, nextStateEnabledEnvironmentActions, nextStateExternalEnvironmentActions, nextStateDisabledEnvironmentActions)
					//if(currentAutomatonNonControllableSignals.size() > 0){
						specification.addEnvironmentEnablingFormula(new EnablingFormula(key + " " + String.valueOf(fromState) + " " + currentAction + " to " + 
								String.valueOf(toState) + " env enabling"
								, fb.enablingEnvironmentFormula(currentNode, actionSignals.get(currentAction), nextStateOutgoingNonControllableSignals
										,currentAutomataExternalNonControllableSignals
										, signalNodesDifference(currentAutomatonNonControllableSignals, nextStateOutgoingNonControllableSignals))
								, nonControllableType, key, fromState, toState, currentAction));
					//}
					//fb.enablingSystemFormula(currentState, outgoingActions, nextStateEnvironmentActions, nextStateEnabledSystemActions, nextStateEnabledAndExternalActions, nextStateDisabledSystemActions)
					//if(nextStateOutgoingControllableSignals.size() > 0){
						specification.addSystemEnablingFormula(new EnablingFormula(key + " " + String.valueOf(fromState) + " " + currentAction + "  to " + 
								String.valueOf(toState) + " sys enabling" 
								, fb.enablingSystemFormula(currentNode, actionSignals.get(currentAction)
										, nextStateOutgoingNonControllableSignals, nextStateOutgoingControllableSignals
										, signalNodesUnion(currentAutomataExternalControllableSignals, nextStateOutgoingControllableSignals)
										, signalNodesDifference(currentAutomatonControllableSignals, nextStateOutgoingControllableSignals))
								, controllableType, key, fromState, toState, currentAction));
					//}					

												
				}
				//add self loop transition
				/*
				if(externalSignals.size() > 0)
					specification.addSystemSafetyFormula(new Formula(key + " " + String.valueOf(fromState) + " external event supressing trans",fb.selfLoopFormula(currentNode
							, externalSignals), controllableType));
							*/
			}
			
			specification.addTransitionList(transitionListEntry);
		}
		
		//add assumptions
		
		MTSAFormulaAdapter formulaAdapter	= new MTSAFormulaAdapter();
		String fluentName					= "";
		boolean hasAssumptions				= false;
		boolean hasGoals					= false;
		
		Set<FormulaNode> currentDeadlocks	= deadlockStates.get(WHOLE_ENVIRONMENT_NAME);
		
		FormulaNode deadlocksDisjunct		= fb.disjunct(currentDeadlocks);
		
		if(useOnlyEnvironment && expandFluents){

			Set<Long> fluentStates;
			Set<FormulaNode> fluentFormulaNodes;
			
			if(grControllerGoal.getAssumptions().size() > 0){
				for(int i = 0; i < grGoal.getAssumptionsQuantity(); i++){
					fluentName						= String.valueOf(i);
					fluentStates					= grGoal.getAssumption(i + 1).getStateSet();
					fluentFormulaNodes				= new HashSet<FormulaNode>();
					for(Long s: fluentStates){
						fluentFormulaNodes.add(fb.initializeNumericSignal(WHOLE_ENVIRONMENT_NAME
								, s, wholeEnvironmentStateCount));
					}
					
					//add deadlocks as satisfying assumptions so that a controller can't win by entering deadlock and falsifying an assumption
					fluentFormulaNodes.addAll(currentDeadlocks);
					
					if(fluentStates.size() > 0){
						hasAssumptions					= true;
						specification.addEnvironmentLivenessFormula(new Formula("Assumption " + fluentName
						, fb.always(fb.eventually(fb.disjunct(fluentFormulaNodes)))
						, nonControllableType));
					}
				}
			}
		
			
			if(grControllerGoal.getGuarantees().size() > 0){
				for(int i = 0; i < grGoal.getGuaranteesQuantity(); i++){
					fluentName						= String.valueOf(i);
					fluentStates					= grGoal.getGuarantee(i + 1).getStateSet();
					fluentFormulaNodes				= new HashSet<FormulaNode>();
					for(Long s: fluentStates){
						fluentFormulaNodes.add(fb.initializeNumericSignal(WHOLE_ENVIRONMENT_NAME
								, s, wholeEnvironmentStateCount));
					}
					if(fluentStates.size() > 0){
						hasGoals					= true;				
						specification.addSystemLivenessFormula(new Formula("Goal " + fluentName
						, fb.always(fb.eventually(fb.disjunct(fluentFormulaNodes)))
						, controllableType));
					}else{
						hasGoals					= true;				
						specification.addSystemLivenessFormula(new Formula("Goal " + fluentName
						, fb.always(fb.eventually(new BooleanNode(false)))
						, controllableType));
					}
				}			
			}
		}else{
		
			Iterator<MTSSynthesis.ar.dc.uba.model.condition.Formula> assumeIterator	= grControllerGoal.getAssumptions().iterator();
			int index = 0;
			while(assumeIterator.hasNext()){
				hasAssumptions					= true;
				MTSSynthesis.ar.dc.uba.model.condition.Formula assumption	= assumeIterator.next();
				FormulaNode assumptionFormula;
				if(currentDeadlocks.size() > 0){
					assumptionFormula 			= fb.disjunct(formulaAdapter.getRATSYFormula(assumption), deadlocksDisjunct);
				}else{
					assumptionFormula 			= formulaAdapter.getRATSYFormula(assumption);
				}
				specification.addEnvironmentLivenessFormula(new Formula("Assumption " + (String.valueOf(index++))
						, fb.always(fb.eventually(assumptionFormula))
						, nonControllableType));
			}
			

			
			Iterator<MTSSynthesis.ar.dc.uba.model.condition.Formula> guaranteesIterator = grControllerGoal.getGuarantees().iterator();
			index = 0;
			while(guaranteesIterator.hasNext()){
				hasGoals 						= true;
				MTSSynthesis.ar.dc.uba.model.condition.Formula guarantee	= guaranteesIterator.next();
				specification.addSystemLivenessFormula(new Formula("Goal " + (String.valueOf(index++))
				, fb.always(fb.eventually(formulaAdapter.getRATSYFormula(guarantee)))
				, controllableType));
			}

		}
		
		if(!hasAssumptions){
			specification.addEnvironmentLivenessFormula(new Formula("Assumption DUMMY"
					, fb.always(fb.eventually(new SignalNode(RATSYFormulaConstants.TRUE_SIGNAL)))
					, nonControllableType));
		}	
		
		if(!hasGoals){
			specification.addSystemLivenessFormula(new Formula("GOAL DUMMY"
					, fb.always(fb.eventually(new SignalNode(RATSYFormulaConstants.FALSE_SIGNAL)))
					, controllableType));
		}		
	}

	
	protected Set<SignalNode> signalNodesUnion(Set<SignalNode> setA, Set<SignalNode> setB){
		Set<SignalNode> returnSet	= new HashSet<SignalNode>();
		
		returnSet.addAll(setA);
		returnSet.addAll(setB);
		
		return returnSet;
	}	
	
	
	protected Set<SignalNode> signalNodesDifference(Set<SignalNode> setA, Set<SignalNode> setB){
		Set<SignalNode> returnSet	= new HashSet<SignalNode>();
		
		for(SignalNode node : setA){
			if(!setB.contains(node))
				returnSet.add(node);
		}
		
		return returnSet;
	}	

}
