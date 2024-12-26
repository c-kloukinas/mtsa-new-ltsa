package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.DirectedControllerSynthesisBlocking;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.HAction;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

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
//        loadModelFromPath(modelPath); // TODO uncomment this

        this.dcs = dcs;
        this.transitionsRanking = new HashMap<>();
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
            ArrayList<Float> features = extractFeatures(compostate, action, child);

            float [] featureVector = new float[features.size()]; // TODO receive the expected size from the model?
            // TODO we have to be careful because of new "not seen" roles will change the size of the feature vector
            //  this should not happen with our benchmark but it is a restriction
            for (int i = 0; i < features.size(); i++) {
                featureVector[i] = features.get(i);
            }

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

    private ArrayList<Float> extractFeatures(Compostate<State, Action> parent,
                                             HAction<Action> action, Compostate<State, Action> child) {
        ArrayList<Float> features = new ArrayList<>();
        // Ejemplo para BW

        // "usual" features ************
        // is_controllable_action, is_uncontrollable_state, is_uncontrollable_child, child_is_deadlock, action_has_index,
        features.add((action.isControllable()) ? 1.0f : 0.0f); // is_controllable_action
        features.add((parent.isControlled()) ? 0.0f : 1.0f); // is_uncontrollable_state
        features.add((child.isControlled()) ? 0.0f : 1.0f); // is_uncontrollable_child
        features.add((child.isDeadlock()) ? 1.0f : 0.0f); // child_is_deadlock
        features.add((actionHasIndex(action)) ? 1.0f : 0.0f); // action_has_index

        // ternary binned abstract roles for parent, child and "local" ************
        // for each lts get the submachine (role) for the parent and child
        List<LTS<State,Action>> ltss = dcs.ltss;
        ArrayList<String> roles_parent = new ArrayList<>();
        ArrayList<String> roles_child = new ArrayList<>();
        ArrayList<String> roles_local = new ArrayList<>(); //only machines that changed roles between parent and child
        for (int i = 0; i < ltss.size(); i++) {
            LTS<State, Action> lts = ltss.get(i);
            if(lts instanceof MarkedLTSImpl) continue;

            try{
                LTSAdapter<State, Action> ltsAdapter = (LTSAdapter<State, Action>) lts;

                // TODO NEXT: add ALL possible roles to the features, not only the ones that are present (with 0 as value)
                String stateRole = ltsAdapter.stateToSubmachine.get(getIntStateOfSubmachine(parent, i));
                roles_parent.add(stateRole);

                String childRole = ltsAdapter.stateToSubmachine.get(getIntStateOfSubmachine(child, i));
                roles_child.add(childRole);

                if(!stateRole.equals(childRole)){
                    roles_local.add(stateRole);
                }
            }
            catch (ClassCastException e){
                System.err.println("LTS: " + lts.toString() + " is not an LTSAdapter, cannot extract roles");
            }
        }

        //abstract_state__Document_Count-Document,
        //abstract_state__Crew_Crew-Pending,
        //abstract_state__F_s0,
        //abstract_state__Crew_Assigned,
        //abstract_state__Document_Count,
        //abstract_state__Crew_Rejected,
        //abstract_state__F_s1,
        //abstract_state__Document_Rejected,
        //abstract_state__Crew_Accepted,
        ArrayList<Float> encodedRoles_parent = binarizeAndEncodeRoles(roles_parent);
        features.addAll(encodedRoles_parent);

        //abstract_child__Document_Count-Document,
        //abstract_child__Crew_Crew-Pending,
        //abstract_child__F_s0,
        //abstract_child__Crew_Assigned,
        //abstract_child__Document_Rejected,
        //abstract_child__Crew_Accepted,
        //abstract_child__Document_Count,
        //abstract_child__Crew_Rejected,
        //abstract_child__F_s1,
        ArrayList<Float> encodedRoles_child = binarizeAndEncodeRoles(roles_child);
        features.addAll(encodedRoles_child);

        //abstract_child_local__Crew_Assigned,
        //abstract_child_local__Document_Rejected,
        //abstract_child_local__Crew_Accepted,
        //abstract_child_local__Document_Count,
        //abstract_child_local__Crew_Rejected,
        //abstract_child_local__Document_Count-Document,
        //abstract_child_local__Crew_Crew-Pending,
        //abstract_child_local__F_s1,
        //abstract_child_local__F_s0,
        ArrayList<Float> encodedRoles_local = binarizeAndEncodeRoles(roles_local);
        features.addAll(encodedRoles_local);

        // one-hot encoded abstract action
        //abstract_action_accept,
        //abstract_action_approve,
        //abstract_action_assign,
        //abstract_action_refuse,
        //abstract_action_reject

        //TODO


        return features;
    }

    // *** FUNCTIONS FOR FEATURE EXTRACTION ***
    private Boolean actionHasIndex(HAction<Action> action){
        return action.toString().matches(".*\\d.*");
    }

    private Integer getIntStateOfSubmachine(Compostate<State, Action> compostate, int i) {
        Long state_of_submachine = (Long) compostate.getStates().get(i);
        return state_of_submachine.intValue();
    }

    private ArrayList<Float> binarizeAndEncodeRoles(ArrayList<String> roles){
        HashMap<String, Integer> roleCounts = new HashMap<>();
        for (String role : roles) {
            if(!roleCounts.containsKey(role)){
                roleCounts.put(role, 1);
            } else {
                roleCounts.put(role, roleCounts.get(role) + 1);
            }
        }
        // encode to columns
        ArrayList<Float> encodedRoles = new ArrayList<>();
        for (String role : roleCounts.keySet()) {
            Integer amount = roleCounts.get(role);
            if(amount > 1){
                encodedRoles.add(2.0f); // +1 is encoded as 2
            } else {
                encodedRoles.add((float) amount); //0 or 1
            }
        }

        return encodedRoles;
    }
}
