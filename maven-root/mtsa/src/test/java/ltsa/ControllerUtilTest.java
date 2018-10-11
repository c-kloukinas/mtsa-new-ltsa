package ltsa;

import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.facade.MTSAFacade;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.WeakSimulationSemantics;
import ltsa.control.util.ControllerUtils;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.ui.StandardOutput;
import org.junit.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ControllerUtilTest {

    @Test
    public void testCaseNoneSomeUncontrollableRequired() {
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
        mts.addPossible(0L, "u2", 3L);
        mts.addPossible(0L, "c1", 4L);

        Set<String> controllableActions = new HashSet<>();
        controllableActions.add("c1");
        controllableActions.add("c2");


        MTS<Pair<Long, String>, String> result = ControllerUtils.generateNonePlantModel(mts, controllableActions);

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
        this.assertBisimilar(result, expected);
    }

    @Test
    public void testCaseNoneNoUncontrollableRequired() {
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
        mts.addPossible(0L, "c1", 3L);
        mts.addPossible(0L, "c2", 4L);


        MTS<Pair<Long, String>, String> result = ControllerUtils.generateNonePlantModel(mts, controllable);

        Pair<Long, String> null0 = Pair.create(0L, null);
        Pair<Long, String> null1 = Pair.create(1L, null);
        Pair<Long, String> null2 = Pair.create(2L, null);
        Pair<Long, String> null3 = Pair.create(3L, null);
        Pair<Long, String> null4 = Pair.create(4L, null);
        Pair<Long, String> null5 = Pair.create(5L, null);

        MTS<Pair<Long, String>, String> expected = new MTSImpl(null0);

        expected.addState(null1);
        expected.addState(null2);
        expected.addState(null3);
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
        expected.addRequired(sc1c2, "c1", null3);
        expected.addRequired(sc1c2, "c2", null4);
        expected.addRequired(su1, "u1", null2);
        expected.addRequired(su2, "u2", null5);
        this.assertBisimilar(result, expected);
    }

    @Test
    public void caseNoneSomeControllableRequired() {
        Set<String> controllable = new HashSet<>();
        controllable.add("c2");
        controllable.add("c1");

        Set<String> uncontrollable = new HashSet<>();
        uncontrollable.add("u1");

        MTS<Long, String> mts = new MTSImpl<>(0L);
        mts.addState(1L);
        mts.addState(2L);
        mts.addState(3L);
        mts.addActions(controllable);
        mts.addActions(uncontrollable);
        mts.addRequired(0L, "c1", 1L);
        mts.addPossible(0L, "u1", 2L);
        mts.addPossible(0L, "c2", 3L);


        MTS<Pair<Long, String>, String> result = ControllerUtils.generateNonePlantModel(mts, controllable);

        //Expected
        Pair<Long, String> s0null = Pair.create(0L, null);
        Pair<Long, String> s1null = Pair.create(1L, null);
        Pair<Long, String> s2null = Pair.create(2L, null);
        Pair<Long, String> s3null = Pair.create(3L, null);

        MTS<Pair<Long, String>, String> expected = new MTSImpl(s0null);

        Set<String> newActions = new HashSet<>();
        String lc1c2 = "[c1, c2]";
        String lu1 = "[u1]";
        newActions.add(lu1);
        newActions.add(lc1c2);
        expected.addActions(newActions);

        expected.addState(s0null);
        expected.addState(s1null);
        expected.addState(s2null);
        expected.addState(s3null);
        expected.addActions(controllable);
        expected.addActions(uncontrollable);

        expected.addAction(lc1c2);
        Pair<Long, String> sc1 = Pair.create(0L, lc1c2);
        expected.addState(sc1);
        expected.addRequired(s0null, lc1c2, sc1);

        expected.addAction(lu1);
        Pair<Long, String> su1 = Pair.create(0L, lu1);
        expected.addState(su1);
        expected.addRequired(s0null, lu1, su1);

        expected.addRequired(sc1, "c1", s1null);
        expected.addRequired(su1, "u1", s2null);
        expected.addRequired(sc1, "c2", s3null);

        this.assertBisimilar(result, expected);
    }

   @Test
    public void caseNoneNoRequired() {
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
        mts.addActions(controllable);
        mts.addActions(uncontrollable);
        mts.addPossible(0L, "c1", 1L);
        mts.addPossible(0L, "c2", 2L);
        mts.addPossible(0L, "u1", 3L);
        mts.addPossible(0L, "u2", 4L);


        MTS<Pair<Long, String>, String> result = ControllerUtils.generateNonePlantModel(mts, controllable);

        //Expected
       Pair<Long, String> s0null = Pair.create(0L, null);
       Pair<Long, String> s1null = Pair.create(1L, null);
       Pair<Long, String> s2null = Pair.create(2L, null);
       Pair<Long, String> s3null = Pair.create(3L, null);
       Pair<Long, String> s4null = Pair.create(4L, null);

       MTS<Pair<Long, String>, String> expected = new MTSImpl(s0null);

        Set<String> newActions = new HashSet<>();
        String lc1c2 = "[c1, c2]";
        String lu1 = "[u1]";
        String lu2 = "[u2]";

        newActions.add(lc1c2);
        newActions.add(lu2);
        newActions.add(lu1);
        expected.addActions(newActions);

        expected.addState(s1null);
        expected.addState(s2null);
        expected.addState(s3null);
        expected.addState(s4null);
        expected.addActions(controllable);
        expected.addActions(uncontrollable);

        expected.addAction(lc1c2);
        Pair<Long, String> sc1c2 = Pair.create(0L, lc1c2);
        expected.addState(sc1c2);
        expected.addRequired(s0null, lc1c2, sc1c2);

        expected.addAction(lu2);
        Pair<Long, String> su2 = Pair.create(0L, lu2);
        expected.addState(su2);
        expected.addRequired(s0null, lu2, su2);

        expected.addAction(lu1);
        Pair<Long, String> su1 = Pair.create(0L, lu1);
        expected.addState(su1);
        expected.addRequired(s0null, lu1, su1);

        expected.addRequired(sc1c2, "c1", s1null);
        expected.addRequired(sc1c2, "c2", s2null);
        expected.addRequired(su1, "u1", s3null);
        expected.addRequired(su2, "u2", s4null);

        this.assertBisimilar(result, expected);
    }

    @Test
    public void testCaseAllNoRequiredTransition() {
        MTS<Long, String> mts = new MTSImpl<>(0L);
        mts.addState(1L);
        mts.addState(2L);
        mts.addState(3L);
        mts.addState(4L);
        mts.addState(5L);
        mts.addAction("u1");
        mts.addAction("c1");
        mts.addAction("u2");
        mts.addAction("c2");
        mts.addPossible(0L, "c1", 1L);
        mts.addPossible(0L, "u2", 2L);
        mts.addPossible(0L, "u1", 3L);
        mts.addPossible(0L, "u2", 4L);
        mts.addPossible(0L, "c1", 5L);

        Set<String> controllableActions = new HashSet<>();
        controllableActions.add("c1");
        controllableActions.add("c2");

        MTS<Pair<Long, String>, String> result = ControllerUtils.generateAllPlantModel(mts, controllableActions);

        Pair<Long, String> s0null = Pair.create(0L, null);
        MTS<Pair<Long, String>, String> expected = new MTSImpl<>(s0null);
        expected.addActions(mts.getActions());

        this.assertBisimilar(result, expected);
    }

    @Test
    public void testCaseAllSingleControllableRequired() {
        MTS<Long, String> mts = new MTSImpl<>(0L);
        mts.addState(1L);
        mts.addState(2L);
        mts.addState(3L);
        mts.addState(4L);
        mts.addAction("u1");
        mts.addAction("u2");
        mts.addAction("c");
        mts.addRequired(0L, "c", 1L);
        mts.addPossible(0L, "u1", 2L);
        mts.addPossible(0L, "c", 3L);
        mts.addPossible(0L, "u2", 4L);

        Set<String> controllableActions = new HashSet<>();
        controllableActions.add("c");

        MTS<Pair<Long, String>, String> result = ControllerUtils.generateAllPlantModel(mts, controllableActions);

        Pair<Long, String> s0null = Pair.create(0L, null);

        MTS<Pair<Long, String>, String> expected = new MTSImpl<>(s0null);

        Pair<Long, String> s1null = Pair.create(1L, null);
        Pair<Long, String> s2null = Pair.create(2L, null);
        Pair<Long, String> s3null = Pair.create(3L, null);
        Pair<Long, String> s4null = Pair.create(4L, null);
        expected.addState(s1null);
        expected.addState(s2null);
        expected.addState(s3null);
        expected.addState(s4null);
        expected.addAction("u1");
        expected.addAction("u2");
        expected.addAction("c");
        String lu1u2 = "[u1, u2]";
        String lc = "[c]";
        expected.addAction(lu1u2);
        expected.addAction(lc);

        Pair<Long, String> s0u1u2 = Pair.create(0L, lu1u2);
        Pair<Long, String> s0c = Pair.create(0L, lc);
        expected.addState(s0u1u2);
        expected.addState(s0c);
        expected.addRequired(s0null, lu1u2, s0u1u2);
        expected.addRequired(s0null, lc, s0c);

        expected.addRequired(s0u1u2, "u1", s2null);
        expected.addRequired(s0u1u2, "u2", s4null);

        expected.addRequired(s0c, "c", s1null);
        expected.addRequired(s0c, "c", s3null);

        this.assertBisimilar(result, expected);
    }

    @Test
    public void testCaseAllSingleUncontrollableRequired() {

        MTS<Long, String> mts = new MTSImpl<>(0L);
        mts.addState(1L);
        mts.addState(2L);
        mts.addState(3L);
        mts.addState(4L);
        mts.addAction("u1");
        mts.addAction("u2");
        mts.addAction("c");
        mts.addRequired(0L, "u1", 1L);
        mts.addPossible(0L, "u1", 2L);
        mts.addPossible(0L, "u2", 3L);
        mts.addPossible(0L, "c", 4L);

        Set<String> controllableActions = new HashSet<>();
        controllableActions.add("c");

        MTS<Pair<Long, String>, String> result = ControllerUtils.generateAllPlantModel(mts, controllableActions);
        System.out.println(result);

        Pair<Long, String> s0null = Pair.create(0L, null);

        MTS<Pair<Long, String>, String> expected = new MTSImpl<Pair<Long, String>, String>(s0null);

        Pair<Long, String> s1null = Pair.create(1L, null);
        Pair<Long, String> s2null = Pair.create(2L, null);
        Pair<Long, String> s3null = Pair.create(3L, null);
        expected.addState(s1null);
        expected.addState(s2null);
        expected.addState(s3null);
        expected.addAction("u1");
        expected.addAction("u2");
        expected.addAction("c");
        String lu1u2 = "[u1, u2]";
        expected.addAction(lu1u2);

        Pair<Long, String> s0u1u2 = Pair.create(0L, lu1u2);
        expected.addState(s0u1u2);
        expected.addRequired(s0null, lu1u2, s0u1u2);

        expected.addRequired(s0u1u2, "u1", s1null);
        expected.addRequired(s0u1u2, "u1", s2null);
        expected.addRequired(s0u1u2, "u2", s3null);

        this.assertBisimilar(result, expected);
    }

    @Test
    public void testLoopAll()
    {
        MTS<Long, String> mts = new MTSImpl<>(0L);
        mts.addAction("u");
        mts.addPossible(0L, "u", 0L);

        Set<String> controllableActions = new HashSet<>();

        MTS<Pair<Long, String>, String> result = ControllerUtils.generateAllPlantModel(mts, controllableActions);

        Pair<Long, String> s0null = Pair.create(0L, null);
        MTS<Pair<Long, String>, String> expected = new MTSImpl<>(s0null);

        expected.addAction("u");

        this.assertBisimilar(result, expected);

    }

    @Test
    public void testLoopNone()
    {
        MTS<Long, String> mts = new MTSImpl<>(0L);
        mts.addAction("u");
        mts.addPossible(0L, "u", 0L);

        Set<String> controllableActions = new HashSet<>();

        MTS<Pair<Long, String>, String> result = ControllerUtils.generateNonePlantModel(mts, controllableActions);

        Pair<Long, String> s0null = Pair.create(0L, null);
        MTS<Pair<Long, String>, String> expected = new MTSImpl<>(s0null);

        expected.addAction("u");


        String lu = "[u]";
        expected.addAction(lu);

        Pair<Long, String> s0u = Pair.create(0L, lu);
        expected.addState(s0u);
        expected.addRequired(s0null, lu, s0u);

        expected.addRequired(s0u, "u", s0null);

        this.assertBisimilar(result, expected);

    }

    @Test
    public void testLongerLoop()
    {
        MTS<Long, String> mts = new MTSImpl<>(0L);
        mts.addAction("u");
        mts.addAction("c1");
        mts.addAction("c2");
        mts.addState(1L);
        mts.addState(2L);
        mts.addRequired(0L, "u", 1L);
        mts.addRequired(1L, "c1", 2L);
        mts.addRequired(2L, "c2", 0L);

        Set<String> controllableActions = new HashSet<>();
        controllableActions.add("c1");
        controllableActions.add("c2");

        MTS<Pair<Long, String>, String> resultNone = ControllerUtils.generateNonePlantModel(mts, controllableActions);
        MTS<Pair<Long, String>, String> resultAll = ControllerUtils.generateAllPlantModel(mts, controllableActions);

        String lu = "[u]";
        String lc1 = "[c1]";
        String lc2 = "[c2]";

        Pair<Long, String> s0null = Pair.create(0L, null);
        MTS<Pair<Long, String>, String> expected = new MTSImpl<>(s0null);

        expected.addAction("u");
        expected.addAction("c1");
        expected.addAction("c2");
        expected.addAction(lu);
        expected.addAction(lc1);
        expected.addAction(lc2);

        Pair<Long, String> s1null = Pair.create(1L, null);
        Pair<Long, String> s2null = Pair.create(2L, null);
        Pair<Long, String> s0u = Pair.create(0L, lu);
        Pair<Long, String> s1c1 = Pair.create(1L, lc1);
        Pair<Long, String> s2c2 = Pair.create(2L, lc2);
        expected.addState(s1null);
        expected.addState(s2null);
        expected.addState(s0u);
        expected.addState(s1c1);
        expected.addState(s2c2);


        expected.addRequired(s0null, lu, s0u);
        expected.addRequired(s0u, "u", s1null);
        expected.addRequired(s1null, lc1, s1c1);
        expected.addRequired(s1c1, "c1", s2null);
        expected.addRequired(s2null, lc2, s2c2);
        expected.addRequired(s2c2, "c2", s0null);

        this.assertBisimilar(resultNone, expected);
        this.assertBisimilar(resultAll, expected);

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
}
