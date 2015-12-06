package updatingControllers;

import java.util.ArrayList;
import java.util.Set;
import java.util.Vector;

import lts.CompactState;
import lts.CompositeState;
import lts.CompositionExpression;
import lts.LTSOutput;
import lts.Symbol;
import ac.ic.doc.commons.relations.Pair;
import ac.ic.doc.mtstools.model.MTS;
import ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ar.dc.uba.model.condition.Fluent;
import control.ControllerGoalDefinition;
import control.util.GoalDefToControllerGoal;
import controller.model.gr.GRControllerGoal;

public class UpdatingControllerCompositeState extends CompositeState {

	CompositeState oldController;
	CompositeState oldEnvironment;
	CompositeState newEnvironment;
	ControllerGoalDefinition  defGoal;
	GRControllerGoal<String> grGoal;
	Set<String> controllableActions;
	ArrayList<Pair<Fluent, Fluent>> updFluents;
	Boolean debugMode;
	ArrayList<String> checkTrace;
	Vector<CompactState> safetyMachines;
	LTSOutput output;
	
	public UpdatingControllerCompositeState(
			CompositeState oldController,
			CompositeState oldEnvironment,
			CompositeState newEnvironment,
			ControllerGoalDefinition newGoal,
			ArrayList<Pair<Fluent, Fluent>> updFluents,
			Boolean debugMode, ArrayList<String> checkTrace, String name, LTSOutput output) {
		
		this.oldController = oldController;
		this.oldEnvironment = oldEnvironment;
		this.newEnvironment = newEnvironment;
		this.defGoal = newGoal;
		this.updFluents = updFluents;
		this.debugMode = debugMode;
		this.checkTrace = checkTrace;
		this.output = output;
		super.setCompositionType(Symbol.UPDATING_CONTROLLER);
		super.name = name;
		this.setGoals();
	}

	private void setGoals() {
		this.grGoal = GoalDefToControllerGoal.getInstance().buildControllerGoal(defGoal);
		this.controllableActions = grGoal.getControllableActions();
	}

	public MTS<Long, String> getOldController() {
		return lts.util.MTSUtils.getMTSComposition(oldController);
	}

	public MTS<Long, String> getOldEnvironment() {
		return lts.util.MTSUtils.getMTSComposition(oldEnvironment);
	}

	public MTS<Long, String> getNewEnvironment() {
		return lts.util.MTSUtils.getMTSComposition(newEnvironment);
	}

	public Set<String> getControllableActions() {
		return controllableActions;
	}

	public ArrayList<Pair<Fluent, Fluent>> getUpdFluents() {
		return updFluents;
	}
	
	public Boolean debugModeOn(){
		return debugMode;
	}
	public ArrayList<String> getCheckTrace(){
		return checkTrace;
	}
	
	public Vector<CompactState> getSafetyMachines() {
		return safetyMachines;
	}

	public ControllerGoalDefinition getNewGoalDef() {
		return defGoal;
	}

	public GRControllerGoal<String> getNewGoalGR() {
		return grGoal;
	}

}
