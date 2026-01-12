package IntegrationTests;

import ltsa.ui.LTSABatch;
import org.junit.Test;

public class TestAdhocML {

    @Test
    public void runLTSABatchMain() throws Exception {
        String[] args = new String[] {
                "-i", "src/main/resources/models/DP_monitored-2-3.fsp",
                "-c", "DirectedController",
//                "-o", "src/main/resources/models/DP_monitored-2-3.fsp",
                "--abstraction_mode", "ML_transition",
                "--ml_model", "src/main/resources/models/DP_monitored_05_01_2026_DT_controller_proj.onnx"
        };

        // Optional: set System properties or change working dir if LTSABatch expects relative paths.
        // System.setProperty("user.dir", new File(".").getAbsolutePath());

        LTSABatch.main(args);
    }
}
