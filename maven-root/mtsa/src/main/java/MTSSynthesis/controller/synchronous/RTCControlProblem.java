package MTSSynthesis.controller.synchronous;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.controller.game.bgr.BGRGame;
import MTSSynthesis.controller.game.bgr.BGRGameSolver;
import MTSSynthesis.controller.game.bgr.BGRRankSystem;
import MTSSynthesis.controller.game.model.Strategy;
import MTSSynthesis.controller.game.util.GameStrategyToLTSBuilder;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.util.bgr.BGRGameBuilder;
import MTSSynthesis.controller.model.ControllerGoal;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;

public class RTCControlProblem<State, Action> {
	private final BGRGame<State> game;
	private final MTS<State, Action> env;

	public RTCControlProblem(MTS<State, Action> env,
							 ControllerGoal<Action> goal,
							 Fluent actionFluent,
							 Action envYields,
							 Action contYields,
							 Action controllableState,
							 Action uncontrollableState) {

		this.game = new BGRGameBuilder<>(env, goal)
				.buildBGRGameForRTC(envYields, contYields, controllableState, uncontrollableState, actionFluent);
		this.env = env;
	}

	public LTS<StrategyState<State, Integer>, Action> solve() {
		BGRRankSystem<State> rankSystem = new BGRRankSystem<>(
				game.getStates(),
				game.getGoal().getGuarantees(),
				game.getGoal().getAssumptions(),
				game.getGoal().getFailures(),
				game.getGoal().getBuchi()
		);

		BGRGameSolver<State> solver = new BGRGameSolver<>(game, rankSystem);
		Strategy<State, Integer> strategy = solver.buildStrategy();
		LTS<StrategyState<State, Integer>, Action> result = GameStrategyToLTSBuilder.getInstance()
				.buildLTSFrom(new LTSAdapter<>(env, MTS.TransitionType.REQUIRED), strategy);
		result.removeUnreachableStates();
		if (game.getInitialStates().stream().allMatch(solver::isWinning)) {
			return result;
		}
		return null;
	}
}
