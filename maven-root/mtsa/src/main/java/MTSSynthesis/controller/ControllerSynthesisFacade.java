package MTSSynthesis.controller;

import MTSSynthesis.controller.game.model.SynthesisType;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSSynthesis.controller.game.gr.StrategyState;
import MTSSynthesis.controller.model.ControlProblem;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.GRGame;
import MTSSynthesis.controller.synchronous.SynchronousControlProblem;

public class ControllerSynthesisFacade<S, A, M> {
	//TODO Dependency Injection
	private LTSControllerSynthesiserImpl<S,A> synthesiser = new LTSControllerSynthesiserImpl<S, A>();
	
	public MTS<StrategyState<S, Integer>, A> synthesiseController(MTS<S, A> mts, GRControllerGoal<A> goal) {
		MTS<StrategyState<S, Integer>, A> synthesised;
		if(goal.getSynthesisType().equals(SynthesisType.GR1)){
			synthesised = synthesiser.synthesiseGR(mts, goal);
		}else if(goal.getSynthesisType().equals(SynthesisType.UNIVERSAL_REACHABILITY)){
			synthesised = synthesiser.synthesiseUniversalReachability(mts,goal);
		}else{
			throw new RuntimeException("No synthesis type was specified.");
		}
		return synthesised;
	}

	public Pair<MTS<StrategyState<S, Integer>, A> ,MTS<StrategyState<S, Integer>, A> > synthesiseBoth(MTS<S, A> mts, GRControllerGoal<A> goal){
 		return synthesiser.synthesiseBoth(mts,goal);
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

	public GRGame<S> getGame()
	{
	  return synthesiser.getGame();
	}
}
