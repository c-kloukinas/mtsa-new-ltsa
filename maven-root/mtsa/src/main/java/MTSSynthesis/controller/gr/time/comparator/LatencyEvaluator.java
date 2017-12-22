package MTSSynthesis.controller.gr.time.comparator;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.gr.time.model.*;
import MTSSynthesis.controller.gr.time.model.schedulers.*;
import MTSSynthesis.controller.gr.time.utils.LatencyUtils;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

public class LatencyEvaluator<S,A>{

	private LTS<Pair<S,S>, A> heuristic;
	private LTS<Pair<S,S>, A> baseController;
	private Set<Pair<S,S>> heuristicFinalStates;
	private Set<Pair<S,S>> baseFinalStates;
	private ActivityDefinitions<A> activityDefinitions;
	private Set<A> controllableActions;
	private Integer maxSchedulers;
	private LTS<S,A> realEnvironment;
	private ComparatorPool<A,S> comparatorPool;
	private ActivityRelations activityRelations;
	private Set<Fluent> activityFluents;

	public LatencyEvaluator(LTS<Pair<S,S>, A> heuristic, LTS<Pair<S,S>, A> baseController, Set<Pair<S,S>> heuristicFinalStates, Set<Pair<S,S>> baseFinalStates,
                            ActivityDefinitions<A> activityDefinitions, Set<A> controllableActions, Integer maxSchedulers, LTS<S,A> realEnvironment, ActivityRelations activityRelations, Set<Fluent> activityFluents ) {
		this.heuristic = heuristic;
		this.baseController = baseController;
		this.heuristicFinalStates = heuristicFinalStates;
		this.baseFinalStates = baseFinalStates;
		this.activityDefinitions = activityDefinitions;
		this.controllableActions = controllableActions;
		this.maxSchedulers = maxSchedulers;
		this.realEnvironment = realEnvironment;
		this.activityRelations = activityRelations;
		this.activityFluents = activityFluents;
	}
	
	public Result evaluateLatency(Integer maxControllers) {
        //Start Z3 Definitions
        ResultCounter stats = null;
        int cores = Math.max(Runtime.getRuntime().availableProcessors(), 1);
        boolean iterateAll = true;
        this.comparatorPool = new ComparatorPool<A, S>(cores, activityDefinitions, activityRelations);
        int j = 0;
        int i = 0;

        //For pairwise comparison only...
//        stats = new ResultCounter();
//        ControllerComparator<S, A> controllerTask = new ControllerPairsComparator<S, A>(i, stats, null, baseController, baseFinalStates, heuristic, heuristicFinalStates, maxSchedulers, controllableActions, activityDefinitions, realEnvironment, comparatorPool, cores, activityFluents);
//        controllerTask.run();


   /*
        Generating the schedules for the controller using the random approach.
        Long start = System.nanoTime();
        ControllerGenerator<Pair<S,S>, A> controllerGenerator = new ControllerGenerator<Pair<S,S>, A>(baseController, controllableActions, baseFinalStates);
        ArrayList<Set<ControllerChooser<Pair<S, S>, A>>> controllerSchedules = new ArrayList<>();
        while(!controllerGenerator.next(size).isEmpty() && i < maxControllers) {
            controllerSchedules.add(controllerGenerator.getLasts());
            i+=controllerGenerator.getLasts().size();
        }
        ChannelManager.getInstance().out(MessageType.TIMELOG, LatencyUtils.toSeconds(System.nanoTime() - start) + "," );
        ChannelManager.getInstance().out(MessageType.TIMELOG, i + "," );
*/
        Long start = System.nanoTime();
        ChoicesBuilder<Pair<S, S>, A> choicesBuilderForBase = new ControllerChoicesBuilder<>(baseController, controllableActions, baseFinalStates);
        StrategyIterator<Pair<S, S>, A> strategyIteratorBase = new StrategyIterator<Pair<S, S>, A>(baseController, controllableActions, baseFinalStates, choicesBuilderForBase.getAllChoices());
        Set<ControllerChooser<Pair<S, S>, A>> baseSchedules = new HashSet<>();
        int baseSchedulesNumber = 0;
        ArrayList<Set<ControllerChooser<Pair<S, S>, A>>> controllerSchedules = new ArrayList<>();
        for (int k = 0; k < cores; k++) {
            controllerSchedules.add(new HashSet<ControllerChooser<Pair<S, S>, A>>());
        }
        while (strategyIteratorBase.hasNext()) {
            ControllerChooser<Pair<S, S>, A> baseScheduler = strategyIteratorBase.next();
            baseSchedules.add(baseScheduler);
            baseSchedulesNumber++;
            controllerSchedules.get(baseSchedulesNumber % cores).add(baseScheduler);
        }

        ChannelManager.getInstance().out(MessageType.TIMELOG, LatencyUtils.toSeconds(System.nanoTime() - start) + ",");
        ChannelManager.getInstance().out(MessageType.TIMELOG, baseSchedulesNumber + ",");

        ChoicesBuilder<Pair<S, S>, A> choicesWith1c = new SolutionsChoicesBuilder<>(baseController, controllableActions, baseFinalStates);
        StrategyIterator<Pair<S, S>, A> iteratorBase1c = new StrategyIterator<Pair<S, S>, A>(baseController, controllableActions, baseFinalStates, choicesWith1c.getAllChoices());
        ArrayList<ControllerChooser<Pair<S, S>, A>> controllableSchedules = new ArrayList<>();
        while (iteratorBase1c.hasNext()) {
            ControllerChooser<Pair<S, S>, A> baseScheduler = iteratorBase1c.next();
            controllableSchedules.add(baseScheduler);
        }
        ChannelManager.getInstance().out(MessageType.TIMELOG, LatencyUtils.toSeconds(System.nanoTime() - start) + ",");
        ChannelManager.getInstance().out(MessageType.TIMELOG, controllableSchedules.size() + ",");

        start = System.nanoTime();
        ChoicesBuilder<Pair<S, S>, A> choicesBuilder = new SolutionsChoicesBuilder<>(heuristic, controllableActions, heuristicFinalStates);
        StrategyIterator<Pair<S, S>, A> heuristicIterator = new StrategyIterator<Pair<S, S>, A>(heuristic, controllableActions, heuristicFinalStates, choicesBuilder.getAllChoices());
        ArrayList<ControllerChooser<Pair<S, S>, A>> heuristicSchedules = new ArrayList<>();
        while (heuristicIterator.hasNext()) {
            ControllerChooser<Pair<S, S>, A> heuristicScheduler = heuristicIterator.next();
            heuristicSchedules.add(heuristicScheduler);
        }
        ChannelManager.getInstance().out(MessageType.TIMELOG, LatencyUtils.toSeconds(System.nanoTime() - start) + ",");
        ChannelManager.getInstance().out(MessageType.TIMELOG, heuristicSchedules.size() + ",");



        start = System.nanoTime();
        ArrayList<Set<LTS<Pair<S,S>,A>>> equallyGoods = new ArrayList<>();
        Set<LTS<Pair<S,S>,A>> myControllers = new HashSet<>();
        int currentController = 0;
        while(currentController < heuristicSchedules.size() && iterateAll){
			stats = new ResultCounter();
			ControllerChooser<Pair<S,S>,A> heuristicScheduler  =  heuristicSchedules.get(currentController++);
			LTS<Pair<S,S>, A> heuristicSolution = heuristicScheduler.applyTo(heuristic);
			myControllers.add(heuristicSolution);
			try{
				int warningBetter = 0, warningEq = 0, warningWorse= 0, current = 0;
                ChannelManager.getInstance().outln(MessageType.TEMPORAL,"My Controller: " + (j++) + " \n" + heuristicSolution.toString());

                Set<LTS<Pair<S,S>,A>> myBrothers = new HashSet<>();
//		        ExecutorService executor = Executors.newFixedThreadPool(numberOfThreadsByControllers);
				while(current < controllerSchedules.size()){
					ControllerComparator<S,A> controllerTask = new ControllerPairsComparator<S,A>(i, stats, controllerSchedules.get(current++), baseController, baseFinalStates, heuristicSolution, heuristicFinalStates,maxSchedulers, controllableActions, activityDefinitions,realEnvironment, comparatorPool, cores, activityFluents);
//					executor.execute(controllerTask);
					controllerTask.run();
					i++;
					myBrothers.addAll(controllerTask.getEquallyGood());
				}

//		        executor.shutdown();
//		        while (!executor.isTerminated()) {
//		        }

                equallyGoods.add(myBrothers);

				ChannelManager.getInstance().outln(MessageType.LOG,"Finished all threads");
				ChannelManager.getInstance().outln(MessageType.REPORT,stats.toString());
				ChannelManager.getInstance().outln(stats.toString());
				ChannelManager.getInstance().outln(MessageType.LOG,"Warnings: Eq " + warningEq + " - Better" + warningBetter + " - Worse "+ warningWorse);
				ChannelManager.getInstance().outln(MessageType.LOG,"#Controllers: " + baseSchedulesNumber);
				System.gc();
				//doo = false;
			}catch(Exception e){
				e.printStackTrace();
				stats.addStat(Result.EXCEPTION);
				ChannelManager.getInstance().outln(MessageType.REPORT,stats.toString());
			}
		}

        ChannelManager.getInstance().out(MessageType.TIMELOG, LatencyUtils.toSeconds(System.nanoTime() - start) + "," );


        boolean alwaysGood = true;
        for(int m=0; m < equallyGoods.size();m++){
            for (int n=m+1; n< equallyGoods.size();n++){
                if(!equallyGoods.get(m).equals(equallyGoods.get(n))){
                    alwaysGood = false;
                    ChannelManager.getInstance().outln(MessageType.TEMPORAL, "bad: " + m + " - "+ n);
                }
            }
        }

        ChannelManager.getInstance().outln(MessageType.TEMPORAL, alwaysGood? "Always good" : "Sometimes bad...");

        if(alwaysGood){
            for (LTS<Pair<S, S>, A> myBrother: equallyGoods.get(0)){
                if(!myControllers.contains(myBrother)){
                    ChannelManager.getInstance().outln(MessageType.TEMPORAL,"Other Controller: " + " \n" + myBrother.toString());
                }
            }
        }else{
            for(Set<LTS<Pair<S, S>, A>> oneBatch : equallyGoods  ){
                ChannelManager.getInstance().outln(MessageType.TEMPORAL, "new batch... ");
                for (LTS<Pair<S, S>, A> myBrother: oneBatch){
                    if(!myControllers.contains(myBrother)){
                        ChannelManager.getInstance().outln(MessageType.TEMPORAL,"Other Controller: " + " \n" + myBrother.toString());
                    }
                }
            }
        }

		this.comparatorPool.dispose();

		if(stats != null){
			return Result.getResult(stats);
		}else{
			return Result.EXCEPTION;
		}
	}

}