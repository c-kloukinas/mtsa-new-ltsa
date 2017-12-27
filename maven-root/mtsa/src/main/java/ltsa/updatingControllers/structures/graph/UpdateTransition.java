package ltsa.updatingControllers.structures.graph;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import MTSTools.ac.ic.doc.mtstools.model.impl.ControllerUpdateMTS;

/**
 * Created by Victor Wjugow on 27/05/15.
 */
public class UpdateTransition {

	private ControllerUpdateMTS<Long> updateController;
	private Set<String> controllableActions;
	private Map<UpdateTransition, Map<Long, Set<Long>>> mappings = new HashMap<>();

	public ControllerUpdateMTS<Long> getUpdateController() {
		return updateController;
	}

	public void setUpdateController(ControllerUpdateMTS<Long> updateController) {
		this.updateController = updateController;
	}

	public Set<String> getControllableActions() {
		return controllableActions;
	}

	public void setControllableActions(Set<String> controllableActions) {
		this.controllableActions = controllableActions;
	}

	public void addMap(UpdateTransition transition, Map<Long, Set<Long>> map) {
		mappings.put(transition, map);
	}

	public Map<Long, Set<Long>> getMapping(UpdateTransition transition) {
		return mappings.get(transition);
	}
}