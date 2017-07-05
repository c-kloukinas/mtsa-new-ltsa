package IntegrationTests;

import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompactState;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSException;
import ltsa.ui.FileInput;
import ltsa.ui.StandardOutput;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.List;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Created by mbrassesco on 6/28/17.
 */
public class TestBisimilarFSPs implements IntegrationTests {

    private static final String ext = "lts";
    private static final String resourceFolder = "./BisimilarFSP";
    private static LTSTestsUtils myUtils;
    private File ltsFile;


    public TestBisimilarFSPs(File getFile) {
        myUtils = new LTSTestsUtils(ltsFile);
        ltsFile = getFile;
    }


    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        return LTSTestsUtils.getFiles(resourceFolder);
    }


    @org.junit.Test(timeout = 30000)
    public void testLTSBisimilar() throws Exception {
        FileInput lts = new FileInput(ltsFile);
        try {
            LTSCompiler compiled = myUtils.compileWithLtsCompiler(lts);
            CompactState main = compiled.continueCompilation("C").composition;
            CompactState expectedC = compiled.continueCompilation("ExpectedC").composition;

            if (main != null & expectedC != null) {
                if (main.states.length < 2000) {
                    boolean seqpar = TransitionSystemDispatcher.isLTSRefinement(main, expectedC, new StandardOutput());
                    boolean parseq = TransitionSystemDispatcher.isLTSRefinement(expectedC, main, new StandardOutput());

                    assertTrue(seqpar && parseq);
                } else {
                    fail("Too big (" + main.states.length + ") to check bisimilarity: " + ltsFile.getName());
                }
            } else {
                fail("No bisimilarity Controller Specs to synthesise, file: " + ltsFile.getName());
            }
        } catch (LTSException e) {
            myUtils.moveFilesToFailedTests();
            myUtils.catchLTSException(e);
        }
    }

}
