package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;

import java.util.*;

public class MLPairwiseModelAbstraction<State, Action> {
    private final DirectedControllerSynthesisGR1<State, Action> dcs;
    private final DCSFeatureCalculator<State, Action> featureCalculator;

    private OrtEnvironment ortEnv;
    private OrtSession.SessionOptions opts;
    private OrtSession session;
    private HashMap<Pair<Transition<State, Action>, Transition<State, Action>>, Integer> cache;

    public MLPairwiseModelAbstraction(DirectedControllerSynthesisGR1<State, Action> dcs, String modelPath) {
        ortEnv = null;
        opts = null;
        session = null;
        loadModelFromPath(modelPath);

        this.dcs = dcs;
        this.featureCalculator = new DCSFeatureCalculator<>(dcs);

        cache = new HashMap<>();
    }

    private void loadModelFromPath(String modelPath) {
        if(!modelPath.isEmpty()) {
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

    public int compare(Transition<State, Action> t1, Transition<State, Action> t2){
        Pair<Transition<State, Action>, Transition<State, Action>> key = new Pair<>(t1, t2);
        if(cache.containsKey(key)){
            return cache.get(key);
        }
        Integer order = null;

        // TODO we could force the order when the child of one of the transitions is an error
        try {
            // predict ranking
            ArrayList<Float> features_t1 = featureCalculator.extractTransitionFeatures(t1);
            ArrayList<Float> features_t2 = featureCalculator.extractTransitionFeatures(t2);

            // features is a concatenation of both transitions features
            ArrayList<Float> features = new ArrayList<>();
            features.addAll(features_t1);
            features.addAll(features_t2);

            float [][] featureVector = new float[1][features.size()]; // TODO receive the expected size from the model?
            // TODO we have to be careful because of new "not seen" roles will change the size of the feature vector
            //  this should not happen with our benchmark but it is a restriction
            for (int i = 0; i < features.size(); i++) {
                featureVector[0][i] = features.get(i);
            }

            // call the model
            OnnxTensor inputTensor = OnnxTensor.createTensor(this.ortEnv, featureVector);
            OnnxTensor tRes = (OnnxTensor)session.run(Collections.singletonMap("float_input", inputTensor)).get(0);
            float predictedOrder = ((long[]) tRes.getValue())[0];
            order = Math.round(predictedOrder); // TODO we should not need to round the result

            // TODO safety check for the model: check if the inverted comparison gives the same result

        } catch (OrtException e) {
            System.err.println("Error: " + e.getMessage() + "\npredicting order between transitions" + t1 + " and " + t2);
            e.printStackTrace();
            //raise error
            System.exit(1);
        }

//        System.err.println("Predicted order between " + t1 + " and " + t2 + " is " + order);
        cache.put(key, order);

        return order;
    }


}
