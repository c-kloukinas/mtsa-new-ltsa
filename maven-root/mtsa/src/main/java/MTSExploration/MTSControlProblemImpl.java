package MTSExploration;

import MTSSynthesis.controller.ControllerSynthesisFacade;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.EmptyLTSOuput;

import java.util.HashSet;
import java.util.Set;

public class MTSControlProblemImpl implements MTSControlProblem{
    //Cambie envStar.getActions por plant.getActions, nunca vi que tuvieran distinto alfabeto
    @Override
    public LTS<Long, String> solve(MTS<Long, String> mts, GRControllerGoal<String> goal)
    {
        MTS<Long, String> plant = getPlant(mts, goal);

        // Is it true that for all implementations of mts there exists an LTS controller?
        //output.outln("Checking whether all implementations are controllable.");

        LTS<Long, String> allController = this.solveAllProblem(plant, goal);


        if (allController != null) {
            return allController;
        }

        LTS<Long, String> noneController = this.solveNoneProblem(plant, goal);

        if (noneController != null){
            return noneController;
        }
        else
            return null;
    }

    @Override
    public MTS<Long, String> getPlant(MTS<Long, String> mts, GRControllerGoal<String> goal) {
        MTS<Pair<Long, Set<String>>, String> envStar = ControllerUtils.generateStarredEnvModel(mts);

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, Set<String>>, String>()
                .transform(envStar);

        return ControllerUtils.embedFluents(plant, goal, new EmptyLTSOuput());
    }

    @Override
    public LTS<Long, String> solveAllProblem(MTS<Long, String> mts, GRControllerGoal<String> goal) {
        //asumo que mts es plant

        MTS<StrategyState<Long, Integer>, String> synthesised = new ControllerSynthesisFacade<Long, String, Integer>()
                .synthesiseController(mts, goal);

        if (synthesised != null) {
            MTS<Long, String> plainController = new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>()
                    .transform(synthesised);
            return (LTS<Long, String>) plainController;
        }
        else
            return null;
    }

    @Override
    public LTS<Long, String> solveNoneProblem(MTS<Long, String> mts, GRControllerGoal<String> goal) {
        //asumo que mts es plant

        Set<String> newActions = new HashSet<String>();
        for (String action : mts.getActions()) {
            if (!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);
        MTS<StrategyState<Long, Integer>, String> synthesised = new ControllerSynthesisFacade<Long, String, Integer>().synthesiseController(mts, goal);

        if (synthesised == null) {
            //output.outln("No implementation can be controlled");
            return null;
        } else {
            MTS<Long, String> plainController = new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>()
                    .transform(synthesised);
            return (LTS<Long, String>) plainController;
        }
    }
}
