package MTSTools.ac.ic.doc.mtstools.model.impl;

import java.util.Collection;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.apache.commons.collections15.CollectionUtils;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;

/**
 * Created by Victor Wjugow on 19/06/15.
 */
public class ControllerUpdateMTS<S, A> extends MTSImpl<S, A> {

	private Set<S> updateFinishedStates;
	private Set<S> updateNotStartedStates;

	public ControllerUpdateMTS(MTS<S, A> mts, S initialState, Set<S> notStarted, Set<S> finished) {
		super(initialState);
		super.addActions(mts.getActions());
		super.addStates(new HashSet<S>(mts.getStates()));
		EnumMap<TransitionType, Map<S, BinaryRelation<A, S>>> trasitionsByType;
		trasitionsByType = new EnumMap<TransitionType, Map<S, BinaryRelation<A, S>>>(TransitionType.class);
		for (TransitionType type : TransitionType.values()) {
			Map<S, BinaryRelation<A, S>> transitions = new HashMap<S, BinaryRelation<A, S>>(mts.getTransitions(type));
			trasitionsByType.put(type, transitions);
		}
		super.setTransitionsByType(trasitionsByType);
		updateNotStartedStates = new HashSet<>(notStarted);
		updateFinishedStates = new HashSet<>(finished);
	}

	/**
	 * Removes the states that are not 'marked' and all the transitions to and from the ones removed.
	 *
	 * @param initialState this will be the new initial state after removing the non-marked states.
	 * @return
	 */
	public MTSImpl<S, A> chopToFinishedStates(S initialState) {
		ControllerUpdateMTS<S, A> chopped =
				new ControllerUpdateMTS(this, initialState, updateNotStartedStates, updateFinishedStates);
		Collection<S> unreachable = CollectionUtils.subtract(getInternalState(), updateFinishedStates);
		chopped.removeStates(unreachable, updateFinishedStates);

		Set<A> newActions = new HashSet<A>();
		for (S state : chopped.getStates()) {
			for (Pair<A, S> pair : chopped.getTransitions(state, TransitionType.REQUIRED)) {
				newActions.add(pair.getFirst());
			}
		}
		for (A action : this.getActions()) {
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
}