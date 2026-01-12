package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Status;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;

import java.util.*;

public class DCSFeatureCalculator<State, Action> {
    private final DirectedControllerSynthesisGR1<State, Action> dcs;
    private final Set<String> allAbstractRoles;
    private final List<String> allAbstractActions;

    private List<Set<Action>> ltsActions;
    private List<HashMap<Integer, String>> ltsRoles;

    public DCSFeatureCalculator(DirectedControllerSynthesisGR1<State, Action> dcs){
        this.dcs = dcs;

        // Roles
        ltsActions = new ArrayList<>();
        ltsRoles = new ArrayList<>();
        retrieveLTSsActionsAndRoles();

        // add the abstract version of the role (without index)
        allAbstractRoles = new HashSet<>();
        for (HashMap<Integer, String> stateToRole : ltsRoles) {
            for (String role : stateToRole.values()) {
                String abstractRole = removeIndexFrom(role);
                allAbstractRoles.add(abstractRole);
            }
        }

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
        this.allAbstractActions = new ArrayList<>(new TreeSet<>(allActions));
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


    public LinkedHashMap<String, Float> extractTransitionFeatures(Transition<State, Action> transition){
        Compostate<State, Action> parent = transition.getState();
        HAction<Action> action = transition.getAction();
        Compostate<State, Action> successor = transition.getSuccessor();

        // Basic features (always include the full set returned by extractTransitionBasicFeatures)
        HashMap<String, Float> basicFeatures = extractTransitionBasicFeatures(transition);

        // ternary binned abstract roles for parent, successor and "local" ************
        // for each lts get the submachine (role) for the parent and successor
        ArrayList<String> roles_parent = new ArrayList<>();
        ArrayList<String> roles_successor = new ArrayList<>();
        ArrayList<String> roles_local = new ArrayList<>(); //only machines that changed roles between parent and successor

        for (int i = 0; i < ltsRoles.size(); i++) {
            HashMap<Integer, String> stateToRole = ltsRoles.get(i);

            String stateRole = stateToRole.get(getIntStateOfSubmachine(parent, i));
            roles_parent.add(stateRole);

            String successorRole = stateToRole.get(getIntStateOfSubmachine(successor, i));
            roles_successor.add(successorRole);

            if(!stateRole.equals(successorRole)){
                roles_local.add(successorRole);
            }
        }

        HashMap<String, Float> encodedRoles_parent = binarizeAndEncodeRoles(roles_parent, "abstract_state");
        HashMap<String, Float> encodedRoles_successor = binarizeAndEncodeRoles(roles_successor, "abstract_successor");
        HashMap<String, Float> encodedRoles_local = binarizeAndEncodeRoles(roles_local, "abstract_successor_local");

        HashMap<String, Float> encodedAction = encodeAction(action.getAction());

        // Merge maps into a sorted map (alphabetical keys). They should not overlap in keys.
        TreeMap<String, Float> sorted = new TreeMap<>();
        sorted.putAll(encodedRoles_parent);
        sorted.putAll(encodedRoles_successor);
        sorted.putAll(encodedRoles_local);
        sorted.putAll(encodedAction);
        sorted.putAll(basicFeatures);

        // Preserve sorted iteration order using LinkedHashMap (LinkedHashMap extends HashMap)
        LinkedHashMap<String, Float> featuresMap = new LinkedHashMap<>();
        featuresMap.putAll(sorted);

        return featuresMap;
    }


    public LinkedHashMap<String, Float> getCompostateRolesAbstraction(Compostate<State, Action> compostate){
        // ternary binned abstract roles for parent ************
        // for each lts get the submachine (role) for the parent
        ArrayList<String> roles_parent = new ArrayList<>();

        for (int i = 0; i < ltsRoles.size(); i++) {
            HashMap<Integer, String> stateToRole = ltsRoles.get(i);

            String stateRole = stateToRole.get(getIntStateOfSubmachine(compostate, i));
            roles_parent.add(stateRole);
        }

        HashMap<String, Float> encodedRoles_parent = binarizeAndEncodeRoles(roles_parent, "abstract_state"
        );
        // Merge maps into a sorted map (alphabetical keys). They should not overlap in keys.
        TreeMap<String, Float> sorted = new TreeMap<>();
        sorted.putAll(encodedRoles_parent);
        // Preserve sorted iteration order using LinkedHashMap (LinkedHashMap extends HashMap)
        LinkedHashMap<String, Float> featuresMap = new LinkedHashMap<>();
        featuresMap.putAll(sorted);
        return featuresMap;
    }

    private HashMap<String, Float> extractTransitionBasicFeatures(Transition<State, Action> transition) {
        HashMap<String, Float> basicFeatures = new HashMap<>();

        basicFeatures.put("is_controllable_action", (transition.getAction().isControllable()) ? 1.0f : 0.0f);
        basicFeatures.put("is_uncontrollable_state", (transition.getState().isControlled()) ? 0.0f : 1.0f);
        basicFeatures.put("is_uncontrollable_successor", (transition.getSuccessor().isControlled()) ? 0.0f : 1.0f);
        basicFeatures.put("successor_is_deadlock", (transition.getSuccessor().isDeadlock()) ? 1.0f : 0.0f);
        basicFeatures.put("successor_is_error", (transition.getSuccessor().isStatus(Status.ERROR)) ? 1.0f : 0.0f);
        // ^ this differs from the MonolithicFeatureCalculator definition of ERROR (it may cause problems?)
        basicFeatures.put("action_has_index", (actionHasIndex(transition.getAction())) ? 1.0f : 0.0f);

        return basicFeatures;
    }

    private Boolean actionHasIndex(HAction<Action> action){
        return action.toString().matches(".*\\d.*");
    }

    private Integer getIntStateOfSubmachine(Compostate<State, Action> compostate, int i) {
        Long stateOfSubmachine = (Long) compostate.getStates().get(i);
        return stateOfSubmachine.intValue();
    }

    private HashMap<String, Float> binarizeAndEncodeRoles(ArrayList<String> roles, String namePrefix){
        HashMap<String, Integer> roleCounts = new HashMap<>();
        for (String abstractRole : allAbstractRoles) {
            roleCounts.put(abstractRole, 0);
        }

        for (String role : roles) {
            String abstractRole = removeIndexFrom(role);
            if (roleCounts.containsKey(abstractRole)) {
                roleCounts.put(abstractRole, roleCounts.get(abstractRole) + 1);
            }
        }

        HashMap<String, Float> encodedRoles = new HashMap<>();

        for (String role : roleCounts.keySet()) {
            String featureName = namePrefix + "__" + role;
            Integer amount = roleCounts.get(role);
            float value;
            if(amount > 1){
                value = 2.0f; // +1 is encoded as 2
            } else {
                value = (float) amount; //0 or 1
            }
            encodedRoles.put(featureName, value);
        }

        return encodedRoles;
    }

    private HashMap<String, Float> encodeAction(Action action){
        String actionStr = removeIndexFrom(action.toString());

        HashMap<String, Float> encodedActions = new HashMap<>();
        for (String abstractActionName : allAbstractActions) {
            String featureName = "abstract_action_" + abstractActionName;
            float value;
            if (abstractActionName.equals(actionStr)) {
                value = 1.0f;
            } else {
                value = 0.0f;
            }
            encodedActions.put(featureName, value);
        }
        long count = encodedActions.values().stream().filter(v -> v == 1.0f).count();
        assert count <= 1 : "Action encoding has more/less than one 1.0f";
        return encodedActions;
    }

    private String removeIndexFrom(String str){
        // Removes the index (any number after a dot), used to abstract the roles and actions
        return str.replaceAll("\\.\\d+", "");
    }

}
