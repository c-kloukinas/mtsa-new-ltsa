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
        Set<State> finalStates   = getGRGoal().getGuarantee(game.getGoal().getGuaranteesQuantity()).getStateSet();
        Set<State> winningStates = this.getWinningStates();
        Set<State> initialStates = game.getInitialStates();


        ReachabilityGoal<State> reachabilityGoal = new ReachabilityGoal<State>(finalStates);
        ReachabilityGame<State> reachabilityGame = new ReachabilityGame<State>(initialStates,winningStates,reachabilityGoal);
        for(State state : winningStates){
            if(!finalStates.contains(state)){
                for(State successor: game.getControllableSuccessors(state)){
                    if(winningStates.contains(successor)){
                        reachabilityGame.addControllableSuccessor(state,successor);
                    }
                }
                //In the case of uncontrollable successor I am sure it is winning. Otherwise, this won't be a winning state.
                for(State successor: game.getUncontrollableSuccessors(state)){
                    reachabilityGame.addUncontrollableSuccessor(state,successor);
                }
            }
        }
        // Me está devolviendo algo vacío... ver que pasó...
        UniversalControllerBuilder<State> universalControllerBuilder = new UniversalControllerBuilder<>();
        Game<Pair<State, List<State>>> res = universalControllerBuilder.unrollIntoDAG(reachabilityGame);

        return universalControllerBuilder.buildStrategy();

        //return super.buildStrategy();
    }
}
