package ltsa.lts;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import ltsa.control.ControllerGoalDefinition;
import ltsa.updatingControllers.UpdateConstants;
import ltsa.updatingControllers.structures.UpdatingControllerCompositeState;
import ltsa.updatingControllers.synthesis.UpdatingControllersUtils;

import java.util.*;

public class UpdatingControllersDefinition extends CompositionExpression {

	private Symbol oldController;
	private Symbol oldEnvironment;
	private Symbol newEnvironment;
	private Symbol oldGoal;
	private Symbol newGoal;
	private List<Symbol> safety;
	private Boolean nonblocking;
	private List<Symbol> oldPropositions;
	private List<Symbol> newPropositions;
	private Symbol mapping;

	public UpdatingControllersDefinition(Symbol current) {
		super();
		super.setName(current);
		oldController = new Symbol();
		oldEnvironment = new Symbol();
		newEnvironment = new Symbol();
		safety = new ArrayList<Symbol>();
		nonblocking = false;
		oldPropositions = new ArrayList<Symbol>();
		newPropositions = new ArrayList<Symbol>();
		mapping = new Symbol();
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

        CompositeState oldC = composeLTS(this.getOldController().toString());

        CompositeState oldE = composeLTS(this.getOldEnvironment().toString());
        Set<Fluent> oldPropositions = UpdatingControllersUtils.compileFluents(this.getOldPropositions());

		CompositeState newE = composeLTS(this.getNewEnvironment().toString());
        Set<Fluent> newPropositions = UpdatingControllersUtils.compileFluents(this.getNewPropositions());

		// GOAL
		ControllerGoalDefinition oldGoalDef = ControllerGoalDefinition.getDefinition(this.getOldGoal());
		ControllerGoalDefinition newGoalDef = ControllerGoalDefinition.getDefinition(this.getNewGoal());
		Set<String> controllableSet = this.generateUpdatingControllableActions(oldGoalDef, newGoalDef);
		Symbol controllableSetSymbol = LTSCompiler.saveControllableSet(controllableSet, this.getName().getName());
		GRControllerGoal<String> grGoal = UpdatingControllersUtils.generateGRUpdateGoal(this, oldGoalDef, newGoalDef,
			controllableSet);
		ControllerGoalDefinition newGoal = UpdatingControllersUtils.generateSafetyGoalDef(this, oldGoalDef,
			newGoalDef, controllableSetSymbol, output);

        // MAPPING
		CompositeState mapping = composeLTS(this.getMapping().toString());

		UpdatingControllerCompositeState ucce = new UpdatingControllerCompositeState(oldC, oldE, oldPropositions,
                newE, newPropositions, newGoal, grGoal, mapping, name.getName());
		return ucce;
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

	public void setOldController(ArrayList<Symbol> oldController) {
		this.oldController = oldController.get(0);
	}

	public void setOldEnvironment(ArrayList<Symbol> oldEnvironment) {
		this.oldEnvironment = oldEnvironment.get(0);
	}
	
	public void setNewEnvironment(ArrayList<Symbol> newEnvironment) {
		this.newEnvironment = newEnvironment.get(0);
	}

	public void addSafety(Symbol safety) {
		this.safety.add(safety);
	}

	public void setNonblocking() {
		this.nonblocking = true;
	}

	public void setOldPropositions(List<Symbol> input) { this.oldPropositions = input; }
	
	public void setNewPropositions(List<Symbol> input) { this.newPropositions = input; }

	public Symbol getOldController() {
		return oldController;
	}

	public Symbol getOldEnvironment() {
		return oldEnvironment;
	}
	
	public Symbol getNewEnvironment() {
		return newEnvironment;
	}

	public List<Symbol> getSafety() {
		return safety;
	}

	public Boolean isNonblocking() {
		return nonblocking;
	}

	public List<Symbol> getOldPropositions() { return oldPropositions; }
		
	public List<Symbol> getNewPropositions() {
		return newPropositions;
	}
	
	public Symbol getNewGoal() {
		return newGoal;
	}

	public void setNewGoal(Symbol newGoal) {
		this.newGoal = newGoal;
	}

	public Symbol getOldGoal() {
		return oldGoal;
	}

	public void setOldGoal(Symbol oldGoal) {
		this.oldGoal = oldGoal;
	}

	public void setMap(ArrayList<Symbol> parsedMapping) {
		this.mapping = parsedMapping.get(0);
	}

	public Symbol getMapping() { return mapping; }
}