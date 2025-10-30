package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import java.util.Arrays;
import java.util.Vector;

import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.control.ControllerGoalDefinition;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.*;
import ltsa.lts.ltl.AssertDefinition;
import net.sf.javabdd.BDD;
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
public class TestSymbolicEngine {

    private static final String[] RESOURCE_FOLDERS = {"SymbolicEngine"};
    private static final String FSP_NAME = "Plant";
    private File ltsFile;


    public TestSymbolicEngine(File getFile) {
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

//        // Create a simple LTS with integer states and string actions
//        MTSImpl<Integer, String> lts1 = new MTSImpl<>(0);
//        lts1.addState(0);
//        lts1.addState(1);
//        lts1.addState(2);
//        lts1.addAction("a");
//        lts1.addAction("b");
//        lts1.addRequired(0, "a", 1);
//        lts1.addRequired(1, "b", 2);
//
//        // Another LTS
//        MTSImpl<Integer, String> lts2 = new MTSImpl<>(0);
//        lts2.addState(0);
//        lts2.addState(1);
//        lts2.addAction("x");
//        lts2.addAction("y");
//        lts2.addRequired(0, "x", 1);

        // Build symbolic plant
        List<MTS<Long,String>> ltsMachines = new ArrayList<>();
        for(CompactState automata : compositeStateC.getMachines()) {
            ltsMachines.add(AutomataToMTSConverter.getInstance().convert(automata));
        }
        SymbolicPlant sp = new SymbolicPlant(ltsMachines);

        // Compose transitions into a global symbolic representation
        BDD composed = sp.composeParallelTransitions();
        sp.printComposedTransitions(composed);
        System.out.println("Composed symbolic transition relation:");
        System.out.println(composed);

        composed.free();
        sp.getFactory().done();
//        TransitionSystemDispatcher.applyComposition(compositeStateC, output);

//        boolean isControllable = compositeStateC.composition != null;

//        String parent = ltsFile.getParentFile().getName();
//        if (parent.equals("ControllableFSPs")) {
//            assertTrue("The FSP is controllable", isControllable);
//        } else {
//            assertFalse("The FSP is not controllable", isControllable);
//        }
//
//        // Check ltl property (see TestAssertion.java)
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
//                        not_ltlProperty, false, output);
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


