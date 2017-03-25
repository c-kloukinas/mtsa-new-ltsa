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
        //TODO: Fix this to support more than one reachability goal. I should make every transition of a state that
        // satisfy the guarantee to jump to the following guarantee as when building the strategy.

        ReachabilityGameBuilder<State> builder = new ReachabilityGameBuilder<State>(true);
        ReachabilityGame<State> reachabilityGame = builder.buildReachabilityGame(game, getGRGoal().getGuarantee(game.getGoal().getGuaranteesQuantity()).getStateSet(), getWinningStates());

        UniversalControllerBuilder<State> universalControllerBuilder = new UniversalControllerBuilder<>();
        universalControllerBuilder.unrollIntoDAG(reachabilityGame);

        return universalControllerBuilder.buildStrategy();
    }

}
