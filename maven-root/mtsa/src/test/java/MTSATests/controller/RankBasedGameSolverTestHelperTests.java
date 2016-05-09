package MTSATests.controller;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSSimulationSemantics;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;
import org.testng.Assert;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.io.IOException;

/**
 * Created by princesamee on 5/9/16.
 */
public class RankBasedGameSolverTestHelperTests {

    @DataProvider(name = "parallelVsSequentialTest")
    public Object[][] testGameParameters() {
        return new Object[][]{
                {
                        "productionCell.bic",
                        "../../../ltsa/dist/examples/Concurrency/productionCell.lts",
                        "ENV",
                        "RED_YELLOW_PARALLEL",
                        "RED_YELLOW_SEQ",
                        "SEQ",
                        "../../../ltsa/dist/examples/Concurrency/productionCell.result"},
        };
    }


    @Test(dataProvider = "parallelVsSequentialTest")
    private void paralleleqseqTest(String testName, String filename, String mutName, String expName,
                              String controllerName, String controllerGoalName, String resultFileName) throws
            Exception, IOException {
        LTS exp = LTSTestHelper.getExpected(filename, expName);
        LTS mut = LTSTestHelper.getMut(filename, mutName, controllerName,
                controllerGoalName);
        System.gc();
        Assert.assertTrue(mut != null);
        MTSAdapter<Long, String> mutAdapter = new MTSAdapter<Long, String>(mut);
        MTSAdapter<Long, String> expAdapter = new MTSAdapter<Long, String>(exp);
        LTSSimulationSemantics simulationSemantics =
                new LTSSimulationSemantics();
        Assert.assertTrue(simulationSemantics.isARefinement(mutAdapter, expAdapter));
        Assert.assertTrue(simulationSemantics.isARefinement(expAdapter, mutAdapter));
    }

}
