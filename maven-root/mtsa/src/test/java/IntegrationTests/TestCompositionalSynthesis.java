package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.lts.ltl.AssertDefinition;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;
import static org.junit.Assert.fail;

@RunWith(Parameterized.class)
public class TestCompositionalSynthesis {

    private static final String[] RESOURCE_FOLDERS = {"Compositional/realizable"};
    private static final String FSP_NAME = "C";
    private File ltsFile;


    public TestCompositionalSynthesis(File getFile) {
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

        CompositeState compositeState = compiled.continueCompilation(FSP_NAME);
        TransitionSystemDispatcher.applyComposition(compositeState, output);

        boolean isControllable = compositeState.composition != null;

        String parent = ltsFile.getParentFile().getName();
        if (parent.equals("realizable")){
            assertTrue("The FSP is controllable", isControllable);
        } else{
            assertFalse("The FSP is not controllable", isControllable);
        }

        String asserted = "Check";
        CompositeState ltlProperty = AssertDefinition.compile(output, asserted);
        CompositeState not_ltl_property = AssertDefinition.compile(new EmptyLTSOuput(), AssertDefinition.NOT_DEF + asserted);

        if (compositeState.composition != null && ltlProperty != null) {

            TransitionSystemDispatcher.checkFLTL(compositeState, ltlProperty,
                    not_ltl_property, false, output);
            String result = output.toString();
            if (result.contains("No LTL Property violations detected")) {
                assertTrue(compositeState.getErrorTrace() == null || compositeState.getErrorTrace().isEmpty());
            }

            if (result.contains("Trace to property violation in TESTGOAL") || result.contains("Violation of LTL property")) {
                fail(compositeState.getErrorTrace().toString());
            }

            if (result.contains("check safety")) {
                TransitionSystemDispatcher.checkSafety(compositeState, output);
                fail(result);
            }

        } else {
            fail("Check not present in lts.");
        }
    }

}


