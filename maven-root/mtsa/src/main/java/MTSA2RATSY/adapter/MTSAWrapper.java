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
import ltsa.lts.LTSOutput;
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

public abstract class MTSAWrapper {
	public static String FORCE_W_0_FI_EVENT			= "FORCE_win_0_fi_FORCE";	
	
	protected LTSOutput output;
	
	protected File ltsFile;
	
	protected LTS<Long, String> environment;
	protected CompositeState compositeState;

	protected GRGoal<Long> grGoal;	
	
	
	protected Set<String> actions;
	
	public LTS<Long, String> getEnvironment(){
		return environment;
	}
	
	public CompositeState getCompositeState(){
		return compositeState;
	} 
	

	public MTSAWrapper(LTSOutput output){
		this.output						= output;
	}
	
	protected void start(){
		compositeState = buildCompositeState();
		
		getEnvironment(output);		
		
		actions			= buildActions();
		
		//actions.remove(MTSConstants.TAU);
	}
	
	protected abstract CompositeState buildCompositeState();
	
	protected abstract Set<String> buildActions();
	
	protected void getEnvironment(LTSOutput output){
		MTS<Long, String> env = AutomataToMTSConverter.getInstance().convert(compositeState.getComposition());
		if(compositeState.goal.getFluents() != null)
			if(compositeState.goal.getFluents().size() > 0)
				env = ControllerUtils.embedFluents(env, compositeState.goal, output);			
		

		
		GRGameBuilder<Long, String> grGameBuilder = new GRGameBuilder<Long, String>();
		GRGame<Long> grGame = grGameBuilder
				.buildGRGameFrom(env, compositeState.goal);
		grGoal	= grGame.getGoal();				
		
		environment	=  new LTSAdapter<Long, String>(env, TransitionType.REQUIRED);
	}


	public Set<String> getActions(){
		return actions;
	}
	
	public Set<String> getControllableActions() {
		return compositeState.goal.getControllableActions();
	}


	public GRControllerGoal<String> getGRControllerGoal() {
		return compositeState.goal;
	}
	
	public Set<Fluent> getFluents() {
		return compositeState.goal.getFluents();
	}
	
	public GRGoal<Long> getGRGoal() {
		return grGoal;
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
