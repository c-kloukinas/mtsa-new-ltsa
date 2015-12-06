package controller.model;

import java.util.Set;

import ac.ic.doc.mtstools.model.MTS;
import controller.game.gr.StrategyState;

public interface ControlProblem<S, A, M> {

	public abstract MTS<StrategyState<Set<S>, M>, A> solve();

}