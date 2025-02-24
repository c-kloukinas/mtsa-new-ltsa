package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.AbstractionMode;
import ltsa.control.ControllerGoalDefinition;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.lts.ltl.AssertDefinition;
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
public class TestGR1DCS_adhoc {

    private static final String[] RESOURCE_FOLDERS = {"DCSGR1/ControllableFSPs", "DCSGR1/NoControllableFSPs"};
    private static final String FSP_NAME = "DirectedController";
    private File ltsFile;


    public TestGR1DCS_adhoc(File getFile) {
        ltsFile = getFile;

    }


    @Parameterized.Parameters(name = "{index}: {0}")
    public static List<File> controllerFiles() throws IOException {
        List<File> allFiles = new ArrayList();
//        allFiles.add(new File("target/BW-3-2.fsp"));

        // DP
//        allFiles.add(new File("target/DP-3-1.fsp"));
//        allFiles.add(new File("target/DP-3-4.fsp"));
//        allFiles.add(new File("target/DP-3-5.fsp"));
//        allFiles.add(new File("target/DP-4-1.fsp"));
//        allFiles.add(new File("target/DP-4-2.fsp"));
//        allFiles.add(new File("target/DP-4-3.fsp"));

        // same but with "eating" rol
        allFiles.add(new File("target/DP-2-1_eating.fsp"));
//        allFiles.add(new File("target/DP-3-1_eating.fsp"));
//        allFiles.add(new File("target/DP-3-4_eating.fsp"));
//        allFiles.add(new File("target/DP-3-5_eating.fsp"));
//        allFiles.add(new File("target/DP-4-1_eating.fsp"));
//        allFiles.add(new File("target/DP-4-2_eating.fsp"));
//        allFiles.add(new File("target/DP-4-3_eating.fsp"));

//        allFiles.add(new File("src/test/resources/DCSGR1/ControllableFSPs/GR1Test47.lts"));
//        allFiles.add(new File("src/test/resources/DCSGR1/ControllableFSPs/GR1Test36.lts"));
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

        // Set the abstraction mode
        DirectedControllerSynthesisGR1.mode = AbstractionMode.ML_model;
        // Set the ml model path
//        DirectedControllerSynthesisGR1.ml_modelPath = "src/main/resources/models/model.onnx";
        DirectedControllerSynthesisGR1.ml_modelPath = "DebugML";
//        DirectedControllerSynthesisGR1.ml_modelPath = "RankingBased";
        // Set the threshold for the ML model
        DirectedControllerSynthesisGR1.threshold = 0.3f;

        TransitionSystemDispatcher.applyComposition(compositeStateC, output);

        boolean isControllable = compositeStateC.composition != null;

        String parent = ltsFile.getParentFile().getName();
//        if (parent.equals("ControllableFSPs")) {
            assertTrue("The FSP is controllable", isControllable);
//        } else {
//            assertFalse("The FSP is not controllable", isControllable);
//        }

        // Check ltl property (see TestAssertion.java)
//        if (isControllable) {
//            assertTrue("we are returning an empty controller",compositeStateC.composition.ntransitions()>0);
//
//            String asserted = "Check";
//            CompositeState ltlProperty = AssertDefinition.compile(output, asserted);
//            CompositeState not_ltlProperty = AssertDefinition.compile(new EmptyLTSOuput(), AssertDefinition.NOT_DEF + asserted);
//
//            CompositeState sys = compiled.continueCompilation("Sys");
//
//            if (ltlProperty != null) {
//
//                TransitionSystemDispatcher.checkFLTL(sys, ltlProperty,
//                    not_ltlProperty, false, output);
//                String result = output.toString();
//                if (result.contains("No LTL Property violations detected")) {
//                    assertTrue(sys.getErrorTrace() == null || sys.getErrorTrace().isEmpty());
//                }
//
//                if (result.contains("Trace to property violation in Check") || result.contains("Violation of LTL property")) {
//                    fail(sys.getErrorTrace().toString());
//                }
//
//                if (result.contains("check safety")) {
//                    TransitionSystemDispatcher.checkSafety(sys, output);
//                    fail(result);
//                }
//
//
//                Symbol controllerSymbol = new Symbol();
//                controllerSymbol.setString("Goal");
//                ControllerGoalDefinition goalDefinition = ControllerGoalDefinition
//                        .getDefinition(controllerSymbol);
//
//                LegalityAnalyser a = new LegalityAnalyser(sys, output, "DirectedController", "Plant", goalDefinition.getControllableActionSet());
//                a.composeNoHide();
//                assertTrue(a.isLegal());
//
//            } else {
//                fail("Check not present in lts.");
//            }
//        }
    }
}


