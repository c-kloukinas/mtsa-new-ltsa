package MTSSynthesis.controller.gr.time;

import MTSSynthesis.controller.game.model.Arena;
import MTSSynthesis.controller.game.model.Game;
import MTSSynthesis.controller.model.Goal;

import java.util.*;

/**
 * Created by ezecastellano on 11/7/16.
 * Warning! You need to setup before using the object.
 */
public final class GameSCCView<S> implements Arena<S>{
    private Arena<S> game;
    private Set<S> scc;
    private Set<S> finalStates;
    private Set<S> initialStates;
    private Set<S> badStates;



    public GameSCCView(Arena<S> game){
        this.game = game;
        this.initialStates = new HashSet<>(1);
    }

    public void setup(Set<S> scc, S initial, Set<S> finalStates){
        this.badStates = new HashSet<>();
        this.initialStates.clear();
        this.initialStates.add(initial);
        this.finalStates = finalStates;
        keepReachableStates(scc, initial, finalStates);

        //TODO: Iterate only over the uncontrollable predecessors... it does not make sense to check this for every state.
        for(S state: this.getPredecessors(initial)) {
            for (S successor : game.getUncontrollableSuccessors(state)) {
                if (scc.contains(successor)) {
                    if (successor.equals(initial)) {
                        badStates.add(state);
                        break;
                    }
                }
            }
        }
    }

    private void keepReachableStates(Set<S> scc, S initial, Set<S> finalStates) {
        this.scc = new HashSet<S>();
        Queue<S> pending;
        Set<S> explored;
        for(S finalState: finalStates){
            explored = new HashSet<S>();
            pending = new LinkedList<S>();
            pending.add(initial);
            while(!pending.isEmpty()){
                S state = pending.poll();
                explored.add(state);
                if(!state.equals(finalState)){
                    for(S succ: game.getSuccessors(state)){
                        if(scc.contains(succ)){
                            if(!explored.contains(succ)){
                                pending.add(succ);
                                explored.add(succ);
                            }
                        }
                    }
                }
            }
            if(explored.contains(finalState)){
                this.scc.addAll(explored);
            }
        }
        if(!this.scc.equals(scc)){
            System.out.println(":)");
        }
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
        if(!badStates.contains(state)){
            for(S successor  : this.game.getUncontrollableSuccessors(state)){
                if(scc.contains(successor)){
                    uncontrollableSuccessors.add(successor);
                }
            }
        }
        return uncontrollableSuccessors;
    }

    public Set<S> getControllableSuccessors(S state){
        Set<S> controllableSuccessors = new HashSet<S>();
        if(!badStates.contains(state)){
            for(S successor  : this.game.getControllableSuccessors(state)){
                if(scc.contains(successor) && !initialStates.contains(successor)){
                    controllableSuccessors.add(successor);
                }
            }
        }
        return controllableSuccessors;
    }

    public Set<S> getSuccessors(S state){
        Set<S> successors = new HashSet<S>();
        successors.addAll(this.getControllableSuccessors(state));
        successors.addAll(this.getUncontrollableSuccessors(state));
        return successors;
    }

    public Set<S> getPredecessors(S state){
        Set<S> predecessors = new HashSet<S>();
        for(S predecessor  : this.game.getPredecessors(state)){
            if(!badStates.contains(predecessor) && scc.contains(predecessor)){
                predecessors.add(predecessor);
            }
        }
        return predecessors;
    }

    public Set<S> getStates(){
        return scc;
    }

    public Set<S> getInitialStates(){
        return initialStates;
    }

    public Set<S> getFinalStates() {
        return finalStates;
    }
}
