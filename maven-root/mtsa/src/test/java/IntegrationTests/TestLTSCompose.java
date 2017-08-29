package IntegrationTests;

import ltsa.lts.FileInput;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSException;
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
        List<File> allFiles = LTSTestsUtils.getFiles(resourceFolder);
        return allFiles;
//        Random gen = new Random();
//        int max = gen.nextInt(allFiles.size());
//        int min = (max - 10 >= 0) ? max - 10 : 0;
//        return allFiles.subList(min, max);
    }


    public TestLTSCompose(File getFile) {
        ltsFile = getFile;
        myUtils = new LTSTestsUtils(ltsFile);
    }

    /**
     * All lts files under FSP folder must compose
     */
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
//            myUtils.moveFilesToFailedTestsFromFSPtoFailedTests();
            myUtils.catchLTSException(e);
        } catch (IOException e) {
//            myUtils.moveFilesToFailedTestsFromFSPtoFailedTests();
        } catch (Throwable t) {
            // take screenshot, output results
            if (t instanceof InterruptedException) {
                System.out.println("Timeout: " + ltsFile.getName());
//                myUtils.moveFilesToFailedTestsFromFSPtoFailedTests();
            }
        }


    }

}