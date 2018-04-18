package MTSSynthesis.controller;

import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.model.ControlProblem;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSSynthesis.controller.synchronous.SynchronousControlProblem;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;

public class ControllerSynthesisFacade<S, A, M> {
    //TODO Dependency Injection
    private GRLTSControllerSynthesiserImpl<S, A> synthesiser = new GRLTSControllerSynthesiserImpl<S, A>();

    public MTS<StrategyState<S, Integer>, A> synthesiseController(MTS<S, A> mts, GRControllerGoal<A> goal) {
        MTS<StrategyState<S, Integer>, A> synthesised = synthesiser.synthesiseGR(mts, goal);
        return synthesised;
    }

    public boolean checkAssumptionsCompatibility(MTS<S, A> mts, GRControllerGoal<A> goal) {
        return synthesiser.checkGRAssumptionsCompatibility(mts, goal);
    }

    public LTS<S, A> synthesiseController(ControlProblem<S, A> cp) {
        return cp.solve();
    }

    public LTS<StrategyState<S, Integer>, A> synthesiseController(SynchronousControlProblem<S, A> cp) {
        return cp.solve();
    }

    public boolean existsControllerFrom(MTS<S, A> mts, GRControllerGoal<A> goal, S fromState) {
        return synthesiser.existsControllerFrom(mts, goal, fromState);
    }

    public MTS<StrategyState<S, Integer>, A> synthesiseControllerFrom(MTS<S, A> mts, GRControllerGoal<A> goal, S fromState) {
        return synthesiser.synthesiseControllerFrom(mts, goal, fromState);
    }

    public GRGame<S> getGame() {
        return synthesiser.getGame();
    }
}
