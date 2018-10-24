package MTSExploration;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.WeakSimulationSemantics;
import MTSTools.ac.ic.doc.mtstools.utils.GenericMTSToLongStringMTSConverter;
import ltsa.control.util.ControllerUtils;

import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.ui.StandardOutput;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MTSControlProblemForExplorationTest {

    //TODO: more tests
    @Test public void currentStateNoneSomeUncontrollableRequired()
    {
        Set<String> controllable = new HashSet<>();
        controllable.add("c1");
        controllable.add("c2");
        Set<String> uncontrollable = new HashSet<>();
        uncontrollable.add("u1");
        uncontrollable.add("u2");

        MTS<Long, String> mts = new MTSImpl<>(0L);
        mts.addState(1L);
        mts.addState(2L);
        mts.addState(3L);
        mts.addState(4L);
        mts.addState(5L);
        mts.addActions(controllable);
        mts.addActions(uncontrollable);
        mts.addRequired(0L, "u1", 1L);
        mts.addRequired(0L, "u2", 2L);
        mts.addRequired(0L, "c2", 5L);
        mts.addPossible(0L, "c1", 4L);

        Set<String> controllableActions = new HashSet<>();
        controllableActions.add("c1");
        controllableActions.add("c2");


        MTS<Pair<Long, String>, String> result = ControllerUtils.generateNonePlantModel(mts, controllableActions);

        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(result);
        Pair<Long, String> null0 = Pair.create(0L, null);
        Pair<Long, String> null1 = Pair.create(1L, null);
        Pair<Long, String> null2 = Pair.create(2L, null);

        MTS<Pair<Long, String>, String> expected = new MTSImpl(null0);

        expected.addState(null1);
        expected.addState(null2);
        expected.addActions(controllable);
        expected.addActions(uncontrollable);
        String lu1u2 = uncontrollable.toString();

        expected.addAction(lu1u2);

        Pair<Long, String> su1u2 = Pair.create(0L, lu1u2);
        expected.addState(su1u2);
        expected.addRequired(null0, lu1u2, su1u2);

        expected.addRequired(su1u2, "u1", null1);
        expected.addRequired(su1u2, "u2", null2);

        MTS<Long, String> expectedPlant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(expected);

        Set<Long> expectedCurrentStates = this.getCurrentState(expectedPlant, "u1", lu1u2);

        ArrayList<String> trace = new ArrayList<>();
        trace.add("u1");

        this.assertBisimilar(result, expected);
        this.assertBisimilar2(plant, expectedPlant);
        Long currentState = MTSControlProblemForExploration.getCurrentStateInPlant(plant, trace, plant.getInitialState());
        Set<Long> currentStates = new HashSet<>();
        currentStates.add(currentState);
        assertEquals(currentStates, expectedCurrentStates);
    }

    @Test
    public void currentStateNoneNoUncontrollableRequired() {
        Set<String> controllable = new HashSet<>();
        controllable.add("c2");
        controllable.add("c1");

        Set<String> uncontrollable = new HashSet<>();
        uncontrollable.add("u1");
        uncontrollable.add("u2");

        MTS<Long, String> mts = new MTSImpl<>(0L);
        mts.addState(1L);
        mts.addState(2L);
        mts.addState(3L);
        mts.addState(4L);
        mts.addState(5L);
        mts.addActions(controllable);
        mts.addActions(uncontrollable);
        mts.addRequired(0L, "c1", 1L);
        mts.addPossible(0L, "u1", 2L);
        mts.addPossible(0L, "u2", 5L);
        mts.addPossible(0L, "c2", 4L);


        MTS<Pair<Long, String>, String> result = ControllerUtils.generateNonePlantModel(mts, controllable);
        MTS<Long, String> plant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(result);


        Pair<Long, String> null0 = Pair.create(0L, null);
        Pair<Long, String> null1 = Pair.create(1L, null);
        Pair<Long, String> null2 = Pair.create(2L, null);
        Pair<Long, String> null4 = Pair.create(4L, null);
        Pair<Long, String> null5 = Pair.create(5L, null);

        MTS<Pair<Long, String>, String> expected = new MTSImpl(null0);

        expected.addState(null1);
        expected.addState(null2);
        expected.addState(null4);
        expected.addState(null5);
        expected.addActions(controllable);
        expected.addActions(uncontrollable);

        String lc1c2 = controllable.toString();

        expected.addAction(lc1c2);
        Pair<Long, String> sc1c2 = Pair.create(0L, lc1c2);
        expected.addState(sc1c2);
        expected.addRequired(null0, lc1c2, sc1c2);


        String lu1 = "[u1]";

        expected.addAction(lu1);
        Pair<Long, String> su1 = Pair.create(0L, lu1);
        expected.addState(su1);
        expected.addRequired(null0, lu1, su1);

        String lu2 = "[u2]";

        expected.addAction(lu2);
        Pair<Long, String> su2 = Pair.create(0L, lu2);
        expected.addState(su2);
        expected.addRequired(null0, lu2, su2);

        expected.addRequired(sc1c2, "c1", null1);
        expected.addRequired(sc1c2, "c2", null4);
        expected.addRequired(su1, "u1", null2);
        expected.addRequired(su2, "u2", null5);

        MTS<Long, String> expectedPlant = new GenericMTSToLongStringMTSConverter<Pair<Long, String>, String>().transform(expected);
        Set<Long> expectedCurrentStates = this.getCurrentState(expectedPlant, "c1", lc1c2);

        ArrayList<String> trace = new ArrayList<>();
        trace.add("c1");
        this.assertBisimilar(expected, result);
        this.assertBisimilar2(expectedPlant, plant);
        Long currentState = MTSControlProblemForExploration.getCurrentStateInPlant(plant, trace, plant.getInitialState());
        Set<Long> currentStates = new HashSet<>();
        currentStates.add(currentState);
        assertEquals(currentStates, expectedCurrentStates);
    }



    private Set<Long> getCurrentState(MTS<Long, String> expectedPlant, String action, String bracketAction)
    {
        BinaryRelation<String, Long> bracketTransitions = expectedPlant.getTransitions(expectedPlant.getInitialState(), MTS.TransitionType.REQUIRED);
        Set<Long> states = bracketTransitions.getImage(bracketAction);
        Set<Long> expectedCurrentStates = new HashSet<>();
        for(Long state : states) {
            BinaryRelation<String, Long> implementingTransitions = expectedPlant.getTransitions(state, MTS.TransitionType.REQUIRED);
            expectedCurrentStates.addAll(implementingTransitions.getImage(action));
        }
        return expectedCurrentStates;
    }

    private void assertBisimilar(MTS<Pair<Long, String>, String> result, MTS<Pair<Long, String>, String> expected) {
        WeakSimulationSemantics weakSimulationSemantics = new WeakSimulationSemantics(
                Collections.emptySet());

        assertEquals(expected.getStates(), result.getStates());
        assertEquals(expected.getActions(), result.getActions());

        // Check LTS simulation through MTS refinement.
        boolean oneWay = TransitionSystemDispatcher.isRefinement(
                result, " result ",
                expected, " expected ",
                weakSimulationSemantics,
                new StandardOutput());
        boolean theOtherWay = TransitionSystemDispatcher.isRefinement(
                expected, " expected ",
                result, " result ",
                weakSimulationSemantics,
                new StandardOutput());

        assertTrue(oneWay && theOtherWay);
    }

    private void assertBisimilar2(MTS<Long, String> result, MTS<Long, String> expected) {
        WeakSimulationSemantics weakSimulationSemantics = new WeakSimulationSemantics(
                Collections.emptySet());

        assertEquals(expected.getStates(), result.getStates());
        assertEquals(expected.getActions(), result.getActions());

        // Check LTS simulation through MTS refinement.
        boolean oneWay = TransitionSystemDispatcher.isRefinement(
                result, " result ",
                expected, " expected ",
                weakSimulationSemantics,
                new StandardOutput());
        boolean theOtherWay = TransitionSystemDispatcher.isRefinement(
                expected, " expected ",
                result, " result ",
                weakSimulationSemantics,
                new StandardOutput());

        assertTrue(oneWay && theOtherWay);
    }
}
