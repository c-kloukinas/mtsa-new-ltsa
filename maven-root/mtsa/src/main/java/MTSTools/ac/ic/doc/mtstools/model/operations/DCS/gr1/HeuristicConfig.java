package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.AbstractionMode;

public class HeuristicConfig {
    public AbstractionMode mode = AbstractionMode.Ready;
    public String ml_modelPath = "";
    public String ml_sameOrigin_modelPath = "";
    public String ml_differentOrigin_modelPath = "";
    public float threshold = 0.5F;
    public float seed = 42;

    private static HeuristicConfig instance = null;
    private HeuristicConfig() {
        mode = AbstractionMode.ML_transition;
//        ml_modelPath = "src/main/resources/models/DP_11_03_2026_RF_controller_proj.onnx";
        ml_modelPath = "src/main/resources/models/TA_08_04_2026_RF.onnx";
    }

    public static HeuristicConfig getInstance() {
        if (instance == null) {
            instance = new HeuristicConfig();
        }
        return instance;
    }

    public <State, Action> ExplorationHeuristic<State, Action> create(DirectedControllerSynthesisGR1<State, Action> dcs) {
        ExplorationHeuristic<State, Action> heuristic;
        switch (mode) {
            case ML_compostateConcrete:
            case ML_compostateFeatures:
            case ML_transition:
                heuristic = new TransitionsExplorationHeuristic<>(dcs, ml_modelPath, mode);
                break;
            case ML_transitionsComparison:
                heuristic = new TransitionComparisonHeuristic<>(dcs, ml_modelPath, threshold);
                break;
            case Two_ML_models:
                heuristic = new TransitionComparisonMultipleModelsHeuristic<>(dcs, ml_sameOrigin_modelPath,
                        ml_differentOrigin_modelPath, threshold);
                break;
            default:
                heuristic = new OpenSetExplorationHeuristic<>(dcs, mode);
                break;
        }
        // for debugging
//        mode = AbstractionMode.Random;
//        heuristic = new TransitionsExplorationHeuristic(dcs, mode);
        return heuristic;
    }

}
