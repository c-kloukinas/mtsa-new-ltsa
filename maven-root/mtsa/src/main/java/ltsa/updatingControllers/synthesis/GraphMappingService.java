package ltsa.updatingControllers.synthesis;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import com.google.common.base.Preconditions;

import MTSTools.ac.ic.doc.mtstools.model.impl.ControllerUpdateMTS;
import ltsa.updatingControllers.UpdateConstants;
import ltsa.updatingControllers.structures.graph.UpdateGraph;
import ltsa.updatingControllers.structures.graph.UpdateNode;
import ltsa.updatingControllers.structures.graph.UpdateTransition;

import static ltsa.updatingControllers.UpdateConstants.BEGIN_UPDATE;

public class GraphMappingService {

	private static final String MAPPED_INITIAL_STATES_MSG = "Initial states mapped in the target controller: %d";

	private Logger logger = Logger.getLogger(getClass().getName());

	public void mapUpdateControllers(UpdateGraph updateGraph) throws IllegalStateException {
		for (UpdateTransition edge : updateGraph.getEdges()) {
			UpdateNode targetNode = updateGraph.getDest(edge);
			for (UpdateTransition transitionsFromNode : updateGraph.getOutEdges(targetNode)) {
				ControllerUpdateMTS<Long> fromUpdtC = edge.getUpdateController();
				ControllerUpdateMTS<Long> toUpdtC = transitionsFromNode.getUpdateController();
				Set<Long> targetInitialStates = guessSecondInitialState(fromUpdtC);
				StateMapping<Long> map = mapReachableStatesByTrace(fromUpdtC, targetInitialStates, toUpdtC, toUpdtC.getInitialState());
				validateMap(map, updateGraph.getSource(edge), targetNode, updateGraph.getDest(transitionsFromNode));
				edge.addMap(transitionsFromNode, map);
			}
		}
	}

	protected <S> Set<S> guessSecondInitialState(final ControllerUpdateMTS<S> updateController) {
		Set<String> updateActions = UpdateConstants.UPDATE_ACTIONS.stream().filter(a -> !a.equals(BEGIN_UPDATE)).collect(Collectors.toSet());
		Set<S>[] statesByUpdateLevel = new Set[UpdateConstants.UPDATE_ACTIONS.size()];
		statesByUpdateLevel[0] = updateController.getStates(updateController.getInitialState(), BEGIN_UPDATE);
		for (int i = 1; i < statesByUpdateLevel.length; i++) {
			statesByUpdateLevel[i] = new HashSet<>();
			for (S s : statesByUpdateLevel[i - 1]) {
				for (String updateAction : updateActions) {
					statesByUpdateLevel[i].addAll(updateController.getStates(s, updateAction));
				}
			}
		}
		// there's potentially 6 initial statesByUpdateLevel after a quick clean update, just pick one.
		logger.log(Level.INFO, String.format(MAPPED_INITIAL_STATES_MSG, statesByUpdateLevel[statesByUpdateLevel.length - 1].size()));
		return statesByUpdateLevel[statesByUpdateLevel.length - 1];
	}

	protected <S> StateMapping<S> mapReachableStatesByTrace(ControllerUpdateMTS<S> from, Set<S> startingStates, ControllerUpdateMTS<S> to, S toInitialState) {
		validateArguments(from, startingStates, to, toInitialState);
		StateMapping<S> map = new StateMapping<>(to);
		Queue<S> fromStatesQueue = new LinkedList<>();
		fromStatesQueue.addAll(startingStates);
		for (S nextFromState : startingStates) {
			map.map(nextFromState, null, null, toInitialState);
		}

		boolean couldAdvance = true;
		while (!fromStatesQueue.isEmpty() && couldAdvance) {
			S fromState = fromStatesQueue.poll();
			Set<S> targetStates = map.getAllMappedTo(fromState);
			Set<String> fromActions = UpdatingControllersUtils.removeUpdateActions(from.getTransitions(fromState));
			couldAdvance = advanceActionInBoth(from, to, map, fromStatesQueue, fromState, targetStates, fromActions);
		}
		return couldAdvance ? map : null;
	}

	protected <S> boolean advanceActionInBoth(ControllerUpdateMTS<S> from, ControllerUpdateMTS<S> to, StateMapping<S> map, Queue<S> fromStatesQueue,
			S fromState, Set<S> mappedStates, Set<String> fromActions) {
		for (String fromTransition : fromActions) {
			Set<S> nextFromStates = from.getStates(fromState, fromTransition);
			Set<S> nextToStates = mappedStates.stream().map(s -> to.getStates(s, fromTransition)).flatMap(set -> set.stream()).collect(Collectors.toSet());
			if (nextToStates.isEmpty()) {
				return false;
			}

			for (S nextFromState : nextFromStates) {
				for (S nextToState : nextToStates) {
					if (map.map(nextFromState, fromState, fromTransition, nextToState)) {
						fromStatesQueue.add(nextFromState);
					}
				}
			}
		}
		return true;
	}

	protected void validateMap(StateMapping<Long> map, UpdateNode previousNode, UpdateNode nextNode,
			UpdateNode subsequentNode) {
		if (map == null) {
			String target = new StringBuilder(nextNode.getGoalName()).append("-").append(subsequentNode.getGoalName()).toString();
			String source = new StringBuilder(previousNode.getGoalName()).append("-").append(nextNode.getGoalName()).toString();
			String errorMsg = String.format("Target Update Controller (%s) does not simulate the given Controller (%s)", target, source);
			throw new IllegalStateException(errorMsg);
		}
	}

	protected <S> void validateArguments(ControllerUpdateMTS<S> from, Set<S> startingStates, ControllerUpdateMTS<S> to, S toInitialState) {
		Preconditions.checkNotNull(from);
		Preconditions.checkNotNull(to);
		Preconditions.checkNotNull(startingStates);
		Preconditions.checkNotNull(toInitialState);
		Preconditions.checkArgument(from.getUpdateFinishedStates().containsAll(startingStates));
		Preconditions.checkArgument(to.getUpdateNotStartedStates().contains(toInitialState));
	}
}
