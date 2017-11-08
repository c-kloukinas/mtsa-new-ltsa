package MTSSynthesis.controller.gr.time.comparator;

import MTSSynthesis.ar.dc.uba.output.ChannelManager;
import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.gr.time.model.schedulers.*;
import MTSSynthesis.controller.gr.time.utils.LatencyUtils;
import MTSSynthesis.controller.gr.time.utils.PruningUtils;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;

import java.util.HashSet;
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

        Set<Pair<S, S>> heuristicComposedFinalStates = utils.compositionFinalStates(heuristicFinalStates, heuristicComposition.getStates());
        Set<Pair<S, S>> perfectComposedFinalStates = utils.compositionFinalStates(perfectFinalStates,perfectComposition.getStates());

        realEnvironment = pruningUtils.pruneRealEnvironment(perfectComposition,realEnvironment);


        //evaluateGeneratorsAndIteratorsHaveSameResult(goal, perfectComposition, perfectComposedFinalStates);

        LatencyEvaluator<S,A> evaluator = new LatencyEvaluator<S,A>(
                heuristicComposition,
                perfectComposition,
                heuristicComposedFinalStates, perfectComposedFinalStates,
                activityDefinitions,
                goal.getControllableActions(),
                goal.getMaxSchedulers(),realEnvironment, goal.getActivityRelations(), goal.getActivityFluents());

        evaluator.evaluateLatency(goal.getMaxControllers());
    }

    private void evaluateGeneratorsAndIteratorsHaveSameResult(GRControllerGoal<A> goal, LTS<Pair<S, S>, A> perfectComposition, Set<Pair<S, S>> perfectComposedFinalStates) {
        Long start = System.nanoTime();

        Set<ControllerChooser<Pair<S,S>,A>> controllerChoosersStrategyIterator = new HashSet<>();

        ChoicesBuilder<Pair<S,S>,A> choicesBuilder = new SolutionsChoicesBuilder<>(perfectComposition, goal.getControllableActions(), perfectComposedFinalStates);
        StrategyIterator<Pair<S,S>,A> strategyIterator = new StrategyIterator<>(perfectComposition,goal.getControllableActions(),perfectComposedFinalStates, choicesBuilder.getAllChoices());

        while(strategyIterator.hasNext()){
            controllerChoosersStrategyIterator.add(strategyIterator.next());
        }

        Long end = System.nanoTime();

        ChannelManager.getInstance().outlnAllChannels("Strategy Iterator: {Time: "  +  (double) (end - start)  / 1000000000.0 + " seconds, Choices: "
                +  controllerChoosersStrategyIterator.size() + "}");


        start = System.nanoTime();
        Set<ControllerChooser<Pair<S,S>,A>> controllerChoosersGenerator = new HashSet<>();

        ControllerGenerator<Pair<S,S>,A> controllerGenerator = new ControllerGenerator<>(perfectComposition, goal.getControllableActions(), perfectComposedFinalStates);

        int i = 0;
        while(controllerGenerator.next() != null) {
            controllerChoosersGenerator.add(controllerGenerator.get());
            i++;
        }
        end = System.nanoTime();
        ChannelManager.getInstance().outlnAllChannels("Controller Generator: {Time: "  +  (double) (end - start)  / 1000000000.0 + " seconds, Choices: "
                +  controllerChoosersGenerator.size() + "}");


        if(!controllerChoosersGenerator.equals(controllerChoosersStrategyIterator)){
            ChannelManager.getInstance().outlnAllChannels(perfectComposition.toString());

            System.out.println("**************************COMMON***************************************");
            for(ControllerChooser<Pair<S,S>,A> chooser: controllerChoosersStrategyIterator){
                if(controllerChoosersGenerator.contains(chooser)){
                    System.out.println(chooser.toString());
                    System.out.println("----------------------------------------------------------------------------------");
                }
            }
            System.out.println("**************************DIFFERENCE***************************************");
            for(ControllerChooser<Pair<S,S>,A> chooser: controllerChoosersStrategyIterator){
                if(!controllerChoosersGenerator.contains(chooser)){
                    System.out.println(chooser.toString());
                    System.out.println("----------------------------------------------------------------------------------");
                }
            }

            ChannelManager.getInstance().outlnAllChannels("Well... This is a lit embarrassing. But why did we iterate " + i + " and have " + controllerGenerator.getGenerated().size());
        }
    }


}
