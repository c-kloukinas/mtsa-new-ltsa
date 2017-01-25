package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.game.model.Game;
import MTSSynthesis.controller.model.Goal;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Created by ezecastellano on 11/7/16.
 */
public class GameSCCView<S> {
    private Game<S> game;
    private Set<S> scc;
    private List<S> keypath;

    public GameSCCView(Game<S> game, Set<S> scc, List<S> keypath){
        this.game = game;
        this.scc = scc;
        this.keypath = keypath;
    }

    public boolean isUncontrollable(S state){
        if(scc.contains(state)){
            return this.game.isUncontrollable(state);
        }else {
            throw new RuntimeException("Item not found");
        }
    }

    public Set<S> getUncontrollableSuccessors(S state){
        Set<S> uncontrollableSuccessors = new HashSet<S>();
        for(S successor  : this.game.getUncontrollableSuccessors(state)){
            uncontrollableSuccessors.add(successor);
        }
        return uncontrollableSuccessors;
    }

    public Set<S> getControllableSuccessors(S state){
        Set<S> controllableSuccessors = new HashSet<S>();
        for(S successor  : this.game.getControllableSuccessors(state)){
            controllableSuccessors.add(successor);
        }
        return controllableSuccessors;
    }

    public Set<S> getSuccessors(S state){
        Set<S> successors = new HashSet<S>();
        for(S successor  : this.game.getSuccessors(state)){
           successors.add(successor);
        }
        return successors;
    }

    public Set<S> getPredecessors(S state){
        Set<S> predecessors = new HashSet<S>();
        for(S predecessor  : this.game.getPredecessors(state)){
            predecessors.add(predecessor);
        }
        return predecessors;
    }

    public Set<S> getStates(){
        return scc;
    }

    public Set<S> getInitialStates(){
        //TODO: Do I need this method?
        return game.getInitialStates();
    }

    public Goal getGoal(){
        return game.getGoal();
    }


}
