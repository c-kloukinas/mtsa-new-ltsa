package MTSATests.controller.parallel;

/**
 * Created by princesamee on 5/6/16.
 */

import FSP2MTS.ac.ic.doc.mtstools.test.util.MTSTestUtils;
import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSATests.controller.LTSTestHelper;
import MTSSynthesis.controller.LTSControllerSynthesiser;
import MTSSynthesis.controller.LTSControllerSynthesiserImpl;
import MTSSynthesis.controller.game.model.Assumptions;
import MTSSynthesis.controller.game.model.Guarantees;
import MTSSynthesis.controller.model.Goal;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGoal;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSSimulationSemantics;
import MTSTools.ac.ic.doc.mtstools.model.predicates.IsDeterministicMTSPredicate;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSCompiler;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.ui.ComputerOptions;
import ltsa.ui.StandardOutput;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;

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

                new File(origin + "PowerPlant.lts"),
                new File(origin + "factory.lts"),
                new File(origin + "2012-Biscotti.lts"),
                new File(origin + "productionCellMax6.lts"),
                new File(origin + "two-room-arriveBackwards.lts"),
                new File(origin + "TomAndJerryV12-4Celdas.lts"),
                new File(origin + "TomAndJerryV12-3Celdas.lts"),
                new File(origin + "TomAndJerryV12-4CeldasCuadrado.lts"),
                new File(origin + "depots.lts"),
                new File(origin + "services.lts")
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
       // IsDeterministicMTSPredicate deterministic = new IsDeterministicMTSPredicate(MTS.TransitionType.REQUIRED);

       // LTSSimulationSemantics simulationSemantics = new LTSSimulationSemantics();
        MTSTestUtils testUtils = new MTSTestUtils();
       testUtils.areEquivalent(parallelEnv,seqEnv,Collections.EMPTY_SET);
        /*if (deterministic.evaluate(parallelEnv) && (!(parallelEnv.getStates()).isEmpty() || !(seqEnv.getStates()).isEmpty())) {
            assertTrue(simulationSemantics.isARefinement(parallelEnv, seqEnv) &&
                    simulationSemantics.isARefinement(seqEnv, parallelEnv));
        } else assertFalse(true);
    */
    }


    @Test
    public void test4ThreadfasterThanSeq() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        long initSeq = System.currentTimeMillis();
        MTSCompiler.getInstance().compileMTS("C", inputLTS);
        long finalSeq = System.currentTimeMillis();
        long totalSeq = finalSeq - initSeq;

        this.computerOptions.setAllowedThreads(4);
        long init4thread = System.currentTimeMillis();
        MTSCompiler.getInstance().compileMTS("C", inputLTS);
        long final4thread = System.currentTimeMillis();
        long total4thread = final4thread - init4thread;

        assertTrue(total4thread < totalSeq);
    }

    @Test
    public void test2ThreadfasterThanSeq() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        long initSeq = System.currentTimeMillis();
        MTSCompiler.getInstance().compileMTS("C", inputLTS);
        long finalSeq = System.currentTimeMillis();
        long totalSeq = finalSeq - initSeq;

        this.computerOptions.setAllowedThreads(2);
        long init2thread = System.currentTimeMillis();
        MTSCompiler.getInstance().compileMTS("C", inputLTS);
        long final2thread = System.currentTimeMillis();
        long total2thread = final2thread - init2thread;

        assertTrue(total2thread < totalSeq);
    }

    @Test
    //TODO: tengo que lograr comparar una property con el parallelEnv
    public void parallelAssertGoals() throws Exception {

        MTS<Long, String> parallelEnv = MTSCompiler.getInstance().compileMTS("C", inputLTS);
        GRGoal goal = LTSTestHelper.getGRControllerGoalFromFile(inputLTS, "C");
        parallelEnv.getTransitions(MTS.TransitionType.REQUIRED);
       //MTS<Long, String> parallelEnv = MTSCompiler.getInstance().compileMTS("C", inputLTS);
        //LTSSimulationSemantics simulationSemantics = new LTSSimulationSemantics();
        //Set<LTS<Long, String>> ss = LTSTestHelper.getSafetyProcessesFromFile(inputLTS.toString(), "C", "TESTGOAL");

        //Set failures = goal.getFailures();
        //Assumptions assumptions = goal.getAssumptions();
        //Guarantees guarantees = goal.getGuarantees();
        //StandardOutput output = new StandardOutput();
        //String property = assumptions.toString() + " -> (" + "[] <>" + guarantees.toString() + "|| [] <>" + failures.toString() + ")";
        //CompositeState ltl_property = AssertDefinition.compile(output, property);

    }


}
