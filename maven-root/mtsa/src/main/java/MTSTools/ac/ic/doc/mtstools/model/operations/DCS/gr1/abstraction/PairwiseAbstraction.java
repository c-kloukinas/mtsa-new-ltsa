package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;

public abstract class PairwiseAbstraction<State, Action> {
    final DirectedControllerSynthesisGR1<State, Action> dcs;
    final DCSFeatureCalculator<State, Action> featureCalculator;

    public PairwiseAbstraction(DirectedControllerSynthesisGR1<State, Action> dcs) {
        this.dcs = dcs;
        this.featureCalculator = new DCSFeatureCalculator<>(dcs);
    }

    public abstract Boolean isSmaller(Transition<State, Action> t1, Transition<State, Action> t2);
}
