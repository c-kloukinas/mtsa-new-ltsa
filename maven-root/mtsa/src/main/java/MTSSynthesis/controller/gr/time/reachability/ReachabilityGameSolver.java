package MTSSynthesis.controller.gr.time.reachability;

import MTSSynthesis.controller.game.gr.GRRankSystem;
import MTSSynthesis.controller.game.gr.perfect.PerfectInfoGRGameSolver;
import MTSSynthesis.controller.game.model.Game;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.gr.time.UniversalControllerBuilder;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSTools.ac.ic.doc.commons.relations.Pair;

import java.util.*;

/**
 * Created by ezecastellano on 11/22/16.
 */
public class ReachabilityGameSolver<State> extends PerfectInfoGRGameSolver<State> {

    public ReachabilityGameSolver(GRGame<State> game, GRRankSystem<State> rankSystem) {
        super(game, rankSystem);
    }

    @Override
    public Strategy<State, Integer> buildStrategy() {
        this.solveGame();
        //TODO: Fix this to support consecutive reachability goals. I should make every transition of a state that
        // satisfy the guarantee to jump to the following guarantee as when building the strategy.
        ReachabilityGame<State> reachabilityGame = buildReachabilityGame();

        // Me está devolviendo algo vacío... ver que pasó...
        UniversalControllerBuilder<State> universalControllerBuilder = new UniversalControllerBuilder<>();
        Game<Pair<State, List<State>>> res = universalControllerBuilder.unrollIntoDAG(reachabilityGame);

        return universalControllerBuilder.buildStrategy();

        //return super.buildStrategy();
    }

    private ReachabilityGame<State> buildReachabilityGame() {
        Set<State> initialStates = game.getInitialStates();
        Set<State> finalStates   = getGRGoal().getGuarantee(game.getGoal().getGuaranteesQuantity()).getStateSet();
        Set<State> reachableStates = getReachableStates(initialStates, finalStates);

        removeStatesWithUncontrollableLoop(finalStates, reachableStates);

        Set<State> reachableFinalStates = getReachableFinalStates(finalStates, reachableStates);


        ReachabilityGoal<State> reachabilityGoal = new ReachabilityGoal<State>(reachableFinalStates);
        ReachabilityGame<State> reachabilityGame = new ReachabilityGame<State>(initialStates,reachableStates,reachabilityGoal);

        for(State state : reachableStates){
            if(!finalStates.contains(state)){
                for(State successor: game.getControllableSuccessors(state)){
                    if(reachableStates.contains(successor) && !initialStates.contains(successor)){
                        reachabilityGame.addControllableSuccessor(state,successor);
                    }
                }
                //In the case of uncontrollable successor I am sure it is winning. Otherwise, this won't be a winning state.
                for(State successor: game.getUncontrollableSuccessors(state)){
                    if(!initialStates.contains(successor)){
                        //TODO: I need to fix the algorithm... It's not ok to remove uncontrollable transitions arbitrarily.
                        reachabilityGame.addUncontrollableSuccessor(state,successor);
                    }
                }
            }
        }
        return reachabilityGame;
    }

    private void removeStatesWithUncontrollableLoop(Set<State> finalStates, Set<State> reachableStates) {
        Set<State> badStates = new HashSet<>();

        for(State state : reachableStates){
            if(game.getUncontrollableSuccessors(state).contains(state) && !finalStates.contains(state)){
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
        System.out.println("Bad states: " + badStates.size());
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

    private Set<State> getReachableStates(Set<State> initialStates, Set<State> finalStates) {
        Set<State> reachableStates = new HashSet<>();
        Queue<State> pending = new LinkedList<>();
        Set<State> winningStates = this.getWinningStates();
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
