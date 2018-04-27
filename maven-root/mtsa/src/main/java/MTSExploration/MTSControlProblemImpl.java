package MTSExploration;

import MTSSynthesis.controller.ControllerSynthesisFacade;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;
import ltsa.lts.EmptyLTSOuput;

import java.util.HashSet;
import java.util.Set;

public class MTSControlProblemImpl implements MTSControlProblem{

    @Override
    public LTS<Long, String> solve(MTS<Long, String> mts, GRControllerGoal<String> goal)
    {
        MTS<Pair<Long, Set<String>>, String> envStar = ControllerUtils.generateStarredEnvModel(mts);

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, Set<String>>, String>()
                .transform(envStar);

        plant = ControllerUtils.embedFluents(plant, goal, new EmptyLTSOuput());

        // Is it true that for all implementations of mts there exists an LTS controller?
        //output.outln("Checking whether all implementations are controllable.");
        MTS<StrategyState<Long, Integer>, String> synthesised = new ControllerSynthesisFacade<Long, String, Integer>()
                .synthesiseController(plant, goal);

        if (synthesised != null) {
            MTS<Long, String> plainController = new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>()
                    .transform(synthesised);
            //output.outln("All implementations can be controlled");
            //TODO: me gustaria que directamente plainController fuera un LTS
            //TODO: usar synthesiseController que devuelve LTS?
            return (LTS<Long, String>) plainController;
        }

        // Is it true that there is no implementation of mts for which there exists an LTS controller?
        //output.outln("Checking whether no implementation is controllable.");
        Set<String> newActions = new HashSet<String>();
        for (String action : envStar.getActions()) {
            if (!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);
        synthesised = new ControllerSynthesisFacade<Long, String, Integer>().synthesiseController(plant, goal);

        if (synthesised == null) {
            //output.outln("No implementation can be controlled");
            return null;
        } else {
            //output.outln("Some implementations can be controlled and some cannot.");
            MTS<Long, String> plainController = new GenericMTSToLongStringMTSConverter<StrategyState<Long, Integer>, String>().transform(synthesised);
            return (LTS<Long, String>) plainController;
        }
    }
}
