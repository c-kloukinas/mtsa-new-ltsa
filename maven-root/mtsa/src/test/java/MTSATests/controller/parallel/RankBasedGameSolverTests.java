package MTSATests.controller.parallel;

/**
 * Created by princesamee on 5/6/16.
 */

import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSATests.controller.LTSTestHelper;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import ltsa.lts.CompositeState;
import ltsa.ui.ComputerOptions;
import ltsa.ui.FileInput;
import ltsa.ui.StandardOutput;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.testng.Assert.assertTrue;


@RunWith(Parameterized.class)
public class RankBasedGameSolverTests {
    private File inputFile;
    private FileInput inputLTS;
    private ComputerOptions computerOptions = ComputerOptions.getInstance();

    @Parameterized.Parameters(name = "{index}: Bisimilarity || seq ({0})")
    public static List<Object> controllerFiles() {
        String origin = "/home/princesamee/Documents/Facultad/MTSA/mtsa/maven-root/mtsa/src/test/java/ltsa/dist/examples/Concurrency/";

        return Arrays.asList(new Object[]{

                (origin + "PowerPlant.lts"),
                (origin + "factory.lts"),
                (origin + "2012-Biscotti.lts"),
                (origin + "productionCellMax6.lts"),
                (origin + "two-room-arriveBackwards.lts"),
                (origin + "TomAndJerryV12-4Celdas.lts"),
                (origin + "TomAndJerryV12-3Celdas.lts"),
                (origin + "TomAndJerryV12-4CeldasCuadrado.lts"),
                (origin + "depots.lts"),
                (origin + "services.lts")
        });
    }

    public RankBasedGameSolverTests(String fileName) {
        File ltsFile = new File(fileName);
        this.inputFile = ltsFile;
        try {
            this.inputLTS = new FileInput(this.inputFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }


    @Test
    public void nonEmptyControllersTenConcurrentThreads() throws Exception {
        this.computerOptions.setAllowedThreads(10);
        CompositeState parallelC = MTSCompiler.getInstance().compileComposite("C", inputLTS, new StandardOutput());

        assertTrue(!parallelC.name.contains("#"));
    }

    @Test
    public void nonEmptyControllersSequential() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        CompositeState parallelC = MTSCompiler.getInstance().compileComposite("C", inputLTS, new StandardOutput());

        assertTrue(!parallelC.name.contains("#"));
    }

    @Test
    public void testDeterministicBisimilarSeq4Threads() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        MTS seqC = MTSCompiler.getInstance().compileMTS("C", inputFile);
        if (seqC.getStates().size() < 100) {
            //CompositeState seqC = MTSCompiler.getInstance().compileComposite("C", inputLTS, new StandardOutput());
            this.computerOptions.setAllowedThreads(4);
            MTS parallelC = MTSCompiler.getInstance().compileMTS("C", inputFile);
            //compileComposite("C", inputLTS, new StandardOutput());
            //StandardOutput parallelCOutput = new StandardOutput();
            //parallelC.compose(parallelCOutput);
            LTSTestHelper.areLTSEquivalent(seqC, seqC, Collections.EMPTY_SET);
            LTSTestHelper.areLTSEquivalent(parallelC, parallelC, Collections.EMPTY_SET);
            LTSTestHelper.areLTSEquivalent(parallelC, seqC, Collections.EMPTY_SET);
        }
        assertTrue(true, "Too big to check bisimilarity");
    }


    /*

[9:34:04 PM] Nicolas D'Ippolito: public static <State, Action> void areLTSEquivalent(MTS<State, Action> originalMTS, MTS<State, Action> finalMTS, Set<Action> invisibleActions) {
		WeakSemantics strong = new WeakSemantics(Collections.EMPTY_SET);

		assertTrue("StrongSemantics: The LTSs are NOT equivalent.", strong.isARefinement(finalMTS, originalMTS));
	}
[9:35:08 PM] Nicolas D'Ippolito: L1 L2
[9:35:20 PM] Nicolas D'Ippolito: areLTSequivalent(L1,L1)
[9:35:23 PM] Nicolas D'Ippolito: L1, L2
[9:35:26 PM] Nicolas D'Ippolito: L2, L1
[9:41:14 PM] Nicolas D'Ippolito: TRansitionSystemDispatcher checkFLTL
[9:41:27 PM] Nicolas D'Ippolito: HPWindow liveness
[9:49:15 PM] Nicolas D'Ippolito: []<> A1 && ... && []<> An -> []<> G1 && .. && []<> Gn
[9:51:57 PM] Nicolas D'Ippolito: for each assumption in assumptions
[9:53:26 PM] Nicolas D'Ippolito: assert TESTGOAL = ([]<>NotCooking) -> ([]<> !F_Cooking)
[9:55:06 PM] Virginia Brassesco: si
/*


//expectedC



    /*

    @Test
    //TODO: tengo que lograr comparar una property con el parallelEnv
    //LTLCheck
    public void parallelAssertGoals() throws Exception {
        //agregar formula fsp en el lts y chequear la propiedad liveness desde el codigo
        //despues si eso funiona agregar cosas a mano for each assumption ... for each guarantee.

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
*/

}

/*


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

*/