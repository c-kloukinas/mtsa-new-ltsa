package ltsa.updatingControllers.synthesis;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import com.google.common.base.Preconditions;
import com.google.common.collect.Sets;

import MTSTools.ac.ic.doc.mtstools.model.impl.ControllerUpdateMTS;
import ltsa.custom.utils.MapUtils;

public class StateMapping<S> {

	private final ControllerUpdateMTS<S> targetController;
	private Logger logger = Logger.getLogger(getClass().getName());
	Map<S, LastActionTree> mapping = new HashMap<>();

	public StateMapping(ControllerUpdateMTS<S> to) {
		this.targetController = to;
	}

	public Set<S> getMapped(S state, List<String> actions) {
		String[] array = new String[actions.size()];
		return getMapped(state, actions.toArray(array), actions.size() - 1);
	}

	public Set<S> getMapped(S state, String[] actions, int lastIndex) {
		Preconditions.checkArgument(mapping.containsKey(state));
		LastActionTree map = mapping.get(state);
		S targetState = mapWithoutActions(map);
		return targetState == null ? mapByLastActions(map, actions, lastIndex) : Sets.newHashSet(targetState);
	}

	private S mapWithoutActions(LastActionTree map) {
		return map.getWithoutAction();
	}

	private Set<S> mapByLastActions(LastActionTree map, String[] lastTakenActions, int lastTakenActionIndex) {
		Set<S> possibleTargetStates;
		if (lastTakenActionIndex >= 0) {
			possibleTargetStates = map.getAllPossibleTargetStates(lastTakenActions[lastTakenActionIndex]);
		} else { // An incomplete trace
			possibleTargetStates = map.getAllPossibleTargetStates();
		}
		if (possibleTargetStates.size() > 1) {
			if (lastTakenActionIndex >= 0) {
				possibleTargetStates = mapByPredecessors(map, lastTakenActions, lastTakenActionIndex);
			}
		}
		return possibleTargetStates;
	}

	private Set<S> mapByPredecessors(LastActionTree map, String[] lastTakenActions, int lastTakenActionIndex) {
		String lastAction = lastTakenActions[lastTakenActionIndex];
		Set<S> predecessors = map.getPredecessors(lastAction);
		Set<S> possibleTargetStates = new HashSet<>();
		for (S predecessor : predecessors) {
			Set<S> mapped = getMapped(predecessor, lastTakenActions, lastTakenActionIndex - 1); // Recursion
			if (mapped.isEmpty()) {
			} else {
				mapped.stream().forEach(m -> possibleTargetStates.addAll(targetController.getStates(m, lastAction)));
			}
		}
		return possibleTargetStates;
	}

	public boolean map(S state, S previousState, String previousAction, S targetState) {
		boolean changed;
		if (previousAction == null) {
			mapWithoutPreviousAction(state, targetState);
			changed = true;
		} else {
			LastActionTree lastActionTree = MapUtils.getExistentOrAddNew(mapping, state, LastActionTree::new);
			changed = lastActionTree.addTargetState(previousAction, previousState, targetState);
		}
		return changed;
	}

	private void mapWithoutPreviousAction(S state, S targetState) {
		LastActionTree lastActionTree;
		if (mapping.containsKey(state)) {
			lastActionTree = mapping.get(state);
			lastActionTree.setMappedByNoAction(targetState);
		} else {
			lastActionTree = new LastActionTree(targetState);
			mapping.put(state, lastActionTree);
		}
	}

	public Set<S> getAllMappedTo(S fromState) {
		LastActionTree lastActionTree = mapping.get(fromState);
		Set<S> allPossibleTargetStates;
		if (lastActionTree != null) {
			allPossibleTargetStates = lastActionTree.getAllPossibleTargetStates();
		} else {
			allPossibleTargetStates = new HashSet<>();
		}
		return allPossibleTargetStates;
	}

	public boolean containsKey(S s) {
		return mapping.containsKey(s);
	}

	public Set<S> getAllMapped() {
		return new HashSet<>(mapping.keySet());
	}

	private class LastActionTree {
		private Map<String, Map<S, Set<S>>> tree = new HashMap<>();
		private S mappedByNoAction;

		public LastActionTree(S initialState) {
			this.mappedByNoAction = initialState;
		}

		public LastActionTree() {
			this.mappedByNoAction = null;
			tree = new HashMap<>();
		}

		public Set<S> getAllPossibleTargetStates() {
			Collection<Map<S, Set<S>>> values = tree.values();
			Set<S> states = null;
			if (values != null) {
				states = values.stream().map(m -> m.values()).flatMap(s -> s.stream()).flatMap(s -> s.stream()).collect(Collectors.toSet());
			}
			if (mappedByNoAction != null) {
				states.add(mappedByNoAction);
			}
			return states;
		}

		public Set<S> getAllPossibleTargetStates(String lastTakenAction) {
			Map<S, Set<S>> targetByPredecessor = tree.get(lastTakenAction);
			return targetByPredecessor != null ? targetByPredecessor.values().stream().flatMap(s -> s.stream()).collect(Collectors.toSet()) : Sets.newHashSet();
		}

		public Set<S> getPredecessors(String lastTakenAction) {
			Map<S, Set<S>> targetByPredecessor = tree.get(lastTakenAction);
			return targetByPredecessor != null ? Sets.newHashSet(targetByPredecessor.keySet()) : Sets.newHashSet();
		}

		public S getWithoutAction() {
			return mappedByNoAction;
		}

		public boolean addTargetState(String previousAction, S previousState, S targetState) {
			Map<S, Set<S>> targetsByPredecessor = MapUtils.getExistentOrAddNew(tree, previousAction, HashMap::new);
			Set<S> targetStates = MapUtils.getExistentOrAddNew(targetsByPredecessor, previousState, HashSet::new);
			return targetStates.add(targetState);
		}

		public void setMappedByNoAction(S mappedByNoAction) {
			if (mappedByNoAction != null) {
				throw new IllegalStateException("Tree already has a no action state mapped");
			}
			this.mappedByNoAction = mappedByNoAction;
		}
	}
}
