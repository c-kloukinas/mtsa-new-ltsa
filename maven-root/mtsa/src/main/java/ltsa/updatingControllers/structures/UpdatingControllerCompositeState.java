package ltsa.updatingControllers.structures;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.control.ControllerGoalDefinition;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;
import ltsa.lts.Symbol;
import ltsa.lts.util.MTSUtils;

import java.util.List;
import java.util.Set;
import java.util.Vector;

public class UpdatingControllerCompositeState extends CompositeState {

	private CompositeState oldController;
	private CompositeState mapping;
	private CompositeState newEnvironment;
	private ControllerGoalDefinition updateSafetyGoals;
	private GRControllerGoal<String> updateGRGoal;
	private Set<String> controllableActions;
	private List<Fluent> updateFluents;

	public UpdatingControllerCompositeState(CompositeState oldController, CompositeState mapping, CompositeState newEnvironment,
						ControllerGoalDefinition safetyGoals, GRControllerGoal<String> updateGRGoal, String name) {
		super.setMachines(new Vector<CompactState>());
		this.oldController = oldController;
		this.mapping = mapping;
		this.newEnvironment = newEnvironment;
        this.updateSafetyGoals = safetyGoals;
		this.updateGRGoal = updateGRGoal;
		this.controllableActions = this.updateGRGoal.getControllableActions();

		super.setCompositionType(Symbol.UPDATING_CONTROLLER);
		super.name = name;
	}

	public void minimiseOldController(LTSOutput output) {
		this.oldController.minimise(output);
	}

	public MTS<Long, String> getUpdateController() {
		return MTSUtils.getMTSComposition(this);
	}

	public MTS<Long, String> getOldController() {
		return MTSUtils.getMTSComposition(oldController);
	}

	public MTS<Long, String> getMapping() {
		return MTSUtils.getMTSComposition(mapping);
	}

	public List<Fluent> getUpdateFluents() {
		return updateFluents;
	}

	public void setUpdateFluents(List<Fluent> updateFluents) {
		this.updateFluents = updateFluents;
	}

    public MTS<Long, String> getNewEnvironment() {
        return MTSUtils.getMTSComposition(newEnvironment);
    }

	public Set<String> getControllableActions() {
		return controllableActions;
	}

	public ControllerGoalDefinition getUpdateSafetyGoals() {
		return updateSafetyGoals;
	}

	public GRControllerGoal<String> getUpdateGRGoal() {
		return updateGRGoal;
	}

	@Override
	public UpdatingControllerCompositeState clone() {
		UpdatingControllerCompositeState clone =
			new UpdatingControllerCompositeState(oldController, mapping, newEnvironment, updateSafetyGoals, updateGRGoal, name);
		clone.setCompositionType(getCompositionType());
		clone.setUpdateFluents(updateFluents);
		clone.makeAbstract = makeAbstract;
		clone.makeClousure = makeClousure;
		clone.makeCompose = makeCompose;
		clone.makeDeterministic = makeDeterministic;
		clone.makeMinimal = makeMinimal;
		clone.makeControlStack = makeControlStack;
		clone.makeOptimistic = makeOptimistic;
		clone.makePessimistic = makePessimistic;
		clone.makeController = makeController;
		clone.setMakeComponent(isMakeComponent());
		clone.setComponentAlphabet(getComponentAlphabet());
		clone.goal = goal;
		clone.controlStackEnvironments = controlStackEnvironments;
		clone.controlStackSpecificTier = controlStackSpecificTier;
		clone.isProbabilistic = isProbabilistic;
		return clone;
	}

}