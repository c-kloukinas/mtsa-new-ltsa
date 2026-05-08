package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.rankers.DefaultRanker;
import ai.onnxruntime.*;

import java.util.*;

public class ML_RA<State, Action> extends ML_Abstraction<State, Action> {
    private HashMap<String, Float> transitionsValues;
    private boolean evaluatingAState = false;
    private ReadyAbstraction<State, Action> readyAbstraction;
    private float threshold = 0.7f;

    public ML_RA(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        super(dcs, modelPath);
        transitionsValues = new HashMap<>();

        readyAbstraction = new ReadyAbstraction<>(dcs.ltss, dcs.defaultTargets, dcs.alphabet);
    }

    @Override
    public void eval(Compostate<State, Action> compostate) {
        if (!compostate.isEvaluated() && !evaluatingAState) {
            evaluatingAState = true;

            // eval with RA
            readyAbstraction.eval(compostate);

            // at this point compostate.recommendations has the RA results which are a tuple of ("type"?, depth)
            // sort them by "in_controller" first
            ArrayList<Recommendation<State, Action>> in_controller_recs = new ArrayList<>();
            ArrayList<Recommendation<State, Action>> out_controller_recs = new ArrayList<>();

            for (Recommendation<State, Action> rec : compostate.recommendations){
                HAction<Action> action = rec.getAction();
                Compostate<State, Action> successor = dcs.buildCompostate(compostate, action);
                compostate.addSuccessor(action, successor);

                Transition<State, Action> transition = new Transition<>(compostate, action, successor);
                // get the predicted probability of being in-controller for this transition
                float predictedValue = this.getPrediction(transition, true);

                if (predictedValue > threshold){
                    in_controller_recs.add(rec);
                } else {
                    out_controller_recs.add(rec);
                }
            }

            //
            ArrayList<Recommendation<State, Action>> finalRecs = new ArrayList<>();
            finalRecs.addAll(in_controller_recs);
            finalRecs.addAll(out_controller_recs);

            compostate.recommendations = finalRecs;
            compostate.initRecommendations();

            evaluatingAState = false;
        }
    }

    @Override
    protected float callModel(float[][] features, Transition<State, Action> transition, boolean inController) {
        float predictedValue = 0f;

        try (OnnxTensor inputTensor = OnnxTensor.createTensor(this.ortEnv, features);
             OrtSession.Result result = session.run(Collections.singletonMap("input", inputTensor))) {

            // Try several common output names produced by different export paths
            Optional<OnnxValue> optVal = result.get("output_probability");
            if (!optVal.isPresent()) optVal = result.get("output");
            if (!optVal.isPresent()) optVal = result.get("probabilities");
            if (!optVal.isPresent()) optVal = result.get("probability");

            // fallback: try some additional common names
            if (!optVal.isPresent()) {
                optVal = result.get("output_0");
            }
            if (!optVal.isPresent()) {
                optVal = result.get("output0");
            }
            if (!optVal.isPresent()) {
                optVal = result.get("prob_out");
            }

            if (!optVal.isPresent()) {
                System.err.println("Error: no usable output found in ONNX result when predicting for transition '" + transition + "'");
                return predictedValue;
            }

            OnnxValue value = optVal.get();

            // Handle different output value types
            if (value instanceof OnnxSequence) {
                // Previous code path: sequence with a map inside (skl2onnx sometimes returns this shape)
                OnnxSequence probSeq = (OnnxSequence) value;
                Object seqVal = probSeq.getValue().get(0);
                if (seqVal instanceof OnnxMap) {
                    OnnxMap probMap = (OnnxMap) seqVal;
                    @SuppressWarnings("unchecked")
                    Map<Long, Float> probabilities = (Map<Long, Float>) probMap.getValue();
                    Float p0 = probabilities.get(0L);
                    if (p0 != null) predictedValue = p0;
                }
            } else if (value instanceof OnnxMap) {
                // map directly
                OnnxMap probMap = (OnnxMap) value;
                @SuppressWarnings("unchecked")
                Map<Long, Float> probabilities = (Map<Long, Float>) probMap.getValue();
                Float p0 = probabilities.get(0L);
                if (p0 != null) predictedValue = p0;
            } else if (value instanceof OnnxTensor) {
                // Many exporters (PyTorch, sklearn) may produce a tensor. This tensor can be:
                // - probabilities with shape [batch, classes]
                // - logits with shape [batch, classes]
                // - a single probability per example with shape [batch, 1]
                OnnxTensor tensor = (OnnxTensor) value;
                Object tensorVal = tensor.getValue();

                if (tensorVal instanceof float[][]) {
                    float[][] arr = (float[][]) tensorVal;
                    if (arr.length > 0) {
                        float[] first = arr[0];
                        if (first.length == 1) {
                            // single-probability output (assume it's prob of class 1) -> return prob of class 0
                            predictedValue = 1f - first[0];
                        } else {
                            // multi-class output: check if values already look like probabilities (sum ~= 1)
                            float sum = 0f;
                            for (float v : first) sum += v;
                            if (Math.abs(sum - 1f) < 1e-3f) {
                                predictedValue = first[0];
                            } else {
                                // treat as logits -> apply softmax
                                double max = Double.NEGATIVE_INFINITY;
                                for (float v : first) if (v > max) max = v;
                                double expsum = 0d;
                                double[] expv = new double[first.length];
                                for (int i = 0; i < first.length; i++) {
                                    expv[i] = Math.exp(first[i] - max);
                                    expsum += expv[i];
                                }
                                double p0 = expv[0] / expsum;
                                predictedValue = (float) p0;
                            }
                        }
                    }
                } else if (tensorVal instanceof double[][]) {
                    double[][] arr = (double[][]) tensorVal;
                    if (arr.length > 0) {
                        double[] first = arr[0];
                        if (first.length == 1) {
                            predictedValue = 1f - (float) first[0];
                        } else {
                            double sum = 0d;
                            for (double v : first) sum += v;
                            if (Math.abs(sum - 1d) < 1e-6d) {
                                predictedValue = (float) first[0];
                            } else {
                                double max = Double.NEGATIVE_INFINITY;
                                for (double v : first) if (v > max) max = v;
                                double expsum = 0d;
                                double[] expv = new double[first.length];
                                for (int i = 0; i < first.length; i++) {
                                    expv[i] = Math.exp(first[i] - max);
                                    expsum += expv[i];
                                }
                                double p0 = expv[0] / expsum;
                                predictedValue = (float) p0;
                            }
                        }
                    }
                } else {
                    // other tensor types (long[], int[], etc.) -> try to extract first element as probability-like
                    try {
                        Object single = tensor.getValue();
                        if (single instanceof long[]) {
                            long[] a = (long[]) single;
                            if (a.length > 0) predictedValue = a[0];
                        }
                    } catch (Exception ignored) {
                    }
                }
            } else {
                System.err.println("Warning: unhandled OnnxValue type: " + value.getClass() + " for transition " + transition);
            }

        } catch (OrtException e) {
            System.err.println("Error: " + e.getMessage() + "\npredicting ranking for transition '" + transition + "'");
            e.printStackTrace();
        }

        // return requested class probability: by convention this method computed the
        // probability of class 0 (as in previous versions). If the caller requests
        // the probability of class 1 (inController==true), return the complement.
        if (inController) return 1f - predictedValue;
        return predictedValue;
    }

    /**
     * Get predicted probability for a transition.
     * @param transition transition to predict
     * @param inController if true, return probability of class 1 (in-controller), otherwise class 0
     * @return predicted probability for requested class
     */
    public float getPrediction(Transition<State, Action> transition, boolean inController){
        String transitionRep = transition.toString() + (inController ? ":1" : ":0");

        // if ranking was already predicted, return it
        if(transitionsValues.containsKey(transitionRep)){
            return transitionsValues.get(transitionRep);
        }

        // predict ranking
        LinkedHashMap<String, Float> featuresMap = featureCalculator.extractTransitionFeatures(transition);
        float[][] features = getFeatureVector(featuresMap);

        // call the model
        float predictedValue = callModel(features, transition, inController);
        transitionsValues.put(transitionRep, predictedValue);
        return predictedValue;
    }

    public float getInControllerProbability(Transition<State, Action> transition){
        // the transition should be in the cache, if not something went wrong
        String transitionRep = transition.toString() + ":1";
        if(!transitionsValues.containsKey(transitionRep)){
            System.err.println("Warning: Trying to get the predicted probability of a transition that was not predicted before: " + transition);
            // trigger prediction for in-controller probability
            getPrediction(transition, true);
        }
        return transitionsValues.get(transitionRep);
    }
}

