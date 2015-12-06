package controller.game.gr.concurrency;

import java.util.HashSet;
import java.util.Set;

import controller.game.gr.StrategyState;
import controller.game.model.Assumptions;
import controller.game.model.Guarantees;
import controller.game.model.Rank;
import controller.game.model.RankSystem;
import controller.model.gr.concurrency.ConcurrencyLevel;
public class ConcurrencyRankSystem<State> implements RankSystem<State,Integer> {

	// This is a map from the guarantees (each guarantee is represented here
	// by its index in the array
	// to a ranking function.
	// Equally, it could be an array of RankFunction where the location in the
	// array
	// matches the location of the guarantee in guarantees
	private ConcurrencyFunction<StrategyState<State, Integer>> system;

	public ConcurrencyRankSystem(Set<State> states,	Guarantees<State> guarantees, Assumptions<State> assumptions,
			Set<State> failures, ConcurrencyLevel<State> concurrencyInformation, int maxLazyness) {
		
		// Initialise the functions for each of the guarantees to the function
		// that sets all values to the initial value
		Set<StrategyState<State, Integer>> strategyStates = new HashSet<StrategyState<State, Integer>>();
		for (State state : states) {
			for (int guaranteeId = 1; guaranteeId <= guarantees.size(); guaranteeId++) {
				for (int lazyness = maxLazyness; lazyness >= 0; lazyness--) {
					strategyStates.add(new StrategyState<State, Integer>(state, guaranteeId, lazyness));
				}
			}
		}
		system = new ConcurrencyFunction<StrategyState<State, Integer>>(strategyStates, concurrencyInformation);
	}


	@Override
	public Rank getMax(Set<StrategyState<State, Integer>> strategyStates) {
		return system.getMaximum(strategyStates);
	}


	@Override
	public Rank getMin(Set<StrategyState<State, Integer>> strategyStates) {
		return system.getMinimum(strategyStates);
	}
	
	public Rank getAvg(Set<StrategyState<State, Integer>> strategyStates) {
		return system.getAverage(strategyStates);
	}

	@Override
	public void increase(StrategyState<State, Integer> strategyState) {
		system.increase(strategyState);
	}


	@Override
	public boolean isInfinity(StrategyState<State, Integer> strategyState) {
		return system.isInfinity(strategyState);
	}


	@Override
	public void set(StrategyState<State, Integer> strategyState, Rank rank) {
		system.setRank(strategyState, rank);
	}


	@Override
	public ConcurrencyRank getRank(StrategyState<State, Integer> strategyState) {
		return (ConcurrencyRank) system.getRank(strategyState);
	}
	
	@Override
	public String toString() {
		return system.toString();
	}

	
	
/*	@Override
	public String toString() {
		return this.system.toString();
	}

	@Override
	public ConcurrencyRank getRank(StrategyState<State, Integer> strategyState) {
		return (ConcurrencyRank) super.getRank(strategyState);
	}

	@Override
	public ConcurrencyContext getContext(StrategyState<State, Integer> strategyState) {
		return (ConcurrencyContext) super.getContext(strategyState);
	}

	@Override
	public ConcurrencyRank getMax(Set<StrategyState<State, Integer>> strategyStates) {
		return (ConcurrencyRank) super.getMax(strategyStates);
	}

	@Override
	public ConcurrencyRank getMin(Set<StrategyState<State, Integer>> strategyStates) {
		return (ConcurrencyRank) super.getMin(strategyStates);
	}
	
	public ConcurrencyRank getAvg(Set<StrategyState<State, Integer>> strategyStates) {
		Validate.notEmpty(strategyStates);
		ConcurrencyFunction<State> rankFunction = this.getRankFunction(strategyStates.iterator().next().getMemory());
		return (ConcurrencyRank) rankFunction.getAverage(GRUtils.getStatesFrom(strategyStates));
	}

	
	@Override
	protected ConcurrencyFunction<State> getRankFunction(Integer rankFunction) {
		return this.system.get(rankFunction);
	}
	
	*/
}
