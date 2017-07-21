package MTSSynthesis.controller.gr.time.model;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSSynthesis.controller.gr.time.*;
import MTSSynthesis.controller.gr.time.comparator.SchedulerByComparator;
import MTSSynthesis.controller.gr.time.model.translator.Translator;
import MTSSynthesis.controller.gr.time.model.translator.TranslatorPair;
import MTSSynthesis.controller.gr.time.utils.LatencyUtils;
import MTSSynthesis.controller.gr.time.utils.PruningUtils;
import MTSSynthesis.controller.model.ControlProblem;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import com.microsoft.z3.Z3Exception;

import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Created by ezecastellano on 24/05/16.
 */
public class BetterLatencyControlProblem<S,A> implements ControlProblem<S,A> {
    LTS<S,A> controller;
    LTS<S,A> environment;
    GRControllerGoal<A> goal;
    LatencyUtils<S,A> utils;
    LTS<S,A> result;

    public BetterLatencyControlProblem(LTS<S, A> controller, LTS<S, A> environment, GRControllerGoal<A> goal) {
        this.controller = controller;
        this.environment = environment;
        this.goal = goal;
        utils = new LatencyUtils<S,A>();
    }

    @Override
    public LTS<S, A> solve() {
        if(result == null)
            result = generateBestController(controller,environment, goal.getActivityFluents(), utils.getFinalStates(goal,controller), goal.getControllableActions(), goal.getMaxSchedulers()-1, goal.getMaxControllers()-1);
        return result;
    }

    private LTS<S, A> generateBestController(LTS<S,A> controller, LTS<S,A> environment, Set<Fluent> activityFluents, Set<S> finalStates, Set<A> controllableActions, Integer maxSchedulers, Integer maxControllers){
        LTS<Pair<S,S>, A> composition = utils.transformToReachability1(environment,controller,finalStates);

        FluentStateValuation<Pair<S,S>> valuation = FluentUtils.getInstance().buildValuation(new MTSAdapter<Pair<S,S>,A>(composition), activityFluents);
        ActivityDefinitions<A> activityDefinitions = utils.getActivityDefinition(activityFluents);
        valuation.getStatesFromFluents();

        DoubleActivityLTS<Pair<S,S>,A> bestController = buildActivityLTS(composition,valuation,activityDefinitions);

        Set<Pair<S, S>> compositionFinalStates = utils.compositionFinalStates(finalStates, composition.getStates());
        Queue<Pair<S,S>> pruningCandidates = new LinkedList<Pair<S,S>>();
        pruningCandidates.addAll(compositionFinalStates);
        ControllerChoicesBuilder<Pair<S,S>,A> builder = new ControllerChoicesBuilder<Pair<S,S>,A>(bestController,controllableActions, compositionFinalStates);
        Translator<S,Pair<S,S>> translator = new TranslatorPair<S,S>();

        StrategyIterator<Pair<S,S>,A> heuristicIterator  = new StrategyIterator<Pair<S,S>,A>(bestController, goal.getControllableActions(), compositionFinalStates);
        Set<LTS<Pair<S,S>,A>> nonDominated = new HashSet<>();
        Set<LTS<Pair<S,S>,A>> dominated = new HashSet<>();



        //This version of the algorithm is just comparing all the controllers to get a subset of non-dominated controllers.
        while(heuristicIterator.hasNext()){
            System.out.println();
            ControllerChooser<Pair<S,S>,A> heuristicScheduler  =  heuristicIterator.next();
            LTS<Pair<S,S>, A> current = heuristicScheduler.applyTo(bestController);
            boolean non_dominated = true;
            dominated = new HashSet<>();
            for (LTS<Pair<S,S>,A> other : nonDominated){
                Result result = compareControllers(bestController.getInitialState(),bestController, compositionFinalStates, controllableActions,activityDefinitions,environment,translator,current,other);
                //TODO: Somewhere in compareControllers I had inverted which is current and which is other.
                if(result.equals(Result.WORSE)){//current dominate other
					dominated.add(other);
				}else if(result.equals(Result.BETTER)){//other dominate current
					if(!dominated.isEmpty()){
						throw new RuntimeException("There is a controller that dominates a non dominated controller");
					}
					non_dominated = false;
					break;
				}
            }
            if(non_dominated){
                nonDominated.removeAll(dominated);
                nonDominated.add(current);
            }
        }

   /*
        Set<Pair<S,S>> visited = new HashSet<Pair<S,S>>();
        Map<Pair<S,S>,List<Choice<A>>> choices=  builder.getAllChoices();

        while(!pruningCandidates.isEmpty()){
            Pair<S,S> state = pruningCandidates.poll();
            if(!visited.contains(state)
                    && bestController.isReachable(bestController.getInitialState(), state) &&
                    bestController.isReachable(bestController, state, compositionFinalStates) && hasChoices(state,choices)){
                boolean readyToUpdate = true;
                for(Pair<A,Pair<S,S>> succ: bestController.getTransitions(state)){
                    if(!visited.contains(succ.getSecond())){
                        readyToUpdate = false;
                        System.out.println("Let's wait for the successors");
                        break;
                    }
                }
                if(readyToUpdate){
                    Set<Choice<A>> choice = getAChoice(bestController, environment, choices, state, translator, compositionFinalStates, controllableActions,activityDefinitions,maxSchedulers,maxControllers);
                    removeOtherTransitions(state,bestController,choice);
                    visited.add(state);
                    addNonVisitedStates(state, bestController, pruningCandidates,visited);
                }else{
                    pruningCandidates.add(state);
                }
            }else{
                visited.add(state);
                addNonVisitedStates(state, bestController, pruningCandidates,visited);
            }
        }
        bestController.removeUnreachableStates();*/


        LTS<S,A> result = null;
        System.out.println("The number of non-dominated controllers is " + nonDominated.size() + " of " + heuristicIterator.getSize());
        for(LTS<Pair<S,S>,A> nonDom : nonDominated){
            return removeEnvironmentState(nonDom);
        }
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
    private Set<Choice<A>> getAChoice(ActivityLTS<Pair<S, S>, A> controller, LTS<S, A> environment, Map<Pair<S, S>, List<Choice<A>>> choices, Pair<S, S> state, Translator<S, Pair<S, S>> translator, Set<Pair<S,S>> finalStates, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions, Integer maxSchedulers, Integer maxControllers) {
        List<Choice<A>> alternatives = choices.get(state);
        Ranking ranking = new Ranking(alternatives);
        S initial = environment.getInitialState();
        environment.setInitialState(state.getFirst());
        System.out.println("Alternatives: " + alternatives.toString());
        Set<Choice<A>> gotWorse = new HashSet<>();

        for(int i=0; i < alternatives.size(); i++){
            Choice<A> aChoice  = alternatives.get(i);
            for(int j = i+1; j < alternatives.size(); j++) {
                Choice<A> otherChoice = alternatives.get(j);
                Result result = partialComparison(state, aChoice, otherChoice, controller, finalStates, controllableActions, activityDefinitions, environment, maxSchedulers, maxControllers, translator);
                /**@ezecastellano: We are considering a tie as zero points.
                Should we consider it as something positive?*/
                if (result.equals(Result.WORSE)) {
                    gotWorse.add(otherChoice);
                    ranking.increase(aChoice);
                }else if (result.equals(Result.BETTER)){
                    gotWorse.add(aChoice);
                    ranking.increase(otherChoice);
                }
            }
        }


        environment.setInitialState(initial);
        Set<Choice<A>> bestChoices = ranking.best();
        for (Choice<A> chB: bestChoices){
            if(gotWorse.contains(chB)){
                System.out.println("Unexpected: " + chB);
                System.out.println("Worse: " + gotWorse.toString());
                System.out.println("Controller: " + controller.toString());
                throw new RuntimeException("No puede ser...");
            }
        }
        System.out.println("The number of choices is " + bestChoices.size());
        //return choose(bestChoices);
        return bestChoices;
    }

    private void removeOtherTransitions(Pair<S,S> state, DoubleActivityLTS<Pair<S,S>,A> controller, Set<Choice<A>> choice){
        for(Pair<A,Pair<S,S>> transition : controller.getTransitions(state)){
            boolean remove = true;
            for(Choice<A> ch : choice){
                if(ch.getAvailableLabels().contains(transition.getFirst())){
                    remove = false;
                    break;
                }
            }
            if(remove) {
                controller.removeTransition(state, transition.getFirst(), transition.getSecond());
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

        Result ctr_res = compareControllers(state, controller, composedFinalStates, controllableActions, activityDefinitions, environment, translator, controller1, controller2);

        return ctr_res;
    }

    private Result compareControllers(Pair<S, S> state, ActivityLTS<Pair<S, S>, A> controller, Set<Pair<S, S>> composedFinalStates, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions, LTS<S, A> environment, Translator<S, Pair<S, S>> translator, LTS<Pair<S, S>, A> controller1, LTS<Pair<S, S>, A> controller2) {
        PruningUtils<S,A> utils = new PruningUtils<S,A>();
        LTS<S,A> prunedEnvironment = utils.pruneRealEnvironment(controller1, controller2, environment);
        SchedulerGenerator<S,A> schedulerGenerator = new SchedulerGenerator<S,A>(prunedEnvironment, controllableActions, activityDefinitions);

        int cores = Math.max(Runtime.getRuntime().availableProcessors()-1,1);

        System.out.println("Cores available: " + cores);

        ComparatorPool<A,Pair<S,S>> comparatorPool = new ComparatorPool<A,Pair<S,S>>(cores,activityDefinitions, controller.getStates(),"f1","f2", goal.getActivityRelations());

        ResultCounter ctr_stats = new ResultCounter();
        Result ctr_res = null;

//        schedulerGenerator.next(100000);
//        System.out.println("Start Comparison" + Calendar.getInstance().getTime().toString());
//        SchedulerByComparator<S, A, Pair<S,S>> schedulerByTask = new SchedulerByComparator<S,A,Pair<S,S>>("Controller1",
//                "Controller2",
//                ctr_stats,
//                ctr_res, schedulerGenerator.getLasts(), schedulerGenerator, comparatorPool ,
//                controller1,
//                composedFinalStates,
//                controller2,
//                composedFinalStates,
//                1,
//                translator,
//                controllableActions, controller.getRunningActivitiesFrom(state));
//
//        schedulerByTask.run();

        int schedulers_used = 0;
        GenericChooser<S,A,Pair<S,S>> scheduler = schedulerGenerator.getScheduler();

        //First we are going to try to see if this is a case of Incomparable to avoid exploring all the schedulers.
        int exploringMax = 25;
        System.out.println("Exploring: " + exploringMax + " schedulers." );
        SchedulerByComparator<S, A, Pair<S,S>> singleComparator = new SchedulerByComparator<S,A,Pair<S,S>>("Controller1",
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

        Integer id = null;
        while(id==null){
            id = comparatorPool.getComparatorId();
        }
        GamaComparator<A, Pair<S,S>> comparator = comparatorPool.getComparator(id);
        while(scheduler!=null && schedulers_used < exploringMax && !(ctr_stats.contains(Result.INCOMPARABLES))){
            try {
                singleComparator.compare(scheduler, comparator);
            } catch (Z3Exception e) {
                e.printStackTrace();
                throw new RuntimeException("Z3 Exception while performing comparison.");
            }
            schedulers_used++;
            scheduler = schedulerGenerator.getScheduler();
        }
        comparatorPool.releaseComparator(id);

        if(!(ctr_stats.contains(Result.INCOMPARABLES))){
			ExecutorService executor = Executors.newFixedThreadPool(cores);
			int sizeOf = 100;
			while(!(ctr_stats.contains(Result.INCOMPARABLES)) && !schedulerGenerator.next(sizeOf).isEmpty()){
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
                executor.execute(schedulerByTask);
                schedulers_used+=schedulerGenerator.getLasts().size();
                System.out.println("End Comparison" + Calendar.getInstance().getTime().toString());
			}
			executor.shutdown();
			while (!executor.isTerminated()) {
			}
			System.out.println("Finished all threads. Schedulers used: " + schedulers_used);
        }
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
