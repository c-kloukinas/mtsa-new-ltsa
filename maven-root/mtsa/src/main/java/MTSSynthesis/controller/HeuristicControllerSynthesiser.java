package MTSSynthesis.controller;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSSynthesis.controller.game.util.GRGameBuilder;
import MTSSynthesis.controller.gr.time.*;
import MTSSynthesis.controller.gr.time.comparator.SchedulerByComparator;
import MTSSynthesis.controller.gr.time.model.*;
import MTSSynthesis.controller.gr.time.utils.PruningUtils;
import MTSSynthesis.controller.model.GRGameControlProblem;
import MTSSynthesis.controller.model.gr.ConcurrencyControlProblem;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSSynthesis.controller.model.gr.TransientControlProblem;
import MTSSynthesis.controller.model.gr.concurrency.GRCGame;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.operations.ParallelComposer;

import java.util.*;

public class HeuristicControllerSynthesiser<S,A>{

	public MTS<S, A> applyHeuristics(MTS<S, A> controller, MTS<S, A> env, GRControllerGoal<A> goal) {
		LTS<S,A> realEnvironment = new LTSAdapter<S,A>(env,TransitionType.REQUIRED);
		LTS<S,A> perfectSolution =  new LTSAdapter<S,A>(controller, TransitionType.REQUIRED);
		LTS<S,A> heuristicSolution = null;
		GRGameControlProblem<S,A,Integer> cp = null;
		boolean PERFECT = true;
		if(PERFECT){
			heuristicSolution = generateBestController(perfectSolution,realEnvironment, goal.getActivityFluents(), getFinalStates(goal,perfectSolution), goal.getControllableActions(), goal.getMaxSchedulers()-1, goal.getMaxControllers()-1);
		}else if(goal.isNonTransient()){
			cp = new TransientControlProblem<S, A, Integer>(perfectSolution, goal);
			heuristicSolution =  cp.solve();
		}else if (goal.getConcurrencyFluents() != null && !goal.getConcurrencyFluents().isEmpty()){
			cp = new ConcurrencyControlProblem<S, A, Integer>(perfectSolution, goal);
			heuristicSolution =  cp.solve();
		}
		
		if(goal.isTestLatency()){
			compareControllers(goal, realEnvironment, heuristicSolution, perfectSolution);
		}
		/*
		if(goal.isReachability()){
			//TODO: The set of final states must be calculated again. The id might change during the transformations.
			GR1toReachability.transform(heuristicSolution, cp.getGRGame().getGoal().getGuarantee(1).getStateSet());
		}*/
		
		return new MTSAdapter<S,A>(heuristicSolution);
	}
	
	public MTS<S, A> applyReachabilityPruning(MTS<S, A> controller, GRControllerGoal<A> goal) {
		GRCGame<S> cgame = new GRGameBuilder<S, A>().buildGRCGameFrom(controller, goal);
		GR1toReachability.transform(new LTSAdapter<S,A>(controller, TransitionType.REQUIRED), cgame.getGoal().getGuarantee(1).getStateSet());
		return controller;
	}

	private void compareControllers(GRControllerGoal<A> goal,
			LTS<S, A> realEnvironment, LTS<S, A> heuristicSolution,
			LTS<S, A> perfectSolution){
		Set<S> perfectFinalStates = getFinalStates(goal, perfectSolution);
		Set<S> heuristicFinalStates = getFinalStates(goal, heuristicSolution);
		compareControllers(goal, realEnvironment, heuristicSolution, perfectSolution, heuristicFinalStates, perfectFinalStates, false);
	}

	private Set<S> getFinalStates(GRControllerGoal<A> goal, LTS<S, A> heuristicSolution) {
		GRGame<S> heuristicGRGame = new GRGameBuilder<S,A>().buildGRGameFrom(new MTSAdapter<S,A>(heuristicSolution), goal);
		Set<S> heuristicFinalStates = heuristicGRGame.getGoal().getGuarantee(1).getStateSet();
		return heuristicFinalStates;
	}

	private void compareControllers(GRControllerGoal<A> goal,
			LTS<S, A> realEnvironment, LTS<S, A> heuristicSolution,
			LTS<S, A> perfectSolution, Set<S> heuristicFinalStates,
			Set<S> perfectFinalStates, boolean sameControllers) {
		
		LTS<Pair<S, S>, A> heuristicComposition = transformToReachability1(realEnvironment, heuristicSolution, heuristicFinalStates);
		LTS<Pair<S, S>, A> perfectComposition = transformToReachability1(realEnvironment, perfectSolution, perfectFinalStates);
		
		Set<A> controllableActions = goal.getControllableActions();
		
		ActivityDefinitions<A> activityDefinitions = getActivityDefinition(goal.getActivityFluents());

		Translator<S,Pair<S,S>> translator = new TranslatorPair<S,S>();
		
		Set<Pair<S, S>> heuristicComposedFinalStates = compositionFinalStates(heuristicFinalStates, heuristicComposition.getStates());
		Set<Pair<S, S>> perfectComposedFinalStates = compositionFinalStates(perfectFinalStates,perfectComposition.getStates());
		
		pruneRealEnvironment(perfectComposition,realEnvironment);

		if(sameControllers)
			compareWithTheSameSchedulers(goal.getMaxSchedulers()-1, goal.getMaxControllers()-1, realEnvironment, heuristicComposition, perfectComposition, controllableActions, activityDefinitions, translator, heuristicComposedFinalStates, perfectComposedFinalStates);
		else
			compareWithParticularSchedulers(goal.getMaxSchedulers()-1, goal.getMaxControllers()-1, realEnvironment, heuristicComposition, perfectComposition, controllableActions, activityDefinitions, translator, heuristicComposedFinalStates, perfectComposedFinalStates);
	}


	/**@ezecastellano: This method allows to use the same set of schedulers from every pair of controllers.
    It might be useful when you cannot explore all the schedulers.*/
	private void compareWithTheSameSchedulers(Integer maxSchedulers, Integer maxControllers, LTS<S, A> realEnvironment, LTS<Pair<S, S>, A> heuristicComposition, LTS<Pair<S, S>, A> perfectComposition, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions, Translator<S, Pair<S, S>> translator, Set<Pair<S, S>> heuristicComposedFinalStates, Set<Pair<S, S>> perfectComposedFinalStates) {
		Set<GenericChooser<S, A, Pair<S, S>>> schedulers = generateSchedulers(maxSchedulers,realEnvironment,controllableActions,activityDefinitions);
		LatencyPresetEvaluator<Pair<S,S>,A,S> evaluator = new LatencyPresetEvaluator<Pair<S,S>,A,S>(
		heuristicComposition,
		perfectComposition,
		heuristicComposedFinalStates, perfectComposedFinalStates,
		activityDefinitions, translator,
		controllableActions,
		schedulers, realEnvironment, maxSchedulers);
		evaluator.evaluateLatency(maxControllers);
	}

	/**@ezecastellano: This method generates a subset of schedulers for each particular pair of controllers, generating
	schedulers for the subset of reachable states.*/
	private Result compareWithParticularSchedulers(Integer maxSchedulers, Integer maxControllers, LTS<S, A> realEnvironment, LTS<Pair<S, S>, A> heuristicComposition, LTS<Pair<S, S>, A> perfectComposition, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions, Translator<S, Pair<S, S>> translator, Set<Pair<S, S>> heuristicComposedFinalStates, Set<Pair<S, S>> perfectComposedFinalStates) {
		LatencyNotPresetEvaluator<S,A> evaluator = new LatencyNotPresetEvaluator<S,A>(
				heuristicComposition,
				perfectComposition,
				heuristicComposedFinalStates, perfectComposedFinalStates,
				activityDefinitions, translator,
		        controllableActions,
		        realEnvironment,maxSchedulers);
		return evaluator.evaluateLatency(maxControllers);
	}

	private Set<GenericChooser<S, A, Pair<S, S>>> generateSchedulers(Integer maxSchedulers, LTS<S, A> realEnvironment, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions) {
		SchedulerGenerator<S, A> schedulerGenerator = new SchedulerGenerator<S, A>(realEnvironment, controllableActions, activityDefinitions);
		System.out.println("Estimation: " + schedulerGenerator.getEstimation());

		GenericChooser<S, A, Pair<S, S>> scheduler = schedulerGenerator.next();
		int i = 0;
		while (scheduler != null && i < maxSchedulers) {
			scheduler = schedulerGenerator.next();
			i++;
		}
		return schedulerGenerator.getGenerated();
	}


	private void pruneRealEnvironment(LTS<Pair<S, S>, A> perfectComposition, LTS<S, A> realEnvironment) {
		Map<S,Set<Pair<A,S>>> transitionsToRemove = new HashMap<S,Set<Pair<A,S>>>();
		Set<S> finalStates = new HashSet<S>();
		Set<S> notFinalStates = new HashSet<S>();
		for (S state : realEnvironment.getStates()) {
			Set<A> enabled = new HashSet<A>();
			for (Pair<S,S> p : perfectComposition.getStates()) {
				if(p.getFirst().equals(state)){
					if(perfectComposition.getTransitions(p).isEmpty()){
						finalStates.add(state);
					}else{
						notFinalStates.add(state);
						for(Pair<A,Pair<S,S>> t :perfectComposition.getTransitions(p)){
							enabled.add(t.getFirst());
						}
					}
				}
			}
			Set<Pair<A,S>> toRemove = new HashSet<Pair<A,S>>();
			for(Pair<A,S> t : realEnvironment.getTransitions(state)){
				if(!enabled.contains(t.getFirst())){
					toRemove.add(t);
				}
			}
			transitionsToRemove.put(state, toRemove);
		}
		for (S s : transitionsToRemove.keySet()) {
			for (Pair<A,S> t : transitionsToRemove.get(s)) {
				realEnvironment.removeTransition(s, t.getFirst(), t.getSecond());
			}
		}
		for (S s : finalStates) {
			if(notFinalStates.contains(s)){
//				System.out.println("End and something more");
			}else{
//				System.out.println("Prunning something..");
				for(Pair<A,S> transition: realEnvironment.getTransitions(s)){
					realEnvironment.removeTransition(s, transition.getFirst(), transition.getSecond());
				}
			}
		}
		realEnvironment.removeUnreachableStates();
	}

	private LTS<Pair<S, S>, A> transformToReachability1(
			LTS<S, A> realEnvironment, LTS<S, A> perfectSolution,
			Set<S> perfectFinalStates) {
		GR1toReachability.transform(perfectSolution,perfectFinalStates);
		ParallelComposer<S, A, S> perfectComposer = new ParallelComposer<S, A, S>(realEnvironment, perfectSolution);
		LTS<Pair<S,S>,A> perfectComposition = perfectComposer.compose();
		return perfectComposition;
	}
	
	private Set<Pair<S, S>> compositionFinalStates(Set<S> originalFinalStates, Set<Pair<S, S>> compositionStates) {
		Set<Pair<S,S>> heuristicComposedFinalStates = new HashSet<Pair<S,S>>();
		for (S s : originalFinalStates) {
			for (Pair<S,S> p : compositionStates) {
				if(p.getSecond().equals(s)){
					heuristicComposedFinalStates.add(p);
				}
			}
		}
		return heuristicComposedFinalStates;
	}

	@SuppressWarnings("unchecked")
	private ActivityDefinitions<A> getActivityDefinition(Set<Fluent> activityFluents) {
		Set<Activity<A>> activities = new HashSet<Activity<A>>();
		for (Fluent fluent : activityFluents) {
			Set<A> initiatingActions = new HashSet<A>();
			for (Symbol a : fluent.getInitiatingActions()) {
				initiatingActions.add((A) a.toString());
			}
			Set<A> terminatingActions = new HashSet<A>();
			for (Symbol a : fluent.getTerminatingActions()) {
				terminatingActions.add((A) a.toString());
			}
			activities.add(new Activity<A>(fluent.getName(),initiatingActions,terminatingActions)); 
		}
		return new ActivityDefinitions<A>(activities);
	}

	private LTS<S, A> generateBestController(LTS<S,A> controller, LTS<S,A> environment, Set<Fluent> activityFluents, Set<S> finalStates, Set<A> controllableActions, Integer maxSchedulers, Integer maxControllers){
		LTS<Pair<S,S>, A> composition = transformToReachability1(environment,controller,finalStates);

		FluentStateValuation<Pair<S,S>> valuation = FluentUtils.getInstance().buildValuation(new MTSAdapter<Pair<S,S>,A>(composition), activityFluents);
		ActivityDefinitions<A> activityDefinitions = getActivityDefinition(activityFluents);
		valuation.getStatesFromFluents();

		DoubleActivityLTS<Pair<S,S>,A> bestController = buildActivityLTS(composition,valuation,activityDefinitions);

		Set<Pair<S, S>> compositionFinalStates = compositionFinalStates(finalStates, composition.getStates());
		Set<Pair<S,S>> visited = new HashSet<Pair<S,S>>();
		Queue<Pair<S,S>> pruningCandidates = new LinkedList<Pair<S,S>>();
		pruningCandidates.addAll(compositionFinalStates);
		ControllerChoicesBuilder<Pair<S,S>,A> builder = new ControllerChoicesBuilder<Pair<S,S>,A>(bestController,controllableActions, compositionFinalStates);
		Map<Pair<S,S>,List<Choice<A>>> choices=  builder.getAllChoices();
		Translator<S,Pair<S,S>> translator = new TranslatorPair<S,S>();
		while(!pruningCandidates.isEmpty()){
			Pair<S,S> state = pruningCandidates.poll();
			if( !visited.contains(state)
				&& bestController.isReachable(bestController.getInitialState(), state) &&
				bestController.isReachable(bestController, state, compositionFinalStates) && hasChoices(state,choices)){
				Choice<A> choice = getAChoice(bestController, environment, choices, state, translator, compositionFinalStates, controllableActions,activityDefinitions,maxSchedulers,maxControllers);
				removeOtherTransitions(state,bestController,choice);
			}
			visited.add(state);
			addNonVisitedStates(state, bestController, pruningCandidates,visited);
		}
		bestController.removeUnreachableStates();
		LTS<S,A> result = removeEnvironmentState(bestController);
		return result;
	}

	private DoubleActivityLTS<Pair<S,S>, A> buildActivityLTS(LTS<Pair<S,S>,A> controller, FluentStateValuation<Pair<S, S>> valuation, ActivityDefinitions<A> activityDefinitions) {
		DoubleActivityLTS<Pair<S,S>,A> activityLTS = new DoubleActivityLTS<Pair<S,S>, A>(controller,activityDefinitions);
		Map<String, Activity<A>> activityByName = new HashMap<String,Activity<A>>();
		for(Activity<A> activity: activityDefinitions.getActivities()){
			activityByName.put(activity.getName(),activity);
		}
		for(Pair<S,S> state: controller.getStates()){
			Set<Activity<A>> currentActivities = new HashSet<Activity<A>>();
			for(Fluent fluent: valuation.getStatesFromFluents().get(state)){
				currentActivities.add(activityByName.get(fluent.getName()));
			}
			activityLTS.setRunningActivities(state,currentActivities);
		}
		return activityLTS;
	}

	LTS<S,A> removeEnvironmentState(LTS<Pair<S,S>,A> envController){
		LTS<S,A> result = new LTSImpl<S,A>(envController.getInitialState().getSecond());
		Set<Pair<S, S>> states = envController.getTransitions().keySet();
		/** @ezecastellano: We are assuming that the id of the states of the controller are unique.*/
		for(Pair<S,S> state : states){
			result.addState(state.getSecond());
		}

		result.addActions(envController.getActions());

		for(Pair<S,S> state : states){
			for(Pair<A,Pair<S,S>> transition : envController.getTransitions(state)){
				result.addTransition(state.getSecond(), transition.getFirst(), transition.getSecond().getSecond());
			}
		}
		return result;
	}

	private void addNonVisitedStates(Pair<S,S> state, DoubleActivityLTS<Pair<S,S>,A> controller, Queue<Pair<S,S>> pruningCandidates, Set<Pair<S,S>> visited){
		for(Pair<S,S> predecessor: controller.getPredecessors(state)){
			if(!visited.contains(predecessor)){
				pruningCandidates.add(predecessor);
			}
		}
	}

	/**@ezecastellano: Warning -- this method modifies the environment initial state.*/
	private Choice<A> getAChoice(ActivityLTS<Pair<S, S>, A> controller, LTS<S, A> environment, Map<Pair<S, S>, List<Choice<A>>> choices, Pair<S, S> state, Translator<S, Pair<S, S>> translator, Set<Pair<S,S>> finalStates, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions, Integer maxSchedulers, Integer maxControllers) {
		List<Choice<A>> alternatives = choices.get(state);
		Ranking ranking = new Ranking(alternatives);
		S initial = environment.getInitialState();
		environment.setInitialState(state.getFirst());
		System.out.println("Alternatives: " + alternatives.toString());
		for(int i=0; i < alternatives.size(); i++){
            Choice<A> aChoice  = alternatives.get(i);
            for(int j = i+1; j < alternatives.size(); j++) {
                Choice<A> otherChoice = alternatives.get(j);
                Result result = partialComparison(state, aChoice, otherChoice, controller, finalStates, controllableActions, activityDefinitions, environment, maxSchedulers, maxControllers, translator);
                /**@ezecastellano: We are considering a tie as zero points.
				Should we consider it as something positive?*/
                if (result.equals(Result.WORSE)) {
					ranking.increase(aChoice);
				}else if (result.equals(Result.BETTER)){
					ranking.increase(otherChoice);

				}
            }
        }
		environment.setInitialState(initial);
		Set<Choice<A>> bestChoices = ranking.best();
		return choose(bestChoices);
	}

	private void removeOtherTransitions(Pair<S,S> state, DoubleActivityLTS<Pair<S,S>,A> controller, Choice<A> choice){
		for(Pair<A,Pair<S,S>> transition : controller.getTransitions(state)){
			if(!choice.getAvailableLabels().contains(transition.getFirst())){
				controller.removeTransition(state,transition.getFirst(),transition.getSecond());
			}
		}
	}

	private Choice<A> choose(Set<Choice<A>> choices){
		/**@ezecastellano: I choose one of them randomly.
		 * However, I would rather prefer to return a one that is starting an activity,
		 * instead of one that only waits for the activity to be finished.
		Should I consider all of them while analysing the ancestors?*/
		if(choices.size() > 1){
			for(Choice<A> choice: choices) {
				if(choice.hasAlternative())
					return choice;
			}
		}
		for(Choice<A> choice: choices) {
			return choice;
		}
		return null;
	}

	private Result partialComparison(Pair<S,S> state, Choice<A> choice1, Choice<A> choice2, ActivityLTS<Pair<S,S>,A> controller, Set<Pair<S,S>> composedFinalStates, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions, LTS<S,A> environment, Integer maxSchedulers, Integer maxControllers, Translator<S,Pair<S,S>> translator){
		//TODO: I was forgetting to initialise the clock variables of the running activities in the initial state.
		//I am also not sure if I should do some changes in the initial values of the fluents.
		LTS<Pair<S,S>, A> controller1 = new LTSChoiceView<Pair<S, S>, A>(controller,choice1,state);
		LTS<Pair<S,S>, A> controller2 = new LTSChoiceView<Pair<S, S>, A>(controller,choice2,state);


		PruningUtils<S,A> utils = new PruningUtils<S,A>();
		LTS<S,A> prunedEnvironment = utils.pruneRealEnvironment(controller1, controller2, environment);
		SchedulerGeneratorLight<S,A> schedulerGenerator = new SchedulerGeneratorLight<S,A>(prunedEnvironment, controllableActions, activityDefinitions);

		ComparatorPool<A,Pair<S,S>> comparatorPool = new ComparatorPool<A,Pair<S,S>>(1,activityDefinitions, controller.getStates(),"f1","f2");

		schedulerGenerator.next(100000);
		ResultCounter ctr_stats = new ResultCounter();
		Result ctr_res = null;
		System.out.println("Start Comparison" + Calendar.getInstance().getTime().toString());
		SchedulerByComparator<S, A, Pair<S,S>> schedulerByTask = new SchedulerByComparator<S,A,Pair<S,S>>("Controller1",
				"Controller2",
				ctr_stats,
				ctr_res, schedulerGenerator.getLasts(), schedulerGenerator, comparatorPool ,
				controller1,
				composedFinalStates,
				controller2,
				composedFinalStates,
				1,
				translator,
				controllableActions, controller.getRunningActivitiesFrom(state));

		schedulerByTask.run();

	if(ctr_res == null){
		if(!ctr_stats.contains(Result.INCOMPARABLES) && !ctr_stats.contains(Result.WORSE)){
			if(ctr_stats.contains(Result.BETTER)){
				ctr_res = Result.BETTER;
			}else{
				ctr_res = Result.EQUALLYGOOD;
			}
		}else if(ctr_stats.contains(Result.INCOMPARABLES)||
				(ctr_stats.contains(Result.WORSE) && ctr_stats.contains(Result.BETTER))){
			ctr_res = Result.INCOMPARABLES;
		}else{
			ctr_res = Result.WORSE;
		}
	}
	return ctr_res;
	}

	private boolean hasChoices(Pair<S,S> state, Map<Pair<S,S>,List<Choice<A>>> choices){
		return choices.get(state).size()>1;
	}

	private class Ranking {
		Map<Choice<A>, Integer> ranking = new HashMap<Choice<A>,Integer>();
		private Ranking(List<Choice<A>> choices){
			for(Choice<A> choice: choices){
				ranking.put(choice,0);
			}
		}

		private void increase(Choice<A> choice){
			ranking.put(choice, (ranking.get(choice)+1));
		}

		private Set<Choice<A>> best(){
			Integer maxRank = getMaxRank();
			Set<Choice<A>> bestChoices = new HashSet<Choice<A>>();
			for (Choice<A> choice: ranking.keySet()) {
				if(ranking.get(choice).equals(maxRank)){
					bestChoices.add(choice);
				}
			}
			System.out.println("Best: " + bestChoices.toString());
			return  bestChoices;
		}

		private Integer getMaxRank(){
			Integer maxRank = 0;
			for(Integer rank : ranking.values()){
				if(maxRank < rank)
					maxRank = rank;
			}
			return maxRank;
		}

	}
	
}
