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

    public ReachabilityGame<State> buildReachabilityGame(final Game<State> game, final Set<State> finalStates, final Set<State> winningStates) {
        Set<State> initialStates = game.getInitialStates();
        Set<State> reachableStates = getReachableStates(game, initialStates, finalStates, winningStates);

        //I am assuming that there is only one initial state here.
        removeStatesWithUncontrollableTransitionToTheInitialState(game, initialStates.iterator().next(),finalStates, reachableStates);

        Set<State> reachableFinalStates = getReachableFinalStates(finalStates, reachableStates);

        ReachabilityGoal<State> reachabilityGoal = new ReachabilityGoal<State>(reachableFinalStates);
        ReachabilityGame<State> reachabilityGame = new ReachabilityGame<State>(initialStates,reachableStates,reachabilityGoal);

        for(State state : reachableStates){
            //TODO: I am currently removing all the successors from the final state. It would be nice to connect the final state to another copy of the Winning Region.
            if(!finalStates.contains(state)){
                for(State successor: game.getControllableSuccessors(state)){
                    if(reachableStates.contains(successor) && !initialStates.contains(successor)){
                        reachabilityGame.addControllableSuccessor(state,successor);
                    }
                }
                //In the case of uncontrollable successor I am sure it is winning. Otherwise, this won't be a winning state.
                for(State successor: game.getUncontrollableSuccessors(state)){
                    reachabilityGame.addUncontrollableSuccessor(state,successor);
                }
            }
        }

        if(!reachableStates.containsAll(reachableFinalStates)){
            throw new RuntimeException("Then I should remove the final states that are not in the reachable area... but I think all of the are in.");
        }

        return reachabilityGame;
    }

    private void removeStatesWithUncontrollableTransitionToTheInitialState(Game<State> game, State initialState, Set<State> finalStates, Set<State> reachableStates) {
        Set<State> badStates = new HashSet<>();

        for(State state : reachableStates){
            if((game.getUncontrollableSuccessors(state).contains(initialState) || (game.getControllableSuccessors(state).contains(initialState) && game.getSuccessors(state).size()==1))  && !finalStates.contains(state)){
                badStates.add(state);
            }
        }

        Queue<State> pending = new LinkedList<>();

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


    private Set<State> getReachableStates(Game<State> game, Set<State> initialStates, Set<State> finalStates,  Set<State> winningStates ) {
        Set<State> reachableStates = new HashSet<>();
        Queue<State> pending = new LinkedList<>();
        pending.addAll(initialStates);
        reachableStates.addAll(initialStates);
        while(!pending.isEmpty()){
            State state = pending.poll();
            if(!finalStates.contains(state)){
                for(State successor: game.getUncontrollableSuccessors(state)){
                    if(!reachableStates.contains(successor)){
                        reachableStates.add(successor);
                        pending.add(successor);
                    }
                }
                for(State successor: game.getControllableSuccessors(state)){
                    if(winningStates.contains(successor) && !reachableStates.contains(successor) ){
                        reachableStates.add(successor);
                        pending.add(successor);
                    }
                }
            }
        }
        return reachableStates;
    }
}
