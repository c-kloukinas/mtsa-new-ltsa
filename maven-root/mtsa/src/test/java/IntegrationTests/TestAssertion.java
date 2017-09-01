package IntegrationTests;

import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.lts.ltl.AssertDefinition;
import ltsa.ui.StandardOutput;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/**
 * Created by mbrassesco on 6/28/17.
 */
@RunWith(Parameterized.class)
public class TestAssertion {

    private static final String ext = "lts";
    private static final String resourceFolder = "AssertionTests";
    private static LTSTestsUtils myUtils;
    private File ltsFile;


    public TestAssertion(File getFile) {
        myUtils = new LTSTestsUtils(ltsFile);
        ltsFile = getFile;
    }


    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        return LTSTestsUtils.getFiles(resourceFolder);
    }


    //@Test(timeout = 30000)
    @Test
    public void testLTLProperty() throws Exception {
        FileInput lts = new FileInput(ltsFile);
        try {
            LTSCompiler compiled = myUtils.compileWithLtsCompiler(lts);
            CompositeState compositeState = compiled.continueCompilation("C");
            if (!compositeState.name.contains("#")) {

                LTSOutput output = new StandardOutput();
                CompositeState ltlProperty = AssertDefinition.compile(output, "TESTGOAL");

                if (ltlProperty != null) {
                    compositeState.setErrorTrace(new ArrayList<String>());

                    Vector<CompactState> machines = new Vector<CompactState>();
                    machines.add(compositeState.getComposition());
                    CompositeState cs = new CompositeState(compositeState.name, machines);
                    cs.checkLTL(output, ltlProperty);

                    if (output.toString().contains("check safety")) {
                        TransitionSystemDispatcher.checkSafety(cs, output);
                        fail(output.toString());
                    } else {
                        assertTrue(cs.getErrorTrace() == null || cs.getErrorTrace().isEmpty());
                    }

                } else {
                    fail("TESTGOAL not present in lts.");
                }

            }
        } catch (LTSException e) {
            myUtils.catchLTSException(e);
//            myUtils.moveFilesToFailedTestsFromFSPtoFailedTests();
        }
    }

}
