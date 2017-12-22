package MTSSynthesis.controller.gr.time.comparator;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.gr.time.model.ComparatorPool;
import MTSSynthesis.controller.gr.time.model.Result;
import MTSSynthesis.controller.gr.time.model.schedulers.ControllerChooser;
import MTSSynthesis.controller.gr.time.model.schedulers.GenericChooser;
import MTSSynthesis.controller.gr.time.model.schedulers.SkeletonBuilder;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.microsoft.z3.Z3Exception;

import java.util.Calendar;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


/**
 * @author ezecastellano
 * Given a controller with multiple alternatives, the controller comparator explores each of the possible solutions given
 * a controllerChooser. In each iteration a different solution is stored in otherController, and the associated final states
 * are stored in maximalFinalStates.
 * The comparison is myController vs otherController.
 */
public abstract class ControllerComparator<S,A> implements Runnable {

	Integer id;

    ResultCounter stats;
	Set<ControllerChooser< Pair<S,S>, A>> controllerChooser;
    LTS<Pair<S,S>, A> maximalController;
    LTS<Pair<S,S>, A> otherController;
	Set<Pair<S,S>> maximalFinalStates;

	LTS<Pair<S,S>, A> myController;
	Set<Pair<S,S>> myFinalStates;

	Integer maxSchedulers;
	Integer maxThreads;

	Set<A> controllableActions;
	LTS<S,A> realEnvironment;
	ActivityDefinitions<A> activityDefinitions;

	ComparatorPool<A, S> comparatorPool;

	Set<Fluent> activityFluents;

	Set<LTS<Pair<S,S>,A>> equallyGood;

    public ControllerComparator(Integer id, ResultCounter stats, Set<ControllerChooser< Pair<S,S>, A>> controllerChooser, LTS<Pair<S,S>, A> maximalController,
								Set<Pair<S,S>> maximalFinalStates, LTS<Pair<S,S>, A> myController,
								Set<Pair<S,S>> myFinalStates,
								Integer maxSchedulers,
								Set<A> controllableActions,
								ActivityDefinitions<A> activityDefinitions,
								LTS<S,A> realEnvironment,
								ComparatorPool<A,S> comparator, Integer maxThreads, Set<Fluent> activityFluents) {
    	this.maximalController = maximalController;
    	this.otherController = null;
    	this.myController = myController;
    	this.stats = stats;
    	this.maximalFinalStates = maximalFinalStates;
    	this.myFinalStates = myFinalStates;
    	this.maxSchedulers = maxSchedulers;
    	this.id =id;
    	this.controllableActions = controllableActions;
    	this.comparatorPool = comparator;
    	this.controllerChooser = controllerChooser;
    	this.realEnvironment = realEnvironment;
    	this.activityDefinitions = activityDefinitions;
    	this.maxThreads = maxThreads;
    	this.activityFluents = activityFluents;
    	this.equallyGood = new HashSet<>();
	}

    public Set<LTS<Pair<S, S>, A>> getEquallyGood() {
        return equallyGood;
    }

    @Override
    public void run() {
        ChannelManager.getInstance().outln(MessageType.DEBUG,Thread.currentThread().getName() + " Start. Command = "+ id.toString());
        try {
        	int i = 0;

        	for (ControllerChooser<Pair<S,S>, A> controllerScheduler : this.controllerChooser) {
        		this.otherController = controllerScheduler.applyTo(maximalController);
        		Result ctr_res = compare();
        		if(ctr_res.equals(Result.EQUALLYGOOD)){
                    this.equallyGood.add(this.otherController);
                }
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
		ResultCounter ctr_stats = new ResultCounter();
		Result ctr_res = null;
		int schedulers_used = 0;
		ChannelManager.getInstance().outln(MessageType.DEBUG, "Starts comparison " + Calendar.getInstance().getTimeInMillis());
        //First we are going to try to see if this is a case of Incomparable to avoid exploring all the schedulers.
        int exploringMax = Math.min(25,maxSchedulers);
        SchedulerByComparator<S, A> singleComparator = new SchedulerByComparator<S,A>(
        		ctr_stats,
        		ctr_res, comparatorPool,
				myController,
				myFinalStates,
				otherController,
				maximalFinalStates,
        		id,
        		controllableActions,
				activityFluents,
				activityDefinitions);

    	Integer id = null;
    	while(id==null){
    		id = comparatorPool.getComparatorId();
    	}

		//Try to compare the expression of the complete automaton. If the activities are all the same this might be more efficient.
		GamaComparator<A, S> comparator = comparatorPool.getComparator(id);
		Result bigExpressionResult = singleComparator.nonScheduledCompare(comparator);

		if(!bigExpressionResult.equals(Result.INCOMPARABLES)){
            ctr_res = bigExpressionResult;
            comparatorPool.releaseComparator(id);
        }else{
            GenericChooser<S,A,Pair<S,S>> scheduler = getScheduler();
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
                while(!getSkeletons(sizeOf).isEmpty() /*&& schedulers_used < maxSchedulers (change ctr_res = Result.getResult if uncomment here)*/ && !(ctr_stats.contains(Result.INCOMPARABLES))){
                    SchedulerByComparator<S, A> schedulerByTask = new 	SchedulerByComparator<S,A>(
                            ctr_stats,
                            ctr_res, getLastSkeletons(), getSkeletonBuilder(), comparatorPool ,
                            myController,
                            myFinalStates,
                            otherController,
                            maximalFinalStates,
                            id,
                            controllableActions, activityFluents, activityDefinitions);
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

            ctr_res = Result.getResult(ctr_stats, schedulers_used, schedulers_used + 1);
        }

		stats.addStat(ctr_res);

		return ctr_res;
	}

	protected abstract GenericChooser<S, A, Pair<S,S>> getScheduler();
	
	protected abstract Set<Map<S,Integer>> getSkeletons(int cant);
	
	protected abstract Set<Map<S,Integer>> getLastSkeletons();
	
	protected abstract SkeletonBuilder<S, A, Pair<S,S>> getSkeletonBuilder();
}
