package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MarkedLTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.Compostate;
import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import ltsa.ac.ic.doc.mtstools.util.fsp.MTSToAutomataConverter;
import ltsa.control.util.ControllerUtils;
import ltsa.lts.CompactState;

import java.util.*;

public class DCSFeatureCalculator<State, Action> {
    private final DirectedControllerSynthesisGR1<State, Action> dcs;
    private final List<String> rolesEncoder;
    private final List<String> actionEncoder;

    private List<Set<Action>> ltsActions;
    private List<HashMap<Integer, String>> ltsRoles;

    private ArrayList<String> featureNamesForDebug;
    private Boolean printFeatures = true;

    public DCSFeatureCalculator(DirectedControllerSynthesisGR1<State, Action> dcs){
        this.dcs = dcs;

        // Roles
        ltsActions = new ArrayList<>();
        ltsRoles = new ArrayList<>();
        Set<String> allAbstractRoles = new HashSet<>();
        for (int i = 0; i < dcs.ltss.size(); i++) {
            LTS<State, Action> lts = dcs.ltss.get(i);
            LTSAdapter<State, Action> ltsAdapter;
            Set<Action> actions;
            HashMap<Integer, String> stateToSubmachine;

            if(lts instanceof MarkedLTSImpl){
                MarkedLTSImpl<State, Action> markedLTS = (MarkedLTSImpl<State, Action>) lts;

                if(markedLTS.getFluent() == null){
                    actions = markedLTS.getActions();
                    stateToSubmachine = new HashMap<>();
                    // add all marked states as the submachine "marked" and the rest as "not-marked"
                    for (State state : markedLTS.getStates()) {
                        Integer stateAsInt = ((Long) state).intValue();
                        stateToSubmachine.put(stateAsInt, markedLTS.getMarkedStates().contains(state) ? "marked" : "not-marked");
                    }

                } else {
                    Fluent fluent = markedLTS.getFluent();
                    MTS<Long, String> modelFrom = ControllerUtils.getModelFrom(fluent);
                    CompactState automataWithRoles = MTSToAutomataConverter.getInstance()
                            .convert(modelFrom, fluent.getName(), true);

                    actions = markedLTS.getActions();
                    stateToSubmachine = automataWithRoles.getStateToSubmachine();
                }

            } else if (lts instanceof LTSAdapter){
                ltsAdapter = (LTSAdapter<State, Action>) lts;
                actions = ltsAdapter.getActions();
                stateToSubmachine = ltsAdapter.stateToSubmachine;
            } else {
                throw new IllegalArgumentException("LTS type not supported");
            }

            ltsActions.add(actions);
            ltsRoles.add(stateToSubmachine);
            // add the abstract version of the role (without index)
            for (String role : stateToSubmachine.values()) {
                allAbstractRoles.add(removeIndexFrom(role));
            }
        }

        // add the abstract roles alphabetically
        rolesEncoder = new ArrayList<>(new TreeSet<>(allAbstractRoles));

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
    }

    public String getRoleOfState(int ltsIndex, State state){
        int stateAsInt = ((Long) state).intValue();
        return ltsRoles.get(ltsIndex).get(stateAsInt);
    }

    public String getRoleOfState(int ltsIndex, int stateAsInt){
        return ltsRoles.get(ltsIndex).get(stateAsInt);
    }

    public ArrayList<String> getRolesOfCompostate(Compostate<State, Action> compostate){
        ArrayList<String> roles = new ArrayList<>();
        for (int i = 0; i < ltsRoles.size(); i++) {
            roles.add(getRoleOfState(i, compostate.getStates().get(i)));
        }
        return roles;
    }

    public ArrayList<Float> extractTransitionFeatures(Transition<State, Action> transition){
        Compostate<State, Action> parent = transition.getState();
        HAction<Action> action = transition.getAction();
        Compostate<State, Action> child = transition.getChild();

        ArrayList<String> featureNames = new ArrayList<>();
        ArrayList<Float> features = new ArrayList<>();
        // Ejemplo para BW

        // "usual" features ************
        // is_controllable_action, is_uncontrollable_state, is_uncontrollable_child, child_is_deadlock, action_has_index,
        featureNames.add("is_controllable_action");
        features.add((action.isControllable()) ? 1.0f : 0.0f); // is_controllable_action
        featureNames.add("is_uncontrollable_state");
        features.add((parent.isControlled()) ? 0.0f : 1.0f); // is_uncontrollable_state
        featureNames.add("is_uncontrollable_child");
        features.add((child.isControlled()) ? 0.0f : 1.0f); // is_uncontrollable_child
        featureNames.add("child_is_deadlock");
        features.add((child.isDeadlock()) ? 1.0f : 0.0f); // child_is_deadlock
        featureNames.add("action_has_index");
        features.add((actionHasIndex(action)) ? 1.0f : 0.0f); // action_has_index

        // ternary binned abstract roles for parent, child and "local" ************
        // for each lts get the submachine (role) for the parent and child
        ArrayList<String> roles_parent = new ArrayList<>();
        ArrayList<String> roles_child = new ArrayList<>();
        ArrayList<String> roles_local = new ArrayList<>(); //only machines that changed roles between parent and child

        for (int i = 0; i < ltsRoles.size(); i++) {
            HashMap<Integer, String> stateToSubmachine = ltsRoles.get(i);

            String stateRole = stateToSubmachine.get(getIntStateOfSubmachine(parent, i));
            roles_parent.add(stateRole);

            String childRole = stateToSubmachine.get(getIntStateOfSubmachine(child, i));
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
        ArrayList<Float> encodedRoles_parent = binarizeAndEncodeRoles(roles_parent, "abstract_state", featureNames);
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
        ArrayList<Float> encodedRoles_child = binarizeAndEncodeRoles(roles_child, "abstract_child", featureNames);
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
        ArrayList<Float> encodedRoles_local = binarizeAndEncodeRoles(roles_local, "abstract_child_local", featureNames);
        features.addAll(encodedRoles_local);

        // one-hot encoded abstract action
        //abstract_action_accept,
        //abstract_action_approve,
        //abstract_action_assign,
        //abstract_action_refuse,
        //abstract_action_reject
        ArrayList<Float> encodedAction = encodeAction(action.getAction(), featureNames);
        features.addAll(encodedAction);

        featureNamesForDebug = featureNames;

        if (printFeatures){ // print only once
            System.out.println("Features: " + featureNames);
            printFeatures = false;
        }

        return features;
    }

    public ArrayList<String> getFeatureNamesForDebug(){
        return featureNamesForDebug;
    }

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
        assert count == 1 : "Action encoding has more/less than one 1.0f";
        return encodedAction;
    }

    private String removeIndexFrom(String role){
        // Removes the index (any number after a dot), used to abstract the roles and actions
        return role.replaceAll("\\.\\d", "");
    }

}
