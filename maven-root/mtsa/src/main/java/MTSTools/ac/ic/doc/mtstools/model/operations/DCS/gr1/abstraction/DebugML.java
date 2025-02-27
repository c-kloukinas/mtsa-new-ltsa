package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;

import java.util.ArrayList;
import java.util.HashMap;

public class DebugML<State, Action> extends MLPairwiseModelAbstraction<State, Action> {
    public DebugML(DirectedControllerSynthesisGR1<State, Action> dcs) {
        super(dcs, "", 0.5f);
//        super(dcs, "src/main/resources/models/model.onnx", 0.5f);
    }

    @Override
    public Boolean isSmaller(Transition<State, Action> t1, Transition<State, Action> t2) {
        // manual implementation for BW -------------------------------------------------------------------------
        HashMap<String, Float> features1 = getFeaturesMap(t1);
        HashMap<String, Float> features2 = getFeaturesMap(t2);

        // META HEURISTICS
        // if it's uncontrollable, we want to see it first, so it's smaller
        if(!t1.getAction().isControllable()){
            return true;
        } else if(!t2.getAction().isControllable()){
            return false;
        }

        // if a child is known (i.e., it already appeared in the exploration) we want to see it first
        if(t1.getChild().isEvaluated()){
            return true;
        } else if(t2.getChild().isEvaluated()){
            return false;
        }

        // META HEURISTICS FOR OUR SPECIFIC BENCHMARK -----------------------------------------------------------
        // if at some point we see F_s1 then the child is a goal, we want to explore it first
        if(features1.get("abstract_child_local__F_s1") == 1){
            return true;
        } else if(features2.get("abstract_child_local__F_s1") == 1){
            return false;
        }

        // DINNING PHILOSOPHERS HEURISTICS ----------------------------------------------------------------------
        // monitor||phil composed version:
        // if there's a philosopher that still hasn't eaten and is about to eat, we want to explore it first
        if(features1.get("abstract_child_local__MonitoredPhilosopher_FirstTimeEating") > 0){
            return true;
        } else if(features2.get("abstract_child_local__MonitoredPhilosopher_FirstTimeEating") > 0){
            return false;
        }

        // if the action is "take" and the philosopher is not done, we want to explore it first
        if(features1.get("abstract_action_take") > 0){
            // if the action is take the philosopher is changing to a role:
            // EtiqueteNotAte, FirstTimeEating, EtiqueteAte or EatingMore
            // if it's EtiqueteNotAte or FirstTimeEating we want to explore it first
            if(features1.get("abstract_child_local__MonitoredPhilosopher_EtiqueteNotAte") > 0 ||
                    features1.get("abstract_child_local__MonitoredPhilosopher_FirstTimeEating") > 0){
                return true;
            }
        }
        if(features2.get("abstract_action_take") > 0){
            if(features2.get("abstract_child_local__MonitoredPhilosopher_EtiqueteNotAte") > 0 ||
                    features2.get("abstract_child_local__MonitoredPhilosopher_FirstTimeEating") > 0){
                return false;
            }
        }


        // Not composed version:

        // if abstract_child_local__Philosopher_Eating > 0 it means the "current" philosopher is about to eat
//        if(features1.get("abstract_child_local__Philosopher_Eating") > 0){
//            return true;
//        } else if(features2.get("abstract_child_local__Philosopher_Eating") > 0){
//            return false;
//        }

        // TODO MISSING INFO IN FEATURES
        // if the action is "take" and the philosopher is not done, we want to explore it first
//        if(isTakeOfAPhilosopherNotDone(t1)){
//            return true;
//        }
//        if(isTakeOfAPhilosopherNotDone(t2)){
//            return false;
//        }

        // same if abstract_child_local__Monitor_Done > 0 it means the "current" philosopher ate in this step
//        if(features1.get("abstract_child_local__Monitor_Done") > 0){
//            return true;
//        } else if(features2.get("abstract_child_local__Monitor_Done") > 0){
//            return false;
//        }

//        return super.isSmaller(t1, t2);
        return true;
//        return false;
    }

    private boolean isTakeOfAPhilosopherNotDone(Transition<State, Action> t1) {
        if(t1.getAction().toString().contains("take")){
            // get the affected philosopher of this transition "take.1.0" -> 1
            int currentPhil = Integer.parseInt(t1.getAction().toString().split("\\.")[1]);
            // if the monitor associated with the philosopher is not done, we want to explore it first
            // get the monitor index, ltss are always: [phil0, fork0, monitor0, phil1, fork1, monitor1, ...]
            int monitorIndex = 2 + currentPhil * 3;
            // the get its state and with that info, get the role of the monitor
            State monitorState = t1.getChild().getStates().get(monitorIndex);
            String monitorRole = featureCalculator.getRoleOfState(monitorIndex, monitorState);
            return !monitorRole.contains("Done");
        }
        return false;
    }

    private HashMap<String, Float> getFeaturesMap(Transition<State, Action> t){
        ArrayList<Float> features = featureCalculator.extractTransitionFeatures(t);
        ArrayList<String> featureNames = featureCalculator.getFeatureNamesForDebug();

        HashMap<String, Float> featuresMap = new HashMap<>();
        for(int i = 0; i < features.size(); i++){
            featuresMap.put(featureNames.get(i), features.get(i));
        }
        return featuresMap;
    }
}
