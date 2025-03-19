package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import ltsa.control.ControllerGoalDefinition;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.lts.ltl.AssertDefinition;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import static org.junit.Assert.*;
import static org.junit.Assert.fail;

@RunWith(Parameterized.class)
public class TestGR1Compositional {

    private static final String[] RESOURCE_FOLDERS = {"Compositional"};
    private static final String FSP_NAME = "CompositionalController";
    private File ltsFile;


    public TestGR1Compositional(File getFile) {
        ltsFile = getFile;
    }


    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        List<File> allFiles = new ArrayList();
        for (String resource_folder:RESOURCE_FOLDERS) {
            allFiles.addAll(LTSTestsUtils.getFiles(resource_folder));
        }
        return allFiles;
    }


    @Test
    public void testControllability() throws Exception {
        FileInput lts = new FileInput(ltsFile);
        LTSOutput output = new TestLTSOuput();
        LTSCompiler compiled = new LTSCompiler(lts, output, ".");
        compiled.compile();

        CompositeState compositeStateC = compiled.continueCompilation(FSP_NAME);
        String fileLTS = lts.getSource();
        TransitionSystemDispatcher.applyComposition(compositeStateC, output);

        boolean isControllable = compositeStateC.composition != null;

        /*
        String parent = ltsFile.getParentFile().getName();
        if (parent.equals("Controllable")) {
            assertTrue("The FSP is controllable", isControllable);
        } else {
            assertFalse("The FSP is not controllable", isControllable);
        } */

        // Check ltl property (see TestAssertion.java)
        if (isControllable) {
            assertTrue("we are returning an empty controller",compositeStateC.composition.ntransitions()>0);

            String asserted = "Check";
            CompositeState ltlProperty = AssertDefinition.compile(output, asserted);
            CompositeState not_ltlProperty = AssertDefinition.compile(new EmptyLTSOuput(), AssertDefinition.NOT_DEF + asserted);

            /*
            CompositeState sys = compiled.continueCompilation("DINERS");
            sys.compose(output);

            Vector<CompactState> plantAndController = new Vector<>();
            plantAndController.add(sys.composition);
            plantAndController.add(compositeStateC.composition);

            CompositeState compositePlantController = new CompositeState(plantAndController);
            compositePlantController.setComponentAlphabet(sys.getComponentAlphabet());
            compositePlantController.compose(output);
            */

            if (ltlProperty != null) {

                TransitionSystemDispatcher.checkFLTL(compositeStateC, ltlProperty,
                        not_ltlProperty, false, output);
                String result = output.toString();
                if (result.contains("No LTL Property violations detected")) {
                    assertTrue(compositeStateC.getErrorTrace() == null || compositeStateC.getErrorTrace().isEmpty());
                }

                if (result.contains("Trace to property violation in Check") || result.contains("Violation of LTL property")) {
                    fail(compositeStateC.getErrorTrace().toString());
                }

                if (result.contains("check safety")) {
                    TransitionSystemDispatcher.checkSafety(compositeStateC, output);
                    fail(result);
                }

            } else {
                // fail("Check not present in lts.");
            }
        }
    }
}
