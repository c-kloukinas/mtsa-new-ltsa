package controller.game.gr.concurrency;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import controller.game.model.AbstractRankFunction;
import controller.game.model.Rank;
import controller.game.model.RankContext;
import controller.model.gr.concurrency.ConcurrencyLevel;

public class ConcurrencyFunction<State> extends AbstractRankFunction<State>{
	
	private Map<State,ConcurrencyRank> function;
	private ConcurrencyContext context;
	
	public ConcurrencyFunction(Set<State> strategyStates, ConcurrencyLevel concurrency) {
		this.function = new HashMap<State,ConcurrencyRank>();
		this.context = new ConcurrencyContext(concurrency.getMaxLevel());
		for (State state : strategyStates) {
			int value = concurrency.getLevel(state);
			this.function.put(state, new ConcurrencyRank(value, this.context));
		}
		
	}
	
	public ConcurrencyRank getAverage(Set<State> states) {
		double total = 0;
		for (State state : states) {
			total += this.function.get(state).getValue();
		}
		return new ConcurrencyRank(total/states.size(), context);
	}

	@Override
	public boolean isInfinity(State state) {
		// TODO Auto-generated method stub
		return false;
	}

	@Override
	public Rank getRank(State state) {
		return this.function.get(state);
	}

	@Override
	public RankContext getContext() {
		return this.context;
	}

	@Override
	public String toString() {
		return "Rank Function: " + this.function.toString();
	}

	@Override
	public Rank getNewRank() {
		return new ConcurrencyRank(0, this.context);
	}

}
