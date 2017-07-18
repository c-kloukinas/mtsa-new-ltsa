package MTSSynthesis.controller.gr.time.comparator;

import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.gr.time.*;
import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.gr.time.model.ComparatorPool;
import MTSSynthesis.controller.gr.time.model.Result;
import MTSSynthesis.controller.gr.time.model.translator.Translator;
import MTSSynthesis.controller.gr.time.model.translator.TrivialTranslator;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.microsoft.z3.Z3Exception;

import java.util.Calendar;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public abstract class ControllerComparator<S,A> implements Runnable {

    ResultCounter stats; 
    LTS<Pair<S,S>, A> result1;
    LTS<Pair<S,S>, A> maximalController;
	Set<Pair<S,S>> finalStates1;
	LTS<Pair<S,S>, A> result2;
	Set<Pair<S,S>> finalStates2;
	Integer maxSchedulers;
	Integer id;
	Set<A> controllableActions;
	Translator<S, Pair<S,S>> translator;
	ComparatorPool<A, Pair<S,S>> comparatorPool;
	Set<ControllerChooser< Pair<S,S>, A>> controllerChooser;
	LTS<S,A> realEnvironment;
	ActivityDefinitions<A> activityDefinitions;
	Integer maxThreads;
	
    public ControllerComparator(Integer id, ResultCounter stats, Set<ControllerChooser< Pair<S,S>, A>> controllerChooser, LTS<Pair<S,S>, A> maximalController,
			Set<Pair<S,S>> finalStates1, LTS<Pair<S,S>, A> result2,
			Set<Pair<S,S>> finalStates2,
			Integer maxSchedulers, 
			Set<A> controllableActions,
			ActivityDefinitions<A> activityDefinitions,
			LTS<S,A> realEnvironment, Translator<S, Pair<S,S>> translator,
			ComparatorPool<A,Pair<S,S>> comparator, Integer maxThreads) {
    	this.maximalController = maximalController;
    	this.result1 = null;
    	this.result2 = result2;
    	this.stats = stats;
    	this.finalStates1 = finalStates1;
    	this.finalStates2 = finalStates2;
    	this.maxSchedulers = maxSchedulers;
    	this.id =id;
    	this.controllableActions = controllableActions;
    	this.translator = translator;
    	this.comparatorPool = comparator;
    	this.controllerChooser = controllerChooser;
    	this.realEnvironment = realEnvironment;
    	this.activityDefinitions = activityDefinitions;
    	this.maxThreads = maxThreads;
	}

	@Override
    public void run() {
        ChannelManager.getInstance().outln(MessageType.DEBUG,Thread.currentThread().getName() + " Start. Command = "+ id.toString());
        try {
        	int i = 0;

        	for (ControllerChooser<Pair<S,S>, A> controllerScheduler : this.controllerChooser) {
        		this.result1 = controllerScheduler.applyTo(maximalController);
        		Result ctr_res = compare();
				ChannelManager.getInstance().outln(MessageType.LOG,"Controller: " + (id + i++) + " " + ctr_res);
//        		comparator.disposeContext();
			}
//    		comparator.disposeAll();
		} catch (Z3Exception e) {
			ChannelManager.getInstance().outln(MessageType.LOG,Thread.currentThread().getName() + " had an exception.");
			e.printStackTrace();
		}
		ChannelManager.getInstance().outln(MessageType.DEBUG,Thread.currentThread().getName() + " End.");
    }

    protected Result compare() throws Z3Exception {
		String END_TO_END_NAME_1 = comparatorPool.getStopwatchName1();
		String END_TO_END_NAME_2 = comparatorPool.getStopwatchName2();
		ResultCounter ctr_stats = new ResultCounter();
		Result ctr_res = null;
		int schedulers_used = 0;
        GenericChooser<S,A,Pair<S,S>> scheduler = getScheduler();
		ChannelManager.getInstance().outln(MessageType.DEBUG, "Starts comparison " + Calendar.getInstance().getTimeInMillis());
        //First we are going to try to see if this is a case of Incomparable to avoid exploring all the schedulers.
        int exploringMax = Math.min(25,maxSchedulers);
        SchedulerByComparator<S, A, Pair<S,S>> singleComparator = new SchedulerByComparator<S,A,Pair<S,S>>(END_TO_END_NAME_1,
        		END_TO_END_NAME_2,
        		ctr_stats,
        		ctr_res, comparatorPool,
        		result1,
        		finalStates1, 
        		result2,
        		finalStates2,
        		id,
        		translator,
        		controllableActions);
        
    	Integer id = null; 
    	while(id==null){
    		id = comparatorPool.getComparatorId();
    	}
    	GamaComparator<A, Pair<S,S>> comparator = comparatorPool.getComparator(id);
		while(scheduler!=null && schedulers_used < exploringMax && !(ctr_stats.contains(Result.INCOMPARABLES))){
			singleComparator.compare(scheduler, comparator);
			schedulers_used++;
			scheduler = getScheduler();
		}
		comparatorPool.releaseComparator(id);
		
		if(!(ctr_stats.contains(Result.INCOMPARABLES))){
//			ChannelManager.getInstance().outln(MessageType.DEBUG,"Start Generation of schedulers: " + Calendar.getInstance().getTime().toString());
//			getSkeletons(maxSchedulers);
//			ChannelManager.getInstance().outln(MessageType.DEBUG, "End Generation of schedulers: " + Calendar.getInstance().getTime().toString());

			ExecutorService executor = Executors.newFixedThreadPool(maxThreads);
			int sizeOf = 2000;
			while(!getSkeletons(sizeOf).isEmpty() && schedulers_used < maxSchedulers && !(ctr_stats.contains(Result.INCOMPARABLES))){
				SchedulerByComparator<S, A, Pair<S,S>> schedulerByTask = new SchedulerByComparator<S,A,Pair<S,S>>(END_TO_END_NAME_1,
						END_TO_END_NAME_2,
						ctr_stats,
						ctr_res, getLastSkeletons(), getSkeletonBuilder(), comparatorPool ,
						result1,
						finalStates1, 
						result2,
						finalStates2,
						id,
						translator,
						controllableActions);
				executor.execute(schedulerByTask);
//				schedulerByTask.run();
				schedulers_used+=getLastSkeletons().size();
			}
			executor.shutdown();
			while (!executor.isTerminated()) {
			}
			ChannelManager.getInstance().outln(MessageType.DEBUG,"Finished all threads");
		}

		ChannelManager.getInstance().outln(MessageType.DEBUG,"End Comparison " + Calendar.getInstance().getTime().toString());

		ChannelManager.getInstance().outln(MessageType.LOG,"Schedulers used: " + schedulers_used /* + "/" + sgen*/);
		if(ctr_res == null){
			if(!ctr_stats.contains(Result.INCOMPARABLES) && !ctr_stats.contains(Result.WORSE)){
				if(ctr_stats.contains(Result.BETTER)){
					if(schedulers_used>=maxSchedulers)
						ctr_res = Result.BETTER_WARNING;
					else
						ctr_res = Result.BETTER;
				}else{
					if(schedulers_used>=maxSchedulers)
						ctr_res = Result.EQUALLYGOOD_WARNING;
					else
						ctr_res = Result.EQUALLYGOOD;
				}
			}else if(ctr_stats.contains(Result.INCOMPARABLES)||
					(ctr_stats.contains(Result.WORSE) && ctr_stats.contains(Result.BETTER))){
				ctr_res = Result.INCOMPARABLES;
			}else{
				if(schedulers_used>=maxSchedulers)
					ctr_res = Result.WORSE_WARNING;
				else
					ctr_res = Result.WORSE;
			}
		}
		stats.addStat(ctr_res);
		return ctr_res;
	}

	protected abstract GenericChooser<S, A, Pair<S,S>> getScheduler();
	
	protected abstract Set<Map<S,Integer>> getSkeletons(int cant);
	
	protected abstract Set<Map<S,Integer>> getLastSkeletons();
	
	protected abstract SkeletonBuilder<S, A, Pair<S,S>> getSkeletonBuilder();
}
