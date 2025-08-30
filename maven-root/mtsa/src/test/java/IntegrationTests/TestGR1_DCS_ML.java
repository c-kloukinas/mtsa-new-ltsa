package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.AbstractionMode;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.ui.EnvConfiguration;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

@RunWith(Parameterized.class)
public class TestGR1_DCS_ML {

    private static final String[] RESOURCE_FOLDERS = {"DCSGR1/ControllableFSPs", "DCSGR1/NoControllableFSPs"};
    private static final String FSP_NAME = "DirectedController";
    private File ltsFile;


    public TestGR1_DCS_ML(File getFile) {
        ltsFile = getFile;

    }


    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        List<File> allFiles = new ArrayList();
        String problem = "DP_monitored";
        problem = "TA_edit";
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
        File file = new File(path_to_resources + "/" + problem + "-2-3.fsp");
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
//        CompositeState compositeStateC = compiled.continueCompilation("MonolithicController");

        // Set the verbosity
        DirectedControllerSynthesisGR1.verbose = true;

        // Set the abstraction mode
//        DirectedControllerSynthesisGR1.mode = AbstractionMode.ML_model;
        // Set the ml model path
//        DirectedControllerSynthesisGR1.ml_modelPath = "src/main/resources/models/model.onnx";
//        DirectedControllerSynthesisGR1.ml_modelPath = "Adhoc";
//        DirectedControllerSynthesisGR1.ml_modelPath = "TableBased";
//        DirectedControllerSynthesisGR1.ml_modelPath = "RankingBased";
        // Set the threshold for the ML model
//        DirectedControllerSynthesisGR1.threshold = 0.3f;

        // Two models set up
        DirectedControllerSynthesisGR1.mode = AbstractionMode.Two_ML_models;
        DirectedControllerSynthesisGR1.ml_differentOrigin_modelPath =
                "src/main/resources/models/TA_edit-3-3_pairwise_diff_origin_03_07_2025_RF_test_full_instance.onnx";
        DirectedControllerSynthesisGR1.ml_sameOrigin_modelPath =
                "src/main/resources/models/TA_edit-3-3_pairwise_same_origin_03_07_2025_RF_test_full_instance.onnx";

        // Solve:
        TransitionSystemDispatcher.applyComposition(compositeStateC, output);

        boolean isControllable = compositeStateC.composition != null;

        String parent = ltsFile.getParentFile().getName();
        assertTrue("The FSP is controllable", isControllable);
    }
}


