package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;
import ltsa.ui.EnvConfiguration;

import java.util.HashMap;

public class Adhoc<State, Action> extends MLTransitionsPairwise<State, Action> {

    private final String problemName;

    public Adhoc(DirectedControllerSynthesisGR1<State, Action> dcs) {
        super(dcs, "", 0.5f, true);
        // get problem name from env
        String openFileName = EnvConfiguration.getInstance().getOpenFileName();
        String instanceName = openFileName.split("\\.")[0];
        String problemName = instanceName.split("-")[0];

        this.problemName = problemName;
        System.out.println("Adhoc abstraction for problem: " + problemName);
    }

    @Override
    public Boolean isSmaller(Transition<State, Action> t1, Transition<State, Action> t2) {
        HashMap<String, Float> features1 = featureCalculator.extractTransitionFeatures(t1);
        HashMap<String, Float> features2 = featureCalculator.extractTransitionFeatures(t2);

        // get the features that differ in value, with a tuple (feature, value1, value2)
        HashMap<String, String> diffFeatures = new HashMap<>();
        for(String feature : features1.keySet()){
            if(!(features1.get(feature).equals(features2.get(feature)))){
                diffFeatures.put(feature, features1.get(feature) + " - " + features2.get(feature));
            }
        }

        // GENERAL META HEURISTICS ---------------------------------------------------------------------
        // if it's a controllable action that leads to an error we want to explore it last
        if (features1.get("is_controllable_action") == 1 && features1.get("child_is_error") == 1) {
            return false;
        } else if (features2.get("is_controllable_action") == 1 && features2.get("child_is_error") == 1) {
            return true;
        }

        // META HEURISTICS FOR OUR BENCHMARK -----------------------------------------------------------
        // if at some point we see F_s1 then the child is a goal, we want to explore it first
        if(features1.get("abstract_child_local__F_s1") == 1){
            return true;
        } else if(features2.get("abstract_child_local__F_s1") == 1){
            return false;
        }

        // Specific problem heuristic ----------------------------------------------------------------------
        boolean result = true;
        if (problemName.contains("DP_monitored")) {
            result = isSmallerDP_monitored(features1, features2);
        }
        else if (problemName.contains("BW")) {
            result = isSmallerBW(features1, features2);
        }
        else if (problemName.contains("TA")) {
            result = isSmallerTA(features1, features2);
        }

        return result;
    }

    // TRAVEL AGENT HEURISTIC --------------------------------------------------------------------------
    private boolean isSmallerTA(HashMap<String, Float> features1, HashMap<String, Float> features2) {
        // controllable actions: cancel[Amenity],purchase[Amenity], agency.succ, agency.fail

        // TODO compare between cancel and purchase actions
        // if its a cancel action return true # TODO try this, is it always better?
        if(features1.get("abstract_action_cancel") > features2.get("abstract_action_cancel")){
            return true;
        } else if(features1.get("abstract_action_cancel") < features2.get("abstract_action_cancel")){
            return false;
        }
        return true;
    }


    // BIDDING WORKFLOW HEURISTIC ----------------------------------------------------------------------
    private boolean isSmallerBW(HashMap<String, Float> features1, HashMap<String, Float> features2) {
        // controllable actions: assign[Team], refuse, approve

        // if this assign "makes a team work" (i.e., they are not 'Pending' and are 'Assigned') we want to explore it first
        if(features1.get("abstract_child_local__Crew_Assigned") > features2.get("abstract_child_local__Crew_Assigned")){
            return true;
        } else if(features1.get("abstract_child_local__Crew_Assigned") < features2.get("abstract_child_local__Crew_Assigned")){
            return false;
        }
        return true;
    }


    // DINNING PHILOSOPHERS HEURISTIC ----------------------------------------------------------------------
    private boolean isSmallerDP_monitored(HashMap<String, Float> features1, HashMap<String, Float> features2) {
        // monitor||phil composed version:
        // if the child has "more people eating" we want to explore it first
        if(features1.get("abstract_child__Philosopher_Eating--Monitor_Monitor--") >
                features2.get("abstract_child__Philosopher_Eating--Monitor_Monitor--")){
            return true;
        } else if(features1.get("abstract_child__Philosopher_Eating--Monitor_Monitor--") <
                features2.get("abstract_child__Philosopher_Eating--Monitor_Monitor--")){
            return false;
        }

        // if the action is "take" and the philosopher is about to eat, we want to explore it first
        if(isATakeActionThatMakesSomeoneEat(features1)){
            return true;
        } else if(isATakeActionThatMakesSomeoneEat(features2)){
            return false;
        }

        // if it's a take action and the philosopher is finishing etiquette, we want to explore it first
        if(isATakeActionThatMakesSomeoneFinishEtiquette(features1)){
            return true;
        } else if(isATakeActionThatMakesSomeoneFinishEtiquette(features2)){
            return false;
        }

        // if it's a take action that is not done, we want to explore it first (even if it's not about to eat)
        // explanation: it's better to advance 'some' that is not done, even if it's not about to eat
        if(isATakeActionOfSomeoneNotDone(features1)){
            return true;
        } else if(isATakeActionOfSomeoneNotDone(features2)){
            return false;
        }
        return true;
    }

    private boolean isATakeActionThatMakesSomeoneEat(HashMap<String, Float> features) {
        if(features.get("abstract_action_take") > 0){
            return features.get("abstract_child_local__Philosopher_Eating--Monitor_Monitor--") > 0;
        }
        return false;
    }

    private boolean isATakeActionThatMakesSomeoneFinishEtiquette(HashMap<String, Float> features) {
        if(features.get("abstract_action_take") > 0){
            return features.get("abstract_child_local__Philosopher_Etiquete-Ready--Monitor_Monitor--") > 0;
        }
        return false;
    }

    private boolean isATakeActionOfSomeoneNotDone(HashMap<String, Float> features) {
        if(features.get("abstract_action_take") > 0){
            return features.get("abstract_child_local__Philosopher_Hungry--Monitor_Monitor--") > 0;
        }
        return false;
    }
}
