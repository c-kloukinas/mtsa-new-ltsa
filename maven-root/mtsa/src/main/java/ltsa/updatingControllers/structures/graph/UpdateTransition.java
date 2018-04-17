package ltsa.updatingControllers.structures.graph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.mtstools.model.impl.ControllerUpdateMTS;
import ltsa.updatingControllers.synthesis.StateMapping;

/**
 * Created by Victor Wjugow on 27/05/15.
 */
public class UpdateTransition {

	private ControllerUpdateMTS<Long> updateController;
	private List<Fluent> fluents;
	private Set<String> controllableActions;
	private Map<UpdateTransition, StateMapping<Long>> mappings = new HashMap<>();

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

	public void addMap(UpdateTransition transition, StateMapping<Long> map) {
		mappings.put(transition, map);
	}

	public StateMapping<Long> getMapping(UpdateTransition transition) {
		return mappings.get(transition);
	}
}