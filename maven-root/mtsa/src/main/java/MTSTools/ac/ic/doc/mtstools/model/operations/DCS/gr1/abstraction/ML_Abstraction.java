package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import ai.onnxruntime.OnnxModelMetadata;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import java.util.*;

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

    private String[] modelFeatureNames;

    protected ML_Abstraction(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        this.ortEnv = null;
        this.opts = null;
        this.session = null;
        this.modelName = modelPath == null ? "" : modelPath.substring(Math.max(0, modelPath.lastIndexOf("/") + 1));
        loadModelFromPath(modelPath);

        this.dcs = dcs;
        this.featureCalculator = new DCSFeatureCalculator<>(dcs);

        // TODO ok using only the models features?
        modelFeatureNames = getModelFeatureNames(session);
        System.out.println("Model feature names: " + Arrays.toString(modelFeatureNames));
    }

    public String[] getModelFeatureNames() {
        return modelFeatureNames;
    }

    protected float[][] getFeatureVector(LinkedHashMap<String, Float> featureMap){
        // with all features
        float[][] featureVector = new float[1][featureMap.size()];
        int i = 0;
        for (Float value : featureMap.values()) {
            featureVector[0][i] = value;
            i++;
        }
        // TODO filter only model features, sort by modelFeatureNames
        return featureVector;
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

    private String[] getModelFeatureNames(OrtSession session) {
        String[] featureNames = new String[0];
        // get the feature names from the 'feature_names' metadata
        if (session != null) {
            try {
                OnnxModelMetadata metadata = session.getMetadata();
                String featureNamesString = String.valueOf(metadata.getCustomMetadataValue("feature_names"));
                // parse the feature names string (remove Optional[] and split by comma)
                if (featureNamesString != null && !featureNamesString.isEmpty()) {
                    featureNamesString = featureNamesString.replace("Optional[", "").replace("]", "");
                    featureNames = featureNamesString.split(",");
                }
            } catch (OrtException e) {
                System.err.println("Error getting model's [" + session +
                        "] metadata 'feature_names': " + e.getMessage());
            }
        }
        return featureNames;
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
