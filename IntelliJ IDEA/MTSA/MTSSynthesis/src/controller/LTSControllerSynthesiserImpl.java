package controller;

import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import ac.ic.doc.commons.relations.Pair;
import ac.ic.doc.mtstools.model.MTS;
import ar.dc.uba.model.condition.FluentUtils;
import ar.dc.uba.model.condition.Formula;
import ar.dc.uba.model.language.Symbol;
import controller.game.gr.GRGameSolver;
import controller.game.gr.GRRank;
import controller.game.gr.GRRankSystem;
import controller.game.gr.StrategyState;
import controller.game.gr.concurrency.ConcurrencyGRGameSolver;
import controller.game.gr.concurrency.ConcurrencyRankSystem;
import controller.game.gr.concurrency.transients.TransientGRGameSolver;
import controller.game.gr.concurrency.transients.TransientRankSystem;
import controller.game.gr.lazy.LazyGRGameSolver;
import controller.game.gr.perfect.PerfectInfoGRGameSolver;
import controller.game.model.GameSolver;
import controller.game.model.Strategy;
import controller.game.util.GRGameBuilder;
import controller.game.util.GameStrategyToMTSBuilder;
import controller.model.gr.GRControllerGoal;
import controller.model.gr.GRGame;
import controller.model.gr.concurrency.GRCGame;

public class LTSControllerSynthesiserImpl<S,A> implements LTSControllerSynthesiser<S,A> {

  private GRGame<S> game;
  
	/* (non-Javadoc)
	 * @see controller.LTSControllerSynthesiser#synthesise(ac.ic.doc.mtstools.model.MTS, controller.model.ControllerGoal)
	 */
	@Override
	public MTS<StrategyState<S, Integer>, A> synthesiseGR(MTS<S, A> plant, GRControllerGoal<A> goal) {

		//TODO: Remove this when ConcurrencyGRGameSolver is ready.
		boolean CONCURRENCY_DEFINED = !goal.getConcurrencyFluents().isEmpty();
		GameSolver<S, Integer> solver;
		GRGameSolver<S> gSolver;
		
		int maxLazyness = goal.getLazyness();
		
		GRGame<S> g;
		if(goal.isNonTransient()){
			game = new GRGameBuilder<S, A>().buildGRCGameFrom(plant, goal);
			GRCGame<S> grcGame = (GRCGame<S>) game;
			GRRankSystem<S> system = new GRRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures());
			gSolver = new LazyGRGameSolver<S>(game, system, maxLazyness);
			TransientRankSystem<S> transientSystem = new TransientRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures(),maxLazyness);
			solver = new TransientGRGameSolver<S>(grcGame, (GRGameSolver<S>) gSolver, transientSystem);
			g = game;
		}else if(CONCURRENCY_DEFINED){
			GRCGame<S> game = new GRGameBuilder<S, A>().buildGRCGameFrom(plant, goal);
			GRRankSystem<S> system = new GRRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures());
			gSolver = new LazyGRGameSolver<S>(game, system, maxLazyness);
			ConcurrencyRankSystem<S> concuSystem = new ConcurrencyRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures(), game.getGoal().getConcurrencyInformation(), maxLazyness);
			solver = new ConcurrencyGRGameSolver<S>(game, (GRGameSolver<S>) gSolver, concuSystem);
			g = game;
		}else if(maxLazyness > 0 ){
			GRGame<S> game = new GRGameBuilder<S, A>().buildGRGameFrom(plant, goal);
			GRRankSystem<S> system = new GRRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures());
			gSolver = new LazyGRGameSolver<S>(game, system, maxLazyness);
			solver = gSolver;
			g = game;
		}else{
			game = new GRGameBuilder<S, A>().buildGRGameFrom(plant, goal);
			GRRankSystem<S> system = new GRRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures());
			gSolver = new PerfectInfoGRGameSolver<S>(game, system);
			solver = gSolver;
			g = game;
		}
		
		solver.solveGame();
		if (solver.isWinning(plant.getInitialState())) {
			Strategy<S, Integer> strategy = solver.buildStrategy();
			
			//TODO refactor permissive
			GRGameSolver<S> grSolver = (GRGameSolver<S>) gSolver;
			Set<Pair<StrategyState<S, Integer>, StrategyState<S, Integer>>> worseRank = grSolver.getWorseRank();
			MTS<StrategyState<S, Integer>, A> result = GameStrategyToMTSBuilder.getInstance().buildMTSFrom(plant, strategy, worseRank, maxLazyness);
			
			result.removeUnreachableStates();
			return result;
		} else {
			return null;
		}
	}

	

	/* (non-Javadoc)
	 * @see controller.LTSControllerSynthesiser#checkAssumptionsCompatibility(ac.ic.doc.mtstools.model.MTS, controller.model.ControllerGoal)
	 */
	@Override
	public boolean checkGRAssumptionsCompatibility(MTS<S, A> plant, GRControllerGoal<A> goal) {
		
		if (!goal.getFaults().isEmpty()){
			Set<Symbol> symbols = FluentUtils.getInstance().getInitiatingSymbols(goal.getFluentsInFaults());
			goal.addAllControllableActions(this.symbolsToActions(symbols));
		}

		//no goals needed.
		goal.getGuarantees().clear();
		goal.getFaults().clear();
		
		goal.addGuarantee(Formula.FALSE_FORMULA);
		GRGame<S> game = new GRGameBuilder<S,A>().buildGRGameFrom(plant, goal);
		GRRankSystem<S> system = new GRRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures());
		
		GameSolver<S, Integer> solver = new PerfectInfoGRGameSolver<S>(game, system);
		solver.solveGame();
		
		/* 
		 * If for every reachable state the controller cannot force the assumptions 
		 * not to hold, then the assumptions are compatible with the plant.  
		 */
		Boolean stateRemoved = plant.removeUnreachableStates();
		Logger.getAnonymousLogger().log(Level.INFO, "Environment model with"+ (stateRemoved?"": "out") + " unreachable states");
		for (S state : plant.getStates()) {
			GRRank rank = system.getRank(new StrategyState<S,Integer>(state, 1));
			if (!rank.isInfinity()) {
				return false;
			}
		}
		return true;
	}

	/*
	 * This method is a hack needed to handle Symbols
	 */
	@SuppressWarnings("unchecked")
	private Set<A> symbolsToActions(Set<Symbol> symbols) {
		Set<A> actions = new HashSet<A>();
		for (Symbol symbol : symbols) {
			//TODO Symbol class needs refactor. Actually it's not needed. 
			actions.add((A)symbol.toString());
		}
		return actions;
	}

  @Override
  public GRGame<S> getGame()
  {
    return game;
  }
}
