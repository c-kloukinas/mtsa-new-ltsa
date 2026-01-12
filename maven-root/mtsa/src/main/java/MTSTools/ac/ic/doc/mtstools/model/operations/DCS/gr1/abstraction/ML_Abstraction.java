package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

/**
 * Shared ML abstraction: centralizes ONNX session handling, feature calculator and
 * action encoding utilities used by the ML-based abstractions.
 */
public abstract class ML_Abstraction<State, Action> implements OneCompostateAbstraction<State, Action> {
    protected final DirectedControllerSynthesisGR1<State, Action> dcs;
    protected final DCSFeatureCalculator<State, Action> featureCalculator;
    protected final String modelName;

    protected OrtEnvironment ortEnv;
    protected OrtSession.SessionOptions opts;
    protected OrtSession session;

    protected ML_Abstraction(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        this.ortEnv = null;
        this.opts = null;
        this.session = null;
        this.modelName = modelPath == null ? "" : modelPath.substring(Math.max(0, modelPath.lastIndexOf("/") + 1));
        loadModelFromPath(modelPath);

        this.dcs = dcs;
        this.featureCalculator = new DCSFeatureCalculator<>(dcs, session, modelName);
    }

    protected void loadModelFromPath(String modelPath) {
        if (modelPath != null && !modelPath.isEmpty()) {
            ortEnv = OrtEnvironment.getEnvironment();
            opts = new OrtSession.SessionOptions();
            try {
                opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT);
                session = ortEnv.createSession(modelPath);
            } catch (OrtException e) {
                throw new RuntimeException(e);
            }
        }
    }

    // Protected getters for subclasses
    protected OrtSession getSession() {
        return session;
    }

    protected OrtEnvironment getOrtEnv() {
        return ortEnv;
    }

    protected DCSFeatureCalculator<State, Action> getFeatureCalculator() {
        return featureCalculator;
    }

    protected String getModelName() {
        return modelName;
    }
}
