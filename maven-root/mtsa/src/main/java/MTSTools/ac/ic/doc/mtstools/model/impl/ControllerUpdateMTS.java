package MTSTools.ac.ic.doc.mtstools.model.impl;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.collections15.CollectionUtils;

import com.google.common.collect.Sets;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;

/**
 * Created by Victor Wjugow on 19/06/15.
 */
public class ControllerUpdateMTS<S> extends MTSImpl<S, String> {

	private Set<S> updateFinishedStates;
	private Set<S> updateNotStartedStates;

	public ControllerUpdateMTS(MTS<S, String> mts, S initialState, Set<S> notStarted, Set<S> finished) {
		super(initialState);
		super.addActions(mts.getActions());
		super.addStates(new HashSet<>(mts.getStates()));
		EnumMap<TransitionType, Map<S, BinaryRelation<String, S>>> transitionsByType;
		transitionsByType = new EnumMap<>(TransitionType.class);
		for (TransitionType type : TransitionType.values()) {
			Map<S, BinaryRelation<String, S>> transitions = new HashMap<>(mts.getTransitions(type));
			transitionsByType.put(type, transitions);
		}
		super.setTransitionsByType(transitionsByType);
		updateNotStartedStates = new HashSet<>(notStarted);
		updateFinishedStates = new HashSet<>(finished);
	}

	/**
	 * Removes the states that are not 'marked' and all the transitions to and from the ones removed.
	 *
	 * @param initialState this will be the new initial state after removing the non-marked states.
	 * @return
	 */
	public MTSImpl<S, String> chopToFinishedStates(S initialState) {
		ControllerUpdateMTS<S> chopped =
				new ControllerUpdateMTS(this, initialState, updateNotStartedStates, updateFinishedStates);
		Collection<S> unreachable = CollectionUtils.subtract(getInternalState(), updateFinishedStates);
		chopped.removeStates(unreachable, updateFinishedStates);

		Set<String> newActions = new HashSet<>();
		for (S state : chopped.getStates()) {
			for (Pair<String, S> pair : chopped.getTransitions(state, TransitionType.REQUIRED)) {
				newActions.add(pair.getFirst());
			}
		}
		for (String action : this.getActions()) {
			if (!newActions.contains(action)) {
				chopped.removeAction(action);
			}
		}
		return chopped;
	}

	public Set<S> getUpdateNotStartedStates() {
		return updateNotStartedStates;
	}

	public Set<S> getUpdateFinishedStates() {
		return updateFinishedStates;
	}

	public Set<String> getTransitions(S state) {
		return getTransitions(state, TransitionType.REQUIRED).stream().map(pair -> pair.getFirst()).collect(Collectors.toSet());
	}

	public Set<S> getStates(S state, String action) {
		BinaryRelation<String, S> transitions = getTransitions(state, TransitionType.REQUIRED);
		return transitions != null ? transitions.getImage(action) : Sets.newHashSet();
	}

}