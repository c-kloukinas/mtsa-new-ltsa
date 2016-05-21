package MTSATests.controller.parallel;

/**
 * Created by princesamee on 5/6/16.
 */

import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSATests.controller.LTSLTLPropertyTest;
import MTSATests.controller.LTSTestHelper;
import MTSSynthesis.controller.game.model.Assumptions;
import MTSSynthesis.controller.game.model.Guarantee;
import MTSSynthesis.controller.game.model.Guarantees;
import MTSSynthesis.controller.model.gr.GRGoal;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSSimulationSemantics;
import MTSTools.ac.ic.doc.mtstools.model.predicates.IsDeterministicMTSPredicate;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompositeState;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.ui.StandardOutput;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import static org.testng.Assert.assertFalse;
import static org.testng.Assert.assertTrue;


@RunWith(Parameterized.class)
public class RankBasedGameSolverTests {
    private File inputLTS;

    @Parameterized.Parameters(name = "{index}: Bisimilarity || vs seq ({0})")
    public static List<Object> controllerFiles() {
        String origin = "/home/princesamee/Documents/Facultad/MTSA/mtsa/maven-root/mtsa/src/test/java/ltsa/dist/examples/Concurrency/";

        return Arrays.asList(new Object[]{
                new File(origin+"depots.lts"),
                new File(origin+"services.lts"),
                new File(origin+"2012-Biscotti.lts"),
                new File(origin+"PowerPlant.lts"),
                new File(origin+"productionCell.lts")
        });
    }

    public RankBasedGameSolverTests(File inputLTS) {
        this.inputLTS = inputLTS;
    }

//    @Test
//    public void nonEmptyControllers() throws Exception {
//        MTS<Long, String> parallelEnv = MTSCompiler.getInstance().compileMTS("PARALLEL", inputLTS);
//        assertFalse( (parallelEnv.getStates()).isEmpty());
//    }


    @Test
    public void testDeterministicBisimilar() throws Exception {

        MTS<Long, String> seqEnv = MTSCompiler.getInstance().compileMTS("SEQ", inputLTS);
        MTS<Long, String> parallelEnv = MTSCompiler.getInstance().compileMTS("PARALLEL", inputLTS);

        LTSSimulationSemantics simulationSemantics = new LTSSimulationSemantics();

        assertTrue(simulationSemantics.isARefinement(parallelEnv, seqEnv));
        assertTrue(simulationSemantics.isARefinement(seqEnv, parallelEnv));
    }

//    @Test
//    public void parallelAssertGoals() throws Exception {
//
//        GRGoal goal = LTSTestHelper.getGRControllerGoalFromFile(inputLTS, "PARALLEL");
//
//        MTS<Long, String> parallelEnv = MTSCompiler.getInstance().compileMTS("PARALLEL", inputLTS);
//        LTSSimulationSemantics simulationSemantics = new LTSSimulationSemantics();
//
//        Set<LTS<Long, String>> ss = LTSTestHelper.getSafetyProcessesFromFile(inputLTS.toString(), "PARALLEL", "TESTGOAL");
//
////        Set failures = goal.getFailures();
////        Assumptions assumptions = goal.getAssumptions();
////        Guarantees guarantees = goal.getGuarantees();
////        StandardOutput output = new StandardOutput();
////        String property = assumptions.toString() +" -> ("+ "[] <>"+ guarantees.toString() + "|| [] <>"+ failures.toString() +")";
////        CompositeState ltl_property = AssertDefinition.compile(output, property);
//        //TODO: tengo que lograr comparar una property con el parallelEnv
//    }

//    @Test
//    public void testNonDeterministic() throws Exception {
//
//        MTS<Long, String> parallelEnv = MTSCompiler.getInstance().compileMTS("PARALLEL", inputLTS);
//
//        IsDeterministicMTSPredicate deterministic = new IsDeterministicMTSPredicate(MTS.TransitionType.REQUIRED);
//        assertTrue(deterministic.evaluate(parallelEnv));
//    }


//    agregar un test que chequee que si el problema es no det y tiene el keyword nonblocking no pasa por tu codigo.
}
