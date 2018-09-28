package MTSExploration;

import MTSExploration.Knowledge.MTSKnowledge;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.WeakSimulationSemantics;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.ui.StandardOutput;
import org.junit.Test;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MTSKnowledgeTest {

    @Test public void cloneTest()
    {
        MTS[] knowledgeMachines = new MTS[2];

        MTS<Long, String> modelUser = new MTSImpl(0L);
        modelUser.addState(1L);
        modelUser.addAction("infoRcvd");
        modelUser.addAction("prodInfoReq");
        modelUser.addAction("prodReq");
        modelUser.addPossible(0L, "infoRcvd", 0L);
        modelUser.addPossible(0L, "prodInfoReq", 1L);
        modelUser.addPossible(0L, "prodReq", 0L);
        modelUser.addPossible(1L, "infoRcvd", 0L);
        modelUser.addPossible(1L, "prodReq", 0L);

        MTS<Long, String> modelShipper = new MTSImpl(0L);
        modelShipper.addState(1L);
        modelShipper.addState(2L);
        modelShipper.addAction("shipInfoReq");
        modelShipper.addAction("shipReq");
        modelShipper.addAction("costAndTime");
        modelShipper.addPossible(0L, "shipInfoReq", 1L);
        modelShipper.addPossible(1L, "costAndTime", 2L);
        modelShipper.addPossible(2L, "shipReq", 0L);

        knowledgeMachines[0] = modelUser;
        knowledgeMachines[1] = modelShipper;

        HashMap<String, Integer> knowledgeNames = new HashMap<>();
        knowledgeNames.put("MODEL_USER", 0);
        knowledgeNames.put("MODEL_SHIPPER", 1);

        Long[] worldInitialStates = new Long[2];
        worldInitialStates[0] = 0L;
        worldInitialStates[1] = 0L;


        MTSKnowledge knowledge = new MTSKnowledge(knowledgeMachines, knowledgeNames, worldInitialStates,  knowledgeMachines.length);

        MTS<Long, String> modelUserCopy = knowledge.copy(modelUser);
        MTS<Long, String> modelshipperCopy = knowledge.copy(modelShipper);

        assertBisimilar(modelUser, modelUserCopy);
        assertBisimilar(modelShipper, modelshipperCopy);
    }


    private void assertBisimilar(MTS<Long, String> result, MTS<Long, String> expected) {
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
