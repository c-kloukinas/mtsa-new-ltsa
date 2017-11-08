package MTSSynthesis.controller;

import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.game.model.SynthesisType;
import MTSSynthesis.controller.gr.time.reachability.ReachabilityGameSolver;
import MTSSynthesis.controller.gr.time.utils.LatencyUtils;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.game.gr.GRGameSolver;
import MTSSynthesis.controller.game.gr.GRRank;
import MTSSynthesis.controller.game.gr.GRRankSystem;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.gr.lazy.LazyGRGameSolver;
import MTSSynthesis.controller.game.gr.perfect.PerfectInfoGRGameSolver;
import MTSSynthesis.controller.game.model.GameSolver;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.game.util.GRGameBuilder;
import MTSSynthesis.controller.game.util.GameStrategyToMTSBuilder;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;

public class LTSControllerSynthesiserImpl<S,A> implements LTSControllerSynthesiser<S,A> {

  private GRGame<S> game;
  
	/* (non-Javadoc)
	 * @see controller.LTSControllerSynthesiser#synthesise(ac.ic.doc.mtstools.model.MTS, controller.model.ControllerGoal)
	 */
	@Override
	public MTS<StrategyState<S, Integer>, A> synthesiseGR(MTS<S, A> plant, GRControllerGoal<A> goal) {
		//TODO: Remove this when ConcurrencyGRGameSolver is ready.
		int maxLazyness = goal.getLazyness();
		GRGameSolver<S> solver;

		game = new GRGameBuilder<S, A>().buildGRGameFrom(plant, goal);

		if(maxLazyness > 0 ){
			GRRankSystem<S> system = new GRRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures());
			solver = new LazyGRGameSolver<S>(game, system, maxLazyness);
		}else{
			solver = getPerfectInfoGRSolver();
		}

		MTS<StrategyState<S, Integer>, A>  result =  generateStrategy(plant, maxLazyness, solver);

		return result;
	}

	private GRGameSolver<S> getPerfectInfoGRSolver() {
		GRRankSystem<S> system = new GRRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures());
		GRGameSolver<S> solver = new PerfectInfoGRGameSolver<S>(game, system);
		return solver;
	}


	public  MTS<StrategyState<S, Integer>, A> synthesiseUniversalReachability(MTS<S, A> plant, GRControllerGoal<A> goal){
		game = new GRGameBuilder<S, A>().buildGRGameFrom(plant, goal);

		GRGameSolver<S> solver = getReachabilitySolver();

		MTS<StrategyState<S, Integer>, A>  result =  generateStrategy(plant, 0, solver);

		return result;
	}

	private ReachabilityGameSolver<S> getReachabilitySolver() {
		GRRankSystem<S> system = new GRRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures());
		ReachabilityGameSolver<S> solver = new ReachabilityGameSolver<S>(game, system);
		return solver;
	}

	public Pair< MTS<StrategyState<S, Integer>, A>, MTS<StrategyState<S, Integer>, A>> synthesiseBoth(MTS<S, A> plant, GRControllerGoal<A> goal){

		Long start = System.nanoTime();
		game = new GRGameBuilder<S, A>().buildGRGameFrom(plant, goal);
		Long buildingGame = System.nanoTime() - start;

		start = System.nanoTime();
		GRGameSolver<S> reachabilitySolver = getReachabilitySolver();
		MTS<StrategyState<S, Integer>, A> reachabilitySolution = generateStrategy(plant, 0, reachabilitySolver);
		Long buildingReachability =  System.nanoTime() - start;

		start = System.nanoTime();
		GRGameSolver<S> perfectInfoGRSolver = getPerfectInfoGRSolver();
		MTS<StrategyState<S, Integer>, A> gr1Solution = generateStrategy(plant, 0, perfectInfoGRSolver);
		Long buildingGR1Strategy = System.nanoTime() - start;

		Double buildingGameSeconds = LatencyUtils.toSeconds(buildingGame);
		Double buildingGR1Seconds = LatencyUtils.toSeconds(buildingGR1Strategy);
		Double buildingReachabilitySeconds = LatencyUtils.toSeconds(buildingReachability);

		ChannelManager.getInstance().out(MessageType.TIMELOG, buildingGameSeconds + "," + 	game.getStates().size() + "," + buildingGR1Seconds + ","  + gr1Solution.getStates().size() + "," + buildingReachabilitySeconds + "," + 	reachabilitySolution.getStates().size() + "," );

		return new Pair<>(gr1Solution,reachabilitySolution);
	}



	private MTS<StrategyState<S, Integer>, A> generateStrategy(MTS<S, A> plant, int maxLazyness, GRGameSolver<S> solver) {
		solver.solveGame();
		if (solver.isWinning(plant.getInitialState())) {
			Strategy<S, Integer> strategy = solver.buildStrategy();
			//TODO refactor permissive
			Set<Pair<StrategyState<S, Integer>, StrategyState<S, Integer>>> worseRank = solver.getWorseRank();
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
