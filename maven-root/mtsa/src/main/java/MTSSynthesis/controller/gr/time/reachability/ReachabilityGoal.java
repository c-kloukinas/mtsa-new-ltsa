package MTSSynthesis.controller.gr.time.reachability;

import MTSSynthesis.controller.model.Goal;

import java.util.Set;

/**
 * Created by ezecastellano on 11/22/16.
 */
public class ReachabilityGoal<State> implements Goal {

    Set<State> finalStates;

    public ReachabilityGoal(Set<State> finalStates){
        this.finalStates = finalStates;
    }

    public Set<State> getFinalStates() {
        return finalStates;
    }
}
