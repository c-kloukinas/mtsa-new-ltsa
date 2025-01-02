package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.abstraction;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.DirectedControllerSynthesisBlocking;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.blocking.HAction;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ltsa.ac.ic.doc.mtstools.util.fsp.AutomataToMTSConverter;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;

import java.util.*;

public class MLModelHeuristic<State, Action> implements Abstraction<State, Action> {
    private final DirectedControllerSynthesisBlocking<State, Action> dcs;
    private final List<LTSAdapter<State, Action>> ltssAdapters;
    private final List<String> rolesEncoder;
    private final List<String> actionEncoder;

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
        transitionsRanking = new HashMap<>();

        // Roles
        ltssAdapters = new ArrayList<>();
        Set<String> allAbstractRoles = new HashSet<>();
        for (int i = 0; i < dcs.ltss.size(); i++) {
            LTS<State, Action> lts = dcs.ltss.get(i);
            LTSAdapter<State, Action> ltsAdapter;

            if(lts instanceof MarkedLTSImpl){
                Fluent fluent = ((MarkedLTSImpl<State, Action>) lts).getFluent();
                MTS<Long, String> modelFrom = ControllerUtils.getModelFrom(fluent);
                CompactState automataWithRoles = MTSToAutomataConverter.getInstance()
                        .convert(modelFrom, fluent.getName(), true);

                LTSAdapter<Long, String> ltsA = new LTSAdapter<>(AutomataToMTSConverter.getInstance()
                                .convert(automataWithRoles), MTS.TransitionType.REQUIRED);
                ltsA.stateToSubmachine = automataWithRoles.getStateToSubmachine();
                ltsAdapter = (LTSAdapter<State, Action>) ltsA;

            } else if (lts instanceof LTSAdapter){
                ltsAdapter = (LTSAdapter<State, Action>) lts;
            } else {
                throw new IllegalArgumentException("LTS type not supported");
            }

            ltssAdapters.add(ltsAdapter);
            // add the abstract version of the role (without index)
            for (String role : ltsAdapter.stateToSubmachine.values()) {
                allAbstractRoles.add(removeIndexFrom(role));
            }
        }

        // add the abstract roles alphabetically
        rolesEncoder = new ArrayList<>(new TreeSet<>(allAbstractRoles));

        // Abstract actions
        Set<String> allActions = new HashSet<>();
        for (LTSAdapter<State, Action> lts : ltssAdapters) {
            for (Action action : lts.getActions()) {
                String abstractAction = removeIndexFrom(action.toString());
                if (abstractAction.equals("tau")) continue; // TODO NEXT add tau to the FeatureCalculator so it appears in the train data
                allActions.add(abstractAction);
            }
        }
        // add the abstract actions alphabetically
        actionEncoder = new ArrayList<>(new TreeSet<>(allActions));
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

        int predictedRanking = 1; // Ranking is between 0 (best) and 1 (worst) (both inclusive)

        try {
            // predict ranking
            ArrayList<Float> features = extractFeatures(compostate, action, child);

            float [][] featureVector = new float[1][features.size()]; // TODO receive the expected size from the model?
            // TODO we have to be careful because of new "not seen" roles will change the size of the feature vector
            //  this should not happen with our benchmark but it is a restriction
            for (int i = 0; i < features.size(); i++) {
                featureVector[0][i] = features.get(i);
            }

            // call the model
            OnnxTensor inputTensor = OnnxTensor.createTensor(this.ortEnv, featureVector);
            OnnxTensor tRes = (OnnxTensor)session.run(Collections.singletonMap("float_input", inputTensor)).get(0);
            float[][] res = (float[][])tRes.getValue();
            float predictedRankingFloat = res[0][0];
            // TODO check this, it's mostly because HDist uses integers
            // convert from a float between 0 and 1 to an int between 0 and 100000
            predictedRanking = (int) (predictedRankingFloat * 100000);

        } catch (OrtException e) {
            System.err.println("Error: " + e.getMessage() + "\npredicting ranking for transition " + action.toString()
                    + " from compostate " + compostate.toString() + " to compostate " + child.toString());
            e.printStackTrace();
        }

        transitionsRanking.put(transitionRep, predictedRanking);
        return predictedRanking;
    }

    private ArrayList<Float> extractFeatures(Compostate<State, Action> parent,
                                             HAction<Action> action, Compostate<State, Action> child) {
        ArrayList<String> featuresNames = new ArrayList<>();
        ArrayList<Float> features = new ArrayList<>();
        // Ejemplo para BW

        // "usual" features ************
        // is_controllable_action, is_uncontrollable_state, is_uncontrollable_child, child_is_deadlock, action_has_index,
        featuresNames.add("is_controllable_action");
        features.add((action.isControllable()) ? 1.0f : 0.0f); // is_controllable_action
        featuresNames.add("is_uncontrollable_state");
        features.add((parent.isControlled()) ? 0.0f : 1.0f); // is_uncontrollable_state
        featuresNames.add("is_uncontrollable_child");
        features.add((child.isControlled()) ? 0.0f : 1.0f); // is_uncontrollable_child
        featuresNames.add("child_is_deadlock");
        features.add((child.isDeadlock()) ? 1.0f : 0.0f); // child_is_deadlock
        featuresNames.add("action_has_index");
        features.add((actionHasIndex(action)) ? 1.0f : 0.0f); // action_has_index

        // ternary binned abstract roles for parent, child and "local" ************
        // for each lts get the submachine (role) for the parent and child
        ArrayList<String> roles_parent = new ArrayList<>();
        ArrayList<String> roles_child = new ArrayList<>();
        ArrayList<String> roles_local = new ArrayList<>(); //only machines that changed roles between parent and child

        for (int i = 0; i < ltssAdapters.size(); i++) {
            LTSAdapter<State, Action> ltsAdapter = ltssAdapters.get(i);

            String stateRole = ltsAdapter.stateToSubmachine.get(getIntStateOfSubmachine(parent, i));
            roles_parent.add(stateRole);

            String childRole = ltsAdapter.stateToSubmachine.get(getIntStateOfSubmachine(child, i));
            roles_child.add(childRole);

            if(!stateRole.equals(childRole)){
                roles_local.add(stateRole);
            }
        }

        //abstract_state__Crew_Accepted,
        //abstract_state__Crew_Assigned,
        //abstract_state__Crew_Crew-Pending,
        //abstract_state__Crew_Rejected,
        //abstract_state__Document_Count,
        //abstract_state__Document_Count-Document,
        //abstract_state__Document_Rejected,
        //abstract_state__F_s0,
        //abstract_state__F_s1,
        ArrayList<Float> encodedRoles_parent = binarizeAndEncodeRoles(roles_parent, "abstract_state", featuresNames);
        features.addAll(encodedRoles_parent);

        //abstract_child__Crew_Accepted,
        //abstract_child__Crew_Assigned,
        //abstract_child__Crew_Crew-Pending,
        //abstract_child__Crew_Rejected,
        //abstract_child__Document_Count,
        //abstract_child__Document_Count-Document,
        //abstract_child__Document_Rejected,
        //abstract_child__F_s0,
        //abstract_child__F_s1,
        ArrayList<Float> encodedRoles_child = binarizeAndEncodeRoles(roles_child, "abstract_child", featuresNames);
        features.addAll(encodedRoles_child);

        //abstract_child_local__Crew_Accepted,
        //abstract_child_local__Crew_Assigned,
        //abstract_child_local__Crew_Crew-Pending,
        //abstract_child_local__Crew_Rejected,
        //abstract_child_local__Document_Count,
        //abstract_child_local__Document_Count-Document,
        //abstract_child_local__Document_Rejected,
        //abstract_child_local__F_s0,
        //abstract_child_local__F_s1,
        ArrayList<Float> encodedRoles_local = binarizeAndEncodeRoles(roles_local, "abstract_child_local", featuresNames);
        features.addAll(encodedRoles_local);

        // one-hot encoded abstract action
        //abstract_action_accept,
        //abstract_action_approve,
        //abstract_action_assign,
        //abstract_action_refuse,
        //abstract_action_reject
        ArrayList<Float> encodedAction = encodeAction(action.getAction(), featuresNames);
        features.addAll(encodedAction);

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

    private ArrayList<Float> binarizeAndEncodeRoles(ArrayList<String> roles, String namePrefix, ArrayList<String> featuresNames){
        HashMap<String, Integer> roleCounts = new HashMap<>();
        for (String abstractRole : rolesEncoder) {
            roleCounts.put(abstractRole, 0);
        }

        for (String role : roles) {
            String abstractRole = removeIndexFrom(role);
            roleCounts.put(abstractRole, roleCounts.get(abstractRole) + 1);
        }

        // encode to columns, in alphabetical order
        ArrayList<Float> encodedRoles = new ArrayList<>();

        TreeSet<String> keysOrdered = new TreeSet<>(roleCounts.keySet());

        //TODO delete, this is for debugging:
        // assert the keys are in order
        List<String> correctOrder = List.of("Crew_Accepted", "Crew_Assigned", "Crew_Crew-Pending", "Crew_Rejected",
                "Document_Count", "Document_Count-Document", "Document_Rejected", "F_s0", "F_s1");
        assert keysOrdered.equals(new TreeSet<>(correctOrder));

        for (String role : keysOrdered) {
            if (role.contains("ERROR")) continue; // TODO: the model never sees the ERROR role, is that ok?

            featuresNames.add(namePrefix + "__" + role);
            Integer amount = roleCounts.get(role);
            if(amount > 1){
                encodedRoles.add(2.0f); // +1 is encoded as 2
            } else {
                encodedRoles.add((float) amount); //0 or 1
            }
        }

        return encodedRoles;
    }

    private ArrayList<Float> encodeAction(Action action, ArrayList<String> featuresNames){
        String actionStr = action.toString();

        ArrayList<Float> encodedAction = new ArrayList<>();
        for (String abstractAction : actionEncoder) {
            featuresNames.add("abstract_action_" + abstractAction);
            if (abstractAction.equals(actionStr)) {
                encodedAction.add(1.0f);
            } else {
                encodedAction.add(0.0f);
            }
        }
        return encodedAction;
    }

    private String removeIndexFrom(String role){
        // Removes the index (any number after a dot), used to abstract the roles and actions
        return role.replaceAll("\\.\\d", "");
    }
}
