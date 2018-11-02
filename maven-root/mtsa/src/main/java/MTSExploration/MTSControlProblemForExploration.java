package MTSExploration;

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
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.LTSOutput;

import javax.websocket.Decoder;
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
            return MTSControlProblemAnswer.ALL;
        }
        else {
            if (this.noneSolver.isWinning(this.noneCurrentState)) {
                return MTSControlProblemAnswer.SOME;
            }
            else
                return MTSControlProblemAnswer.NONE;
        }

    }

    private MTSControlProblemAnswer solveAllProblem(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace, LTSOutput output) {
        MTS<Pair<Long, String>, String> envStar = ControllerUtils.generateAllPlantModel(mts, goal.getControllableActions());

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(envStar);

        MTS<Long, String> env = ControllerUtils.embedFluents(plant, goal, output);

        this.allCurrentState = MTSControlProblemForExploration.getCurrentStateInPlant(env, currentTrace);

        this.allSolver = this.getGRGameSolver(env, goal);

        this.allSolver.solveGame();
        if(allSolver.isWinning(env.getInitialState())) {
            this.currentController = this.getController(env, this.allSolver, goal, this.allCurrentState);
            //No necesitariamos el current state del contoller proque siempre seria el primero

            //this.currentControllerState = MTSControlProblemForExploration.getCurrentStateInPlant(this.currentController, currentTrace);
            return MTSControlProblemAnswer.ALL;
        }
        else
            return null;
    }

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
            this.currentController = this.getController(env, this.noneSolver, goal, this.noneCurrentState);
            //No necesitariamos el current state del contoller proque siempre seria el primero
            //this.currentControllerState = MTSControlProblemForExploration.getCurrentStateInPlant(this.currentController, currentTrace);
            return MTSControlProblemAnswer.SOME;
        }
        else
            return MTSControlProblemAnswer.NONE;
    }


    //PRUEBO CONSTRUIR EL CONTROLADOR DESDE EL ESTADO ACTUAL

    private MTS<Long, String> getController(MTS<Long, String> env, GRGameSolver<Long> solver, GRControllerGoal<String> goal, Long currentState)
    {
        Strategy<Long, Integer> strategy = solver.buildStrategy();
        Set<Pair<StrategyState<Long, Integer>, StrategyState<Long, Integer>>> worseRank = solver.getWorseRank();
        MTS<StrategyState<Long, Integer>, String> controllerStrategy = GameStrategyToMTSBuilder.getInstance().buildMTSFrom(env, strategy, worseRank, goal.getLazyness(), currentState);
        controllerStrategy.removeUnreachableStates(); //creo que los removeUnreachableStates generan problemas con el falso initial state3
        MTS<Long, String> controller = new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>().transform(controllerStrategy);
        controller.removeUnreachableStates();
        return controller;
    }


    private GRGameSolver<Long> getGRGameSolver(MTS<Long, String> plant, GRControllerGoal<String> goal) {
        GRGame<Long> allGame = new GRGameBuilder<Long, String>().buildGRGameFrom(plant, goal);
        GRRankSystem<Long> allSystem = new GRRankSystem<Long>(allGame.getStates(), allGame.getGoal().getGuarantees(), allGame.getGoal().getAssumptions(), allGame.getGoal().getFailures());
        return new PerfectInfoGRGameSolver<>(allGame, allSystem);
    }

    public Set<String> getControllerActions() {

        HashSet<String> actions = new HashSet<>();

        //Va a haber muchas transiciones con corchetes, no solamente la []
        //BinaryRelation<String, Long> bracketTransitions = this.currentController.getTransitions(this.currentControllerState, MTS.TransitionType.REQUIRED);
        //El estado actual es el inicial del controlador
        BinaryRelation<String, Long> bracketTransitions = this.currentController.getTransitions(this.currentController.getInitialState(), MTS.TransitionType.REQUIRED);
        for (Pair<String, Long> bracketTransition : bracketTransitions) {
            Long intermediateState = bracketTransition.getSecond();
            BinaryRelation<String, Long> transitions = this.currentController.getTransitions(intermediateState, MTS.TransitionType.REQUIRED);

            for (Pair<String, Long> transition : transitions)
                actions.add(transition.getFirst());
        }
        return actions;
    }

    //FIXME: La hice public para testearla.
    public static Long getCurrentStateInPlant(MTS<Long, String> plant, List<String> currentTrace) {
        //Esto lo tengo que hacer porque no tengo plant en la otra funcion
        Long currentState = plant.getInitialState();
        for (String currentAction : currentTrace) {

            String regex = createRegex(currentAction);
            //Deberia moverme por cualquier transicion que contenga la accion actual
            BinaryRelation<String, Long> implementingTransitions = plant.getTransitions(currentState, MTS.TransitionType.REQUIRED);
            //Me gustaria conseguir la primera transicion que contenga la accion
            Set<Long> implementingStates = getImage(implementingTransitions, regex);

            //Tiene que ser un solo estado porque la maquina es deterministica
            for (Long state : implementingStates) {
                //Ahora este estado tiene transiciones con etiquetas normales
                //Busco la transicion que corresponde a la traza
                BinaryRelation<String, Long> transitions = plant.getTransitions(state, MTS.TransitionType.REQUIRED);
                Set<Long> states = getImage(transitions, currentAction);
                //De nuevo, es un solo estado
                for (Long curState : states)
                    currentState = curState;
            }
        }
        return currentState;
    }

    public void executeInController(String executedAction) {
        String regex = createRegex(executedAction);
        //BinaryRelation<String, Long> implementingTransitions = this.currentController.getTransitions(this.currentControllerState, MTS.TransitionType.REQUIRED);
        //El current state es el inicial del controlador
        BinaryRelation<String, Long> implementingTransitions = this.currentController.getTransitions(
                this.currentController.getInitialState(), MTS.TransitionType.REQUIRED);
        //Me gustaria conseguir la primera transicion que contenga la accion
        //Me gustaria hacer un metodo getImage de BinaryRelation
        Set<Long> implementingStates = getImage(implementingTransitions, regex);

        //Tiene que ser un solo estado porque la maquina es deterministica
        for (Long state : implementingStates) {
            //Ahora este estado tiene transiciones con etiquetas normales
            BinaryRelation<String, Long> transitions = this.currentController.getTransitions(state, MTS.TransitionType.REQUIRED);
            Set<Long> states = getImage(transitions, executedAction);
            //De nuevo, es un solo estado
            for (Long curState : states)
                this.currentController.setInitialState(curState);
                //this.currentControllerState = curState;
        }
    }

    private static String createRegex(String action)
    {
        return "\\[" + action + "\\]|\\[" + action + ", .*\\]|\\[.*, " + action + ", .*\\]|\\[.*, " + action + "\\]";
    }

    private static Set<Long> getImage(BinaryRelation<String, Long> transitions, String regex)
    {
        Set<Long> states = new HashSet<>();
        for(Pair<String, Long> transition : transitions) {
            if(transition.getFirst().matches(regex)) {
                states.add(transition.getSecond());
            }
        }
        if(states.isEmpty())
        {
            StringBuilder errorMessage = new StringBuilder();
            errorMessage.append("No encontre ninguna transicion en: \n");
            for(Pair<String, Long> transition : transitions){
                errorMessage.append(transition.getFirst());
                errorMessage.append("\n");
            }
            errorMessage.append("que matchee con: ");
            errorMessage.append(regex);
            throw new RuntimeException(errorMessage.toString());
        }
        return states;
    }
}
