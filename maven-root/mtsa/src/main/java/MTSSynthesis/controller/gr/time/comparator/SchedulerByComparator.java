package MTSSynthesis.controller.gr.time.comparator;

import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.gr.time.*;
import MTSSynthesis.controller.gr.time.model.Activity;
import MTSSynthesis.controller.gr.time.model.ComparatorPool;
import MTSSynthesis.controller.gr.time.model.Result;
import MTSSynthesis.controller.gr.time.model.translator.Translator;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.microsoft.z3.BoolExpr;
import com.microsoft.z3.Z3Exception;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class SchedulerByComparator<S,A,P> implements Runnable {

	String END_TO_END_NAME_1; 
	String END_TO_END_NAME_2;
	ResultCounter ctr_stats; 
	Result ctr_res;
	Set<Map<S, Integer>> skeletons;
	ComparatorPool<A, P> comparatorPool;
    LTS<P, A> result1;
	Set<P> finalStates1; 
	LTS<P, A> result2;
	Set<P> finalStates2;
	Integer id;
	Translator<S, P> translator;
	Set<A> controllableActions;
	SkeletonBuilder<S, A, P> skeletonBuilder;
	Set<Activity<A>> initialActivities;

    public SchedulerByComparator(String END_TO_END_NAME_1, 
	String END_TO_END_NAME_2,
	ResultCounter ctr_stats,
	Result ctr_res,	ComparatorPool<A, P> comparatorPool,
    LTS<P, A> result1,
	Set<P> finalStates1, 
	LTS<P, A> result2,
	Set<P> finalStates2,
	Integer id,
	Translator<S, P> translator,
	Set<A> controllableActions) {
		this(END_TO_END_NAME_1,END_TO_END_NAME_2,ctr_stats,ctr_res,null,null,
				comparatorPool,result1,finalStates1,result2,finalStates2,id,translator,controllableActions);
	}

	public SchedulerByComparator(String END_TO_END_NAME_1,
								 String END_TO_END_NAME_2,
								 ResultCounter ctr_stats,
								 Result ctr_res,
								 Set<Map<S, Integer>> schedulers,
								 SkeletonBuilder<S, A, P> skeletonBuilder,
								 ComparatorPool<A, P> comparatorPool,
								 LTS<P, A> result1,
								 Set<P> finalStates1,
								 LTS<P, A> result2,
								 Set<P> finalStates2,
								 Integer id,
								 Translator<S, P> translator,
								 Set<A> controllableActions,
								 Set<Activity<A>> initialActivities) {
		this.END_TO_END_NAME_1 = END_TO_END_NAME_1;
		this.END_TO_END_NAME_2 = END_TO_END_NAME_2;
		this.ctr_stats = ctr_stats;
		this.ctr_res = ctr_res;
		this.skeletons = schedulers;
		this.skeletonBuilder = skeletonBuilder;
		this.comparatorPool = comparatorPool;
		this.result1 = result1;
		this.finalStates1 = finalStates1;
		this.result2 = result2;
		this.finalStates2 = finalStates2;
		this.id = id;
		this.translator = translator;
		this.controllableActions = controllableActions;
		this.initialActivities = initialActivities;
	}
    
    public SchedulerByComparator(String END_TO_END_NAME_1, 
    		String END_TO_END_NAME_2,
    		ResultCounter ctr_stats,
    		Result ctr_res,
    		Set<Map<S, Integer>> schedulers, 
    		SkeletonBuilder<S, A, P> skeletonBuilder,
    		ComparatorPool<A, P> comparatorPool,
    	    LTS<P, A> result1,
    		Set<P> finalStates1, 
    		LTS<P, A> result2,
    		Set<P> finalStates2,
    		Integer id,
    		Translator<S, P> translator,
    		Set<A> controllableActions) {
		this(END_TO_END_NAME_1,END_TO_END_NAME_2,ctr_stats,ctr_res,schedulers,skeletonBuilder,
				comparatorPool,result1,finalStates1,result2,finalStates2,id,translator,controllableActions, new HashSet<Activity<A>>());
    		}

	@Override
    public void run() {
        try {
        	Integer id = null; 
        	while(id==null){
        		id = comparatorPool.getComparatorId();
        	}
        	GamaComparator<A, P> comparator = comparatorPool.getComparator(id);
        	if(this.skeletons !=null){
        		for (Map<S,Integer> skeleton : skeletons) {
					GenericChooser<S,A,P> scheduler = skeletonBuilder.build(skeleton);
        			compare(scheduler, comparator);
				}
        	}
    		comparatorPool.releaseComparator(id);
		} catch (Z3Exception e) {
	        System.out.println(Thread.currentThread().getName()+ " had an exception.");
			e.printStackTrace();
		}
    }

	public Result compare(GenericChooser<S, A, P> scheduler, GamaComparator<A, P> comparator) throws Z3Exception {
		ChannelManager.getInstance().outln(MessageType.DEBUG, "Scheduler "  + scheduler.toString());
		BoolExpr gama1 = getGama(scheduler, result1,finalStates1, END_TO_END_NAME_1, comparator);
		BoolExpr gama2 = getGama(scheduler, result2,finalStates2, END_TO_END_NAME_2, comparator);
		Result res = comparator.compareControllers(gama1,gama2, END_TO_END_NAME_1, END_TO_END_NAME_2);
		ctr_stats.addStat(res);
		if(ctr_stats.contains(Result.INCOMPARABLES) || (ctr_stats.contains(Result.WORSE) && ctr_stats.contains(Result.BETTER))){
			ctr_res = Result.INCOMPARABLES;
			ctr_stats.addStat(Result.INCOMPARABLES);
		}
		return ctr_res;
	}

	protected BoolExpr getGama(GenericChooser<S, A, P> scheduler, LTS<P, A> mts, Set<P> finalStates, String stopwatch, GamaComparator<A, P> comparator) throws Z3Exception {
		LTS<P, A> scheduled = scheduler.applyTo(mts);
		return comparator.calculateGama(scheduled , stopwatch, mts, controllableActions, finalStates, initialActivities);
	}
}
