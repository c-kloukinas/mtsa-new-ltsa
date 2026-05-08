package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import ai.onnxruntime.*;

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

    private ArrayList<String> modelFeatureNames;
    private boolean informedFeaturesOK = false;

    protected ML_Abstraction(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        this.ortEnv = null;
        this.opts = null;
        this.session = null;
        this.modelName = modelPath == null ? "" : modelPath.substring(Math.max(0, modelPath.lastIndexOf("/") + 1));
        loadModelFromPath(modelPath);

        this.dcs = dcs;
        this.featureCalculator = new DCSFeatureCalculator<>(dcs);

        // TODO ok using only the models features?
        modelFeatureNames = extractModelFeatureNames(session);
        System.out.println("Model feature names: " + modelFeatureNames);
    }

    public ArrayList<String> getModelFeatureNames() {
        return modelFeatureNames;
    }

    // inController: if true, return probability of class 1 (in-controller), otherwise class 0
    protected float callModel(float[][] features, Transition<State, Action> transition, boolean inController) {
        OnnxTensor inputTensor = null;
        OnnxTensor tRes = null;
        OrtSession.Result result = null;
        float predictedValue = 0f;

        try {
            inputTensor = OnnxTensor.createTensor(this.ortEnv, features);
            result = session.run(Collections.singletonMap("input", inputTensor));
            tRes = (OnnxTensor) result.get(0);

            Object value = tRes.getValue();

            if (value instanceof float[][]) {
                predictedValue = ((float[][]) value)[0][0];
            } else if (value instanceof float[]) {
                predictedValue = ((float[]) value)[0];
            } else if (value instanceof double[][]) {
                predictedValue = (float) ((double[][]) value)[0][0];
            } else if (value instanceof double[]) {
                predictedValue = (float) ((double[]) value)[0];
            } else if (value instanceof long[][]) {
                predictedValue = (float) ((long[][]) value)[0][0];
            } else if (value instanceof long[]) {
                predictedValue = (float) ((long[]) value)[0];
            } else if (value instanceof int[][]) {
                predictedValue = (float) ((int[][]) value)[0][0];
            } else if (value instanceof int[]) {
                predictedValue = (float) ((int[]) value)[0];
            } else {
                throw new IllegalStateException("Unexpected ONNX output type: " + (value != null ? value.getClass() : "null"));
            }
        } catch (OrtException e) {
            System.err.println("Error: " + e.getMessage() + "\npredicting ranking for transition '" + transition + "'");
            e.printStackTrace();
        }

        // the default extraction above returns the first scalar which historically represented
        // the probability of class 0. If the caller requests the probability of class 1,
        // return the complement (1 - p0). This keeps backward compatibility with existing
        // callers that expect the previous behavior.
        if (inController) {
            return 1f - predictedValue;
        }
        return predictedValue;
    }

    // java
    protected float[][] getFeatureVector(LinkedHashMap<String, Float> featureMap){
        float[][] featureVector;
        if (modelFeatureNames != null && !modelFeatureNames.isEmpty()) {
            featureVector = new float[1][modelFeatureNames.size()];
            int i = 0;
            for (String featureName : modelFeatureNames) {
                Float value = featureMap.getOrDefault(featureName, null);
                if (value == null) {
                    throw new IllegalArgumentException("Missing feature '" + featureName + "' in feature map");
                }
                featureVector[0][i] = value;
                i++;
            }
            if (!informedFeaturesOK){
                System.out.println("All features found for model input.");
                informedFeaturesOK = true;
            }
        } else {
            // Fallback: use all features in the provided featureMap order
            featureVector = new float[1][featureMap.size()];
            int i = 0;
            for (Float value : featureMap.values()) {
                featureVector[0][i] = value;
                i++;
            }
        }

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

    private ArrayList<String> extractModelFeatureNames(OrtSession session) {
        ArrayList<String> featureNames = new ArrayList<>();
        // get the feature names from the 'feature_names' metadata
        if (session != null) {
            try {
                OnnxModelMetadata metadata = session.getMetadata();
                String featureNamesString = String.valueOf(metadata.getCustomMetadataValue("feature_names"));
                // parse the feature names string (remove Optional[] and split by comma)
                if (featureNamesString != null && !featureNamesString.isEmpty()) {
                    featureNamesString = featureNamesString.replace("Optional[", "").replace("]", "");
                    for (String featureName : featureNamesString.split(",")) {
                        featureNames.add(featureName.trim());
                    }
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
