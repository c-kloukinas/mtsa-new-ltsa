package MTSSynthesis.controller.gr.time.comparator;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.gr.time.model.*;
import MTSSynthesis.controller.gr.time.model.schedulers.ControllerChooser;
import MTSSynthesis.controller.gr.time.model.schedulers.ControllerGenerator;
import MTSSynthesis.controller.gr.time.model.schedulers.StrategyIterator;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.Set;

public class LatencyEvaluator<S,A>{

	private LTS<Pair<S,S>, A> heuristic;
	private LTS<Pair<S,S>, A> maximalControllerUsingGR1;
	private Set<Pair<S,S>> heuristicFinalStates;
	private Set<Pair<S,S>> perfectFinalStates;
	private ActivityDefinitions<A> activityDefinitions;
	private Set<A> controllableActions;
	private Integer maxSchedulers;
	private LTS<S,A> realEnvironment;
	private ComparatorPool<A,S> comparatorPool;
	private int maxThreadsByScheduler;
	private int numberOfThreadsByControllers;
	private ActivityRelations activityRelations;
	private Set<Fluent> activityFluents;

	public LatencyEvaluator(LTS<Pair<S,S>, A> heuristic, LTS<Pair<S,S>, A> maximalControllerUsingGR1,Set<Pair<S,S>> heuristicFinalStates, Set<Pair<S,S>> perfectFinalStates,
							ActivityDefinitions<A> activityDefinitions, Set<A> controllableActions, Integer maxSchedulers, LTS<S,A> realEnvironment, ActivityRelations activityRelations, Set<Fluent> activityFluents ) {
		this.heuristic = heuristic;
		this.maximalControllerUsingGR1 = maximalControllerUsingGR1;
		this.heuristicFinalStates = heuristicFinalStates;
		this.perfectFinalStates = perfectFinalStates;
		this.activityDefinitions = activityDefinitions;
		this.controllableActions = controllableActions;
		this.maxSchedulers = maxSchedulers;
		this.realEnvironment = realEnvironment;
		this.maxThreadsByScheduler = 8;
		this.numberOfThreadsByControllers =1;
		this.activityRelations = activityRelations;
		this.activityFluents = activityFluents;
	}
	
	public Result evaluateLatency(Integer maxControllers) {
		//Start Z3 Definitions
		ResultCounter stats = new ResultCounter();
		StrategyIterator<Pair<S,S>,A> heuristicIterator  = new StrategyIterator<Pair<S,S>,A>(heuristic, controllableActions ,heuristicFinalStates);
		ChannelManager.getInstance().outln(MessageType.LOG,"#Heuristic Solutions:" + heuristicIterator.getSize());
		boolean doo = true;
		this.comparatorPool = new ComparatorPool<A,S>(maxThreadsByScheduler*numberOfThreadsByControllers
				,activityDefinitions, activityRelations);
		while(heuristicIterator.hasNext() && doo){
			ControllerChooser<Pair<S,S>,A> heuristicScheduler  =  heuristicIterator.next();
			LTS<Pair<S,S>, A> heuristicSolution = heuristicScheduler.applyTo(heuristic);
			try{
				ControllerGenerator<Pair<S,S>, A> controllerGenerator = new ControllerGenerator<Pair<S,S>, A>(maximalControllerUsingGR1, controllableActions, perfectFinalStates);
				int warningBetter = 0, warningEq = 0, warningWorse= 0 ;
				int i = 0;
				int size = maxControllers/numberOfThreadsByControllers;
//		        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreadsByControllers);
				while(!controllerGenerator.next(size).isEmpty() && i < maxControllers){
					ControllerComparator<S,A> controllerTask = new ControllerPairsComparator<S,A>(i, stats, controllerGenerator.getLasts(), maximalControllerUsingGR1, perfectFinalStates, heuristicSolution, heuristicFinalStates,maxSchedulers, controllableActions, activityDefinitions,realEnvironment, comparatorPool, maxThreadsByScheduler, activityFluents);
//					executor.execute(controllerTask);
					controllerTask.run();
					i+=controllerGenerator.getLasts().size();
				}
//		        executor.shutdown();
//		        while (!executor.isTerminated()) {
//		        }

				ChannelManager.getInstance().outln(MessageType.LOG,"Finished all threads");
				ChannelManager.getInstance().outlnAllChannels(stats.toString());
				ChannelManager.getInstance().outln(MessageType.LOG,"Warnings: Eq " + warningEq + " - Better" + warningBetter + " - Worse "+ warningWorse);
				ChannelManager.getInstance().outln(MessageType.LOG,"#Controllers: " + controllerGenerator.getGenerated().size());
				System.gc();
				doo = false;
			}catch(Exception e){
				e.printStackTrace();
				stats.addStat(Result.EXCEPTION);
				ChannelManager.getInstance().outln(MessageType.REPORT,stats.toString());
			}
		}
		this.comparatorPool.dispose();

		return getResult(stats);
	}

	private Result getResult(ResultCounter stats) {
		if(stats.contains(Result.INCOMPARABLES) ||
				(stats.contains(Result.BETTER) && stats.contains(Result.WORSE)))
			return Result.INCOMPARABLES;
		else{
			if(stats.contains(Result.BETTER)){
				return Result.BETTER;
			}else if(stats.contains(Result.WORSE)){
				return Result.WORSE;
			}else{
				return Result.EQUALLYGOOD;
			}
		}
	}

	
}