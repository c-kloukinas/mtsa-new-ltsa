package MTSSynthesis.controller.game.model;

import java.util.Set;

import MTSSynthesis.controller.game.gr.StrategyState;


public interface RankSystem<State,Memory> {

	Rank getMax(Set<StrategyState<State, Memory>> strategyStates);

	Rank getMin(Set<StrategyState<State, Memory>> strategyStates);

	void increase(StrategyState<State, Memory> strategyState);

	boolean isInfinity(StrategyState<State, Memory> strategyState);

	void set(StrategyState<State, Memory> strategyState, Rank rank);

	Rank getRank(StrategyState<State, Memory> strategyState);

}