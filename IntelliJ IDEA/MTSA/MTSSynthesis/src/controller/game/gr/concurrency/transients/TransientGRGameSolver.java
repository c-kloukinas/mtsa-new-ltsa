package controller.game.gr.concurrency.transients;

import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

import controller.game.gr.GRGameSolver;
import controller.game.gr.StrategyState;
import controller.game.model.Rank;
import controller.game.model.RankBasedGameSolver;
import controller.game.model.Strategy;
import controller.model.gr.GRGame;
import controller.model.gr.GRGoal;
import controller.model.gr.concurrency.GRCGame;

public class TransientGRGameSolver<S> extends RankBasedGameSolver<S, Integer>{
	
	//This means that you always want to do something else or prefer to relax and wait. 
	private static final boolean proactive = true;
	private static final boolean bad = false;
	
	GRGameSolver<S> grSolver;
	TransientRankSystem<S> system;
	private Strategy<S, Integer> strategy;
	
	public TransientGRGameSolver(GRCGame<S> game, GRGameSolver<S> grSolver, 
			TransientRankSystem<S> system) {
		this.grSolver = grSolver;
		this.system = system;
	}

	@Override
	public void solveGame() {
		grSolver.solveGame();
		if(grSolver.isGameSolved()){
			this.strategy = grSolver.buildStrategy();
			super.solveGame();
		}
	}

	@Override
	public Set<S> getWinningStates() {
		return grSolver.getWinningStates();
	}

	@Override
	public boolean isWinning(S state) {
		return grSolver.isWinning(state);
	}

	
	private GRGoal<S> getGRGoal(){
		return grSolver.getGRGoal();
	}
	
	
	private GRGame<S> getGame() {
		return grSolver.getGame();
	}
	
	@Override
	public Strategy<S, Integer> buildStrategy() {
		
		Strategy<S, Integer> result = new Strategy<S, Integer>();
		
		for (StrategyState<S, Integer> state : strategy.getStates()) { 
			Set<StrategyState<S, Integer>> candidates = new HashSet<StrategyState<S, Integer>>();
			Set<StrategyState<S, Integer>> u = new HashSet<StrategyState<S, Integer>>();
			Set<S> controllables = getGame().getControllableSuccessors(state.getState());
			for (StrategyState<S, Integer> succ : strategy.getSuccessors(state)) {
				if(isWinning(succ.getState())){
					if(controllables.contains(succ.getState())){
						//Select from the original strategy, the successors that has  
						//more ConcuRank from the Controllable actions. 
						updateBestCandidates(succ, candidates);
					}else{
						//The uncontrollable actions, just happen... so we need to add them either way.
						u.add(succ);
					}
				}
			}
			
			if(!proactive && isBetterToRelaxAndWait(u,candidates)){
				result.addSuccessors(state, u);
			}else{
				candidates.addAll(u);
				result.addSuccessors(state, candidates);
			}
		}

		return result;
	}
	
	private boolean isBetterToRelaxAndWait(
			Set<StrategyState<S, Integer>> u,
			Set<StrategyState<S, Integer>> candidates) {
		boolean result = false;
		
		for (StrategyState<S, Integer> controllableState : candidates) {
			for (StrategyState<S, Integer> uncontrollableState : u) {
				result = result || isBetterThan(uncontrollableState, controllableState) >= 0;
			}
		}
		
		return result;
	}

	private void updateBestCandidates(StrategyState<S, Integer> newCandidate, Set<StrategyState<S, Integer>> bestCandidates) {
		boolean better = bestCandidates.isEmpty();
		Set<StrategyState<S, Integer>> removableCandidates = new HashSet<StrategyState<S, Integer>>();
		for (StrategyState<S, Integer> candidate : bestCandidates) {
			int compare = this.isBetterThan(newCandidate, candidate);
			if(compare > 0){
				removableCandidates.add(candidate);
				better = true;
			}else if(compare ==0){
				better = true;
			}
		}
		
		bestCandidates.removeAll(removableCandidates);
		
		if(better)
			bestCandidates.add(newCandidate);
	}
	
	
	private int isBetterThan(StrategyState<S, Integer> newCandidate,
			StrategyState<S, Integer> candidate) {
		TransientRank newRank = this.system.getRank(newCandidate);
		TransientRank oldRank = this.system.getRank(candidate);
		return oldRank.compareTo(newRank);
	}

	@Override
	protected void addPredecessorsTo(Queue<StrategyState<S, Integer>> pending,
			StrategyState<S, Integer> strategyState, Rank bestRank) {
		S state = strategyState.getState();
		Set<S> predecessors = grSolver.getGame().getPredecessors(state);
		for (S predecesor : predecessors) {
			for (int guaranteeId = 1; guaranteeId <= getGRGoal().getGuaranteesQuantity(); guaranteeId++) {
				StrategyState<S, Integer> pred = new StrategyState<S, Integer>(predecesor, guaranteeId);
				if(strategy.isSuccessor(strategyState, pred) && isWinning(strategyState.getState())
						&& needsToBeUpdated(pred) && !loopingBackToTheFirstGoal(strategyState, pred)){
					pending.add(pred);
				}
			}
		}
	}

	protected boolean loopingBackToTheFirstGoal(StrategyState<S, Integer> succ, StrategyState<S, Integer> state) {
		boolean looppingFromLastToFirstGoal = succ.getMemory().compareTo(state.getMemory()) < 0;
		return looppingFromLastToFirstGoal || 
				(getGRGoal().getGuarantee(succ.getMemory()).contains(succ.getState()) 
						&& succ.getMemory().compareTo(state.getMemory())==0);
		
	}

	protected boolean needsToBeUpdated(StrategyState<S, Integer> predecesorStrategyState) {
		Rank best = this.best(predecesorStrategyState);
		Rank rank = this.system.getRank(predecesorStrategyState);
		return best.compareTo(rank) > 0;
	}
	
	protected void updateRank(StrategyState<S, Integer> strategyState, Rank bestRank) {
		this.system.set(strategyState, bestRank);
	}
	
	@Override
	protected void initialise(Queue<StrategyState<S, Integer>> pending) {
		pending.addAll(strategy.getStates());
		for (StrategyState<S, Integer> strategyState : pending) {
			S state = strategyState.getState();
			if(getStrategyStatesRealSuccesors(strategy.getSuccessors(strategyState),getGame().getControllableSuccessors(state)).isEmpty()){
				system.getRank(strategyState).increase();
			}
		}
	}
	
	@Override
	protected Rank best(StrategyState<S, Integer> strategyState) {
		//The best rank is my best successor.
		Rank bestRank = this.getBestFromSuccessors(strategyState);
		S state = strategyState.getState();
		if(getStrategyStatesRealSuccesors(strategy.getSuccessors(strategyState),getGame().getControllableSuccessors(state)).size() == 0){
			bestRank.increase();
		}
		return bestRank;
	}
	
	private Rank getBestFromSuccessors(StrategyState<S, Integer> strategyState) {
		//Exist at least one successor... this came from the GR strategy.		
		//We are in the winning region, is like a secure zone, so the best concurrency
		//ranking is just the biggest one. 
		Set<StrategyState<S, Integer>> strategySuccesors = strategy.getSuccessors(strategyState);
		for (StrategyState<S, Integer> strategySuccesor : strategySuccesors) {
			if(isWinning(strategySuccesor.getState()) && !loopingBackToTheFirstGoal(strategySuccesor,strategyState))
				strategySuccesors.add(strategySuccesor);
		}
		
		//If this is the last state for a strategy that satisfies G1...Gn in that order(satisfies Gn)
		//We don't want to make the rank loop infinitely, so this is the stop point.  
		//That's why the best ranking is its own ranking. 
		if(strategySuccesors.isEmpty())
			return this.system.getRank(strategyState);
		
		S state = strategyState.getState();
		
		if(getGame().isUncontrollable(state)){
			if(bad)
				return this.system.getAvg(getStrategyStatesRealSuccesors(strategySuccesors ,getGame().getUncontrollableSuccessors(state)));
			else 
				return this.system.getAvg(strategySuccesors);
		}
		
		return this.system.getMin(strategySuccesors);
	}
	
	private Set<StrategyState<S, Integer>> getStrategyStatesRealSuccesors(Set<StrategyState<S, Integer>> strategySuccesors, Set<S> successors) {
		Set<StrategyState<S, Integer>> result = new HashSet<StrategyState<S,Integer>>();
		for (StrategyState<S,Integer> strategyState : strategySuccesors) {
			if(successors.contains(strategyState.getState())){
				result.add(strategyState);
			}
		}
		return result;
	}

	@Override
	protected Rank getRank(StrategyState<S, Integer> strategyState) {
		return this.system.getRank(strategyState);
	}
	
	@Override
	protected Set<S> getGameStates() {
		return getGame().getStates();
	}

}
