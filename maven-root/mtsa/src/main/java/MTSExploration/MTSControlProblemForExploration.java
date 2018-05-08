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
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.utils.GenericLTSToLongStringLTSConverter;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.EmptyLTSOuput;
import ltsa.lts.LTSOutput;

import java.lang.reflect.Array;
import java.util.*;

//TODO: volver a pensar o borrar todo
public class MTSControlProblemForExploration {

    private GRGameSolver<Long> allSolver;
    private GRGameSolver<Long> noneSolver;
    private Long currentState;



    public MTS<Long, String> getPlant(MTS<Long, String> mts, GRControllerGoal<String> goal) {
        MTS<Pair<Long, Set<String>>, String> envStar = ControllerUtils.generateStarredEnvModel(mts);

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, Set<String>>, String>().transform(envStar);

        return ControllerUtils.embedFluents(plant, goal, new EmptyLTSOuput());
    }


    public MTSControlProblemAnswer solveNoneProblem(MTS<Long, String> mts, GRControllerGoal<String> goal) {
        this.noneSolver = this.getGRGameSolver(mts, goal);

        if (this.noneSolver.isWinning(mts.getInitialState())) {
            return MTSControlProblemAnswer.SOME;
        }
        else
            return MTSControlProblemAnswer.NONE;
    }


    public MTSControlProblemAnswer solveAllProblem(MTS<Long, String> mts, GRControllerGoal<String> goal) {
        this.allSolver = this.getGRGameSolver(mts, goal);

        this.allSolver.solveGame();
        if (allSolver.isWinning(mts.getInitialState())) {
            return MTSControlProblemAnswer.ALL;
        }
        else
            return null;
    }

    //Que tal si hago que solve llame a solve from inital state si el juego no fue inicializado y solve from current state si si lo fue?
    //Sigo necesitando currentTrace, o sea tendria que conocer al explorador

    public MTSControlProblemAnswer solve(MTS<Long, String> mts, GRControllerGoal<String> goal) {
        MTSControlProblemAnswer answer;
        if((allSolver == null) && (noneSolver == null) && (currentState == null)) {
            List<String> currentTrace  = new ArrayList<>();/* = askForCurrentTrace();*/
            answer = solveMTSControlProblemFromInitialState(mts, goal, currentTrace);
        }
        else {
            answer = solveMTSControlProblemFromCurrentState();
        }
        return answer;
    }

    public MTSControlProblemAnswer solveMTSControlProblemFromInitialState(MTS<Long, String> mts, GRControllerGoal<String> goal, List<String> currentTrace) {

        MTS<Long, String> plant = getPlant(mts, goal);
        currentState = this.getCurrentStateInPlant(plant, currentTrace);

        MTSControlProblemAnswer allAnswer = solveAllProblem(plant, goal);
        if(allAnswer != null)
            return allAnswer;

        Set<String> newActions = new HashSet<String>();
        for (String action : plant.getActions()) {
            if (!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);

        return solveNoneProblem(plant, goal);

    }

    public MTSControlProblemAnswer solveMTSControlProblemFromCurrentState() {
        if (allSolver.isWinning(currentState)) {
            return MTSControlProblemAnswer.ALL;
        }
        else {
            if (noneSolver.isWinning(currentState))
                return MTSControlProblemAnswer.SOME;
            else
                return MTSControlProblemAnswer.NONE;
        }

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

    private GRGameSolver<Long> getGRGameSolver(MTS<Long, String> plant, GRControllerGoal<String> goal) {
        GRGame<Long> allGame = new GRGameBuilder<Long, String>().buildGRGameFrom(plant, goal);
        GRRankSystem<Long> allSystem = new GRRankSystem<Long>(allGame.getStates(), allGame.getGoal().getGuarantees(), allGame.getGoal().getAssumptions(), allGame.getGoal().getFailures());
        return new PerfectInfoGRGameSolver<Long>(allGame, allSystem);
    }

}
