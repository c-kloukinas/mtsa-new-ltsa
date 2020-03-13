package MTSSynthesis.controller.gr.time.comparator;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSSynthesis.controller.gr.time.model.*;
import MTSSynthesis.controller.gr.time.model.schedulers.GenericChooser;
import MTSSynthesis.controller.gr.time.model.schedulers.SkeletonBuilder;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;

import java.util.Map;
import java.util.Set;

/**
 * @author ezecastellano
 * This class compares a pair of controllers in terms of an activity-based transformation to ParametricTimedAutomata.
 * It uses schedulers to fix choices.
 */
public class SchedulerByComparator<S,A> implements Runnable {

	ResultCounter allResults;
	Result ctr_res;
	Set<Map<S, Integer>> skeletons;
	ComparatorPool<A, S> comparatorPool;
    LTS<Pair<S,S>, A> myController;
	Set<Pair<S,S>> myFinalStates;

	LTS<Pair<S,S>, A> otherController;

	TimedAutomata<Pair<S,S>,A> myTimedAutomaton;
	TimedAutomata<Pair<S,S>,A> otherTimedAutomaton;

	Set<Pair<S,S>> otherFinalStates;
	Integer id;
	Set<A> controllableActions;
	SkeletonBuilder<S, A, Pair<S,S>> skeletonBuilder;
	Set<Fluent> activityFluents;
	ActivityDefinitions<A> activityDefinitions;

	public SchedulerByComparator(ResultCounter allResults,
								 Result ctr_res,
								 Set<Map<S, Integer>> schedulers,
								 SkeletonBuilder<S, A, Pair<S,S>> skeletonBuilder,
								 ComparatorPool<A, S> comparatorPool,
								 LTS<Pair<S,S>, A> myController,
								 Set<Pair<S,S>> myFinalStates,
								 LTS<Pair<S,S>, A> otherController,
								 Set<Pair<S,S>> otherFinalStates,
								 Integer id,
								 Set<A> controllableActions,
								 Set<Fluent> activityFluents,
								 ActivityDefinitions<A> activityDefinitions) {
		this.allResults = allResults;
		this.ctr_res = ctr_res;
		this.skeletons = schedulers;
		this.skeletonBuilder = skeletonBuilder;
		this.comparatorPool = comparatorPool;
		this.myController = myController;
		this.myFinalStates = myFinalStates;
		this.otherController = otherController;
		this.otherFinalStates = otherFinalStates;
		this.id = id;
		this.controllableActions = controllableActions;
		this.activityFluents = activityFluents;
		this.activityDefinitions = activityDefinitions;

		this.myTimedAutomaton = getTimedAutomaton(myController, myFinalStates, controllableActions, activityFluents, activityDefinitions);
		this.otherTimedAutomaton = getTimedAutomaton(otherController, otherFinalStates, controllableActions, activityFluents, activityDefinitions);
	}

	private TimedAutomata<Pair<S,S>, A> getTimedAutomaton(LTS<Pair<S,S>, A> controller, Set<Pair<S,S>> finalStates, Set<A> controllableActions, Set<Fluent> activityFluents, ActivityDefinitions<A> activityDefinitions) {
		FluentStateValuation<Pair<S,S>> valuation = FluentUtils.getInstance().buildValuation(new MTSAdapter<Pair<S,S>,A>(controller), activityFluents);
		return new TimedAutomata<>(controller,activityDefinitions,finalStates,controllableActions, valuation);
	}


	public SchedulerByComparator(
								 ResultCounter allResults,
								 Result ctr_res,	ComparatorPool<A,S> comparatorPool,
								 LTS<Pair<S,S>, A> myController,
								 Set<Pair<S,S>> myFinalStates,
								 LTS<Pair<S,S>, A> otherController,
								 Set<Pair<S,S>> otherFinalStates,
								 Integer id,
								 Set<A> controllableActions,
								 Set<Fluent> activityFluents,
								 ActivityDefinitions<A> activityDefinitions) {
		this(allResults,ctr_res,null,null, comparatorPool, myController, myFinalStates, otherController, otherFinalStates,id,controllableActions, activityFluents, activityDefinitions);
	}



	@Override
    public void run() {
		Integer id = null;
		while(id==null){
			id = comparatorPool.getComparatorId();
		}
		GamaComparator<A, S> comparator = comparatorPool.getComparator(id);
		if(this.skeletons !=null){
			for (Map<S,Integer> skeleton : skeletons) {
				GenericChooser<S,A,Pair<S,S>> scheduler = skeletonBuilder.build(skeleton);
				compare(scheduler, comparator);
			}
		}else{
			throw new RuntimeException("No skeletons generated for the current pair of controllers.");
		}
		comparatorPool.releaseComparator(id);
    }

    public Result nonScheduledCompare(GamaComparator<A,S> comparator){
		Gamma myGamma = comparator.calculateGamma(myController, myTimedAutomaton);
		Gamma otherGamma = comparator.calculateGamma(otherController, otherTimedAutomaton);
		Result res = comparator.compareGammas(myGamma,otherGamma);
		return res;
	}

	public Result compare(GenericChooser<S, A, Pair<S,S>> scheduler, GamaComparator<A,S> comparator)  {
		ChannelManager.getInstance().outln(MessageType.DEBUG, "Scheduler "  + scheduler.toString());
		LTS<Pair<S,S>, A> myControllerScheduled = scheduler.applyTo(myController);
		LTS<Pair<S,S>, A> otherControllerScheduled = scheduler.applyTo(otherController);
		Gamma myGamma = comparator.calculateGamma(myControllerScheduled, myTimedAutomaton);
		Gamma otherGamma = comparator.calculateGamma(otherControllerScheduled, otherTimedAutomaton);
		Result res = comparator.compareGammas(myGamma,otherGamma);
		allResults.addStat(res);
		if(allResults.contains(Result.INCOMPARABLES) || (allResults.contains(Result.WORSE) && allResults.contains(Result.BETTER))){
			ctr_res = Result.INCOMPARABLES;
			allResults.addStat(Result.INCOMPARABLES);
			ChannelManager.getInstance().outln(MessageType.TEMPORAL,scheduler.toString());
		}
		return ctr_res;
	}

}
