package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.AbstractionMode;

public class HeuristicFactory {

    private HeuristicFactory() {
    }

    public static <State, Action> ExplorationHeuristic<State, Action> create(HeuristicConfig cfg) {
        ExplorationHeuristic
        if (cfg.mode == AbstractionMode.ML_model){
            heuristic = new OpenSetExplorationHeuristic<>(this, ml_modelPath);
            //TODO divide between OpenSet / TransitionComparison models
            // i.e., sort transitions by something (ex.ranking) or by comparison
//            heuristic = new TransitionComparisonHeuristic<>(this, ml_modelPath, threshold);
        } else if (cfg.mode == AbstractionMode.Two_ML_models) {
            heuristic = new TransitionComparisonMultipleModelsHeuristic<>(this, ml_sameOrigin_modelPath,
                    ml_differentOrigin_modelPath, threshold);
        } else {
            heuristic = new OpenSetExplorationHeuristic<>(this, mode);
        }
    }

//    private void setupHeuristic() {
//        // FIXME, this is only done here until it can be chosen from the FSP instead of hardcoded
////        mode = AbstractionMode.Two_ML_models;
////        mode = AbstractionMode.ML_model;
////        ml_modelPath = "src/main/resources/models/gridworld-basic_dqn_agent_e1000.onnx";
        if (mode == AbstractionMode.ML_model){
            heuristic = new OpenSetExplorationHeuristic<>(this, ml_modelPath);
            //TODO divide between OpenSet / TransitionComparison models
            // i.e., sort transitions by something (ex.ranking) or by comparison
//            heuristic = new TransitionComparisonHeuristic<>(this, ml_modelPath, threshold);
        } else if (mode == AbstractionMode.Two_ML_models) {
//            DirectedControllerSynthesisGR1.ml_differentOrigin_modelPath =
//                    "src/main/resources/models/BW-3-3_pairwise_diff_origin_02_06_2025_RF.onnx";
//            DirectedControllerSynthesisGR1.ml_sameOrigin_modelPath =
//                    "src/main/resources/models/BW-3-3_pairwise_same_origin_02_06_2025_RF.onnx";
            heuristic = new TransitionComparisonMultipleModelsHeuristic<>(this, ml_sameOrigin_modelPath,
                    ml_differentOrigin_modelPath, threshold);
        } else {
            heuristic = new OpenSetExplorationHeuristic<>(this, mode);
        }
//    }

    // Configuration class for heuristic settings
    public static class HeuristicConfig {
        public AbstractionMode mode = AbstractionMode.Ready;
        public String ml_modelPath = "";
        public String ml_sameOrigin_modelPath = "";
        public String ml_differentOrigin_modelPath = "";
        public double threshold = 0.5;

        public HeuristicConfig() {
            // Default constructor, can be improved to load from file or parameters
        }
    }
}
