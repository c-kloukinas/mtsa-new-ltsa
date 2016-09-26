package MTSA2RATSY.adapter;
import java.io.File;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSInput;
import ltsa.lts.Symbol;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.ui.FileInput;
import ltsa.ui.StandardOutput;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import MTSTools.ac.ic.doc.mtstools.model.MTSConstants;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.control.ControllerGoalDefinition;
import ltsa.control.util.ControllerUtils;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.condition.FluentPropositionalVariable;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.controller.game.util.GRGameBuilder;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSSynthesis.controller.model.gr.GRGoal;
import ltsa.dispatcher.TransitionSystemDispatcher;

public class MTSAWrapper {
	public static String FORCE_W_0_FI_EVENT			= "FORCE_win_0_fi_FORCE";	
	
	protected String ltsFileLocation;
	protected String controllerName;
	protected String controllerGoalName;
	
	protected File ltsFile;
	
	protected LTS<Long, String> environment;
	protected CompositeState compositeState;
	protected Map<String, LTS<Long, String>> ltss;
	protected Map<String,LTS<Long, String>> safetyReqs;
	protected Set<String> actions;
	protected GRGoal<Long> grGoal;
	
	public String getLtsFileLocation(){ 
		return ltsFileLocation; 
	}
	
	public LTS<Long, String> getEnvironment(){
		return environment;
	}
	
	public String getControllerName(){ 
		return controllerName; 
	}
	
	public String getcontrollerGoalName(){ 
		return controllerGoalName; 
	}
	
	public MTSAWrapper(String ltsFileLocation, String controllerName, String controllerGoalName){
		this.ltsFileLocation	= ltsFileLocation;
		this.controllerName		= controllerName;
		this.controllerGoalName	= controllerGoalName;
		
		ltsFile = new File(ltsFileLocation);
		
		initialize();
	}
	
	protected void initialize(){
		try {
			LTSInput input = new FileInput(ltsFile);
			StandardOutput output = new StandardOutput();
			String currentDirectory = (new File(".")).getCanonicalPath();
			LTSCompiler compiler = new LTSCompiler(input, output,
					currentDirectory);
			compiler.compile();


			ltss	= new HashMap<String, LTS<Long,String>>();
			
			Enumeration<String> keys = compiler.getProcesses().keys();
			while(keys.hasMoreElements()){
				String key	= keys.nextElement();
				CompactState c = compiler.getProcessCompactStateByName(key);
				if (c == null) {
					CompositeState compo = compiler.continueCompilation(key);
					compo.compose(output);
					if (compo != null)
						c = compo.composition;
				}
				// get model lts				
				ltss.put(key, new LTSAdapter<Long, String>(
						AutomataToMTSConverter.getInstance().convert(c),
						TransitionType.POSSIBLE));
			}			
			
			// get model name
			compositeState = compiler.continueCompilation(controllerName);
			
			
			// CompositeState c = compiler.continueCompilation(controllerName);
			// TransitionSystemDispatcher.applyComposition(c, output);
			// get model name
			Symbol controllerSymbol = new Symbol();
			controllerSymbol.setString(controllerGoalName);
			ControllerGoalDefinition goalDefinition = ControllerGoalDefinition
					.getDefinition(controllerSymbol);

			safetyReqs	= new HashMap<String, LTS<Long,String>>();
			
			for (Symbol safetyDef : goalDefinition.getSafetyDefinitions()) {
				CompactState c = compiler
						.getProcessCompactStateByName(safetyDef.getName());
				// TODO:what happens with assertions? they are not automata
				if (c == null)
					c = AssertDefinition.compileConstraint(output,
							safetyDef.getName());
				
				if(c == null)
					continue;
				LTSAdapter<Long, String> safe = new LTSAdapter<Long, String>(
						AutomataToMTSConverter.getInstance().convert(c),
						TransitionType.POSSIBLE);
				safetyReqs.put(safetyDef.getName(), safe);
			}			
			
			TransitionSystemDispatcher.applyComposition(compositeState, output);
			
			actions	= new HashSet<String>();
			
			String[] elements	= compositeState.composition.getAlphabet();
			for(int i = 0; i < elements.length; i++){
				if(!(elements[i].equals(MTSConstants.TAU)))
					actions.add(elements[i]);
			}			
			
			/*
			GRGameBuilder<Long, String> grGameBuilder = new GRGameBuilder<Long, String>();
			GRGame<Long> grGame = grGameBuilder
					.buildGRGameFrom(AutomataToMTSConverter.getInstance()
							.convert(compositeState.composition), compositeState.goal);
			grGoal	= grGame.getGoal();			
			*/

			MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(compositeState.getComposition());			
			env = ControllerUtils.embedFluents(env, compositeState.goal, output);			
			

			
			GRGameBuilder<Long, String> grGameBuilder = new GRGameBuilder<Long, String>();
			GRGame<Long> grGame = grGameBuilder
					.buildGRGameFrom(env, compositeState.goal);
			grGoal	= grGame.getGoal();				
			
			environment	=  new LTSAdapter<Long, String>(env, TransitionType.REQUIRED);
		} catch (Exception e) {
			e.printStackTrace();
		}
	}
	
	
	public Map<String, LTS<Long, String>> getAllLTSs() {
		return ltss;
	}	
	
	public LTS<Long, String> getLTS(String modelName) {
		return ltss.get(modelName);
	}

	public Map<String, LTS<Long, String>> getSafetyProcesses() {
		return safetyReqs;
	}

	public Set<String> getActions() {
		return actions;
	}	
	
	public Set<String> getControllableActions() {
		return compositeState.goal.getControllableActions();
	}

	public GRGoal<Long> getGRGoal() {
		return grGoal;
	}

	public GRControllerGoal<String> getGRControllerGoal() {
		return compositeState.goal;
	}
	
	public Set<Fluent> getFluents() {
		return compositeState.goal.getFluents();
	}

	public void removeUnusedActionsFromLTS(LTS<Long, String> machine) {
		Set<String> actionsToRemove = new HashSet<String>();
		// remove unused actions in order to pass equivalence check for the
		// result
		for (String action : machine.getActions()) {
			boolean hasAction = false;
			for (Long s : machine.getStates()) {
				Set<Long> image = machine.getTransitions(s).getImage(action);
				if (image != null && image != Collections.EMPTY_SET) {
					if (image.size() > 0) {
						hasAction = true;
						break;
					}
				}
			}
			if (!hasAction)
				actionsToRemove.add(action);
		}
		for (String actionToRemove : actionsToRemove)
			machine.removeAction(actionToRemove);
	}

	
}
