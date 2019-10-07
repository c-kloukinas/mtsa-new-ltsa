package IntegrationTests;

import CaseGenerators.LTSMutationGenerator;
import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import IntegrationTests.LTSTestsUtils;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.*;
import java.util.*;

import static MTSTools.ac.ic.doc.mtstools.model.SemanticType.STRONG;
import static org.junit.Assert.assertTrue;

@RunWith(Parameterized.class)
public class TestAutomatedFSPsGenerator {

    private static final String RESOURCE_FOLDER = "ControllableFSPs";
    private static final String FSP_FILENAME = null;//"test1.lts";
    private static final String FSP_NAME = "C";

    private File ltsFile;


    public TestAutomatedFSPsGenerator(File getFile) {
        ltsFile = getFile;

    }


    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        List<File> allFiles = new ArrayList();

        if (FSP_FILENAME != null) {
            File file = LTSTestsUtils.getFile(RESOURCE_FOLDER, FSP_FILENAME);
            allFiles.add(file);
        } else {
            allFiles = LTSTestsUtils.getFiles(RESOURCE_FOLDER);
        }

        return allFiles;
    }


    @Test
    public void testGeneratedLTS() throws Exception {
        FileInput lts = new FileInput(ltsFile);
        LTSOutput output = new TestLTSOuput();
        ArrayList<LTSMutationGenerator.MUTATION> mutations = new ArrayList();
        mutations.add(LTSMutationGenerator.MUTATION.GOAL);

        LTSMutationGenerator mutator = new LTSMutationGenerator(lts, mutations);

        String mutationLTS = mutator.generate();
        LTSInputString mutation1 = new LTSInputString(mutationLTS);
        System.out.println(mutationLTS);

        LTSCompiler compiled = new LTSCompiler(mutation1, output, ".");
        compiled.compile();

        CompositeState compositeStateC = compiled.continueCompilation(FSP_NAME);
        TransitionSystemDispatcher.applyComposition(compositeStateC, output);

        boolean isControllable = compositeStateC.composition != null;
        assertTrue("The FSP is controllable", isControllable);


    }
}