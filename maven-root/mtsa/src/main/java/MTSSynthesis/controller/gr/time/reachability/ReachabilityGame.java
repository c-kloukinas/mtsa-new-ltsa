package MTSSynthesis.controller.gr.time.reachability;

import MTSSynthesis.controller.game.model.StateBasedGame;
import MTSSynthesis.controller.model.Goal;

import java.util.HashSet;
import java.util.Set;

/**
 * Created by ezecastellano on 11/22/16.
 */
public class ReachabilityGame<State> extends StateBasedGame<State> {

    protected ReachabilityGoal<State> goal;

    public ReachabilityGame(Set<State> initialStates, Set<State> states, ReachabilityGoal<State> goal){
        super(initialStates,states);
        this.goal = goal;
    }

    @Override
    public ReachabilityGoal<State> getGoal() {
        return goal;
    }

    @Override
    public void addControllableSuccessor(State state1, State state2) {
        super.addControllableSuccessor(state1, state2);
        this.addPredecessor(state1,state2);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof ReachabilityGame) ) {
            return false;
        }

        ReachabilityGame<State> other = (ReachabilityGame<State>) obj;
        return super.equals(obj) && goal.equals(other.goal);
    }

    @Override
    public String toString() {
        return super.toString();
    }
}
