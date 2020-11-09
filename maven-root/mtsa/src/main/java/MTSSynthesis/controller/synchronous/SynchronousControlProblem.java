package MTSSynthesis.controller.synchronous;

import MTSSynthesis.controller.game.bgr.BGRGame;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.game.util.bgr.BGRGameBuilder;
import MTSSynthesis.controller.model.ControllerGoal;

public class SynchronousControlProblem<State, Action> {

	public SynchronousControlProblem(MTS<State, Action> env, ControllerGoal<Action> goal, Action envYields, Action contYields) {
		BGRGame<State> game = new BGRGameBuilder<State, Action>(env, goal)
				.buildBGRGameForRTC(envYields, contYields);
		
	}

	public LTS<StrategyState<State, Integer>, Action> solve() {
		return null;
	}

}
