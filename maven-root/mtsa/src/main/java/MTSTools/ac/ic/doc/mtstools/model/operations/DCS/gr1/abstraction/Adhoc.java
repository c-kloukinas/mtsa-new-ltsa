package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Objects;

public class Adhoc<State, Action> extends MLPairwiseModelAbstraction<State, Action> {
    public Adhoc(DirectedControllerSynthesisGR1<State, Action> dcs) {
        super(dcs, "", 0.5f);
//        super(dcs, "src/main/resources/models/model.onnx", 0.5f);
    }

    @Override
    public Boolean isSmaller(Transition<State, Action> t1, Transition<State, Action> t2) {
        // manual implementation for BW -------------------------------------------------------------------------
        HashMap<String, Float> features1 = getFeaturesMap(t1);
        HashMap<String, Float> features2 = getFeaturesMap(t2);

        // get the features that differ in value, with a tuple (feature, value1, value2)
        HashMap<String, String> diffFeatures = new HashMap<>();
        for(String feature : features1.keySet()){
            if(!(features1.get(feature).equals(features2.get(feature)))){
                diffFeatures.put(feature, features1.get(feature) + " - " + features2.get(feature));
            }
        }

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

        // if it's a take action that is not done, we want to explore it first (even if it's not about to eat)
        // explanation: it's better to advance 'some' that is not done, even if it's not about to eat
        if(isATakeActionThatMakesSomeoneFinishEtiquette(features1)){
            return true;
        } else if(isATakeActionThatMakesSomeoneFinishEtiquette(features2)){
            return false;
        }

        if(isATakeActionOfSomeoneNotDone(features1)){
            return true;
        } else if(isATakeActionOfSomeoneNotDone(features2)){
            return false;
        }

//        return super.isSmaller(t1, t2);
        return true;
    }

    private boolean isATakeActionThatMakesSomeoneFinishEtiquette(HashMap<String, Float> features) {
        if(features.get("abstract_action_take") > 0){
            return features.get("abstract_child_local__Philosopher_Ready-Etiquete--Monitor_Monitor--") > 0;
        }
        return false;
    }

    private boolean isATakeActionOfSomeoneNotDone(HashMap<String, Float> features) {
        if(features.get("abstract_action_take") > 0){
            return features.get("abstract_child_local__Philosopher_Hungry--Monitor_Monitor--") > 0;
        }
        return false;
    }

    private boolean isATakeActionThatMakesSomeoneEat(HashMap<String, Float> features) {
        if(features.get("abstract_action_take") > 0){
            return features.get("abstract_child_local__Philosopher_Eating--Monitor_Monitor--") > 0;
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
