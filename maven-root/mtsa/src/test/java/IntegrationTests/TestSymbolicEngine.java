package IntegrationTests;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;

import java.util.*;

import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.SymbolicPlant;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.symbolic.RealizabilityChecker;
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

import static org.junit.Assert.*;
import static org.junit.Assert.fail;

@RunWith(Parameterized.class)
public class TestSymbolicEngine {

    private static final String[] RESOURCE_FOLDERS = {"SymbolicEngine/RealizableByAssumptions"};
    private static final String FSP_NAME = "Controller";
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
        TransitionSystemDispatcher.applyComposition(compositeStateC, output);

        System.currentTimeMillis();

        boolean isControllable = compositeStateC.composition != null;

        String parent = ltsFile.getParentFile().getName();
        if (parent.equals("Realizable") || parent.equals("RealizableBig") || parent.equals("RealizableByAssumptions")) {
            assertTrue("The FSP is controllable", isControllable);
        } else {
            assertFalse("The FSP is not controllable", isControllable);
        }

        // Check ltl property (see TestAssertion.java)
        if (isControllable) {
            assertTrue("we are returning an empty controller",compositeStateC.composition.ntransitions()>0);

            String asserted = "Check";
            CompositeState ltlProperty = AssertDefinition.compile(output, asserted);
            CompositeState not_ltlProperty = AssertDefinition.compile(new EmptyLTSOuput(), AssertDefinition.NOT_DEF + asserted);

            CompositeState sys = compiled.continueCompilation("Sys");

            if (ltlProperty != null) {

                TransitionSystemDispatcher.checkFLTL(sys, ltlProperty,
                        not_ltlProperty, false, output);
                String result = output.toString();
                if (result.contains("No LTL Property violations detected")) {
                    assertTrue(sys.getErrorTrace() == null || sys.getErrorTrace().isEmpty());
                }

                if (result.contains("Trace to property violation in Check") || result.contains("Violation of LTL property")) {
                    fail(sys.getErrorTrace().toString());
                }

                if (result.contains("check safety")) {
                    TransitionSystemDispatcher.checkSafety(sys, output);
                    fail(result);
                }


                Symbol controllerSymbol = new Symbol();
                controllerSymbol.setString("Goal");
                ControllerGoalDefinition goalDefinition = ControllerGoalDefinition
                        .getDefinition(controllerSymbol);

                LegalityAnalyser a = new LegalityAnalyser(sys, output, "Controller", "Plant", goalDefinition.getControllableActionSet());
                a.composeNoHide();
                assertTrue(a.isLegal());

            } else {
                fail("Check not present in lts.");
            }
        }

        //        SymbolicPlant sp = new SymbolicPlant(ltsMachines);
//
//        // Compose transitions into a global symbolic representation
//        BDD composed = sp.composeParallelTransitions();
//
//        Set<String> controllableActions = new HashSet<>();
//        controllableActions.addAll(sp.getAllActions());
//        Set<String> uncontrollableActions = new HashSet<>(sp.getAllActions());
//        uncontrollableActions.removeAll(controllableActions);
//
//
//        // Prepare next-state variables array
//        int[] nextVars = sp.getNextStateVars();
//
//        // TODO: preparar bien los goals
//        // Prepare justice sets for system and environment
//        BDD sys1 = sp.statesReachedByAction("agency.succ");
//        BDD sys2 = sp.statesReachedByAction("agency.fail");
//        BDD sysGoal = sys1.andWith(sys2);
//        List<BDD> Ji_sys = List.of(sysGoal);     // list of BDDs
////        List<BDD> Ji_env = sp.getEnvironmentJustices(); // list of BDDscoul
//        List<BDD> Ji_env = new ArrayList<>();
//        RealizabilityChecker checker = new RealizabilityChecker(
//                sp.getFactory(),
//                sp.transByAction,
//                controllableActions,
//                nextVars,
//                Ji_sys,
//                Ji_env,
//                sp
//        );
//
//        // Method to set BDD initial states.
//        BDD initialStates = sp.encodeInitialState(initialStatesOfLTSs);
//        System.out.println("Initial state BDD (all zeros): " + initialStates);
//
//        boolean realizable = checker.checkRealizability(initialStates);
//
//        System.out.println("======================================");
//        System.out.println("GR(1) Realizability check result: " + (realizable ? "REALIZABLE" : "UNREALIZABLE"));
//        System.out.println("======================================");
//
//
//        composed.free();
//        sp.getFactory().done();
    }
}


