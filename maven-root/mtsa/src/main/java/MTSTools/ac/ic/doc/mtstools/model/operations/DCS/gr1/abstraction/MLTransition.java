package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction.rankers.DefaultRanker;
import ai.onnxruntime.*;

import java.util.*;

public class MLTransition<State, Action> extends ML_Abstraction<State, Action> {
    private HashMap<String, Integer> transitionsRanking;
    private boolean evaluatingAState = false;

    public MLTransition(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        super(dcs, modelPath);
        transitionsRanking = new HashMap<>();
    }

    @Override
    public void eval(Compostate<State, Action> compostate) {
        if (!compostate.isEvaluated() && !evaluatingAState) {
            evaluatingAState = true;
            compostate.setupRecommendations(); //initiliazing recommendations, necesary for compostates

            // explore HAction and successors
            for(HAction<Action> action :compostate.getAvailableActions()){
                Compostate<State, Action> successor = dcs.buildCompostate(compostate, action);
                compostate.addSuccessor(action, successor);

                Transition<State, Action> transition = new Transition<>(compostate, action, successor);
                int predicted_rank = this.predictRanking(transition);

                // esto es bastante horrible
                HEstimate estimate = new HEstimate(1, new HDist(predicted_rank, 1));
                compostate.addRecommendation(new Recommendation<>(action, estimate, successor));
            }
            compostate.rankRecommendations(new DefaultRanker<>());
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

        // if caller requested probability of class 1 (inController), return complement
        if (inController) return 1f - predictedValue;
        return predictedValue;
    }

    public int predictRanking(Transition<State, Action> transition){
        String transitionRep = transition.toString();

        // if ranking was already predicted, return it
        if(transitionsRanking.containsKey(transitionRep)){
            return transitionsRanking.get(transitionRep);
        }

        // predict ranking
        LinkedHashMap<String, Float> featuresMap = featureCalculator.extractTransitionFeatures(transition);
        float[][] features = getFeatureVector(featuresMap);

        // call the model (default: return probability of class 0 to keep previous semantics)
        float predictedValue = callModel(features, transition, false);
        // TODO check this, it's mostly because HDist uses integers
        // convert from a float between 0 and 1 to an int between 0 and 10000
        int predictedRanking = (int) (predictedValue * 10000);

        transitionsRanking.put(transitionRep, predictedRanking);
        return predictedRanking;
    }

    public float getInControllerProbability(Transition<State, Action> transition){
        // the transition should be in the cache, if not something went wrong
        String transitionRep = transition.toString();
        if(!transitionsRanking.containsKey(transitionRep)){
            System.err.println("Warning: Trying to get the predicted probability of a transition that was not predicted before: " + transition);
//            throw new IllegalStateException("Trying to get the predicted probability of a transition that was not predicted before: " + transition);
            predictRanking(transition);
        }
        int predictedRanking = transitionsRanking.get(transitionRep);
        float predictedProba = 1f - (predictedRanking / 10000f);
        return predictedProba;
    }
}
