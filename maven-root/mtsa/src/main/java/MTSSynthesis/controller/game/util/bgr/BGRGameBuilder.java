package MTSSynthesis.controller.game.util.bgr;

import java.util.HashSet;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import MTSSynthesis.controller.game.bgr.BGRGame;
import MTSSynthesis.controller.game.bgr.BGRGoal;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentImpl;
import MTSSynthesis.ar.dc.uba.model.condition.FluentPropositionalVariable;
import MTSSynthesis.ar.dc.uba.model.condition.Formula;
import MTSSynthesis.ar.dc.uba.model.language.SingleSymbol;
import MTSSynthesis.ar.dc.uba.model.language.Symbol;
import MTSSynthesis.controller.game.model.Assumptions;
import MTSSynthesis.controller.game.model.Guarantees;
import MTSSynthesis.controller.game.util.FluentStateValuation;
import MTSSynthesis.controller.game.util.GRGameBuilder;
import MTSSynthesis.controller.model.ControllerGoal;
import org.apache.commons.lang.Validate;

public class BGRGameBuilder<State, Action> extends GRGameBuilder<State, Action> {

	private MTS<State, Action> env;
	private ControllerGoal<Action> goal;


	public BGRGameBuilder(MTS<State, Action> env, ControllerGoal<Action> goal) {
		this.env = env;
		this.goal = goal;
	}

	public BGRGame<State> buldBGRGame() {
		this.validateActions(this.env, this.goal);
		Validate.isTrue(this.goal.getBuchi().size() <= 1,
				"\n Synthesizing a BGR controller with more than one  " +
				"buchi set is not supported.");

		Set<State> initialStates = new HashSet<>();
		initialStates.add(this.env.getInitialState());

		Assumptions<State> assumptions = new Assumptions<>();
		Guarantees<State> guarantees = new Guarantees<>();
		Set<State> failures = new HashSet<>();
		Set<State> buchi = new HashSet<>();

		FluentStateValuation<State> valuation = super.buildGoalComponents(this.env, this.goal, assumptions, guarantees, failures);
		this.buildGoalComponents(this.env, this.goal, assumptions, guarantees, failures);
		for (Formula formula : this.goal.getBuchi()) {
			for (State state : this.env.getStates()) {
				this.formulaToStateSet(buchi, formula, state, valuation);
			}
			if (buchi.isEmpty()) {
				Logger.getAnonymousLogger().log(Level.WARNING, "No state satisfies formula: " + formula);
			}
		}
		BGRGoal<State> bgrGoal = new BGRGoal<>(guarantees, assumptions, failures, buchi);
		BGRGame<State> game = new BGRGame<>(initialStates, this.env.getStates(), bgrGoal);
		for (State from : this.env.getStates()) {
			for (Pair<Action, State> tr : this.env.getTransitions(from, MTS.TransitionType.REQUIRED)) {
				State to = tr.getSecond();
				if (!this.goal.getControllableActions().contains(tr.getFirst())) {
					game.addUncontrollableSuccessor(from, to);
				} else {
					game.addControllableSuccessor(from, to);
				}
			}
			if (!game.isUncontrollable(from)) {
				for (State state : game.getControllableSuccessors(from)) {
					game.addPredecessor(from, state);
				}
			}
		}

		return game;
	}

	// TODO: Complete this
	public BGRGame<State> buildBGRGameForRTC(Action envYields, Action contYields) {

		this.validateActions(this.env, this.goal);
		Set<State> initialStates = new HashSet<State>();
		initialStates.add(this.env.getInitialState());
		Assumptions<State> assumptions = new Assumptions<State>();
		Guarantees<State> guarantees = new Guarantees<State>();
		Set<State> failures = new HashSet<State>();
		Set<State> buchi = new HashSet<State>();

		FluentStateValuation<State> valuation = super.buildGoalComponents(this.env, this.goal, assumptions, guarantees, failures);
		//TODO symbol should be parametrised.
		Symbol envY = new SingleSymbol(envYields.toString());
		Symbol contY = new SingleSymbol(contYields.toString());

		//Builds buchi formula.
		Fluent buchiFluent = new FluentImpl("", envY, contY, false);
		Formula buchiGoal = new FluentPropositionalVariable(buchiFluent);

		this.buildGoalComponents(this.env, this.goal, assumptions, guarantees, failures);
		BGRGoal<State> bgrGoal = new BGRGoal<>(guarantees, assumptions, failures, buchi);

		// TODO initialize successors and predecessors.

		return new BGRGame<>(initialStates, this.env.getStates(), bgrGoal);
	}


	@Override
	public void validateActions(MTS<State, Action> mts, ControllerGoal<Action> goal) {
		super.validateActions(mts, goal);
	}
}
