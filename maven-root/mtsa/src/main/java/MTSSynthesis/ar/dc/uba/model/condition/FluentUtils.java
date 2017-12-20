package MTSSynthesis.ar.dc.uba.model.condition;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;

/**
 * Utility functions for Fluents
 * @author gsibay
 *
 */
public class FluentUtils {

	// TODO: testear esta clase!
	
	private static FluentUtils instance;


	private FluentUtils() {
	}

	public static FluentUtils getInstance() {
		if (instance == null) {
			instance = new FluentUtils();
		}
		return instance;
	}
	
	/**
	 * Returns all the initiating actions of the fluents
	 * @param fluents
	 * @return
	 */
	public Set<Symbol> getInitiatingSymbols(Collection <Fluent> fluents) {
		Set<Symbol> result = new HashSet<Symbol>();
		for (Fluent fluent : fluents) {
			result.addAll(fluent.getInitiatingActions());
		}
		
		return result;
	}
	
	/**
	 * Returns all the terminating actions of the fluents
	 * @param fluents
	 * @return
	 */
	public Set<Symbol> getTerminatingSymbols(Collection <Fluent> fluents) {
		Set<Symbol> result = new HashSet<Symbol>();
		for (Fluent fluent : fluents) {
			result.addAll(fluent.getTerminatingActions());
		}
		
		return result;
	}

	/**
	 * Returns all the symbols affecting the valuation of the fluents; 
	 * i.e all the initiating an terminating symbols of each fluent.
	 * @param fluents
	 * @return
	 */
	public Set<Symbol> getInvolvedSymbols(Collection <Fluent> fluents) {
		HashSet<Symbol> result = new HashSet<Symbol>();
		result.addAll(this.getInitiatingSymbols(fluents));
		result.addAll(this.getTerminatingSymbols(fluents));
		return result;
	}
	
	/*
	 * DIPI: Parameters problem. toString shouldn't be used for this
	 */
	public <Action> boolean isActionInTerminatingSymbols(Action action, Fluent fluent) {
		return isActionInSymbolSet(action, fluent.getTerminatingActions());
	}
	//DIPI: Needs check. Is Action ok here?
	public <Action> boolean isActionInInitiatingSymbols(Action action, Fluent fluent) {
		return isActionInSymbolSet(action, fluent.getInitiatingActions());
	}

	private <Action> boolean isActionInSymbolSet(Action action, Set<Symbol> symbols) {
		for (Symbol symbol : symbols) {
			//DIPI: needs change! toString it's not sound.
			if (symbol.toString().equals(action.toString())) {
				return true;
			}
		}
		return false;
	}

	public <State, Action> FluentStateValuation<State> buildValuation(MTS<State, Action> mts,
			Collection<Fluent> fluents) {
		FluentStateValuation<State> valuation = new FluentStateValuation<State>(mts.getStates());
		// initialise
		this.initialiseInitialState(fluents, mts, valuation);

		// tableau method
		Set<State> visited = new HashSet<State>();
		Queue<State> toVisit = new LinkedList<State>();
		toVisit.addAll(mts.getStates());
		while (!toVisit.isEmpty()) {
			State actual = toVisit.poll();
			visited.add(actual);
			for (Pair<Action, State> transition : mts.getTransitions(actual, TransitionType.REQUIRED)) {
				boolean changed = false;
				State to = transition.getSecond();
				for (Fluent fluent : fluents) {
					// DIPI: Change Needed. Use the toString method it is not
					// correct, we need to parametrise the Fluent class
					Action transitionLabel = transition.getFirst();
					
					boolean actionInTerminatingSymbols = isActionInTerminatingSymbols(transitionLabel, fluent);
					boolean actionInInitiatingSymbols = isActionInInitiatingSymbols(transitionLabel, fluent);
					if ((valuation.isTrue(actual, fluent) && !actionInTerminatingSymbols)
							|| actionInInitiatingSymbols) {
//						Validate.isTrue(!mts.getInitialState().equals(to) || valuation.isTrue(to, fluent)
//										, "Initial State: " + to + " has the top value for fluent: " + fluent);
						// if ANY fluent is added, the 'to' state should be visited again!!
						boolean wasAdded = valuation.addHoldingFluent(to, fluent);
						changed = (changed || wasAdded);
					}
				}
				if (changed) {
					toVisit.add(to);
				}
			}
		}	
		return valuation;
	}
	
	private <State, Action> void initialiseInitialState(Collection<Fluent> fluents,
			MTS<State, Action> mts, FluentStateValuation<State> relation) {

		for (Fluent fluent : fluents) {
			if (fluent.isInitialValue()) {
				relation.addHoldingFluent(mts.getInitialState(), fluent);
			}
		}
	}

	public <S, A> Set<S> mapStatesByFluents(MTS<S, A> from, S stateToMap, MTS<S, A> to, Collection<S> statesToCheck, List<Fluent> fluents) {
		FluentStateValuation<S> fromValuation = buildValuation(from, fluents);
		FluentStateValuation<S> toValuation = buildValuation(to, fluents);
		Object[] stateFluents = fromValuation.getFluentsFromState(stateToMap, fluents).toArray();

		Set<S> mappedStates = new HashSet<>();
		for (S state : statesToCheck) {
			Object[] fluentsOn2 = toValuation.getFluentsFromState(state, fluents).toArray();
			if (Arrays.deepEquals(stateFluents, fluentsOn2)) {
				mappedStates.add(state);
			}
		}
		return mappedStates;
	}

	public <S, A> List<Fluent> filterFluentsNotInBoth(List<Fluent> fluents, MTS<S, A> mts1, MTS<S, A> mts2) {
		final Set<A> oldActions = mts1.getActions();
		final Set<A> newActions = mts2.getActions();

		Predicate<Fluent> checkActionsInBothMachines = fluent ->
				oldActions.stream().anyMatch(a -> isActionInInitiatingSymbols(a, fluent)) &&
						oldActions.stream().anyMatch(a -> isActionInTerminatingSymbols(a, fluent)) &&
						newActions.stream().anyMatch(a -> isActionInInitiatingSymbols(a, fluent)) &&
						newActions.stream().anyMatch(a -> isActionInTerminatingSymbols(a, fluent));

		return fluents.stream().filter(checkActionsInBothMachines).collect(Collectors.toList());
	}

}
