package IntegrationTests;

import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSException;
import ltsa.ui.FileInput;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.List;

import static org.junit.Assert.assertTrue;


/**
 * Created by mbrassesco on 6/7/17.
 */
@RunWith(Parameterized.class)
public class TestLTSCompose {

    private static final String resourceFolder = "./FSP";
    private static LTSTestsUtils myUtils;
    private File ltsFile;


    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        return LTSTestsUtils.getFiles(resourceFolder).subList(0, 10);
    }


    public TestLTSCompose(File getFile) {
        myUtils = new LTSTestsUtils(ltsFile);
        ltsFile = getFile;
    }


    @org.junit.Test(timeout = 10000)
    public void testLTSCompilesAndComposeAllComposites() {
        FileInput lts;
        try {
            lts = new FileInput(ltsFile);

            boolean expectController = false;

            LTSCompiler compiled = myUtils.compileWithLtsCompiler(lts);

            List<String> allComposites = myUtils.getComposites(compiled);
            expectController = myUtils.existsExpectedController(expectController, compiled, allComposites);

            assertTrue(expectController);
        } catch (LTSException e) {
            myUtils.moveFilesToFailedTests();
            myUtils.catchLTSException(e);
        } catch (IOException e) {
            myUtils.moveFilesToFailedTests();
        }
    }


}

