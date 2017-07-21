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
        compareControllers(goal, environment, heuristicSolution, maximalSolution, heuristicFinalStates, perfectFinalStates);
    }

    private void compareControllers(GRControllerGoal<A> goal,
                                    LTS<S, A> realEnvironment, LTS<S, A> heuristicSolution,
                                    LTS<S, A> perfectSolution, Set<S> heuristicFinalStates,
                                    Set<S> perfectFinalStates) {

        LTS<Pair<S, S>, A> heuristicComposition = utils.transformToReachability1(realEnvironment, heuristicSolution, heuristicFinalStates);
        LTS<Pair<S, S>, A> perfectComposition = utils.transformToReachability1(realEnvironment, perfectSolution, perfectFinalStates);


        ActivityDefinitions<A> activityDefinitions = utils.getActivityDefinition(goal.getActivityFluents());

        Translator<S,Pair<S,S>> translator = new TranslatorPair<S,S>();

        Set<Pair<S, S>> heuristicComposedFinalStates = utils.compositionFinalStates(heuristicFinalStates, heuristicComposition.getStates());
        Set<Pair<S, S>> perfectComposedFinalStates = utils.compositionFinalStates(perfectFinalStates,perfectComposition.getStates());

        realEnvironment = pruningUtils.pruneRealEnvironment(perfectComposition,realEnvironment);

        LatencyEvaluator<S,A> evaluator = new LatencyEvaluator<S,A>(
                heuristicComposition,
                perfectComposition,
                heuristicComposedFinalStates, perfectComposedFinalStates,
                activityDefinitions, translator,
                goal.getControllableActions(),
                goal.getMaxSchedulers(),realEnvironment, goal.getActivityRelations());

        evaluator.evaluateLatency(goal.getMaxControllers());
    }


}
