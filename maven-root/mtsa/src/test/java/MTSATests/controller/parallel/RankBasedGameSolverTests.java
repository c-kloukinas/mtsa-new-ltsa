package MTSATests.controller.parallel;

/**
 * Created by princesamee on 5/6/16.
 */

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSSimulationSemantics;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompactState;
import ltsa.lts.CompositeState;
import ltsa.lts.LTSOutput;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.ui.ComputerOptions;
import ltsa.ui.FileInput;
import ltsa.ui.StandardOutput;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Vector;

import static org.testng.Assert.assertFalse;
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
                (origin + "YesController.lts"),
                (origin + "NoController.lts"),
//                (origin + "PowerPlant.lts"),
//                (origin + "factory.lts"),
//                (origin + "2012-Biscotti.lts"),
//                (origin + "two-room-arriveBackwards.lts"),
//                (origin + "TomAndJerryV12-4Celdas.lts"),
//                (origin + "TomAndJerryV12-3Celdas.lts"),
//                (origin + "TomAndJerryV12-4CeldasCuadrado.lts"),
//                (origin + "depots.lts"),
//                (origin + "services.lts"),
//                (origin + "productionCellMax6.lts"),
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

    //[9:34:04 PM] Nicolas D'Ippolito: public static <State, Action> void areLTSEquivalent(MTS<State, Action> originalMTS, MTS<State, Action> finalMTS, Set<Action> invisibleActions) {
//		WeakSemantics strong = new WeakSemantics(Collections.EMPTY_SET);
//
//		assertTrue("StrongSemantics: The LTSs are NOT equivalent.", strong.isARefinement(finalMTS, originalMTS));
//	}
//[9:35:08 PM] Nicolas D'Ippolito: L1 L2
//[9:35:20 PM] Nicolas D'Ippolito: areLTSequivalent(L1,L1)
//[9:35:23 PM] Nicolas D'Ippolito: L1, L2
//[9:35:26 PM] Nicolas D'Ippolito: L2, L1

    @Test
    public void testBisimilarSeq4Threads() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        MTS seqC = MTSCompiler.getInstance().compileMTS("C", inputFile);
        if (seqC.getStates().size() < 1000) {
            this.computerOptions.setAllowedThreads(4);
            MTS parallelC = MTSCompiler.getInstance().compileMTS("C", inputFile);
            boolean seqseq = TransitionSystemDispatcher.isRefinement(seqC, "SeqC", seqC, "SeqC", new LTSSimulationSemantics(), new StandardOutput());
            boolean parpar = TransitionSystemDispatcher.isRefinement(parallelC, "ParallelC", parallelC, "ParallelC", new LTSSimulationSemantics(), new StandardOutput());
            boolean seqpar = TransitionSystemDispatcher.isRefinement(seqC, "SeqC", parallelC, "ParallelC", new LTSSimulationSemantics(), new StandardOutput());
            boolean parseq = TransitionSystemDispatcher.isRefinement(parallelC, "ParallelC", seqC, "SeqC", new LTSSimulationSemantics(), new StandardOutput());
//            LTSTestHelper.areLTSEquivalent(parallelC, seqC, Collections.EMPTY_SET);
//            LTSTestHelper.areLTSEquivalent(seqC, seqC, Collections.EMPTY_SET);
//            LTSTestHelper.areLTSEquivalent(parallelC, parallelC, Collections.EMPTY_SET);
            assertTrue(seqpar && seqseq && parpar && parseq);
        } else

            assertFalse(false, "Too big to check bisimilarity: " + seqC.getStates().size());
    }


    //TODO: ExpectedC... que me dejen este Goal y que sea bisimilar con lo que ya obtengo


    //TODO: tengo que lograr comparar una property con el parallelEnv
    //[9:41:14 PM] Nicolas D'Ippolito: TRansitionSystemDispatcher checkFLTL
    //[9:41:27 PM] Nicolas D'Ippolito: HPWindow liveness
    //[9:49:15 PM] Nicolas D'Ippolito: []<> A1 && ... && []<> An -> []<> G1 && .. && []<> Gn
    //[9:51:57 PM] Nicolas D'Ippolito: for each assumption in assumptions
    //[9:53:26 PM] Nicolas D'Ippolito: assert TESTGOAL = ([]<>NotCooking) -> ([]<> !F_Cooking)
    //LTLCheck

    @Test
    public void parallelAssertGoals() throws Exception {

        CompositeState compiled = MTSCompiler.getInstance().compileCompositeState("C", inputFile);
        LTSOutput output = new TestLTSOuput();

        CompositeState ltlProperty = AssertDefinition.compile(output, "TESTGOAL");
        compiled.setErrorTrace(new ArrayList<String>());

        Vector<CompactState> machines = new Vector<CompactState>();
        machines.add(compiled.getComposition());
        CompositeState cs = new CompositeState(compiled.name, machines);
        cs.checkLTL(output, ltlProperty);

        assertTrue(cs.getErrorTrace() == null || cs.getErrorTrace().isEmpty());

    }
}

/*
No tiene sentido "testear" tiempos, pueden variar los tiempos y
eso no me dice nada de la correctitud del codigo, o de la parte funcional de este.

    @Test
    public void test4ThreadfasterThanSeq() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        long initSeq = System.currentTimeMillis();
        MTSCompiler.getInstance().compileMTS("C", inputFile);
        long finalSeq = System.currentTimeMillis();
        long totalSeq = finalSeq - initSeq;

        this.computerOptions.setAllowedThreads(4);
        long init4thread = System.currentTimeMillis();
        MTSCompiler.getInstance().compileMTS("C", inputFile);
        long final4thread = System.currentTimeMillis();
        long total4thread = final4thread - init4thread;

        assertTrue(total4thread <= totalSeq, "Seq:" + totalSeq + ", 4 Thread:" + total4thread + "\n");
    }

    @Test
    public void test2ThreadfasterThanSeq() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        long initSeq = System.currentTimeMillis();
        MTSCompiler.getInstance().compileMTS("C", inputFile);
        long finalSeq = System.currentTimeMillis();
        long totalSeq = finalSeq - initSeq;

        this.computerOptions.setAllowedThreads(2);
        long init2thread = System.currentTimeMillis();
        MTSCompiler.getInstance().compileMTS("C", inputFile);
        long final2thread = System.currentTimeMillis();
        long total2thread = final2thread - init2thread;

        assertTrue(total2thread <= totalSeq, "Seq:" + totalSeq + ", 2 Thread:" + total2thread + "\n");
    }

}

*/