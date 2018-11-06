package MTSExploration;

import MTSSynthesis.controller.ControllerSynthesisFacade;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.predicates.IsDeterministicMTSPredicate;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import MTSTools.ac.ic.doc.mtstools.utils.MTSUtils;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.EmptyLTSOuput;
import ltsa.lts.LTSOutput;

import java.util.HashSet;
import java.util.Set;

public class MTSControlProblemImpl implements MTSControlProblem{
    //Cambie envStar.getActions por plant.getActions, nunca vi que tuvieran distinto alfabeto
    @Override
    public MTS<Long, String> solve(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output)
    {
        if (new IsDeterministicMTSPredicate<Long, String>(MTS.TransitionType.POSSIBLE).evaluate(mts)) {
            throw new RuntimeException("non deterministic mts control is not implemented yet.");
        }

        // Is it true that for all implementations of mts there exists an LTS controller?
        //output.outln("Checking whether all implementations are controllable.");

        MTS<Long, String> allController = this.solveAllProblem(mts, goal, output);


        if (allController != null) {
            return allController;
        }

        return this.solveNoneProblem(mts, goal, output);
    }

    @Override
    public MTS<Long, String> solveAllProblem(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output) {

        if (new IsDeterministicMTSPredicate<Long, String>(MTS.TransitionType.POSSIBLE).evaluate(mts)) {
            throw new RuntimeException("non deterministic mts control is not implemented yet.");
        }
        MTS<Pair<Long, String>, String> envStar = ControllerUtils.generateAllPlantModel(mts, goal.getControllableActions());

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(envStar);

        MTS<Long, String> env = ControllerUtils.embedFluents(plant, goal, new EmptyLTSOuput());

        output.outln("Checking whether all implementations are controllable.");
        MTS<StrategyState<Long, Integer>, String> synthesised = new ControllerSynthesisFacade<Long, String, Integer>()
                .synthesiseController(env, goal);

        if (synthesised != null) {
            output.outln("All implementations can be controlled");
            return new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>()
                    .transform(synthesised);
        }
        else
            return null;
    }

    @Override
    public MTS<Long, String> solveNoneProblem(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output) {
        //Tuve que cambiar la manera de agregar acciones nuevas porque aca no tengo el mts original
        //La idea es que ahora todas las que representen conjuntos de acciones que se implementan sean controlables

        if (new IsDeterministicMTSPredicate<Long, String>(MTS.TransitionType.POSSIBLE).evaluate(mts)) {
            throw new RuntimeException("non deterministic mts control is not implemented yet.");
        }

        MTS<Pair<Long, String>, String> envStar = ControllerUtils.generateNonePlantModel(mts, goal.getControllableActions());

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(envStar);

        MTS<Long, String> env = ControllerUtils.embedFluents(plant, goal, new EmptyLTSOuput());

        //Las acciones [] pasan a ser controlables
        Set<String> newActions = new HashSet<String>();
        for (String action : env.getActions()) {
            if (!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        output.outln("Checking whether no implementation is controllable.");
        GRControllerGoal<String> newGoal = goal.copy();
        newGoal.addAllControllableActions(newActions);
        MTS<StrategyState<Long, Integer>, String> synthesised = new ControllerSynthesisFacade<Long, String, Integer>().synthesiseController(mts, newGoal);

        if (synthesised == null) {
            output.outln("No implementation can be controlled");
            return null;
        } else {
            output.outln("Some implementations can be controlled and some cannot.");
            return new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>()
                    .transform(synthesised);
        }
    }
}
