package MTSATests.controller.parallel;

/**
 * Created by princesamee on 5/6/16.
 */

import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSSimulationSemantics;
import MTSTools.ac.ic.doc.mtstools.model.predicates.IsDeterministicMTSPredicate;
import ltsa.ui.ComputerOptions;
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
    private ComputerOptions computerOptions = ComputerOptions.getInstance();

    @Parameterized.Parameters(name = "{index}: Bisimilarity || seq ({0})")
    public static List<Object> controllerFiles() {
        String origin = "/home/princesamee/Documents/Facultad/MTSA/mtsa/maven-root/mtsa/src/test/java/ltsa/dist/examples/Concurrency/";

        return Arrays.asList(new Object[]{
                new File(origin + "depots.lts"),
                new File(origin + "factory.lts"),
                new File(origin + "services.lts"),
                new File(origin + "2012-Biscotti.lts"),
                new File(origin + "productionCell.lts"),
                new File(origin + "two-room-arriveBackwards.lts"),
                new File(origin + "TomAndJerryV12-4Celdas.lts"),
                new File(origin + "TomAndJerryV12-3Celdas.lts"),
                new File(origin + "TomAndJerryV12-4CeldasCuadrado.lts")
        });
    }

    public RankBasedGameSolverTests(File inputLTS) {
        this.inputLTS = inputLTS;
    }


    @Test
    public void nonEmptyControllersTwoConcurrentThreads() throws Exception {
        this.computerOptions.setAllowedThreads(2);
        MTS<Long, String> parallelEnv = MTSCompiler.getInstance().compileMTS("C", inputLTS);
        assertFalse((parallelEnv.getStates()).isEmpty());
    }

    @Test
    public void nonEmptyControllersSequential() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        MTS<Long, String> parallelEnv = MTSCompiler.getInstance().compileMTS("C", inputLTS);
        assertFalse((parallelEnv.getStates()).isEmpty());
    }


    @Test
    public void testDeterministicBisimilarSeq4Threads() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        MTS<Long, String> seqEnv = MTSCompiler.getInstance().compileMTS("C", inputLTS);
        this.computerOptions.setAllowedThreads(4);
        MTS<Long, String> parallelEnv = MTSCompiler.getInstance().compileMTS("C", inputLTS);
        IsDeterministicMTSPredicate deterministic = new IsDeterministicMTSPredicate(MTS.TransitionType.REQUIRED);

        LTSSimulationSemantics simulationSemantics = new LTSSimulationSemantics();

        if (deterministic.evaluate(parallelEnv) & (!(parallelEnv.getStates()).isEmpty() || !(seqEnv.getStates()).isEmpty())) {
            assertTrue(simulationSemantics.isARefinement(parallelEnv, seqEnv) &&
                    simulationSemantics.isARefinement(seqEnv, parallelEnv));
        } else assertFalse(true);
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


//    agregar un test que chequee que si el problema es no det y tiene el keyword nonblocking no pasa por tu codigo.
}
