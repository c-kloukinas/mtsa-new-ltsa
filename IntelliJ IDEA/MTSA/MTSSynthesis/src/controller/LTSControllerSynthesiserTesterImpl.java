package controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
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
import controller.gr.time.GamaCalculator2;
import controller.gr.time.Scheduler;
import controller.gr.time.SchedulerIterator;
import controller.model.gr.GRControllerGoal;
import controller.model.gr.GRGame;
import controller.model.gr.concurrency.GRCGame;

public class LTSControllerSynthesiserTesterImpl<S,A> implements LTSControllerSynthesiser<S,A> {

	/* (non-Javadoc)
	 * @see controller.LTSControllerSynthesiser#synthesise(ac.ic.doc.mtstools.model.MTS, controller.model.ControllerGoal)
	 */
	@Override
	public MTS<StrategyState<S, Integer>, A> synthesiseGR(MTS<S, A> plant, GRControllerGoal<A> goal) {

		//TODO: Remove this when ConcurrencyGRGameSolver is ready.
		boolean CONCURRENCY_DEFINED = !goal.getConcurrencyFluents().isEmpty();
		GameSolver<S, Integer> solver;
		GRGameSolver<S> gSolver;
		
		ArrayList<GameSolver<S, Integer>> solvers = new ArrayList<GameSolver<S, Integer>>();
		ArrayList<GameSolver<S, Integer>> gSolvers = new ArrayList<GameSolver<S, Integer>>();

		int maxLazyness = goal.getLazyness();
		
		GRGame<S> g;
		
		GRGame<S> nGame = new GRGameBuilder<S, A>().buildGRCGameFrom(plant, goal);
		GRRankSystem<S> nSystem = new GRRankSystem<S>(nGame.getStates(), nGame.getGoal().getGuarantees(), nGame.getGoal().getAssumptions(), nGame.getGoal().getFailures());
		//Cambiar otra vez por el random
//		gSolver = new LazyRandomGRGameSolver<S>(nGame, nSystem, maxLazyness);
		gSolver = new LazyGRGameSolver<S>(nGame, nSystem, maxLazyness);
		solver = gSolver;
		g = nGame;
		
		solvers.add(gSolver);
		gSolvers.add(gSolver);
		
		if(goal.isNonTransient()){
			GRCGame<S> game = new GRGameBuilder<S, A>().buildGRCGameFrom(plant, goal);
			GRRankSystem<S> system = new GRRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures());
			gSolver = new LazyGRGameSolver<S>(game, system, maxLazyness);
			TransientRankSystem<S> transientSystem = new TransientRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures(),maxLazyness);
			solver = new TransientGRGameSolver<S>(game, (GRGameSolver<S>) gSolver, transientSystem);
			g = game;
			solvers.add(solver);
			gSolvers.add(gSolver);
		}
		
		if(CONCURRENCY_DEFINED){
			GRCGame<S> game = new GRGameBuilder<S, A>().buildGRCGameFrom(plant, goal);
			GRRankSystem<S> system = new GRRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures());
			gSolver = new LazyGRGameSolver<S>(game, system, maxLazyness);
			ConcurrencyRankSystem<S> concuSystem = new ConcurrencyRankSystem<S>(game.getStates(), game.getGoal().getGuarantees(), game.getGoal().getAssumptions(), game.getGoal().getFailures(), game.getGoal().getConcurrencyInformation(), maxLazyness);
			solver = new ConcurrencyGRGameSolver<S>(game, (GRGameSolver<S>) gSolver, concuSystem);
			g = game;
			solvers.add(solver);
			gSolvers.add(gSolver);
		}

		for (GameSolver<S, Integer> gameSolver : solvers) {
			gameSolver.solveGame();
		}
		
//		solver.solveGame();
		if (solvers.get(0).isWinning(plant.getInitialState())) {
			
			ArrayList<MTS<StrategyState<S, Integer>, A>> results = new ArrayList<MTS<StrategyState<S, Integer>, A>>();
			
			for(int i=0; i<solvers.size(); i++){
				GameSolver<S, Integer> gameSolver = solvers.get(i);
				GRGameSolver<S> grSolver = (GRGameSolver<S>) gSolvers.get(i);

				MTS<StrategyState<S, Integer>, A> result = getResult(plant, gameSolver, grSolver);
				results.add(result);
			}
			if(results.size() > 1){
				try{
					///
					GameSolver<S, Integer> gameSolver = solvers.get(0);
					GRGameSolver<S> grSolver = (GRGameSolver<S>) gSolvers.get(0);
					
					// START: FULL COMPARISON
					MTS<StrategyState<S, Integer>, A> result2 = results.get(1);
					Map<String,Integer> stats = new HashMap<String,Integer>();
					
					Stack<MTS<StrategyState<S, Integer>, A>> resultados = getResults(plant, gameSolver, grSolver);
					SchedulerIterator<S,A> schedulerIterator  = new SchedulerIterator<S,A>(results.get(0), goal, grSolver.getGRGoal().getGuarantee(1));
					while(!resultados.isEmpty()){
						MTS<StrategyState<S, Integer>, A> result1 = resultados.pop();
						try{
							while(schedulerIterator.hasNext()){
								Scheduler<S,A> scheduler = schedulerIterator.next();
								MTS<StrategyState<S, Integer>, A> result_1_schedulled = scheduler.applyTo(result1);
								MTS<StrategyState<S, Integer>, A> result_2_schedulled = scheduler.applyTo(result2);
								String res = GamaCalculator2.compareControllers(g, result_1_schedulled, result_2_schedulled);
								addStat(stats,res);
								System.out.println(stats.toString());
							}
							schedulerIterator.reset();
						}catch(Exception e){
							System.out.println("EXCEPTION");
						}
					}
					// END: FULL COMPARISON
					
//					///START: RANDOM TEST
//					int repetidos = 0; 
//					int cant = 1;
//					Set<MTS<StrategyState<S, Integer>, A>> randoms = new HashSet<MTS<StrategyState<S, Integer>, A>>();
//					int i = 0;
//					
//					schedulerIterator.reset();
//					
//					MTS<StrategyState<S, Integer>, A> result1 = getResult(plant, gameSolver, grSolver);
//					result1.removeUnreachableStates();
//					Scheduler<S,A> scheduler = schedulerIterator.next();
//					while (i < cant || repetidos == 10) {
//						if(!randoms.contains(result1)){
//							while(schedulerIterator.hasNext()){
//								MTS<StrategyState<S, Integer>, A> result_1_schedulled = scheduler.applyTo(result1);
//								MTS<StrategyState<S, Integer>, A> result_2_schedulled = scheduler.applyTo(result2);
//								String res =  GamaCalculator2.compareControllers(g, result_1_schedulled, result_2_schedulled);
//								addStat(stats,res);
//								i++;
//								repetidos = 0;
//								System.out.println(stats.toString());
//							}
//							schedulerIterator.reset();
//						}else{
//							System.out.println("Repetido");
//							repetidos++;
//							i--;
//						}
//					}
//					///END: RANDOM TEST
					
//					GamaCalculator2.compareControllers(g, results);
//					RuleBasedCalculator.compareControllers(g, results);
				}catch(Exception e){
					e.printStackTrace();
					System.out.println("Can't Calculate Time Expression");
				}
			}
			
			int last = results.size()-1;
			results.get(last).removeUnreachableStates();
			return results.get(last);
		} else {
			return null;
		}
	}

	
	private void addStat(Map<String, Integer> stats, String res) {
		if(stats.keySet().contains(res)){
			stats.put(res, stats.get(res)+1);
		}else{
			stats.put(res, 1);
		}
	}


	private  Stack<MTS<StrategyState<S, Integer>, A>> getResults(MTS<S, A> plant,
			GameSolver<S, Integer> gameSolver,
			GRGameSolver<S> grSolver) {
		
		LazyGRGameSolver<S> lazySolver = ((LazyGRGameSolver<S>) grSolver);
		Set<MTS<StrategyState<S, Integer>, A>> results = new HashSet<MTS<StrategyState<S, Integer>, A>>();
		int lazyness = lazySolver.getMaxLazyness();
		Set<Pair<StrategyState<S, Integer>, StrategyState<S, Integer>>> worseRank = grSolver.getWorseRank();

		for (Strategy<S,Integer> mts : lazySolver.buildAllStrategies()) {
			MTS<StrategyState<S, Integer>, A> result = GameStrategyToMTSBuilder.getInstance().buildMTSFrom(plant, mts, worseRank, lazyness);
			result.removeUnreachableStates();
			results.add(result);
		}
		
		Stack<MTS<StrategyState<S, Integer>, A> > resultados = new Stack<MTS<StrategyState<S, Integer>, A> >();
		for (MTS<StrategyState<S, Integer>, A>  result : results) {
			resultados.add(result);
		}
		results.clear();
		return resultados;
	}

	private MTS<StrategyState<S, Integer>, A> getResult(MTS<S, A> plant,
			GameSolver<S, Integer> gameSolver,
			GRGameSolver<S> grSolver) {
		Strategy<S,Integer> strategy = gameSolver.buildStrategy();
		
		Set<Pair<StrategyState<S, Integer>, StrategyState<S, Integer>>> worseRank = grSolver.getWorseRank();
		
		int lazyness = 0;
		try {
			lazyness = ((LazyGRGameSolver<S>) grSolver).getMaxLazyness();
		} catch (Exception e) {
			System.out.println("This model doesn't have lazyness.");
		}
		
		MTS<StrategyState<S, Integer>, A> result = GameStrategyToMTSBuilder.getInstance().buildMTSFrom(plant, strategy, worseRank, lazyness);
		return result;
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
		
		GameSolver<S,Integer> solver = new PerfectInfoGRGameSolver<S>(game, system);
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
    // TODO Auto-generated method stub
    return null;
  }
}
