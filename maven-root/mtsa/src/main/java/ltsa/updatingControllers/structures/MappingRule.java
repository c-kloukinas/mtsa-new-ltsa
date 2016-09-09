package ltsa.updatingControllers.structures;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;

import java.util.HashSet;
import java.util.Set;

/**
 * Created by lnahabedian on 9/8/16.
 */
public class MappingRule {

    private Set<Fluent> oldPropositions;
    private Set<Fluent> newPropositions;

    public MappingRule(HashSet<Fluent> oldProps, HashSet<Fluent> newProps) {

        oldPropositions = oldProps;
        newPropositions = newProps;

    }

    public boolean valuate(Set<Fluent> oldValuation, Set<Fluent> newValuation) {

        if (!oldValuation.contains(oldPropositions)){
            return true;
        } else {
            return newValuation.contains(oldPropositions);
        }
    }
}
