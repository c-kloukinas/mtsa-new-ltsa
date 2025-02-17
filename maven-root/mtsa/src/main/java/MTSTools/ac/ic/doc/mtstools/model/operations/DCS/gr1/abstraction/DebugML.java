package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;

import java.util.ArrayList;
import java.util.HashMap;

public class DebugML<State, Action> extends MLPairwiseModelAbstraction<State, Action> {
    public DebugML(DirectedControllerSynthesisGR1<State, Action> dcs) {
        super(dcs, "", 0.5f);
        System.err.println("using DebugML!!");
    }

    @Override
    public Boolean isSmaller(Transition<State, Action> t1, Transition<State, Action> t2) {
        // manual implementation for BW
        HashMap<String, Float> features1 = getFeaturesMap(t1);
        HashMap<String, Float> features2 = getFeaturesMap(t2);

        // if it's uncontrollable, we want to see it first, so it's smaller
        if(!t1.getAction().isControllable()){
            return true;
        } else if(!t2.getAction().isControllable()){
            return false;
        }

        // if one is an error, it's bigger
        if(dcs.isError(t1.getChild())) {
            return false;
        } else if(dcs.isError(t2.getChild())) {
            return true;
        }

        // if at some point we see F_s1 then the child is a goal, we want to explore it first
        if(features1.get("abstract_child_local__F_s1") == 1){
            return true;
        } else if(features2.get("abstract_child_local__F_s1") == 1){
            return false;
        }

        // we always want to "assign" to the crews so
        if(features1.get("abstract_action_assign") == 1){
            return true;
        } else if(features2.get("abstract_action_assign") == 1){
            return false;
        } // we could also use abstract_child__Crew_Assigned and/or abstract_child_local__Crew_Assigned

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
