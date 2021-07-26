package ltsa.dispatcher.transitionDispatcherTest;

import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import java.io.IOException;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.ui.StandardOutput;
import org.junit.Test;

public class ClosureTests {
  AutomataToMTSConverter converter = AutomataToMTSConverter.getInstance();
  MTSCompiler compiler = MTSCompiler.getInstance();

  private MTS<Long, String> compile(String FSP, String modelName) {

    try {
      return converter.convert(compiler.compileCompositeState(modelName, FSP).getComposition());
    } catch (IOException e) {
      e.printStackTrace();
      fail("Exception while compiling FSP in test" + FSP);
    }

    return null;
  }

  @Test
  public void noTausTest() {
    String closure = "closure A = (a -> b -> A).";
    String closureName = "A";
    String expected = "A = (a -> b -> A).";
    String expectedName = "A";

    assertTrue(TransitionSystemDispatcher.isStronglyBisimilar(
        compile(closure, closureName),
        " original ",
        compile(expected, expectedName),
        " synthesised ",
        new StandardOutput()));
  }

  @Test
  public void tauRemovalTest() {
    String closure = "closure A = (a -> b -> A)\\{b}.";
    String closureName = "A";
    String expected = "A = (a -> A).";
    String expectedName = "A";

    assertTrue(TransitionSystemDispatcher.isWeaklyBisimilar(
        compile(closure, closureName),
        " original ",
        compile(expected, expectedName),
        " synthesised ",
        new StandardOutput()));
  }

  @Test
  public void nonDeterminisimTest() {
    String closure = "closure A = (d -> a -> b -> A | d->a->c->A)\\{a}.";
    String closureName = "A";
    String expected = "A = (d -> b -> A| d -> c -> A).";
    String expectedName = "A";

    assertTrue(TransitionSystemDispatcher.isWeaklyBisimilar(
        compile(closure, closureName),
        " original ",
        compile(expected, expectedName),
        " synthesised ",
        new StandardOutput()));
  }
}
