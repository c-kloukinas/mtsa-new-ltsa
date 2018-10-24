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
    private MTS<Long, String> currentController;
    private MTSControlProblemAnswer currentAnswerFromInitialState;
    private Long currentControllerState;


    private MTSControlProblemAnswer solveNoneProblem(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace, LTSOutput output) {
        MTS<Pair<Long, String>, String> envStar = ControllerUtils.generateNonePlantModel(mts, goal.getControllableActions());

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(envStar);

        MTS<Long, String> env = ControllerUtils.embedFluents(plant, goal, output);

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
            this.currentController = this.getController(env, this.noneSolver, goal);
            return MTSControlProblemAnswer.SOME;
        }
        else
            return MTSControlProblemAnswer.NONE;
    }

    private MTSControlProblemAnswer solveAllProblem(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace, LTSOutput output) {
        MTS<Pair<Long, String>, String> envStar = ControllerUtils.generateAllPlantModel(mts, goal.getControllableActions());

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(envStar);

        MTS<Long, String> env = ControllerUtils.embedFluents(plant, goal, output);

        this.allCurrentState = MTSControlProblemForExploration.getCurrentStateInPlant(env, currentTrace);

        this.allSolver = this.getGRGameSolver(env, goal);

        this.allSolver.solveGame();
        if(allSolver.isWinning(env.getInitialState())) {
            this.currentController = this.getController(env, this.allSolver, goal);
            return MTSControlProblemAnswer.ALL;
        }
        else
            return null;
    }

    private MTS<Long, String> getController(MTS<Long, String> env, GRGameSolver<Long> solver, GRControllerGoal<String> goal)
    {
        Strategy<Long, Integer> strategy = solver.buildStrategy();
        Set<Pair<StrategyState<Long, Integer>, StrategyState<Long, Integer>>> worseRank = solver.getWorseRank();
        MTS<StrategyState<Long, Integer>, String> controllerStrategy = GameStrategyToMTSBuilder.getInstance().buildMTSFrom(env, strategy, worseRank, goal.getLazyness());
        controllerStrategy.removeUnreachableStates(); //creo que los removeUnreachableStates generan problemas con el falso initial state3
        MTS<Long, String> controller = new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>().transform(controllerStrategy);
        controller.removeUnreachableStates();
        return controller;
    }

    //Lo cacheo aca porque necesito muchas cosas
    public MTSControlProblemAnswer solveMTSControlProblemFromInitialState(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace, boolean refined, LTSOutput output) {
        if(refined) {
            GRControllerGoal<String> goalCopy = goal.copy();
            MTSControlProblemAnswer allAnswer = this.solveAllProblem(mts, goalCopy, currentTrace, output);
            if(allAnswer != null)
                this.currentAnswerFromInitialState = allAnswer;
            else
                this.currentAnswerFromInitialState = this.solveNoneProblem(mts, goalCopy, currentTrace, output);
        }

        return this.currentAnswerFromInitialState;
    }

    public MTSControlProblemAnswer solveMTSControlProblemFromCurrentState() {
        //Si no aprendi nada nuevo deberian estar allSolver y noneSolver del paso anterior
        if (this.allSolver.isWinning(this.allCurrentState)) {
            this.currentControllerState = this.allCurrentState;
            return MTSControlProblemAnswer.ALL;
        }
        else {
            if (this.noneSolver.isWinning(this.noneCurrentState)) {
                this.currentControllerState = this.noneCurrentState;
                return MTSControlProblemAnswer.SOME;
            }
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

    public Set<String> getControllerActions() {
        //Deberia siempre usar el cacheado, total ya fue refrescado

        HashSet<String> actions = new HashSet<>();

        //Va a haber muchas transiciones con corchetes, no solamente la []
        BinaryRelation<String, Long> bracketTransitions = this.currentController.getTransitions(this.currentControllerState, MTS.TransitionType.REQUIRED);
        for (Pair<String, Long> bracketTransition : bracketTransitions) {
            Long intermediateState = bracketTransition.getSecond();
            BinaryRelation<String, Long> transitions = this.currentController.getTransitions(intermediateState, MTS.TransitionType.REQUIRED);

            for (Pair<String, Long> transition : transitions)
                actions.add(transition.getFirst());
        }
        return actions;
    }

    public void updateController(String executedAction)
    {
        BinaryRelation<String, Long> transitions = this.currentController.getTransitions(this.currentControllerState, MTS.TransitionType.POSSIBLE);
        for(Long state : transitions.getImage(executedAction)) //there should be only one element (deterministic machine)
            this.currentControllerState = state;
    }

}
