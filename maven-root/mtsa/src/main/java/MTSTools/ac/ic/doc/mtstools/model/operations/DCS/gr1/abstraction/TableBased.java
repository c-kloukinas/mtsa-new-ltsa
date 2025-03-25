package MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.abstraction;

import MTSTools.ac.ic.doc.mtstools.model.operations.DCS.gr1.DirectedControllerSynthesisGR1;

import java.util.HashMap;

public class TableBased<State, Action> extends PairwiseAbstraction<State, Action> {
    HashMap<String, Integer> featuresToRelation;

    public TableBased(DirectedControllerSynthesisGR1<State, Action> dcs) {
        super(dcs);
    }

    @Override
    public Boolean isSmaller(Transition<State, Action> t1, Transition<State, Action> t2) {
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

        return false;
    }
}
