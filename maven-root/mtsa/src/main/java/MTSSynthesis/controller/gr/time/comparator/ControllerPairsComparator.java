package MTSSynthesis.controller.gr.time.comparator;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.ar.dc.uba.output.MessageType;
import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.gr.time.model.ComparatorPool;
import MTSSynthesis.controller.gr.time.model.Result;
import MTSSynthesis.controller.gr.time.model.schedulers.*;
import MTSSynthesis.controller.gr.time.utils.PruningUtils;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import com.microsoft.z3.Z3Exception;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class ControllerPairsComparator<S,A> extends ControllerComparator<S, A> {
	SchedulerGenerator<S, A> schedulerGenerator;
	PruningUtils<S,A> utils;
	public ControllerPairsComparator(final Integer id, ResultCounter stats, Set<ControllerChooser<Pair<S,S>, A>> controllerChooser, final LTS<Pair<S, S>, A> maximalController,
									 final Set<Pair<S, S>> maximalFinalStates, final LTS<Pair<S, S>, A> myController,
									 final Set<Pair<S, S>> myFinalStates, final Integer maxSchedulers,
									 final Set<A> controllableActions,
									 final ActivityDefinitions<A> activityDefinitions,
									 final LTS<S, A> realEnvironment, ComparatorPool<A,S> comparatorPool, Integer maxThreads, Set<Fluent> activityFluents) {
		super(id, stats, controllerChooser, maximalController, maximalFinalStates, myController, myFinalStates,
				maxSchedulers, controllableActions, activityDefinitions,
				realEnvironment, comparatorPool, maxThreads, activityFluents);
		this.utils = new PruningUtils<S,A>();
	}
	
	@Override
	protected Result compare() throws Z3Exception {
		LTS<S,A> prunedEnvironment = utils.pruneRealEnvironment(otherController, myController, realEnvironment);


/*
		ChoicesBuilder<S,A> choicesBuilderForBase = new SchedulerChoicesBuilder<>(prunedEnvironment, controllableActions, activityDefinitions);
		StrategyIterator<S,A> strategyIteratorBase  = new StrategyIterator<>(prunedEnvironment, controllableActions, new HashSet<S>(), choicesBuilderForBase.getAllChoices());



		this.schedulerGenerator = new SchedulerGenerator<S,A>(prunedEnvironment, controllableActions ,activityDefinitions);

		while(schedulerGenerator.next()!=null){

		}

		ChannelManager.getInstance().out(MessageType.TEMPORAL, "Schedulers: [" + schedulerGenerator.getGenerated().size() + "," + strategyIteratorBase.getSize() +  " ]");
*/

		this.schedulerGenerator = new SchedulerGenerator<S,A>(prunedEnvironment, controllableActions ,activityDefinitions);

		return super.compare();
	}
	
	@Override
	protected GenericChooser<S, A, Pair<S, S>> getScheduler(){
		return schedulerGenerator.getScheduler();
	}

	@Override
	protected Set<Map<S,Integer>> getSkeletons(int cant) {
		return schedulerGenerator.next(cant);
	}

	@Override
	protected Set<Map<S, Integer>> getLastSkeletons() {
		return schedulerGenerator.getLasts();
	}

	@Override
	protected SkeletonBuilder<S, A, Pair<S, S>> getSkeletonBuilder() {
		return schedulerGenerator;
	}


}
