package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.gr.time.model.ActivityRelations;
import MTSSynthesis.controller.gr.time.model.Result;
import MTSSynthesis.controller.gr.time.model.translator.Translator;
import MTSSynthesis.controller.gr.time.model.translator.TranslatorPair;
import MTSSynthesis.controller.gr.time.utils.LatencyUtils;
import MTSSynthesis.controller.gr.time.utils.PruningUtils;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Created by ezecastellano on 24/05/16.
 */
public class LatencyTester<S,A> {
    GRControllerGoal<A> goal;
    LTS<S,A> environment;
    LTS<S,A> heuristicSolution;
    LTS<S,A> maximalSolution;
    LatencyUtils<S,A> utils;
    PruningUtils<S,A> pruningUtils;

    public LatencyTester(GRControllerGoal<A> goal, LTS<S, A> environment, LTS<S, A> heuristicSolution, LTS<S, A> maximalSolution) {
        this.goal = goal;
        this.environment = environment;
        this.heuristicSolution = heuristicSolution;
        this.maximalSolution = maximalSolution;
        this.utils = new LatencyUtils<S,A>();
        this.pruningUtils = new PruningUtils<S,A>();
    }

    public void run(){
        Set<S> perfectFinalStates = utils.getFinalStates(goal, maximalSolution);
        Set<S> heuristicFinalStates = utils.getFinalStates(goal, heuristicSolution);
        compareControllers(goal, environment, heuristicSolution, maximalSolution, heuristicFinalStates, perfectFinalStates, false);
    }

    private void compareControllers(GRControllerGoal<A> goal,
                                    LTS<S, A> realEnvironment, LTS<S, A> heuristicSolution,
                                    LTS<S, A> perfectSolution, Set<S> heuristicFinalStates,
                                    Set<S> perfectFinalStates, boolean sameControllers) {

        LTS<Pair<S, S>, A> heuristicComposition = utils.transformToReachability1(realEnvironment, heuristicSolution, heuristicFinalStates);
        LTS<Pair<S, S>, A> perfectComposition = utils.transformToReachability1(realEnvironment, perfectSolution, perfectFinalStates);

        Set<A> controllableActions = goal.getControllableActions();

        ActivityDefinitions<A> activityDefinitions = utils.getActivityDefinition(goal.getActivityFluents());

        Translator<S,Pair<S,S>> translator = new TranslatorPair<S,S>();

        Set<Pair<S, S>> heuristicComposedFinalStates = utils.compositionFinalStates(heuristicFinalStates, heuristicComposition.getStates());
        Set<Pair<S, S>> perfectComposedFinalStates = utils.compositionFinalStates(perfectFinalStates,perfectComposition.getStates());

        realEnvironment = pruningUtils.pruneRealEnvironment(perfectComposition,realEnvironment);

        if(sameControllers)
            compareWithTheSameSchedulers(goal.getMaxSchedulers()-1, goal.getMaxControllers()-1, realEnvironment, heuristicComposition, perfectComposition, controllableActions, activityDefinitions, translator, heuristicComposedFinalStates, perfectComposedFinalStates, goal.getActivityRelations());
        else
            compareWithParticularSchedulers(goal.getMaxSchedulers()-1, goal.getMaxControllers()-1, realEnvironment, heuristicComposition, perfectComposition, controllableActions, activityDefinitions, translator, heuristicComposedFinalStates, perfectComposedFinalStates,goal.getActivityRelations());
    }


    /**@ezecastellano: This method allows to use the same set of schedulers from every pair of controllers.
    It might be useful when you cannot explore all the schedulers.*/
    private void compareWithTheSameSchedulers(Integer maxSchedulers, Integer maxControllers, LTS<S, A> realEnvironment, LTS<Pair<S, S>, A> heuristicComposition, LTS<Pair<S, S>, A> perfectComposition, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions, Translator<S, Pair<S, S>> translator, Set<Pair<S, S>> heuristicComposedFinalStates, Set<Pair<S, S>> perfectComposedFinalStates, ActivityRelations activityRelations) {
        Set<GenericChooser<S, A, Pair<S, S>>> schedulers = generateSchedulers(maxSchedulers,realEnvironment,controllableActions,activityDefinitions);
        LatencyPresetEvaluator<Pair<S,S>,A,S> evaluator = new LatencyPresetEvaluator<Pair<S,S>,A,S>(
                heuristicComposition,
                perfectComposition,
                heuristicComposedFinalStates, perfectComposedFinalStates,
                activityDefinitions, translator,
                controllableActions,
                schedulers, realEnvironment, maxSchedulers, activityRelations);
        evaluator.evaluateLatency(maxControllers);
    }

    /**@ezecastellano: This method generates a subset of schedulers for each particular pair of controllers, generating
    schedulers for the subset of reachable states.*/
    private Result compareWithParticularSchedulers(Integer maxSchedulers, Integer maxControllers, LTS<S, A> realEnvironment, LTS<Pair<S, S>, A> heuristicComposition, LTS<Pair<S, S>, A> perfectComposition, Set<A> controllableActions, ActivityDefinitions<A> activityDefinitions, Translator<S, Pair<S, S>> translator, Set<Pair<S, S>> heuristicComposedFinalStates, Set<Pair<S, S>> perfectComposedFinalStates, ActivityRelations activityRelations) {
        LatencyNotPresetEvaluator<S,A> evaluator = new LatencyNotPresetEvaluator<S,A>(
                heuristicComposition,
                perfectComposition,
                heuristicComposedFinalStates, perfectComposedFinalStates,
                activityDefinitions, translator,
                controllableActions,
                realEnvironment,maxSchedulers, activityRelations);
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

}
