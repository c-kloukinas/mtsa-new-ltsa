package MTSATests.controller.parallel;

/**
 * Created by Virginia Brassesco on 5/6/16.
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
import org.junit.Assert;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import static MTSATests.controller.LTSTestHelper.getFile;
import static MTSSynthesis.controller.game.model.RankBasedGameSolver.writeLogToFile;
import static org.testng.Assert.assertTrue;
import static org.testng.Assert.fail;


@RunWith(Parameterized.class)
public class RankBasedGameSolverTests {
    private File inputFile;
    private FileInput inputLTS;
    private ComputerOptions computerOptions = ComputerOptions.getInstance();

    @Parameterized.Parameters(name = "{index}: Bisimilarity || seq ({0})")
    public static List<File> controllerFiles() throws IOException {

        File origin = getFile("/src/test/java/ltsa/dist/examples/MultiCore/");

        List allFiles = new ArrayList();
        for (File fileEntry : origin.listFiles()
                ) {
            if (fileEntry.isFile()) {
                allFiles.add(fileEntry);
            }
        }
        return allFiles;
    }

    public RankBasedGameSolverTests(File fileName) {
        try {
            this.inputFile = fileName;
            this.inputLTS = new FileInput(this.inputFile);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @Test(timeout = 1200000)
    public void testOutputTimes1Thread() throws IOException {
        this.computerOptions.setAllowedThreads(1);
        writeLogToFile(inputFile.getName() + "; ");
        MTSCompiler.getInstance().compileComposite("C", inputLTS, new StandardOutput());
        writeLogToFile("\n");
    }

    @Test(timeout = 1200000)
    public void outputTimes2Threads() throws IOException {
        this.computerOptions.setAllowedThreads(2);
        writeLogToFile(inputFile.getName() + "; ");
        MTSCompiler.getInstance().compileComposite("C", inputLTS, new StandardOutput());
        writeLogToFile("\n");
    }

    @Test(timeout = 1200000)
    public void outputTimes4Threads() throws IOException {
        this.computerOptions.setAllowedThreads(4);
        writeLogToFile(inputFile.getName() + "; ");
        MTSCompiler.getInstance().compileComposite("C", inputLTS, new StandardOutput());
        writeLogToFile("\n");
    }

    @Test(timeout = 1200000)
    public void outputTimes50Threads() throws IOException {
        this.computerOptions.setAllowedThreads(8);
        writeLogToFile(inputFile.getName() + "; ");
        MTSCompiler.getInstance().compileComposite("C", inputLTS, new StandardOutput());
        writeLogToFile("\n");
    }


    //@Test(timeout = 1200000)
    public void tenThreadsControllerRealisable() throws Exception {
        this.computerOptions.setAllowedThreads(10);
        CompositeState parallelC = MTSCompiler.getInstance().compileComposite("C", inputLTS, new StandardOutput());

        assertTrue(!parallelC.name.contains("#"));
    }

    //@Test(timeout = 1200000)
    public void sequentialControllerRealisable() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        CompositeState parallelC = MTSCompiler.getInstance().compileComposite("C", inputLTS, new StandardOutput());

        assertTrue(!parallelC.name.contains("#"));
    }

    //@Test(timeout = 1200000)
    public void bisimilarSeq4Threads() throws Exception {
        this.computerOptions.setAllowedThreads(1);
        MTS seqC = MTSCompiler.getInstance().compileMTS("C", inputFile);
        if (seqC.getStates().size() < 1000) {
            this.computerOptions.setAllowedThreads(4);
            MTS parallelC = MTSCompiler.getInstance().compileMTS("C", inputFile);
            boolean seqseq = TransitionSystemDispatcher.isRefinement(seqC, "SeqC", seqC, "SeqC", new LTSSimulationSemantics(), new StandardOutput());
            boolean parpar = TransitionSystemDispatcher.isRefinement(parallelC, "ParallelC", parallelC, "ParallelC", new LTSSimulationSemantics(), new StandardOutput());
            boolean seqpar = TransitionSystemDispatcher.isRefinement(seqC, "SeqC", parallelC, "ParallelC", new LTSSimulationSemantics(), new StandardOutput());
            boolean parseq = TransitionSystemDispatcher.isRefinement(parallelC, "ParallelC", seqC, "SeqC", new LTSSimulationSemantics(), new StandardOutput());

            assertTrue(seqpar && seqseq && parpar && parseq);
        } else {
            Assert.fail("Too big to check bisimilarity: " + seqC.getStates().size());
        }
    }


    //TODO: ExpectedC... que me dejen este Goal y que sea bisimilar con lo que ya obtengo


    //@Test(timeout = 1200000)
    public void parallelAssertTestGoals() throws Exception {
        this.computerOptions.setAllowedThreads(4);
        CompositeState compiled = MTSCompiler.getInstance().compileCompositeState("C", inputFile);
        if (compiled.name.contains("#")) {
            fail("There is no controller");
        }

        LTSOutput output = new TestLTSOuput();

        CompositeState ltlProperty = AssertDefinition.compile(output, "TESTGOAL");
        if (ltlProperty != null) {
            compiled.setErrorTrace(new ArrayList<String>());

            Vector<CompactState> machines = new Vector<CompactState>();
            machines.add(compiled.getComposition());
            CompositeState cs = new CompositeState(compiled.name, machines);
            cs.checkLTL(output, ltlProperty);

            if (output.toString().contains("check safety")) {
                TransitionSystemDispatcher.checkSafety(cs, output);
                fail(output.toString());
            } else {
                assertTrue(cs.getErrorTrace() == null || cs.getErrorTrace().isEmpty());
            }

        } else {
            Assert.fail("TESTGOAL not present in lts.");
        }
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