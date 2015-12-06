package controller.game.gr.lazy;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang.Validate;

import ac.ic.doc.commons.relations.Pair;
import controller.game.gr.GRRankSystem;
import controller.game.gr.StrategyState;
import controller.game.gr.basics.ControllableList;
import controller.game.gr.basics.ControllableTree;
import controller.game.gr.basics.StateDecisionPoints;
import controller.game.gr.basics.StateTreeDecisionPoints;
import controller.game.gr.perfect.PerfectInfoGRGameSolver;
import controller.game.model.Strategy;
import controller.model.gr.GRGame;

public class LazyGRGameSolver<State> extends PerfectInfoGRGameSolver<State> {
	
	private int maxLazyness;

	public LazyGRGameSolver(GRGame<State> game, GRRankSystem<State> rankSystem) {
		super(game, rankSystem);
		this.maxLazyness = 0;
	}
	
	public LazyGRGameSolver(GRGame<State> game, GRRankSystem<State> rankSystem, Integer maxLazyness) {
		super(game, rankSystem);
		this.maxLazyness = maxLazyness;
	}
	
	public int getMaxLazyness() {
		return maxLazyness;
	}
	
	
	
	private List<StateDecisionPoints<State, Integer>> decisionPoints;
	private Set<StateTreeDecisionPoints<State, Integer>> decisionTPoints;
	private ControllableTree<State> realGen;
	
	public Set<Strategy<State, Integer>> buildAllStrategies(){
		 Set<Strategy<State, Integer>>  strategies = new  HashSet<Strategy<State, Integer>>();
		 
		 Strategy<State,Integer> baseStrategy = this.buildStrategy(true);
		 
		 ControllableList<State> generator = new ControllableList<State>(decisionPoints);
		 
		 do{
			 Strategy<State, Integer> strategy = new Strategy<State, Integer>();
			 for (StrategyState<State, Integer> key : baseStrategy.getStates()) {
				strategy.addSuccessors(key, baseStrategy.getSuccessors(key));
			 }
//			 for(StateTreeDecisionPoints<State, Integer> point: realGen.getPoints()){
//				 strategy.put(point.getState(), point.getAvailableSucc());
//			 }
			 for(StateDecisionPoints<State, Integer> point: generator.getPoints()){
				 strategy.addSuccessors(point.getState(), point.getAvailableSucc());
			 }
			 
			 strategies.add(strategy);
		 }while(!generator.add());
		 
		 return strategies;
	}
	
	public Strategy<State,Integer> buildStrategy() {
		return buildStrategy(false);
	}
	
	Map<StrategyState<State, Integer>, StateTreeDecisionPoints<State, Integer>> relacion;

	public Strategy<State,Integer> buildStrategy(boolean base) {
		this.solveGame();
		if(base){
			decisionPoints = new ArrayList<StateDecisionPoints<State,Integer>>();
			decisionTPoints = new HashSet<StateTreeDecisionPoints<State,Integer>>();
			relacion = new HashMap<StrategyState<State, Integer>, StateTreeDecisionPoints<State, Integer>>();
		}
		
		Strategy<State,Integer> result = new Strategy<State, Integer>();
		
		Set<State> winningStates = this.getWinningStates();

		for (State state : winningStates) {
			for (int guaranteeId = 1 ; guaranteeId <= getGRGoal().getGuaranteesQuantity() ; guaranteeId++) {
				for(int lazyness = maxLazyness; lazyness >= 0; lazyness--){
					StrategyState<State,Integer> source = new StrategyState<State,Integer>(state, guaranteeId, lazyness);
					
					int nextMemoryToConsider = this.getNextGuaranteeStrategy(guaranteeId, state);
					
					boolean goalIsSatisfied = getGRGoal().getGuarantee(guaranteeId).contains(state);
					
					//If either a guarantee 
					//or a failure was just visited then it is ok for the successor of state to have higher rank.
					boolean rankMayIncrease =  goalIsSatisfied 
							|| getGRGoal().getFailures().contains(state);
					
					boolean lazynessCanDecrease = source.getLazyness() > 0;
					
					
					Set<StrategyState<State,Integer>> successors = new HashSet<StrategyState<State,Integer>>();
					
					this.addUncontrollableSuccesors(state, source, nextMemoryToConsider, rankMayIncrease, successors, lazynessCanDecrease, goalIsSatisfied);
					
					if(base){
						this.addControllableSuccesors(state, source, nextMemoryToConsider, rankMayIncrease, successors, lazynessCanDecrease, goalIsSatisfied, true);
					}else{
						this.addControllableSuccesors(state, source, nextMemoryToConsider, rankMayIncrease, successors, lazynessCanDecrease, goalIsSatisfied);
						Validate.notEmpty(successors, "\n State:" + source + " should have at least one successor.");
					}
					result.addSuccessors(source, successors);
				}
			}
		}
		if(base){
			for (StateTreeDecisionPoints<State, Integer> dp : decisionTPoints) {
				for(StrategyState<State, Integer> succ :dp.getRealSuccesors()){
					Set<StateTreeDecisionPoints<State, Integer>> next = findNextControllable(succ,result);
					dp.updateReal(succ,next);
				}
			}
			StrategyState<State, Integer> root = null;
			for(StrategyState<State, Integer> s:relacion.keySet()){
				Long l = ( Long.parseLong(s.getState().toString()) );
				if(s.getLazyness().equals(maxLazyness) && s.getMemory().equals(1) && (l.equals(0L))  ){
					root = s;
					break;
				}
			}
			realGen = new ControllableTree<State>(relacion.get(root),decisionTPoints);
		}
		return result;
	}
	
	private Set<StateTreeDecisionPoints<State, Integer>> findNextControllable(StrategyState<State, Integer> succ, Strategy<State,Integer> result) {
		 Set<StateTreeDecisionPoints<State, Integer>> res = new HashSet<StateTreeDecisionPoints<State, Integer>>();
		 
		 for(StrategyState<State, Integer> a:  result.getSuccessors(succ) ){
			 if(!a.equals(succ))
				 res.addAll(findNextControllable(a, result));
		 }
		 if(result.getSuccessors(succ).isEmpty())
			 res.add(relacion.get(succ));
		 return res;
	}

	protected void addUncontrollableSuccesors(State state, StrategyState<State, Integer> source, 
			int nextMemoryToConsider, boolean rankMayIncrease, Set<StrategyState<State, Integer>> successors, boolean lazynessCanDecrease, boolean goalIsSatisfied) {
		for (State succ : this.getGame().getUncontrollableSuccessors(state)) {
			boolean isBetterThan = this.isBetterThan(source, new StrategyState<State,Integer>(succ, nextMemoryToConsider),rankMayIncrease);
			Validate.isTrue(isBetterThan,"State: " + succ + " must have a better rank than state: " + state);
			StrategyState<State,Integer> target;
			if(goalIsSatisfied)
				target = new StrategyState<State,Integer>(succ, nextMemoryToConsider, maxLazyness);
			else
				target = new StrategyState<State,Integer>(succ, nextMemoryToConsider, source.getLazyness());
			
			successors.add(target);
		}
	}
	
	protected void addControllableSuccesors(State state,
			StrategyState<State, Integer> source, int nextMemoryToConsider,
			boolean rankMayIncrease,
			Set<StrategyState<State, Integer>> successors,
			boolean lazynessCanDecrease, boolean goalIsSatisfied) {
		this.addControllableSuccesors(state, source, nextMemoryToConsider, rankMayIncrease, successors, lazynessCanDecrease, goalIsSatisfied, false);
	}

	protected void addControllableSuccesors(State state,StrategyState<State, Integer> source, int nextMemoryToConsider,
			boolean rankMayIncrease, Set<StrategyState<State, Integer>> successaors, boolean lazynessCanDecrease, boolean goalIsSatisfied, boolean base) {
		
		Set<StrategyState<State, Integer>> controllableSuccessors = new HashSet<StrategyState<State,Integer>>();
		
		for (State succ : this.getGame().getControllableSuccessors(state)) {
			if (this.isBetterThan(source,new StrategyState<State,Integer>(succ, nextMemoryToConsider), rankMayIncrease)) {
				Validate.isTrue(this.isWinning(succ), "state: " + succ + " it's not winning.");
				
				StrategyState<State,Integer> target;
				if(goalIsSatisfied)
					target = new StrategyState<State,Integer>(succ, nextMemoryToConsider, maxLazyness);
				else
					target = new StrategyState<State,Integer>(succ, nextMemoryToConsider, source.getLazyness());
				controllableSuccessors.add(target);
			}
			else if(lazynessCanDecrease && this.isWinning(succ)){
				Validate.isTrue(this.isWinning(succ), "state: " + succ + " it's not winning.");
				StrategyState<State,Integer> target = new StrategyState<State,Integer>(succ, nextMemoryToConsider, source.getLazyness()-1);
				controllableSuccessors.add(target);
			}		
			else if (getGRGoal().buildPermissiveStrategy() && this.isWinning(succ)) {
				StrategyState<State,Integer> target = new StrategyState<State,Integer>(succ, nextMemoryToConsider);
				controllableSuccessors.add(target);		
				this.getWorseRank().add(new Pair<StrategyState<State,Integer>,StrategyState<State,Integer>>(source, target));
			}
		}
		
//		if(base && (!controllableSuccessors.isEmpty() && !(controllableSuccessors.size()==1 && successaors.isEmpty()))){
//		boolean zero = !successaors.isEmpty();

		if(base && (controllableSuccessors.size()>1)){
			boolean zero = false;
			decisionPoints.add(new StateDecisionPoints<State,Integer>(source, controllableSuccessors, zero));
			StateTreeDecisionPoints<State,Integer> a = new StateTreeDecisionPoints<State,Integer>(source, controllableSuccessors, zero);
			decisionTPoints.add(a);
			relacion.put(source, a);
		}
		else{
			successaors.addAll(controllableSuccessors);
		}
		
		
	}
	
}
