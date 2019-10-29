package ltsa.lts;

import MTSSynthesis.controller.model.gr.GRControllerGoal;
import ltsa.control.ControllerGoalDefinition;
import ltsa.control.util.ControlConstants;
import ltsa.updatingControllers.UpdateConstants;
import ltsa.updatingControllers.structures.UpdatingControllerCompositeState;
import ltsa.updatingControllers.synthesis.UpdatingControllersUtils;

import java.util.*;

public class UpdatingControllersDefinition extends CompositionExpression {

	private Symbol oldController;
	private Symbol mapping;
	private Symbol newEnvironment;
	private Symbol safetyOldGoal;
	private Symbol safetyNewGoal;
	private List<Symbol> livenessNewGoal;
	private List<Symbol> transitionGoals;
	private Boolean nonblocking;

	public UpdatingControllersDefinition(Symbol current) {
		super();
		super.setName(current);
		oldController = new Symbol();
		mapping = new Symbol();
		newEnvironment = new Symbol();
		transitionGoals = new ArrayList<Symbol>();
		nonblocking = false;
	}

	public Set<String> generateUpdatingControllableActions(ControllerGoalDefinition oldGoalDef,
	                                                       ControllerGoalDefinition newGoalDef) {
		Set<String> oldControllableActions = compileSet(oldGoalDef.getControllableActionSet());
		Set<String> newControllableActions = compileSet(newGoalDef.getControllableActionSet());
		Set<String> controllable = new HashSet<String>();
		controllable.addAll(oldControllableActions);
		controllable.addAll(newControllableActions);
		controllable.add(UpdateConstants.STOP_OLD_SPEC);
		controllable.add(UpdateConstants.START_NEW_SPEC);
		controllable.add(UpdateConstants.RECONFIGURE);
		return controllable;
	}

	@Override
	protected CompositeState compose(Vector<Value> actuals) {

		// OLD CONTROLLER
        CompositeState oldC = composeLTS(this.getOldController().toString());
		checkComposition(oldC);

		// MAPPING
		CompositeState mapping = composeLTS(this.getMapping().toString());
		CompositeState newEnvironment = null;
		if (!this.getNewEnvironment().toString().equals("unknown")) {
			newEnvironment = composeLTS(this.getNewEnvironment().toString());
		}


		// GOALS
		ControllerGoalDefinition safetyOldGoalDef = ControllerGoalDefinition.getDefinition(this.getSafetyOldGoal());
		ControllerGoalDefinition safetyNewGoalDef = ControllerGoalDefinition.getDefinition(this.getSafetyNewGoal());
		Set<String> controllableSet = this.generateUpdatingControllableActions(safetyOldGoalDef, safetyNewGoalDef);
		Symbol controllableSetSymbol = LTSCompiler.saveControllableSet(controllableSet, this.getName().getName());
		GRControllerGoal<String> grGoal = UpdatingControllersUtils.generateGRUpdateGoal(this, safetyOldGoalDef, safetyNewGoalDef, this.getLivenessNewGoal(),
			controllableSet);
		ControllerGoalDefinition safetyGoal = UpdatingControllersUtils.generateSafetyGoalDef(this, safetyOldGoalDef,
			safetyNewGoalDef, controllableSetSymbol, output);



		UpdatingControllerCompositeState ucce = new UpdatingControllerCompositeState(oldC, mapping, newEnvironment, safetyGoal, grGoal, name.getName());
		return ucce;
	}

	private void checkComposition(CompositeState compositeState) {
		if (compositeState.getMachines().stream().anyMatch(cs -> cs.getName().endsWith(ControlConstants.NO_CONTROLLER))) {
			throw new LTSException("Could not compose " + compositeState.name);
		}
	}

    private CompositeState composeLTS(String target) {
        CompositionExpression lts = LTSCompiler.getComposite(target);
        return lts.compose(null);
    }

	private HashSet<String> compileSet(Symbol setSymbol) {
		Hashtable<?, ?> constants = LabelSet.getConstants();
		LabelSet labelSet = (LabelSet) constants.get(setSymbol.toString());
		if (labelSet == null) {
			Diagnostics.fatal("Set not defined.");
		}
		Vector<String> actions = labelSet.getActions(null);
		return new HashSet<String>(actions);
	}

	public void setOldController(Symbol oldController) {
		this.oldController = oldController;
	}

	public void setMapping(Symbol mapping) {
		this.mapping = mapping;
	}

	public void addTransitionGoal(Symbol safety) {
		this.transitionGoals.add(safety);
	}

	public void setSafetyNewGoal(Symbol newGoal) {this.safetyNewGoal = newGoal; }

	public void setLivenessNewGoal(List<Symbol> livenessNewGoal) {this.livenessNewGoal = livenessNewGoal; }

	public void setSafetyOldGoal(Symbol oldGoal) { this.safetyOldGoal = oldGoal; }

	public void setNonblocking() {this.nonblocking = true; }

	public Symbol getOldController() {return oldController; }

	public Symbol getMapping() {
		return mapping;
	}

	public Symbol getNewEnvironment() {
		return newEnvironment;
	}

	public void setNewEnvironment(Symbol newEnvironment) {
		this.newEnvironment = newEnvironment;
	}

	public List<Symbol> getTransitionGoals() { return transitionGoals; }

	public Symbol getSafetyNewGoal() {
		return safetyNewGoal;
	}

	public List<Symbol> getLivenessNewGoal() {
		return livenessNewGoal;
	}

	public Symbol getSafetyOldGoal() {
		return safetyOldGoal;
	}

	public Boolean isNonblocking() {return nonblocking; }

}