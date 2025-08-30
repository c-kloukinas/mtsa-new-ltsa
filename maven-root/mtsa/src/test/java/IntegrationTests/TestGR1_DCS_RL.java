package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.AbstractionMode;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompositeState;
import ltsa.lts.FileInput;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSOutput;
import ltsa.ui.EnvConfiguration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

@RunWith(Parameterized.class)
public class TestGR1_DCS_RL {

    private static final String[] RESOURCE_FOLDERS = {"DCSGR1/ControllableFSPs", "DCSGR1/NoControllableFSPs"};
    private static final String FSP_NAME = "DirectedController";
    private File ltsFile;


    public TestGR1_DCS_RL(File getFile) {
        ltsFile = getFile;

    }


    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        List<File> allFiles = new ArrayList();
        String problem = "DP";
        String path_to_resources = "src/test/resources/MLDrivenHeuristics/" + problem + "/";

//        int n_max = 5;
//        int k_max = 5;
//
//        for (int n = 0; n < n_max; n++) {
//            for(int k = 0; k < k_max; k++) {
//                String fileName = problem + "-" + n + "-" + k + ".fsp";
//                File file = new File(path_to_resources + "/" + fileName);
//                if (file.exists()) {
//                    allFiles.add(file);
//                } else {
//                    System.out.println("File not found: " + file.getAbsolutePath());
//                }
//            }
//        }

        //add only one file (for testing)
        File file = new File(path_to_resources + "/" + problem + "-3-2.fsp");
//        File file = new File(path_to_resources + "/" + problem + "-3-3.fsp");
//        File file = new File(path_to_resources + "/" + problem + "-4-4.fsp");
//        File file = new File(path_to_resources + "/" + problem + "-5-5.fsp");
        if (file.exists()) {
            allFiles.add(file);
        } else {
            System.out.println("File not found: " + file.getAbsolutePath());
        }

        return allFiles;
    }


    @Test
    public void testControllability() throws Exception {
        FileInput lts = new FileInput(ltsFile);
        EnvConfiguration.getInstance().setOpenFileName(ltsFile.getName());
        LTSOutput output = new TestLTSOuput();
        LTSCompiler compiled = new LTSCompiler(lts, output, ".");
        compiled.compile();

        CompositeState compositeStateC = compiled.continueCompilation(FSP_NAME);

        // Set the verbosity
        DirectedControllerSynthesisGR1.verbose = true;

        // Set the abstraction mode
//        DirectedControllerSynthesisGR1.mode = AbstractionMode.ML_model;
        DirectedControllerSynthesisGR1.mode = AbstractionMode.Random;
        DirectedControllerSynthesisGR1.seed = 12269L; // Set a seed for reproducibility
        // Set the ml model path
        DirectedControllerSynthesisGR1.ml_modelPath = "src/main/resources/models/DP_dqn_agent_v0.onnx";

        // Solve:
        TransitionSystemDispatcher.applyComposition(compositeStateC, output);

        boolean isControllable = compositeStateC.composition != null;

        String parent = ltsFile.getParentFile().getName();
        assertTrue("The FSP is controllable", isControllable);
    }
}


