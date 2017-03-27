package MTSSynthesis.controller.gr.time.reachability;

import MTSSynthesis.controller.game.model.Game;
import MTSSynthesis.controller.model.gr.GRGame;
import com.google.common.collect.Sets;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Queue;
import java.util.Set;

/**
 * Created by ezecastellano on 3/15/17.
 */
public class ReachabilityGameBuilder<State> {


    private boolean removeAfterFinal;

    public ReachabilityGameBuilder(boolean removeAfterFinal){
        this.removeAfterFinal = removeAfterFinal;
    }

    public ReachabilityGame<State> buildReachabilityGame(final Game<State> game, final Set<State> finalStates, final Set<State> winningStates,  final Set<State> initialStates) {
        Set<State> reachableStates = getReachableStates(game, game.getStates(),initialStates, finalStates, winningStates);
        Set<State> oldReachableStates = null;
        while(!reachableStates.equals(oldReachableStates)){
            oldReachableStates = reachableStates;
            //I am assuming that there is only one initial state here.
            removeStatesWithUncontrollableTransitionToTheInitialState(game, initialStates.iterator().next(),finalStates, reachableStates);
            reachableStates = getReachableStates(game, oldReachableStates,initialStates, finalStates, winningStates);
        }

        Set<State> reachableFinalStates = getReachableFinalStates(finalStates, reachableStates);

        ReachabilityGoal<State> reachabilityGoal = new ReachabilityGoal<State>(reachableFinalStates);
        ReachabilityGame<State> reachabilityGame = getReachabilityGame(game, finalStates, initialStates, reachabilityGoal, reachableStates);
        Set<State> reducedReachableStates = getStatesThatReachAFinalState(reachableStates, reachableFinalStates, reachabilityGame);


        ReachabilityGame<State> reachabilityGameB = getReachabilityGame(game, finalStates, initialStates, reachabilityGoal, reducedReachableStates);

        if(!reducedReachableStates.containsAll(reachableFinalStates)){
            throw new RuntimeException("Then I should remove the final states that are not in the reachable area... but I think all of the are in.");
        }

        return reachabilityGameB;
    }

    public ReachabilityGame<State> buildReachabilityGame(final Game<State> game, final Set<State> finalStates, final Set<State> winningStates) {
        Set<State> initialStates = game.getInitialStates();
        return buildReachabilityGame(game,finalStates,winningStates,initialStates);

    }

    private Set<State> getStatesThatReachAFinalState(Set<State> reachableStates, Set<State> reachableFinalStates, ReachabilityGame<State> reachabilityGame) {
        //TODO:  Review all this on Tuesday, it seems to be a bit messy for what I wanted to do.
        Set<State> backWards = new HashSet<>();
        Queue<State> pending = new LinkedList<>();
        pending.addAll(reachableFinalStates);
        backWards.addAll(reachableFinalStates);
        while(!pending.isEmpty()){
            State state = pending.poll();
            for(State pred : reachabilityGame.getPredecessors(state)){
                if(!backWards.contains(pred)){
                    pending.add(pred);
                    backWards.add(pred);
                }
            }
        }
        return Sets.intersection(backWards,reachableStates);
    }

    private ReachabilityGame<State> getReachabilityGame(Game<State> game, Set<State> finalStates, Set<State> initialStates, ReachabilityGoal<State> reachabilityGoal, Set<State> reducedReachableStates) {
        ReachabilityGame<State> reachabilityGameB = new ReachabilityGame<State>(initialStates,reducedReachableStates,reachabilityGoal);
        for(State state : reducedReachableStates){
            //TODO: I am currently removing all the successors from the final state. It would be nice to connect the final state to another copy of the Winning Region.
            if(!removeAfterFinal || !finalStates.contains(state)){
                for(State successor: game.getControllableSuccessors(state)){
                    if(reducedReachableStates.contains(successor) && !initialStates.contains(successor)){
                        reachabilityGameB.addControllableSuccessor(state,successor);
                    }
                }
                //In the case of uncontrollable successor I am sure it is winning. Otherwise, this won't be a winning state.
                for(State successor: game.getUncontrollableSuccessors(state)){
                    if(reducedReachableStates.contains(successor)){
                        reachabilityGameB.addUncontrollableSuccessor(state,successor);
                    }
                }
            }
        }
        return reachabilityGameB;
    }

    private void removeStatesWithUncontrollableTransitionToTheInitialState(Game<State> game, State initialState, Set<State> finalStates, Set<State> reachableStates) {
        Set<State> badStates = new HashSet<>();

        for(State state : reachableStates){
            if((game.getUncontrollableSuccessors(state).contains(initialState) || (game.getControllableSuccessors(state).contains(initialState) && game.getSuccessors(state).size()==1))  && (!removeAfterFinal || !finalStates.contains(state))){
                badStates.add(state);
            }
        }

        Queue<State> pending = new LinkedList<>();
        //TODO: I am adding repeated states to pending.
        for(State badState: badStates){
            for(State predecessor: game.getPredecessors(badState)){
                if(reachableStates.contains(predecessor)){
                    pending.add(predecessor);
                }
            }
        }
        while(!pending.isEmpty()){
            State state =  pending.poll();
            boolean isBad = false;
            if(!finalStates.contains(state) && !badStates.contains(state)){
                for(State successor : game.getUncontrollableSuccessors(state)){
                    if(badStates.contains(successor)){
                        isBad = true;
                        break;
                    }
                }
                if(!isBad && game.getUncontrollableSuccessors(state).isEmpty()){
                    int badSuccessors = 0;
                    for(State successor : game.getControllableSuccessors(state)){
                        if(!badStates.contains(successor)){
                            break;
                        }
                        badSuccessors++;
                    }
                    if(badSuccessors == game.getControllableSuccessors(state).size()){
                        isBad = true;
                    }
                }
                if(isBad){
                    badStates.add(state);
                    for(State predecessor: game.getPredecessors(state)){
                        if(reachableStates.contains(predecessor)){
                            pending.add(predecessor);
                        }
                    }
                }
            }
        }

        reachableStates.removeAll(badStates);

    }

    private Set<State> getReachableFinalStates(Set<State> finalStates, Set<State> reachableStates) {
        Set<State> reachableFinalStates = new HashSet<>();
        for (State finalState: finalStates) {
            if(reachableStates.contains(finalState)){
                reachableFinalStates.add(finalState);
            }
        }
        return reachableFinalStates;
    }


    private Set<State> getReachableStates(Game<State> game, Set<State> states, Set<State> initialStates, Set<State> finalStates,  Set<State> winningStates ) {
        Set<State> reachableStates = new HashSet<>();
        if(removeAfterFinal){
            Queue<State> pending = new LinkedList<>();
            pending.addAll(initialStates);
            reachableStates.addAll(initialStates);
            while(!pending.isEmpty()){
                State state = pending.poll();
                if(!removeAfterFinal || !finalStates.contains(state) ){
                    for(State successor: game.getUncontrollableSuccessors(state)){
                        if(!reachableStates.contains(successor) && states.contains(successor)){
                            reachableStates.add(successor);
                            pending.add(successor);
                        }
                    }
                    for(State successor: game.getControllableSuccessors(state)){
                        if(winningStates.contains(successor) && !reachableStates.contains(successor) && states.contains(successor)){
                            reachableStates.add(successor);
                            pending.add(successor);
                        }
                    }
                }
            }
        }else{
            Queue<State> pending;
            Set<State> explored;
            for(State finalState: finalStates){
                explored = new HashSet<State>();
                pending = new LinkedList<State>();
                pending.addAll(initialStates);
                while(!pending.isEmpty()){
                    State state = pending.poll();
                    explored.add(state);
                    if(!state.equals(finalState)){
                        for(State succ: game.getSuccessors(state)){
                            if(winningStates.contains(succ) && states.contains(succ) && !reachableStates.contains(succ)){
                                if(!explored.contains(succ)){
                                    pending.add(succ);
                                    explored.add(succ);
                                }
                            }
                        }
                    }
                }
                if(explored.contains(finalState)){
                    reachableStates.addAll(explored);
                }
            }
        }
        return reachableStates;
    }

}
