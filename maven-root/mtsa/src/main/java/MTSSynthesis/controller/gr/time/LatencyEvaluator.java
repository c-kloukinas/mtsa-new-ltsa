package MTSSynthesis.controller.gr.time;

import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.gr.time.comparator.ControllerComparator;
import MTSSynthesis.controller.gr.time.comparator.ControllerPairsComparator;
import MTSSynthesis.controller.gr.time.model.*;
import MTSSynthesis.controller.gr.time.model.translator.Translator;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.google.common.collect.Sets;
import org.apache.commons.collections.SetUtils;

import java.util.HashSet;
import java.util.Set;

public class LatencyEvaluator<S,A>{

	private LTS<Pair<S,S>, A> heuristic;
	private LTS<Pair<S,S>, A> maximalControllerUsingGR1;
	private Set<Pair<S,S>> heuristicFinalStates;
	private Set<Pair<S,S>> perfectFinalStates;
	private Translator<S, Pair<S,S>> translator;
	private ActivityDefinitions<A> activityDefinitions;
	private Set<A> controllableActions;
	private Integer maxSchedulers;
	private LTS<S,A> realEnvironment;
	private ComparatorPool<A,Pair<S,S>> comparatorPool;
	private int maxThreadsByScheduler;
	private int numberOfThreadsByControllers;
	private ActivityRelations activityRelations;

	public LatencyEvaluator(LTS<Pair<S,S>, A> heuristic, LTS<Pair<S,S>, A> maximalControllerUsingGR1,Set<Pair<S,S>> heuristicFinalStates, Set<Pair<S,S>> perfectFinalStates,
							ActivityDefinitions<A> activityDefinitions, Translator<S, Pair<S,S>> translator2, Set<A> controllableActions, Integer maxSchedulers, LTS<S,A> realEnvironment, ActivityRelations activityRelations ) {
		this.heuristic = heuristic;
		this.maximalControllerUsingGR1 = maximalControllerUsingGR1;
		this.heuristicFinalStates = heuristicFinalStates;
		this.perfectFinalStates = perfectFinalStates;
		this.translator = translator2;
		this.activityDefinitions = activityDefinitions;
		this.controllableActions = controllableActions;
		this.maxSchedulers = maxSchedulers;
		this.realEnvironment = realEnvironment;
		this.maxThreadsByScheduler = 8;
		this.numberOfThreadsByControllers =1;
		this.activityRelations = activityRelations;
	}
	
	public Result evaluateLatency(Integer maxControllers) {
		//Start Z3 Definitions
		ResultCounter stats = new ResultCounter();
		StrategyIterator<Pair<S,S>,A> heuristicIterator  = new StrategyIterator<Pair<S,S>,A>(heuristic, controllableActions ,heuristicFinalStates);
		ChannelManager.getInstance().outln(MessageType.LOG,"#Heuristic Solutions:" + heuristicIterator.getSize());
		boolean doo = true;
		this.comparatorPool = new ComparatorPool<A, Pair<S,S>>(maxThreadsByScheduler*numberOfThreadsByControllers
				,activityDefinitions, maximalControllerUsingGR1.getStates(),"f1","f2", activityRelations);
//		Translator<P,P> trivialTranslator = new TrivialTranslator<P>();
		while(heuristicIterator.hasNext() && doo){
			ControllerChooser<Pair<S,S>,A> heuristicScheduler  =  heuristicIterator.next();
			LTS<Pair<S,S>, A> result2 = heuristicScheduler.applyTo(heuristic);
			try{
				ControllerGenerator<Pair<S,S>, A> controllerGenerator = new ControllerGenerator<Pair<S,S>, A>(maximalControllerUsingGR1, controllableActions, perfectFinalStates);
				int warningBetter = 0, warningEq = 0, warningWorse= 0 ;
				int i = 0;
				int size = maxControllers/numberOfThreadsByControllers;
//		        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreadsByControllers);
				while(!controllerGenerator.next(size).isEmpty() && i < maxControllers){
					ControllerComparator<S,A> controllerTask = getControllerComparator(i, controllerGenerator.getLasts() ,stats, maximalControllerUsingGR1, perfectFinalStates, result2, heuristicFinalStates,
							maxSchedulers, controllableActions, activityDefinitions,realEnvironment, translator, comparatorPool, maxThreadsByScheduler);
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


	private ControllerComparator<S, A> getControllerComparator(int i, Set<ControllerChooser<Pair<S,S>, A>> controllerChooser, ResultCounter stats,
																			 LTS<Pair<S, S>, A> maximalController, Set<Pair<S, S>> perfectFinalStates,
																			 LTS<Pair<S, S>, A> result2, Set<Pair<S, S>> heuristicFinalStates,
																			 Integer maxSchedulers, Set<A> controllableActions,
																			 ActivityDefinitions<A> activityDefinitions,
																			 LTS<S, A> realEnvironment, Translator<S, Pair<S, S>> translator, ComparatorPool<A, Pair<S,S>> comparator, Integer maxThreads) {
		return  new ControllerPairsComparator<S,A>(i, stats, controllerChooser, maximalController, perfectFinalStates, result2, heuristicFinalStates,maxSchedulers, controllableActions, activityDefinitions,realEnvironment, translator, comparator, maxThreads);
	}
	
}