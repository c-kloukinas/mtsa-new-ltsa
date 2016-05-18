package MTSSynthesis.controller.game.model;

import java.util.Set;

public interface RankFunction<State> {

	void increase(State state);

	boolean isInfinity(State state);

	void setRank(State state, Rank rank);

	Rank getRank(State state);
	
	RankContext getContext();

	Rank getMinimum(Set<State> states);

	Rank getMaximum(Set<State> states);

}