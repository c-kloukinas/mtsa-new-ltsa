package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompositeState;
import ltsa.lts.FileInput;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSOutput;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.List;

import static MTSTools.ac.ic.doc.mtstools.model.SemanticType.STRONG;
import static org.junit.Assert.assertTrue;

@RunWith(Parameterized.class)
public class TestControllableFSPs {

    private static final String RESOURCE_FOLDER = "ControllableFSPs";
    private static final String EXPECTED_NAME = "ExpectedC";
    private static final String FSP_NAME = "C";
    private static final boolean VALIDATE_CONTROLLER = false;
    private File ltsFile;


    public TestControllableFSPs(File getFile) {
        ltsFile = getFile;

    }


    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        List<File> allFiles = LTSTestsUtils.getFiles(RESOURCE_FOLDER);
        return allFiles;
    }


    @Test
    public void testControllability() throws Exception {

        FileInput lts = new FileInput(ltsFile);
        LTSOutput output = new TestLTSOuput();
        LTSCompiler compiled = new LTSCompiler(lts, output, ".");
        compiled.compile();

        CompositeState compositeStateC = compiled.continueCompilation(FSP_NAME);
        TransitionSystemDispatcher.applyComposition(compositeStateC, output);

        boolean isControllable = compositeStateC.composition != null;
        assertTrue("The FSP is controllable", isControllable);

        List<String> compositesNames = compiled.getCompositesNames();

        if (VALIDATE_CONTROLLER && compositesNames.contains(EXPECTED_NAME)) {
            CompositeState compositeStateExp = compiled.continueCompilation(EXPECTED_NAME);
            TransitionSystemDispatcher.applyComposition(compositeStateExp, output);

            boolean areRefinement = TransitionSystemDispatcher
                    .isRefinement(compositeStateC.composition,
                            compositeStateExp.composition, STRONG, output);


            assertTrue("The controller returned is VALID", areRefinement);
        }

    }

}


