package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.DirectedControllerSynthesisBlocking;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.HAction;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import java.util.Collections;
import java.util.HashMap;

public class MLModelHeuristic<State, Action> implements Abstraction<State, Action> {
    private final DirectedControllerSynthesisBlocking<State, Action> dcs;
    private OrtEnvironment ortEnv;
    private OrtSession.SessionOptions opts;
    private OrtSession session;
    private HashMap<String, Integer> transitionsRanking;

    public MLModelHeuristic(DirectedControllerSynthesisBlocking<State, Action> dcs, String modelPath) throws OrtException {
        ortEnv = null;
        opts = null;
        session = null;
        loadModelFromPath(modelPath);

        this.dcs = dcs;
    }

    public void loadModelFromPath(String modelPath) throws OrtException {
        if(!modelPath.isEmpty()) {
            ortEnv = OrtEnvironment.getEnvironment();
            opts = new OrtSession.SessionOptions();
            opts.setOptimizationLevel(OrtSession.SessionOptions.OptLevel.BASIC_OPT);
            session = ortEnv.createSession(modelPath);
        }
    }

    @Override
    public void eval(Compostate<State, Action> compostate) {
        if (!compostate.isEvaluated()) {
            compostate.setupRecommendations(); //initiliazing recommendations, necesary for compostates

            // explore HAction and children
            for(HAction<Action> action :compostate.getTransitions()){
                Compostate<State, Action> child = dcs.buildCompostate(compostate, action);

                int predicted_child_rank = this.predictRanking(compostate, action, child);

                // esto es bastante horrible
                HEstimate estimate = new HEstimate(1, new HDist(predicted_child_rank, 1));
                compostate.addRecommendation(action, estimate);
            }
            compostate.rankRecommendations(); // TODO esto ordena no controlable primero, cambiarlo?
            compostate.initRecommendations();
        }
    }

    private int predictRanking(Compostate<State, Action> compostate,
                                HAction<Action> action,
                                Compostate<State, Action> child){
        String transitionRep = compostate.toString() + " -- " + action.toString() + " --> " + child.toString();
        // if ranking was already predicted, return it
        if(transitionsRanking.containsKey(transitionRep)){
            return transitionsRanking.get(transitionRep);
        }

        int predictedRanking = Integer.MAX_VALUE;

        try {
            // predict ranking
            // TODO create a featurizer that calculates ALL the features for this transition
            //  that's including abstract states (roles binned ternary) columns
            float [] featureVector = new float[4]; // TODO change this to the actual number of features

            OnnxTensor inputTensor = OnnxTensor.createTensor(this.ortEnv, featureVector);
            OnnxTensor tRes = (OnnxTensor)session.run(Collections.singletonMap("X", inputTensor)).get(0);
            float[] res = (float[])tRes.getValue();

            predictedRanking = (int)res[0];

        } catch (OrtException e) {
            System.err.println("Error predicting ranking for transition " + action.toString()
                    + " from compostate " + compostate.toString() + " to compostate " + child.toString());
            e.printStackTrace();
        }

        transitionsRanking.put(transitionRep, predictedRanking);
        return predictedRanking;
    }
}
