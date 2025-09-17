package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Status;
import ai.onnxruntime.OnnxModelMetadata;
import ai.onnxruntime.OrtException;
import ai.onnxruntime.OrtSession;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;

import java.util.*;

public class DCSFeatureCalculator<State, Action> {
    private final DirectedControllerSynthesisGR1<State, Action> dcs;
    private final List<String> stateRolesEncoder;
    private final List<String> childRolesEncoder;
    private final List<String> localChildRolesEncoder;
    private final List<String> actionEncoder;
    private final List<String> basicFeaturesEncoder;
    private String modelName = "";

    private List<Set<Action>> ltsActions;
    private List<HashMap<Integer, String>> ltsRoles;

    private ArrayList<String> featureNamesForDebug;
    private Boolean printFeatures = true;
    private String[] modelFeatureNames;
    private HashSet<String> modelStateRoles;
    private HashSet<String> modelChildRoles;
    private HashSet<String> modelLocalChildRoles;
    private HashSet<String> modelActions;
    private HashSet<String> modelBasicFeatures;

    public DCSFeatureCalculator(DirectedControllerSynthesisGR1<State, Action> dcs){
        this.dcs = dcs;

        // Roles
        ltsActions = new ArrayList<>();
        ltsRoles = new ArrayList<>();
        retrieveLTSsActionsAndRoles();

        // add the abstract version of the role (without index)
        Set<String> allAbstractRoles = new HashSet<>();
        for (HashMap<Integer, String> stateToRole : ltsRoles) {
            for (String role : stateToRole.values()) {
                String abstractRole = removeIndexFrom(role);
                allAbstractRoles.add(abstractRole);
            }
        }

        // add the abstract roles alphabetically
        stateRolesEncoder = new ArrayList<>(new TreeSet<>(allAbstractRoles));
        childRolesEncoder = new ArrayList<>(stateRolesEncoder); // same roles for parent, child and local child
        localChildRolesEncoder = new ArrayList<>(stateRolesEncoder);

        // Abstract actions
        Set<String> allActions = new HashSet<>();
        for (Set<Action> actions : ltsActions) {
            for (Action action : actions) {
                String abstractAction = removeIndexFrom(action.toString());
                if (abstractAction.equals("tau")) continue; // TODO add tau to the FeatureCalculator so it appears in the train data
                allActions.add(abstractAction);
            }
        }
        // add the abstract actions alphabetically
        actionEncoder = new ArrayList<>(new TreeSet<>(allActions));

        // Basic features
        basicFeaturesEncoder = new ArrayList<>();  // TODO test this when there's no model
    }

    public DCSFeatureCalculator(DirectedControllerSynthesisGR1<State, Action> dcs, OrtSession session, String modelName){
        this.dcs = dcs;
        this.modelName = modelName;

        // Roles
        ltsActions = new ArrayList<>();
        ltsRoles = new ArrayList<>();
        retrieveLTSsActionsAndRoles();

        // TODO ok using only the models features?
        modelFeatureNames = getModelFeatureNames(session);
        // use the model feature names to get the roles, actions and basic features
        parseModelFeatureNames(modelFeatureNames);

        // Basic features
        basicFeaturesEncoder = new ArrayList<>(new TreeSet<>(modelBasicFeatures)); // sort alphabetically

        // Actions
        actionEncoder = new ArrayList<>(new TreeSet<>(modelActions));

        // Roles
        stateRolesEncoder = new ArrayList<>(new TreeSet<>(modelStateRoles));
        childRolesEncoder = new ArrayList<>(new TreeSet<>(modelChildRoles));
        localChildRolesEncoder = new ArrayList<>(new TreeSet<>(modelLocalChildRoles));
    }

    private void parseModelFeatureNames(String[] modelFeatureNames) {
        modelBasicFeatures = new HashSet<>();
        modelActions = new HashSet<>();

        modelStateRoles = new HashSet<>();
        modelChildRoles = new HashSet<>();
        modelLocalChildRoles = new HashSet<>();

        for (String featureName : modelFeatureNames) {
            if (featureName.startsWith("abstract_state__")) {
                String role = featureName.trim().replace("abstract_state__", "");
                modelStateRoles.add(role);
            }
            else if (featureName.startsWith("abstract_child__")) {
                String role = featureName.trim().replace("abstract_child__", "");
                modelChildRoles.add(role);
            }
            else if (featureName.startsWith("abstract_child_local__")) {
                String role = featureName.trim().replace("abstract_child_local__", "");
                modelLocalChildRoles.add(role);
            }
            else if (featureName.startsWith("abstract_action_")) {
                String action = featureName.trim().replace("abstract_action_", "");
                modelActions.add(action);
            }
            else if (!featureName.startsWith("abstract_")) {
                modelBasicFeatures.add(featureName.trim());
            }
        }
    }

    private void retrieveLTSsActionsAndRoles() {
        for (int i = 0; i < dcs.ltss.size(); i++) {
            LTS<State, Action> lts = dcs.ltss.get(i);
            LTSAdapter<State, Action> ltsAdapter;
            Set<Action> actions;
            HashMap<Integer, String> stateToRole;

            if(lts instanceof MarkedLTSImpl){
                MarkedLTSImpl<State, Action> markedLTS = (MarkedLTSImpl<State, Action>) lts;

                if(markedLTS.getFluent() == null){
                    actions = markedLTS.getActions();
                    stateToRole = new HashMap<>();
                    // add all marked states as the submachine "marked" and the rest as "not-marked"
                    for (State state : markedLTS.getStates()) {
                        Integer stateAsInt = ((Long) state).intValue();
                        stateToRole.put(stateAsInt, markedLTS.getMarkedStates().contains(state) ? "marked" : "not-marked");
                    }

                } else {
                    Fluent fluent = markedLTS.getFluent();
                    MTS<Long, String> modelFrom = ControllerUtils.getModelFrom(fluent);
                    CompactState automataWithRoles = MTSToAutomataConverter.getInstance()
                            .convert(modelFrom, fluent.getName(), true);

                    actions = markedLTS.getActions();
                    stateToRole = automataWithRoles.getStateToRoleMap();
                }

            } else if (lts instanceof LTSAdapter){
                ltsAdapter = (LTSAdapter<State, Action>) lts;
                actions = ltsAdapter.getActions();
                stateToRole = ltsAdapter.buildStateToRoleMap();
            } else {
                throw new IllegalArgumentException("LTS type not supported");
            }

            ltsActions.add(actions);
            ltsRoles.add(stateToRole);
        }
    }

    private static String[] getModelFeatureNames(OrtSession session) {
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

    public ArrayList<Float> extractTransitionFeatures(Transition<State, Action> transition){
        Compostate<State, Action> parent = transition.getState();
        HAction<Action> action = transition.getAction();
        Compostate<State, Action> child = transition.getChild();

        ArrayList<String> featureNames = new ArrayList<>();
        ArrayList<Float> features = new ArrayList<>();
        // Ejemplo para BW

        // "basic" features ************
        HashMap<String, Float> basicFeatures = extractTransitionBasicFeatures(transition);
        for (String featureName : modelBasicFeatures){
            featureNames.add(featureName);
            Float value = basicFeatures.getOrDefault(featureName, 0.0f); // default to 0.0f if not present
            features.add(value);
        }

        // ternary binned abstract roles for parent, child and "local" ************
        // for each lts get the submachine (role) for the parent and child
        ArrayList<String> roles_parent = new ArrayList<>();
        ArrayList<String> roles_child = new ArrayList<>();
        ArrayList<String> roles_local = new ArrayList<>(); //only machines that changed roles between parent and child

        for (int i = 0; i < ltsRoles.size(); i++) {
            HashMap<Integer, String> stateToRole = ltsRoles.get(i);

            String stateRole = stateToRole.get(getIntStateOfSubmachine(parent, i));
            roles_parent.add(stateRole);

            String childRole = stateToRole.get(getIntStateOfSubmachine(child, i));
            roles_child.add(childRole);

            if(!stateRole.equals(childRole)){
                roles_local.add(childRole);
            }
        }

        ArrayList<Float> encodedRoles_parent = binarizeAndEncodeRoles(roles_parent, "abstract_state",
                featureNames, stateRolesEncoder);
        features.addAll(encodedRoles_parent);

        ArrayList<Float> encodedRoles_child = binarizeAndEncodeRoles(roles_child, "abstract_child",
                featureNames, childRolesEncoder);
        features.addAll(encodedRoles_child);

        ArrayList<Float> encodedRoles_local = binarizeAndEncodeRoles(roles_local, "abstract_child_local",
                featureNames, localChildRolesEncoder);
        features.addAll(encodedRoles_local);

        ArrayList<Float> encodedAction = encodeAction(action.getAction(), featureNames);
        features.addAll(encodedAction);

        featureNamesForDebug = featureNames;

        if (printFeatures){ // print only once # TODO move to constructor
            System.out.println("Model: " + modelName);
            System.out.println("Transition Features: " + featureNames);
            System.out.println("#Features (per transition): " + featureNames.size());
            printFeatures = false;
        }

        return features;
    }

    public ArrayList<Float> getCompostateRolesAbstraction(Compostate<State, Action> compostate){
        ArrayList<String> featureNames = new ArrayList<>();
        ArrayList<Float> features = new ArrayList<>();

        // ternary binned abstract roles for parent ************
        // for each lts get the submachine (role) for the parent
        ArrayList<String> roles_parent = new ArrayList<>();

        for (int i = 0; i < ltsRoles.size(); i++) {
            HashMap<Integer, String> stateToRole = ltsRoles.get(i);

            String stateRole = stateToRole.get(getIntStateOfSubmachine(compostate, i));
            roles_parent.add(stateRole);
        }

        ArrayList<Float> encodedRoles_parent = binarizeAndEncodeRoles(roles_parent, "abstract_state",
                featureNames, stateRolesEncoder);
        features.addAll(encodedRoles_parent);

        featureNamesForDebug = featureNames;

        if (printFeatures){ // print only once # TODO move to constructor
            System.out.println("Model: " + modelName);
            System.out.println("Compostate Roles Features: " + featureNames);
            System.out.println("#Features (per compostate): " + featureNames.size());
            printFeatures = false;
        }

        return features;
    }

    private HashMap<String, Float> extractTransitionBasicFeatures(Transition<State, Action> transition) {
        HashMap<String, Float> basicFeatures = new HashMap<>();

        basicFeatures.put("is_controllable_action", (transition.getAction().isControllable()) ? 1.0f : 0.0f);
        basicFeatures.put("is_uncontrollable_state", (transition.getState().isControlled()) ? 0.0f : 1.0f);
        basicFeatures.put("is_uncontrollable_child", (transition.getChild().isControlled()) ? 0.0f : 1.0f);
        basicFeatures.put("child_is_deadlock", (transition.getChild().isDeadlock()) ? 1.0f : 0.0f);
        basicFeatures.put("child_is_error", (transition.getChild().isStatus(Status.ERROR)) ? 1.0f : 0.0f);
        // ^ this differs from the MonolithicFeatureCalculator definition of ERROR (it may cause problems?)
        basicFeatures.put("action_has_index", (actionHasIndex(transition.getAction())) ? 1.0f : 0.0f);

        return basicFeatures;
    }

    public ArrayList<String> getFeatureNamesForDebug(){
        return featureNamesForDebug;
    }

    private Boolean actionHasIndex(HAction<Action> action){
        return action.toString().matches(".*\\d.*");
    }

    private Integer getIntStateOfSubmachine(Compostate<State, Action> compostate, int i) {
        Long stateOfSubmachine = (Long) compostate.getStates().get(i);
        return stateOfSubmachine.intValue();
    }

    private ArrayList<Float> binarizeAndEncodeRoles(ArrayList<String> roles, String namePrefix,
                                                    ArrayList<String> featuresNames, List<String> rolesEncoder){
        HashMap<String, Integer> roleCounts = new HashMap<>();
        for (String abstractRole : rolesEncoder) {
            roleCounts.put(abstractRole, 0);
        }

        for (String role : roles) {
            String abstractRole = removeIndexFrom(role);
            if (roleCounts.containsKey(abstractRole)) {
                roleCounts.put(abstractRole, roleCounts.get(abstractRole) + 1);
            }
        }

        // encode to columns, in alphabetical order
        ArrayList<Float> encodedRoles = new ArrayList<>();

        TreeSet<String> keysOrdered = new TreeSet<>(roleCounts.keySet());

        for (String role : keysOrdered) {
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
        String actionStr = removeIndexFrom(action.toString());

        ArrayList<Float> encodedAction = new ArrayList<>();
        for (String abstractAction : actionEncoder) {
            featuresNames.add("abstract_action_" + abstractAction);
            if (abstractAction.equals(actionStr)) {
                encodedAction.add(1.0f);
            } else {
                encodedAction.add(0.0f);
            }
        }
        long count = encodedAction.stream().filter(f -> f == 1.0f).count();
        assert count <= 1 : "Action encoding has more/less than one 1.0f";
        return encodedAction;
    }

    private String removeIndexFrom(String role){
        // Removes the index (any number after a dot), used to abstract the roles and actions
        return role.replaceAll("\\.\\d+", "");
    }

}
