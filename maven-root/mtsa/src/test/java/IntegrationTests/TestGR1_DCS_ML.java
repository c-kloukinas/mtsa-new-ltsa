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
        problem = "TA";
        String path_to_resources = "src/test/resources/MLDrivenHeuristics/" + problem + "/";

//        allFiles.add(new File(path_to_resources + "/"+ problem +"-2-1.fsp"));
        allFiles.add(new File(path_to_resources + "/"+ problem +"-2-2.fsp"));
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-2-3.fsp"));

//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-3-1.fsp"));
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-3-3.fsp"));
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-3-4.fsp"));
//
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-4-1.fsp"));
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-4-2.fsp"));
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-4-3.fsp"));
//
////         big examples
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-5-5.fsp"));
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-6-10.fsp"));
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-10-10.fsp"));
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-12-2.fsp"));
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-12-10.fsp"));
//        allFiles.add(new File("src/test/resources/MLDrivenHeuristics/DP_monitored-15-15.fsp"));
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
        // Set the ml model path
//        DirectedControllerSynthesisGR1.ml_modelPath = "src/main/resources/models/model.onnx";
//        DirectedControllerSynthesisGR1.ml_modelPath = "Adhoc";
//        DirectedControllerSynthesisGR1.ml_modelPath = "TableBased";
//        DirectedControllerSynthesisGR1.ml_modelPath = "RankingBased";
        // Set the threshold for the ML model
//        DirectedControllerSynthesisGR1.threshold = 0.3f;

        // Two models set up
        DirectedControllerSynthesisGR1.mode = AbstractionMode.Two_ML_models;
        DirectedControllerSynthesisGR1.ml_differentOrigin_modelPath = "src/main/resources/models/TA-3-3_pairwise_diff_origin_23_05_2025_RF.onnx";
        DirectedControllerSynthesisGR1.ml_sameOrigin_modelPath = "src/main/resources/models/TA-3-3_pairwise_same_origin_23_05_2025_RF.onnx";

        // Solve:
        TransitionSystemDispatcher.applyComposition(compositeStateC, output);

        boolean isControllable = compositeStateC.composition != null;

        String parent = ltsFile.getParentFile().getName();
        assertTrue("The FSP is controllable", isControllable);
    }
}


