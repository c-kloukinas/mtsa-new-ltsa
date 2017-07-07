package MTSSynthesis.controller.gr.time;

import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.gr.time.comparator.ControllerComparator;
import MTSSynthesis.controller.gr.time.model.*;
import MTSSynthesis.controller.gr.time.model.translator.Translator;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.microsoft.z3.BoolExpr;
import com.microsoft.z3.Z3Exception;

import java.util.HashMap;
import java.util.Set;

public abstract class LatencyEvaluator<P,A,S>{

	protected LTS<P, A> heuristic;
	protected LTS<P, A> maximalControllerUsingGR1;
	protected Set<P> heuristicFinalStates; 
	protected Set<P> perfectFinalStates;
	protected Translator<S, P> translator;
	protected ActivityDefinitions<A> activityDefinitions;
	protected Set<A> controllableActions;
	protected HashMap<GenericChooser<S,A,P>,BoolExpr> heuristicGamas;
	protected Integer maxSchedulers;
	LTS<S,A> realEnvironment;
	ComparatorPool<A,P> comparatorPool;
	private int maxThreadsByScheduler;
	private int numberOfThreadsByControllers;
	private ActivityRelations activityRelations;
	
	public LatencyEvaluator(LTS<P, A> heuristic, LTS<P, A> maximalControllerUsingGR1,Set<P> heuristicFinalStates, Set<P> perfectFinalStates, ActivityDefinitions<A> activityDefinitions, Translator<S, P> translator2, Set<A> controllableActions, Integer maxSchedulers, LTS<S,A> realEnvironment, ActivityRelations activityRelations ) {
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
		HeuristicSolutionsSchedulerIterator<P,A> heuristicIterator  = new HeuristicSolutionsSchedulerIterator<P,A>(heuristic, controllableActions ,heuristicFinalStates);
		ChannelManager.getInstance().outln(MessageType.LOG,"#Heuristic Solutions:" + heuristicIterator.getSize());
		boolean doo = true;
		this.comparatorPool = new ComparatorPool<A,P>(maxThreadsByScheduler*numberOfThreadsByControllers
				,activityDefinitions, maximalControllerUsingGR1.getStates(),"f1","f2", activityRelations);
//		Translator<P,P> trivialTranslator = new TrivialTranslator<P>();
		while(heuristicIterator.hasNext() && doo){
			Chooser<P,A> heuristicScheduler  =  heuristicIterator.next();
			LTS<P, A> result2 = heuristicScheduler.applyTo(heuristic);
			try{
				preCalculateGamaForHeuristic();
				ControllerGenerator<P, A> controllerGenerator = new ControllerGenerator<P, A>(maximalControllerUsingGR1, controllableActions,perfectFinalStates);
				int warningBetter = 0, warningEq = 0, warningWorse= 0 ;
				int i = 0;
				int size = maxControllers/numberOfThreadsByControllers;
//		        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreadsByControllers);
				while(!controllerGenerator.next(size).isEmpty() && i < maxControllers){
					ControllerComparator<S,A,P> controllerTask = getControllerComparator(i,controllerGenerator.getLasts() ,stats, maximalControllerUsingGR1, perfectFinalStates, result2, heuristicFinalStates, 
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

//	protected BoolExpr getGama2(GenericChooser<S,A,P> scheduler) throws Z3Exception {
//		return heuristicGamas.get(scheduler);
//	}
	
	protected abstract ControllerComparator<S, A, P> getControllerComparator(int i, Set<ControllerChooser<P, A>> controllerChooser, ResultCounter stats,
			LTS<P, A> result1, Set<P> perfectFinalStates2, LTS<P, A> result2,
			Set<P> heuristicFinalStates2, Integer maxSchedulers2,
			Set<A> controllableActions2,
			ActivityDefinitions<A> activityDefinitions2,
			LTS<S, A> realEnvironment2, Translator<S, P> translator2, ComparatorPool<A, P> comparator2,  Integer maxThreads);

	protected abstract Set<GenericChooser<S, A, P>> getSchedulers(LTS<P, A> result1, LTS<P, A> result2);
	
	protected abstract void preCalculateGamaForHeuristic() throws Z3Exception;
	
	protected abstract GenericChooser<S, A, P> getScheduler();
	
}