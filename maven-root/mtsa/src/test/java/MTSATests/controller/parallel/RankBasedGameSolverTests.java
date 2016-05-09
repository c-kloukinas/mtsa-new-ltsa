package MTSATests.controller.parallel;

/**
 * Created by princesamee on 5/6/16.
 */

import MTSAClient.ac.ic.doc.mtsa.MTSCompiler;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSSimulationSemantics;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.junit.runners.Parameterized;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import static org.testng.Assert.assertTrue;


@RunWith(Parameterized.class)
public class RankBasedGameSolverTests {
    private File inputLTS;


    public RankBasedGameSolverTests(File inputLTS) {
        this.inputLTS = inputLTS;
    }

    @Parameterized.Parameters
    public static List<File> controllerFiles() {
        return Arrays.asList(new File[]{
                new File("/home/princesamee/Documents/Facultad/MTSA/mtsa/maven-root/mtsa/src/test/java/ltsa/dist/examples/Concurrency/depots.lts"),
                new File("/home/princesamee/Documents/Facultad/MTSA/mtsa/maven-root/mtsa/src/test/java/ltsa/dist/examples/Concurrency/services.lts"),
                new File("/home/princesamee/Documents/Facultad/MTSA/mtsa/maven-root/mtsa/src/test/java/ltsa/dist/examples/Concurrency/2012-Biscotti.lts"),
                new File("/home/princesamee/Documents/Facultad/MTSA/mtsa/maven-root/mtsa/src/test/java/ltsa/dist/examples/Concurrency/productionCell.lts")
        });
    }

    @Test
    public void testSequentialEqParallel() throws Exception {

        MTS<Long, String> seqEnv = MTSCompiler.getInstance().compileMTS("SEQ", inputLTS);
        MTS<Long, String> parallelEnv = MTSCompiler.getInstance().compileMTS("PARALLEL", inputLTS);

        LTSSimulationSemantics simulationSemantics = new LTSSimulationSemantics();

        assertTrue(simulationSemantics.isARefinement(parallelEnv, seqEnv));
        assertTrue(simulationSemantics.isARefinement(seqEnv, parallelEnv));
    }
}
