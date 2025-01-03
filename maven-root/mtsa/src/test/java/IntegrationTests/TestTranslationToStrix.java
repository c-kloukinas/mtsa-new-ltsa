package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.lts.ltl.AssertDefinition;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static MTSTools.ac.ic.doc.mtstools.model.SemanticType.STRONG;
import static org.junit.Assert.*;
import static org.junit.Assert.fail;

@RunWith(Parameterized.class)
public class TestTranslationToStrix {

    private static final String[] RESOURCE_FOLDERS = {"TranslationToStrix/Controllable","TranslationToStrix/Uncontrollable"};

    private File ltsFile;


    public TestTranslationToStrix(File getFile) {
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
    public void TestRealizabilityAfterTranslation() throws Exception {
        boolean strixRealizable = false;
        boolean mtsaRealizable = false;

        FileInput lts = new FileInput(ltsFile);
        LTSOutput output = new TestLTSOuput();
        LTSCompiler compiled = new LTSCompiler(lts, output, ".");
        compiled.compile();

        CompositeState ltsToTranslate = compiled.continueCompilation("MonolithicController");
        String command = TransitionSystemDispatcher.translateToStrix(ltsToTranslate, output);

        // Split the command into arguments
        List<String> commandList = Arrays.asList(command.split("\\s+"));
        ProcessBuilder processBuilder = new ProcessBuilder(commandList);

        // Start the process
        Process process = null;
        try {
            process = processBuilder.start();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        // Capture the output
        BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
        String line;
        System.out.println("Output:");
        while (true) {
            try {
                if (!((line = reader.readLine()) != null)) break;
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
            if(line.equals("REALIZABLE"))
                strixRealizable = true;
        }

        // Wait for the process to complete and get the exit value
        int exitCode = 0;
        try {
            exitCode = process.waitFor();
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        System.out.println("Exit Code: " + exitCode);

        TransitionSystemDispatcher.applyComposition(ltsToTranslate, output);
        mtsaRealizable = !ltsToTranslate.composition.getName().endsWith("#NC#");

        assertEquals(mtsaRealizable, strixRealizable);

    }

}



