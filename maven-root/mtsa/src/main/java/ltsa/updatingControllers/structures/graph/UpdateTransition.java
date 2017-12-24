package ltsa.updatingControllers.structures.graph;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.mtstools.model.impl.ControllerUpdateMTS;

/**
 * Created by Victor Wjugow on 27/05/15.
 */
public class UpdateTransition {

	private ControllerUpdateMTS<Long> updateController;
	private List<Fluent> fluents;
	private Set<String> controllableActions;

	public ControllerUpdateMTS<Long> getUpdateController() {
		return updateController;
	}

	public void setUpdateController(ControllerUpdateMTS<Long> updateController) {
		this.updateController = updateController;
	}

	public ArrayList<Fluent> getFluents() {
		return (ArrayList<Fluent>) fluents;
	}

	public void setFluents(List<Fluent> fluents) {
		this.fluents = fluents;
	}

	public Set<String> getControllableActions() {
		return controllableActions;
	}

	public void setControllableActions(Set<String> controllableActions) {
		this.controllableActions = controllableActions;
	}
}