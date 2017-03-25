package MTSSynthesis.controller.gr.time.reachability;

import MTSSynthesis.controller.game.model.StateBasedGame;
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

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ReachabilityGoal) ) {
            return false;
        }

        ReachabilityGoal<State> other = (ReachabilityGoal<State>) obj;
        return finalStates.equals(other.finalStates);
    }

    @Override
    public int hashCode() {
        return finalStates.hashCode();
    }
}
