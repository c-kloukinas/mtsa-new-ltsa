package IntegrationTests;

import MTSTools.ac.ic.doc.mtstools.model.SemanticType;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSSimulationSemantics;
import cern.colt.list.adapter.ObjectListAdapter;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.ui.FileInput;
import ltsa.ui.StandardOutput;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.bytedeco.javacpp.presets.opencv_core;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import javax.naming.CompoundName;
import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;


/**
 * Created by mbrassesco on 6/7/17.
 */
@RunWith(Parameterized.class)
public class TestLTSSynthesis {

    public static final String ext = ".lts";
    private File ltsFile;

    static void recursiveFileListing(File origin, List allFiles) {
        for (File fileEntry : origin.listFiles()
                ) {
            if (fileEntry.isFile() && ltsExtension(fileEntry)) {
                allFiles.add(fileEntry);
            } else if (fileEntry.isDirectory()) {
                recursiveFileListing(fileEntry, allFiles);
            }
        }
    }

    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        URL a = TestLTSSynthesis.class.getClassLoader().getResource("./FSP");
        File origin = new File(a.getFile());
        List allFiles = new ArrayList();
        recursiveFileListing(origin, allFiles);

        return allFiles;
    }


    public TestLTSSynthesis(File getFile, String name) {
        ltsFile = getFile;
    }

    private static boolean ltsExtension(File fileEntry) {
        return Objects.equals(FilenameUtils.getExtension(String.valueOf(fileEntry)), "lts");
    }

    private void moveFilesToFailedTests() throws IOException {

        File failedTest = new File((TestLTSSynthesis.class.getClassLoader().getResource(".")).getFile().concat("/failedTest/"));
        FileUtils.copyFileToDirectory(ltsFile, failedTest, true);
        //ltsFile.delete();

    }


    @org.junit.Test(timeout = 30000)
    public void testLTSCompilesAndComposeC() throws Exception {
        FileInput lts = new FileInput(ltsFile);
        try {
            LTSCompiler compiled = LTSCompiler.getCompiler(lts);
            compiled.compile();
            CompositeState compositeState = compiled.continueCompilation("C");
            assertTrue(!compositeState.name.contains("#"));
        } catch (LTSException e) {
            moveFilesToFailedTests();
            if (e.getLocalizedMessage().contains("process identifier expected"))
                fail("Doesn't have C: " + ltsFile.getName());
            else
                fail("Other error: " + e.getMessage() + ", file: " + ltsFile.getName());
        } catch (Exception e) {
            fail("Some error: " + e.getLocalizedMessage() + ", file: " + ltsFile.getName());
        }
    }

    @org.junit.Test(timeout = 30000)
    public void testLTSBisimilar() throws Exception {
        FileInput lts = new FileInput(ltsFile);
        try {
            LTSCompiler compiled = LTSCompiler.getCompiler(lts);
            compiled.compile();
            CompactState one = compiled.continueCompilation("C1").composition;
            CompactState two = compiled.continueCompilation("C2").composition;
            LTSOutput ltsout = null;

            if (one.states.length < 2000) {

                boolean seqseq = TransitionSystemDispatcher.isRefinement(one, one, new LTSSimulationSemantics(), new StandardOutput());
                boolean parpar = TransitionSystemDispatcher.isRefinement(two,  two, new LTSSimulationSemantics(), new StandardOutput());
                boolean seqpar = TransitionSystemDispatcher.isRefinement(one, two, new LTSSimulationSemantics(), new StandardOutput());
                boolean parseq = TransitionSystemDispatcher.isRefinement(two,  one,  new LTSSimulationSemantics(), new StandardOutput());

                assertTrue(seqpar && seqseq && parpar && parseq);
            } else {
                fail("Too big to check bisimilarity: " + one.states.length);
            }



            assertTrue(TransitionSystemDispatcher.isRefinement(One.composition, Two.composition, SemanticType.STRONG, ltsout));
        } catch (LTSException e) {
            moveFilesToFailedTests();
            if (e.getLocalizedMessage().contains("process identifier expected"))
                fail("Doesn't have C: " + ltsFile.getName());
            else
                fail("Other error: " + e.getMessage() + ", file: " + ltsFile.getName());
        } catch (Exception e) {
            fail("Some error: " + e.getLocalizedMessage() + ", file: " + ltsFile.getName());
        }
    }

    @org.junit.Test(timeout = 30000)
    public void testAssertionProperty() throws Exception {
        FileInput lts = new FileInput(ltsFile);
        try {
            LTSCompiler compiled = LTSCompiler.getCompiler(lts);
            compiled.compile();
            CompositeState One = compiled.continueCompilation("C");
            LTSOutput ltsout = null;
            assertTrue(TransitionSystemDispatcher.isRefinement(One.composition, One.composition, SemanticType.STRONG, ltsout));
        } catch (LTSException e) {
            moveFilesToFailedTests();
            if (e.getLocalizedMessage().contains("process identifier expected"))
                fail("Doesn't have C: " + ltsFile.getName());
            else
                fail("Other error: " + e.getMessage() + ", file: " + ltsFile.getName());
        } catch (Exception e) {
            fail("Some error: " + e.getLocalizedMessage() + ", file: " + ltsFile.getName());
        }
    }
}

