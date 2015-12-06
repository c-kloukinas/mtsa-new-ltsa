package controller.game.gr.concurrency.transients;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import controller.game.model.AbstractRankFunction;
import controller.game.model.Rank;
import controller.game.model.RankContext;

public class TransientFunction<State> extends AbstractRankFunction<State>{
	
	private Map<State,TransientRank> function;
	private TransientContext context;
	
	public TransientFunction(Set<State> allStates) {
		this.function = new HashMap<State,TransientRank>();
		//TODO: Estimate max #TransientStates
		int MAX_TRANSIENT_VALUE = allStates.size();
		this.context = new TransientContext(MAX_TRANSIENT_VALUE);
		for (State state : allStates) {
			this.function.put(state, new TransientRank(0, this.context));
		}
		
	}

	
	public TransientRank getAverage(Set<State> states) {
		double total = 0;
		for (State state : states) {
			total += this.function.get(state).getValue();
		}
		return new TransientRank(total/states.size(), context);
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
		return new TransientRank(0, this.context);
	}

}
