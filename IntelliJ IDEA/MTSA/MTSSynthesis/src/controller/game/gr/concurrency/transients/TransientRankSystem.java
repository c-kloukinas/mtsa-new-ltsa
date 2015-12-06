package controller.game.gr.concurrency.transients;

import java.util.HashSet;
import java.util.Set;

import controller.game.gr.StrategyState;
import controller.game.model.Assumptions;
import controller.game.model.Guarantees;
import controller.game.model.Rank;
import controller.game.model.RankSystem;
public class TransientRankSystem<State> implements RankSystem<State, Integer>{


	private TransientFunction<StrategyState<State, Integer>> system;


	public TransientRankSystem(Set<State> states, Guarantees<State> guarantees,
			Assumptions<State> assumptions, Set<State> failures, int maxLazyness) {
		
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
		system = new TransientFunction<StrategyState<State, Integer>>(strategyStates);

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
	public TransientRank getRank(StrategyState<State, Integer> strategyState) {
		return (TransientRank) system.getRank(strategyState);
	}
	
	@Override
	public String toString() {
		return system.toString();
	}

}
