package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;

import java.util.ArrayList;
import java.util.HashMap;

public abstract class PairwiseAbstraction<State, Action> {
    final DirectedControllerSynthesisGR1<State, Action> dcs;
    final DCSFeatureCalculator<State, Action> featureCalculator;

    public PairwiseAbstraction(DirectedControllerSynthesisGR1<State, Action> dcs) {
        this.dcs = dcs;
        this.featureCalculator = new DCSFeatureCalculator<>(dcs);
    }

    public abstract Boolean isSmaller(Transition<State, Action> t1, Transition<State, Action> t2);

    protected HashMap<String, Float> getFeaturesMap(Transition<State, Action> t){
        ArrayList<Float> features = featureCalculator.extractTransitionFeatures(t);
        ArrayList<String> featureNames = featureCalculator.getFeatureNamesForDebug();

        HashMap<String, Float> featuresMap = new HashMap<>();
        for(int i = 0; i < features.size(); i++){
            featuresMap.put(featureNames.get(i), features.get(i));
        }
        return featuresMap;
    }
}
