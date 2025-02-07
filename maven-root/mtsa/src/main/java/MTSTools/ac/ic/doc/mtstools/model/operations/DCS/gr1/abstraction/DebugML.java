package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;

public class DebugML extends MLPairwiseModelAbstraction {
    public DebugML(DirectedControllerSynthesisGR1 dcs) {
        super(dcs, "");
    }

    @Override
    public int isBigger(Transition t1, Transition t2) {
        return 0;
    }
}
