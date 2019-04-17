package MTSATests.parser;

import static org.junit.Assert.assertTrue;

import java.util.Collections;
import java.util.Hashtable;

import ltsa.lts.CompositeState;

import org.junit.Test;

import ltsa.ui.StandardOutput;
import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSTools.ac.ic.doc.mtstools.model.impl.WeakSimulationSemantics;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.dispatcher.TransitionSystemDispatcher;


public class SetTests {
    @Test
    public void testSet() throws Exception {
        String fsp = "A = ({a,b} -> A).";
        Hashtable cs = new Hashtable();
        Hashtable ps = new Hashtable();
        Hashtable ex = new Hashtable();




        /*AutomataToMTSConverter converter = AutomataToMTSConverter.getInstance();
        String fsp = "LOWER=(a->b->LOWER).property ||PL=LOWER.";
        MTSCompiler compiler = MTSCompiler.getInstance();

        CompositeState compiled = compiler.compileCompositeState("PL", fsp);

        String expectedFSP = "LOWER=(a->b->LOWER).PL=(a->P1|b->ERROR),P1=(b->PL|a->ERROR).";
        CompositeState expected = compiler.compileCompositeState("PL",
                expectedFSP);

        WeakSimulationSemantics weakSimulationSemantics = new WeakSimulationSemantics(
                Collections.emptySet());

        // Check LTS simulation through MTS refinement.
        boolean refinement = TransitionSystemDispatcher.isRefinement(
                converter.convert(compiled.getComposition()), " original ",
                converter.convert(expected.getComposition()), " synthesised ",
                weakSimulationSemantics, new StandardOutput());

        assertTrue(refinement);*/
    }
}
