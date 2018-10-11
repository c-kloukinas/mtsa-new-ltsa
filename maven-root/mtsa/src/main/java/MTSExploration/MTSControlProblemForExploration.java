package MTSExploration;

import MTSSynthesis.controller.ControllerSynthesisFacade;
import MTSSynthesis.controller.game.gr.GRGameSolver;
import MTSSynthesis.controller.game.gr.GRRankSystem;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.gr.perfect.PerfectInfoGRGameSolver;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.game.util.GRGameBuilder;
import MTSSynthesis.controller.game.util.GameStrategyToMTSBuilder;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.utils.GenericLTSToLongStringLTSConverter;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.EmptyLTSOuput;
import ltsa.lts.LTSOutput;
import org.apache.xerces.impl.xpath.regex.RegularExpression;

import java.lang.reflect.Array;
import java.util.*;

//TODO: volver a pensar o borrar todo
public class MTSControlProblemForExploration {

    private GRGameSolver<Long> allSolver;
    private GRGameSolver<Long> noneSolver;
    private Long allCurrentState;
    private Long noneCurrentState;


    private MTSControlProblemAnswer solveNoneProblem(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace) {
        MTS<Pair<Long, String>, String> envStar = ControllerUtils.generateNonePlantModel(mts, goal.getControllableActions());

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(envStar);

        MTS<Long, String> env = ControllerUtils.embedFluents(plant, goal, new EmptyLTSOuput());

        this.noneCurrentState = MTSControlProblemForExploration.getCurrentStateInPlant(env, currentTrace);

        //Las acciones [] pasan a ser controlables
        Set<String> newActions = new HashSet<String>();
        for (String action : env.getActions()) {
            if (!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);

        this.noneSolver = this.getGRGameSolver(env, goal);

        if (this.noneSolver.isWinning(env.getInitialState())) {
            return MTSControlProblemAnswer.SOME;
        }
        else
            return MTSControlProblemAnswer.NONE;
    }


    private MTSControlProblemAnswer solveAllProblem(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace) {
        MTS<Pair<Long, String>, String> envStar = ControllerUtils.generateAllPlantModel(mts, goal.getControllableActions());

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(envStar);

        MTS<Long, String> env = ControllerUtils.embedFluents(plant, goal, new EmptyLTSOuput());

        this.allCurrentState = MTSControlProblemForExploration.getCurrentStateInPlant(env, currentTrace);

        this.allSolver = this.getGRGameSolver(env, goal);

        this.allSolver.solveGame();
        if (allSolver.isWinning(env.getInitialState())) {
            return MTSControlProblemAnswer.ALL;
        }
        else
            return null;
    }


    public MTSControlProblemAnswer solveMTSControlProblemFromInitialState(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace) {

        MTSControlProblemAnswer allAnswer = this.solveAllProblem(mts, goal, currentTrace);
        if(allAnswer != null)
            return allAnswer;

        return this.solveNoneProblem(mts, goal, currentTrace);

    }

    public MTSControlProblemAnswer solveMTSControlProblemFromCurrentState() {
        if (allSolver.isWinning(allCurrentState)) {
            return MTSControlProblemAnswer.ALL;
        }
        else {
            if (noneSolver.isWinning(noneCurrentState))
                return MTSControlProblemAnswer.SOME;
            else
                return MTSControlProblemAnswer.NONE;
        }

    }

    //FIXME: La hice public para testearla.
    public static Long getCurrentStateInPlant(MTS<Long, String> plant, List<String> currentTrace) {
        //Esto lo tengo que hacer porque no tengo plant en la otra funcion
        Long currentState = plant.getInitialState();
        for (String currentAction : currentTrace) {
            //Deberia moverme por cualquier transicion que contenga la accion actual
            BinaryRelation<String, Long> implementingTransitions = plant.getTransitions(currentState, MTS.TransitionType.REQUIRED);
            //Me gustaria conseguir la primera transicion que contenga la accion
            Set<Long> implementingStates = new HashSet<>();
            for(Pair<String, Long> transition : implementingTransitions) {
                //TODO: improve this and test it!!
                //La idea es que regex matchee toda la string
                String regex = "\\[(" + currentAction + "(, (\\w)+)*|((\\w)+(, (\\w)+)*), " + currentAction +"|((\\w)+, )+" + currentAction + "(, (\\w)+)+)\\]";
                if(transition.getFirst().matches(regex));
                    implementingStates.add(transition.getSecond());
            }

            //Tiene que ser un solo estado porque la maquina es deterministica
            for (Long state : implementingStates) {
                //Ahora este estado tiene transiciones con etiquetas normales
                //Busco la transicion que corresponde a la traza
                BinaryRelation<String, Long> transitions = plant.getTransitions(state, MTS.TransitionType.REQUIRED);
                Set<Long> states = transitions.getImage(currentAction);

                //De nuevo, es un solo estado
                for (Long curState : states)
                    currentState = curState;
            }
        }
        return currentState;
    }

    private GRGameSolver<Long> getGRGameSolver(MTS<Long, String> plant, GRControllerGoal<String> goal) {
        GRGame<Long> allGame = new GRGameBuilder<Long, String>().buildGRGameFrom(plant, goal);
        GRRankSystem<Long> allSystem = new GRRankSystem<Long>(allGame.getStates(), allGame.getGoal().getGuarantees(), allGame.getGoal().getAssumptions(), allGame.getGoal().getFailures());
        return new PerfectInfoGRGameSolver<Long>(allGame, allSystem);
    }

    //FIXME: tira null pointer, revisar
    public Set<String> getControllerActions(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace) {

        Strategy<Long, Integer> strategy = this.noneSolver.buildStrategy();
        Set<Pair<StrategyState<Long, Integer>, StrategyState<Long, Integer>>> worseRank = this.noneSolver.getWorseRank();
        MTS<StrategyState<Long, Integer>, String> result = GameStrategyToMTSBuilder.getInstance().buildMTSFrom(mts, strategy, worseRank, goal.getLazyness(), this.noneCurrentState);

        result.removeUnreachableStates();

        StrategyState<Long, Integer> state = result.getInitialState();

        //En este punto estoy en el estado deseado
        HashSet<String> actions = new HashSet<>();

        //Va a haber muchas transiciones con corchetes, no solamente la []
        BinaryRelation<String, StrategyState<Long, Integer>> bracketTransitions = result.getTransitions(state, MTS.TransitionType.REQUIRED);
        for(Pair<String, StrategyState<Long, Integer>> pair : bracketTransitions) {
            StrategyState<Long, Integer> intermediateState = pair.getSecond();
            BinaryRelation<String, StrategyState<Long, Integer>> transitions = result.getTransitions(intermediateState, MTS.TransitionType.REQUIRED);

            for(Pair<String, StrategyState<Long, Integer>> transition : transitions)
                actions.add(transition.getFirst());
        }
        return actions;

    }

}
