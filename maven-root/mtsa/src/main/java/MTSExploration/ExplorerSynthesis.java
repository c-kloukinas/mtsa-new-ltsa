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
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.EmptyLTSOuput;
import ltsa.lts.LTSOutput;

import java.util.*;


public class ExplorerSynthesis {

    private GRGameSolver<Long> allSolver;
    private GRGameSolver<Long> noneSolver;
    private Long currentState;

    public MTSControlProblemAnswer solveMTSControlProblemFromInitialState(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output, ArrayList<String> currentTrace) {
        MTS<Pair<Long, Set<String>>, String> envStar = ControllerUtils.generateStarredEnvModel(mts);

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, Set<String>>, String>().transform(envStar);

        plant = ControllerUtils.embedFluents(plant, goal, output);

        currentState = this.getCurrentStateInPlant(plant, currentTrace);

        this.allSolver = this.getGRGameSolver(plant, goal, output);

        this.allSolver.solveGame();
        if (allSolver.isWinning(plant.getInitialState())) {
            allSolver.buildStrategy();
            Strategy<Long, Integer> strategy = allSolver.buildStrategy();
            Set<Pair<StrategyState<Long, Integer>, StrategyState<Long, Integer>>> worseRank = allSolver.getWorseRank();
            MTS<StrategyState<Long, Integer>, String> result = GameStrategyToMTSBuilder.getInstance().buildMTSFrom(plant, strategy, worseRank, goal.getLazyness());
            MTS<Long, String> printable = new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>().transform(result);
            printable.removeUnreachableStates();
            System.out.println("********************** MTS *********************");
            System.out.println("Controllable actions: " + goal.getControllableActions().toString());
            System.out.println("Initial state: " + mts.getInitialState());
            System.out.println(mts.toString());
            System.out.println("********************** CONTROLLER **************");
            System.out.println("Initial state: " +  printable.getInitialState());
            System.out.println(printable.toString());
            return MTSControlProblemAnswer.ALL;
        }

        Set<String> newActions = new HashSet<String>();
        for (String action : envStar.getActions()) {
            if (!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);

        this.noneSolver = this.getGRGameSolver(plant, goal, output);

        if (this.noneSolver.isWinning(plant.getInitialState())) {
            noneSolver.buildStrategy();
            Strategy<Long, Integer> strategy = noneSolver.buildStrategy();
            Set<Pair<StrategyState<Long, Integer>, StrategyState<Long, Integer>>> worseRank = noneSolver.getWorseRank();
            MTS<StrategyState<Long, Integer>, String> result = GameStrategyToMTSBuilder.getInstance().buildMTSFrom(plant, strategy, worseRank, goal.getLazyness());
            result.removeUnreachableStates();
            MTS<Long, String> printable = new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>().transform(result);
            System.out.println("Inital state: " +  printable.getInitialState());
            System.out.println(printable.toString());
            return MTSControlProblemAnswer.SOME;
        }
        return MTSControlProblemAnswer.NONE;


    }

    public static Long getCurrentStateInPlant(MTS<Long, String> plant, List<String> currentTrace) {
        //Esto lo tengo que hacer porque no tengo plant en la otra funcion
        Long currentState = plant.getInitialState();
        for (Iterator<String> traceIterator = currentTrace.iterator(); traceIterator.hasNext(); ) {
            //El primer paso es ver la transicion con corchetes. Deberia ser [] porque ya no hay acciones maybe
            BinaryRelation<String, Long> implementingTransitions = plant.getTransitions(currentState, MTS.TransitionType.REQUIRED);
            Set<Long> implementingStates = implementingTransitions.getImage("[]");


            //Tiene que ser un solo estado porque la maquina es deterministica
            for (Iterator<Long> implementingStateIterator = implementingStates.iterator(); implementingStateIterator.hasNext(); ) {
                //Ahora este estado tiene transiciones con etiquetas normales
                //Busco la transicion que corresponde a la traza
                BinaryRelation<String, Long> transitions = plant.getTransitions(implementingStateIterator.next(), MTS.TransitionType.REQUIRED);
                Set<Long> states = transitions.getImage(traceIterator.next());

                //De nuevo, es un solo estado
                for (Iterator<Long> stateIterator = states.iterator(); stateIterator.hasNext(); )
                    currentState = stateIterator.next();
            }
        }
        return currentState;
    }

    private GRGameSolver<Long> getGRGameSolver(MTS<Long, String> plant, GRControllerGoal<String> goal, LTSOutput output) {
        GRGame<Long> allGame = new GRGameBuilder<Long, String>().buildGRGameFrom(plant, goal);
        GRRankSystem<Long> allSystem = new GRRankSystem<Long>(allGame.getStates(), allGame.getGoal().getGuarantees(), allGame.getGoal().getAssumptions(), allGame.getGoal().getFailures());
        return new PerfectInfoGRGameSolver<Long>(allGame, allSystem);
    }

    //TODO: agregar chequeo por si no se resolvio el juego antes
    public MTSControlProblemAnswer solveMTSControlProblemFromCurrentState() {

        if (allSolver.isWinning(currentState))
            return MTSControlProblemAnswer.ALL;
        else {
            if (noneSolver.isWinning(currentState))
                return MTSControlProblemAnswer.SOME;
            else
                return MTSControlProblemAnswer.NONE;
        }

    }

    public Set<String> getControllerActions(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace) {
        MTS<Pair<Long, Set<String>>, String> envStar = ControllerUtils.generateStarredEnvModel(mts);

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, Set<String>>, String>().transform(envStar);

        plant = ControllerUtils.embedFluents(plant, goal, new EmptyLTSOuput());

        this.currentState = getCurrentStateInPlant(plant, currentTrace);

        Set<String> newActions = new HashSet<String>();
        for (String action : envStar.getActions()) {
            if (!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);
        MTS<StrategyState<Long, Integer>, String> synthesized = new ControllerSynthesisFacade<Long, String, Integer>().synthesiseControllerFrom(plant, goal, this.currentState);

        StrategyState<Long, Integer> state = synthesized.getInitialState();

        //En este punto estoy en el estado deseado
        HashSet<String> actions = new HashSet<>();

        BinaryRelation<String, StrategyState<Long, Integer>> bracketTransitions = synthesized.getTransitions(state, MTS.TransitionType.REQUIRED);
        for (Iterator<Pair<String, StrategyState<Long, Integer>>> itTransitions = bracketTransitions.iterator(); itTransitions.hasNext(); ) {
            Pair<String, StrategyState<Long, Integer>> pair = itTransitions.next();
            StrategyState<Long, Integer> intermediateState = pair.getSecond();
            BinaryRelation<String, StrategyState<Long, Integer>> transitions = synthesized.getTransitions(intermediateState, MTS.TransitionType.REQUIRED);

            for (Iterator<Pair<String, StrategyState<Long, Integer>>> iterator = transitions.iterator(); iterator.hasNext(); )
                actions.add(iterator.next().getFirst());
        }

        System.out.println(actions.toString());
        return actions;

    }


}
