package MTSSynthesis.controller.gr.time.reachability;

import MTSSynthesis.controller.game.model.StateBasedGame;
import MTSSynthesis.controller.model.Goal;

import java.util.HashSet;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Created by ezecastellano on 11/21/16.
 */
public class UpdatableStateBasedGame<State> extends StateBasedGame<State> {

    public UpdatableStateBasedGame(Set<State> initialStates, Set<State> states) {
        super(initialStates, states);
    }

    public UpdatableStateBasedGame(){
        super(new HashSet<State>(), new HashSet<State>());
    }

    public void addState(State state){
        this.basicInitialisation(state);
        this.states.add(state);
    }

    public void addStates(Set<State> states){
        for (State state: states) {
            addState(state);
        }
    }

    public void addInitialState(State state){
        if(!states.contains(state))
            Logger.getAnonymousLogger().warning("Initial states should be contained within the game states.");
        this.initialStates.add(state);
    }

    @Override
    public void addControllableSuccessor(State state1, State state2) {
        initialiseIfNecessary(state1);
        initialiseIfNecessary(state2);
        this.addPredecessor(state1,state2);
        super.addControllableSuccessor(state1, state2);
    }

    @Override
    public void addUncontrollableSuccessor(State predecessor, State successor) {
        initialiseIfNecessary(predecessor);
        initialiseIfNecessary(successor);
        super.addUncontrollableSuccessor(predecessor, successor);
    }

    private void initialiseIfNecessary(State state) {
        if(!states.contains(state)){
            this.states.add(state);
            super.basicInitialisation(state);
        }
    }

    @Override
    public Goal getGoal() {
        return null;
    }
}
