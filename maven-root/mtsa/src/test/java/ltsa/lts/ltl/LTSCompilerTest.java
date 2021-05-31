package ltsa.lts.ltl;

import FSP2MTS.ac.ic.doc.mtstools.test.util.TestLTSOuput;
import IntegrationTests.LTSTestsUtils;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSException;
import ltsa.lts.LTSInput;
import ltsa.lts.LTSInputString;
import org.junit.Assert;
import org.junit.Test;

public class LTSCompilerTest {
  private static LTSTestsUtils myUtils;

  private void parse(String input) {
    LTSInput ltsInput = new LTSInputString(input);
    TestLTSOuput output = new TestLTSOuput();

    LTSCompiler compiled = new LTSCompiler(ltsInput, output, ".");
    try {
      compiled.compile();
    } catch (LTSException e) {
      Assert.fail("Syntax errer in " + input + ": " + output.toString() + e.toString());
    }
    Assert.assertTrue("Syntax errer in " + input + ": " + output.toString(), output.empty());
  }

  @Test
  public void parseProcessesWithSets() {
    String input;
    TestLTSOuput output;

    System.out.println("Running parse tests with sets");
    parse("C = ({c,v} -> a -> a -> C).");
    parse("C = ({c,v} -> {a,b} -> a -> C).");
    parse("C = ({c,v} -> {a,b}\\{a} -> a -> C).");
    parse("set B = {e}\n" + "C = ({c,v} -> {s,d}\\{B} -> a -> C).");
    parse("set B = {e}\n" + "C = ({c,v} -> B\\{a,v} -> a -> C).");
    parse("set A = {d}\n" + "set B = {e}\n" + "C = ({c,v} -> B\\A -> a -> C).");
    parse("range Servers = 1..2\n" +
          "ServerThread(N=1) = (\n" +
          "accel.cancel -> ServerThread |\n" +
          "\t\taccel.request -> server[N].request -> WAITING), \n" +
          "WAITING = (\n" +
          "  server[N].response -> {accel[N].response, accel.cancel} -> ServerThread |\n" +
          "  accel.cancel -> ServerThread).\n" +
          "\n" +
          "AceleradorB = (client.request -> accel.request -> accel[i:Servers].response -> accel.cancel -> client.response -> AceleradorB).");
  }




}
