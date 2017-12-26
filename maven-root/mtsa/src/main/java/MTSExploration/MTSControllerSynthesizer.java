package MTSExploration;

import MTSSynthesis.controller.ControllerSynthesisFacade;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.LTSOutput;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

public class MTSControllerSynthesizer {

    public static String synthesizeGR(MTS<Long, String> mts, GRControllerGoal<String> goal, LTSOutput output) {
        output.outln("Solving the MTS control problem.");

        MTS<Pair<Long, Set<String>>, String> envStar = ControllerUtils.generateStarredEnvModel(mts);

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, Set<String>>, String>().transform(envStar);

        plant = ControllerUtils.embedFluents(plant, goal, output);

//		Is it true that for all implementations of mts there exists an LTS controller?
        output.outln("Checking whether all implementations are controllable.");
        MTS<StrategyState<Long, Integer>, String> synthesized = new ControllerSynthesisFacade<Long, String, Integer>().synthesiseController(plant, goal);

        if(synthesized != null) {
            output.outln("All implementations can be controlled");
            return "ALL";
        }

//			Is it true that there is no implementation of mts for which there exists an LTS controller?
        output.outln("Checking whether no implementation is controllable.");
        Set<String> newActions = new HashSet<String>();
        for (String action : envStar.getActions()) {
            if(!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);
        synthesized = new ControllerSynthesisFacade<Long, String, Integer>().synthesiseController(plant, goal);
        if(synthesized == null) {
            output.outln("No implementation can be controlled");
            return "NONE";
        } else {
            output.outln("Some implementations can be controlled and some cannot.");
            return "SOME";
        }
    }

    //TODO pedir ayuda para entender el metodo getControllerAvailableActions original, para ver si tiene sentido lo que hago
    public HashSet<String> getControllerAvailableActions(MTS<Long, String> mts, GRControllerGoal<String> goal,  LTSOutput output)
    {
        MTS<Pair<Long, Set<String>>, String> envStar = ControllerUtils.generateStarredEnvModel(mts);
        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, Set<String>>, String>().transform(envStar);
        plant = ControllerUtils.embedFluents(plant, goal, output);
        Set<String> newActions = new HashSet<String>();
        for (String action : envStar.getActions()) {
            if(!mts.getActions().contains(action)) {
                newActions.add(action);
            }
        }

        goal.addAllControllableActions(newActions);
        MTS<StrategyState<Long, Integer>, String> synthesized = new ControllerSynthesisFacade<Long, String, Integer>().synthesiseController(plant, goal);
        BinaryRelation<String, StrategyState<Long, Integer>> bracketTransitions = synthesized.getTransitions(synthesized.getInitialState(), MTS.TransitionType.REQUIRED);

        HashSet<String> actions = new HashSet<>();

        Iterator<Pair<String, StrategyState<Long, Integer>>> itTransitions = bracketTransitions.iterator();
        while(itTransitions.hasNext())
        {
            Pair<String, StrategyState<Long, Integer>> pair = itTransitions.next();
            StrategyState<Long, Integer> intermediateState = pair.getSecond();
            BinaryRelation<String, StrategyState<Long, Integer>> transitions = synthesized.getTransitions(intermediateState, MTS.TransitionType.REQUIRED);
            Iterator<Pair<String, StrategyState<Long, Integer>>> iterator = transitions.iterator();
            while(iterator.hasNext())
                actions.add(iterator.next().getFirst());
        }

        return actions;
    }

}