package MTSSynthesis.controller;

import MTSSynthesis.controller.gr.time.GamaComparator;
import MTSSynthesis.controller.gr.time.Heuristic;
import MTSSynthesis.controller.gr.time.HeuristicSolutionsSchedulerIterator;
import MTSSynthesis.controller.gr.time.LatencyTester;
import MTSSynthesis.controller.gr.time.model.ActivityDefinitions;
import MTSSynthesis.controller.gr.time.model.BetterLatencyControlProblem;
import MTSSynthesis.controller.gr.time.model.Chooser;
import MTSSynthesis.controller.gr.time.model.ComparatorPool;
import MTSSynthesis.controller.gr.time.utils.LatencyUtils;
import MTSSynthesis.controller.model.ControlProblem;
import MTSSynthesis.controller.model.gr.ConcurrencyControlProblem;
import MTSSynthesis.controller.model.gr.GRControllerGoal;
import MTSSynthesis.controller.model.gr.TransientControlProblem;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import MTSTools.ac.ic.doc.mtstools.model.impl.LTSAdapter;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSAdapter;

import java.util.HashSet;
import java.util.Set;

public class HeuristicControllerSynthesiser<S,A>{

	LatencyUtils<S,A> utils;

	public HeuristicControllerSynthesiser(){
		utils = new LatencyUtils<S,A>();
	}

	public MTS<S, A> applyHeuristics(MTS<S, A> controller, MTS<S, A> env, GRControllerGoal<A> goal) {
		LTS<S,A> realEnvironment = new LTSAdapter<S,A>(env,TransitionType.REQUIRED);
		LTS<S,A> perfectSolution =  new LTSAdapter<S,A>(controller, TransitionType.REQUIRED);
		LTS<S,A> heuristicSolution = null;
		ControlProblem<S,A> cp = null;

		if(goal.getHeuristicType().equals(Heuristic.BEST)){
			cp = new BetterLatencyControlProblem<S,A>(perfectSolution,realEnvironment,goal);
			heuristicSolution = cp.solve();
		}else if(goal.getHeuristicType().equals(Heuristic.MIN_NT)){
			cp = new TransientControlProblem<S, A, Integer>(perfectSolution, goal);
			heuristicSolution =  cp.solve();
		}else if (goal.getHeuristicType().equals(Heuristic.MAX_ACT)){
			cp = new ConcurrencyControlProblem<S, A, Integer>(perfectSolution, goal);
			heuristicSolution =  cp.solve();
		}

		if(goal.isTestLatency()){
			LatencyTester<S,A> test = new LatencyTester<S,A>(goal, realEnvironment, heuristicSolution, perfectSolution);
			test.run();
		}
		if(goal.isReachability()){
			utils.transform(heuristicSolution, utils.getFinalStates(goal,heuristicSolution));
		}
		return new MTSAdapter<S,A>(heuristicSolution);
	}
	
	public MTS<S, A> applyReachabilityPruning(MTS<S, A> controller, GRControllerGoal<A> goal) {
		utils.transform(new LTSAdapter<S,A>(controller, TransitionType.REQUIRED), utils.getFinalStates(goal,new LTSAdapter<S, A>(controller,TransitionType.REQUIRED)));
		return controller;
	}
	
}
