package ltsa.dispatcher;

import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

import MTSSynthesis.controller.game.model.Rank;
import MTSSynthesis.controller.game.model.RankContext;
import MTSSynthesis.controller.game.model.RankFunction;
import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import ltsa.lts.LTSOutput;

public class ControllerUtilWTBG {

	private MTS<Long, String> environment;
	private Set<Long> goalStates;
	private RankFunction<Long> rankFunction;
	private int totalEstadosConContextoReportados;
	private HashMap<Long, Integer> cantidadDeVecesQueReporteEstado;
	private HashMap<Long, Set<String>> visited;

	public ControllerUtilWTBG(MTS<Long, String> environment, Set<Long> goalStates) {
		this.environment = environment;
		this.goalStates = goalStates;
		this.rankFunction = new IntRankFunction();
	}
	
	
	
	public ControllerUtilWTBG() {
	
	}
	
	
	
	public void computeRank(LTSOutput output) {
		long start = System.currentTimeMillis();
		
		Rank max = this.computeRankFor(this.environment.getInitialState(), new Stack<Long>());
		
		Rank newMax = null;
		for (Long state : goalStates) {
			newMax = this.computeRankFor(state, new Stack<Long>());
			if (newMax.compareTo(max)>=0) {
				max = newMax;
			}
		}
		
		output.outln("");
		output.outln("");
		output.outln("Worst time between goals " + max);
		output.outln("Computation time: " + (System.currentTimeMillis() - start) + " ms.");
		output.outln("");
	}

	private Rank computeRankFor(Long state, Stack<Long> path) {
		IntRank initialRank = null;
		if (this.goalStates.contains(state)) {
			initialRank = new IntRank();
		} else {
			initialRank = new IntRank(true);
		}
		this.rankFunction.setRank(state, initialRank);

		path.push(state);

		BinaryRelation<String, Long> transitions = environment.getTransitions(state, TransitionType.REQUIRED);
		for (Pair<String, Long> transition : transitions) {
			Long stateTo = transition.getSecond();
			Rank stateToRank = this.rankFunction.getRank(stateTo);
			if (stateToRank == null) {
				if (goalStates.contains(stateTo)) {
					this.rankFunction.setRank(stateTo, new IntRank());
				} else if (!path.contains(stateTo)) {
					this.computeRankFor(stateTo, path);
				}
			}
			this.updateRank(state, stateTo);
		}

		Long remove = path.pop();
		if (remove != state) {
			throw new RuntimeException("Deberiamos sacar el stado " + state + " pero sacamos " + remove);
		}
		return this.rankFunction.getRank(state);
	}

	private void updateRank(Long state, Long stateTo) {
		Rank max = this.rankFunction.getRank(state);
		Rank newMax = this.rankFunction.getRank(stateTo);

		if (newMax.compareTo(max) >= 0) {
			max.set(newMax);
			max.increase();
		}
	}
	
	
	public void printTrace(LTSOutput output) {
		if (this.rankFunction.getRank(this.environment.getInitialState()) == null) {
			this.computeRank(output);
		}
		IntRank max = (IntRank) this.rankFunction.getRank(environment.getInitialState());
		Long maxState = environment.getInitialState();
		for (Long goalState : goalStates) {
			IntRank newMax = (IntRank) this.rankFunction.getRank(goalState);
			if (newMax.compareTo(max)>0) {
				maxState = goalState;
				max = newMax;
			}
		}
		
		
		for (int currentRank = max.r; currentRank>0; currentRank--) {
			Pair<String, Long> nextTransition = null;
			for (Pair<String, Long> transition : environment.getTransitions(maxState, TransitionType.REQUIRED)) {
				Long stateTo = transition.getSecond();
				IntRank rankStateTo = (IntRank) this.rankFunction.getRank(stateTo);
				if (rankStateTo.r==currentRank-1 || (currentRank==1 && this.goalStates.contains(stateTo))) {
					nextTransition = transition;
					break;
				}
			}
			if (nextTransition != null) {
				output.outln("[" + maxState + "] - " + nextTransition.getFirst() + " -> ");
				maxState = nextTransition.getSecond();
			} else {
				throw new NullPointerException("Malformed ranking or transitions. ");
			}
		} 
	}

	/*
	 * VIEJO!
	 */
	public IntRank worstTimeBetweenGoals(MTS<Long, String> environment, Set<Long> goalStates, LTSOutput output) {
		long start = System.currentTimeMillis();
		HashSet<Stack<String>> setMaxPath = new HashSet<Stack<String>>();
		Stack<String> maxPath = new Stack<String>();
		//setMaxPath.add(maxPath);
		
		
		output.outln("");
		output.outln("");
		output.outln("Computing worst time between goals for initial state");
		
		
		IntRank max = longestPathToGoal(environment, goalStates, environment.getInitialState(), new HashMap<Long, Integer>(),
				setMaxPath, output);


		output.outln("Worst time between goals for initial state: " + max);
		
		
		output.outln("Computing worst time between goals for goal states. Total goal states =" + goalStates.size());
		int progress = 0;
		for (Long state : goalStates) {
			Stack<String> newPath = new Stack<String>();
			HashSet<Stack<String>> setNewPath = new HashSet<Stack<String>>();
			setNewPath.add(newPath);
			IntRank length = longestPathToGoal(environment, goalStates, state, new HashMap<Long, Integer>(), setNewPath, output);
			Pair<String, Long> n = new Pair<String, Long>("new", new Long(0));
			Pair<String, Long> o = new Pair<String, Long>("old", new Long(0));

			Pair<String, Long> updated = updateRank(max, length, o, n, setMaxPath, setNewPath.iterator().next());
			output.outln("Worst time between goals for goal state " + ++progress + " : " + length + ". Worst case till now: " + max);
		}
		maxPath = setMaxPath.iterator().next();
		output.outln("");
		output.outln("");
		output.outln("Final worst time between goals " + max);
		while (!maxPath.isEmpty()) {
			output.out(maxPath.pop() + ", ");
		}
		// output.outln(maxPath.toString());
		long totalTime = System.currentTimeMillis() - start;
		output.outln("Computation time: " + totalTime + " ms.");
		output.outln("");
		return max;
	}
	
	public IntRank worstTimeBetweenGoals2(MTS<Long, String> environment, Set<Long> goalStates, LTSOutput output) {
		long start = System.currentTimeMillis();
		
		totalEstadosConContextoReportados = 0;
		cantidadDeVecesQueReporteEstado = new HashMap<Long,Integer>();
		visited=new HashMap<Long, Set<String>>();
				
		output.outln("");
		output.outln("");
		output.outln("Computing worst time between goals for initial state");
		
		
		IntRank max = longestPathToGoal2(environment, goalStates, environment.getInitialState(), new BitSet(), new Stack<String>(),
				output);


		output.outln("Worst time between goals for initial state: " + max);
		
		
		output.outln("Computing worst time between goals for goal states. Total goal states =" + goalStates.size());
		int progress = 0;
		for (Long state : goalStates) {
			IntRank length = longestPathToGoal2(environment, goalStates, state, new BitSet(), new Stack<String>(), output);
			Pair<String, Long> n = new Pair<String, Long>("new", new Long(0));
			Pair<String, Long> o = new Pair<String, Long>("old", new Long(0));

			Pair<String, Long> updated = updateRank2(max, length, o, n);
			output.outln("Worst time between goals for goal state " + ++progress + " : " + length + ". Worst case till now: " + max);
		}
		output.outln("");
		output.outln("");
		output.outln("Final worst time between goals " + max);
		// output.outln(maxPath.toString());
		long totalTime = System.currentTimeMillis() - start;
		output.outln("Computation time: " + totalTime + " ms.");
		output.outln("");
		
		
		return max;
	}

	private IntRank longestPathToGoal2(MTS<Long, String> environment, Set<Long> goalStates, Long state, BitSet path, Stack<String> pathStack, 
			 LTSOutput output) {

//		
//		String pathString = pathStack.toString();
//		if(visited.get(state) == null) {
//				HashSet<String> visitedBitsets = new HashSet<String>();
//				visitedBitsets.add(pathString);
//				visited.put(state, visitedBitsets);
//		} else {
//			if (visited.get(state).contains(pathString))	
//				throw new RuntimeException("Visited path + State twice " + state);
//			else
//				visited.get(state).add(pathString);
//		}
//				
		IntRank max = new IntRank(true);
		Pair<String, Long> maxTransition = null;

		path.set(state.intValue()+1);
		
		BitSet visitedToStates = new BitSet();
		BinaryRelation<String, Long> transitions = environment.getTransitions(state, TransitionType.REQUIRED);
		for (Pair<String, Long> transition : transitions) {
			Long stateTo = transition.getSecond();
			int tempInt = stateTo.intValue()+1;
			if (!visitedToStates.get(tempInt)) {
				visitedToStates.set(tempInt);
				if (goalStates.contains(stateTo)) {
					maxTransition = updateRank2(max, new IntRank(), maxTransition, transition);
				} else if (!path.get(stateTo.intValue()+1)) {
					//pathStack.push(transition.getFirst() + "->" + stateTo);				
					IntRank length = longestPathToGoal2(environment, goalStates, stateTo, path, pathStack, output);
					//pathStack.pop();
					maxTransition = updateRank2(max, length, maxTransition, transition);
				}
			}
		}
//		if (path.cardinality()%20==0 &&  path.cardinality()>0)
//			output.outln(" Prefix " + path.cardinality());
		
		path.clear(state.intValue()+1);
//			throw new RuntimeException("Deberiamos sacar el estado " + state + " pero sacamos ");
//
//		totalEstadosConContextoReportados++;
//		if (cantidadDeVecesQueReporteEstado.get(state) == null) {
//			cantidadDeVecesQueReporteEstado.put(state, new Integer(0));
//		} else {
//			cantidadDeVecesQueReporteEstado.put(state, cantidadDeVecesQueReporteEstado.get(state)+1);
//		}
//		System.out.println("Estado " + state.intValue() + " tiene un camino de longitud " + max.toString() + 
//				". Es el estado/contexto numero:" + totalEstadosConContextoReportados + ". Lo visité " + cantidadDeVecesQueReporteEstado.get(state) 
//				//+ ". Path =" + pathStack
//				);	

		
		max.increase();
//		if (max.r > 50)
//			output.outln(" max " + max);
		return max;
	}
	
	private IntRank longestPathToGoal(MTS<Long, String> environment, Set<Long> goalStates, Long state, HashMap<Long, Integer> path,
			Set<Stack<String>> pathSuffix, LTSOutput output) {

		IntRank max = new IntRank(true);
		Pair<String, Long> maxTransition = null;
		Stack<String> maxSuffix = new Stack<>();
		Set<Stack<String>> setMaxSuffix = new HashSet<>();
		setMaxSuffix.add(maxSuffix);

		//path.push(state);
		path.put(state, path.keySet().size()+1);
		
		BinaryRelation<String, Long> transitions = environment.getTransitions(state, TransitionType.REQUIRED);
		for (Pair<String, Long> transition : transitions) {
			Long stateTo = transition.getSecond();
			if (goalStates.contains(stateTo)) {
				maxTransition = updateRank(max, new IntRank(), maxTransition, transition, null, null);
			} else if (!path.containsKey(stateTo)) {
				Stack<String> newSuffix = new Stack<>();
				Set<Stack<String>> setNewSuffix = new HashSet<>();
				setNewSuffix.add(newSuffix);
				IntRank length = longestPathToGoal(environment, goalStates, stateTo, path, setNewSuffix, output);
				maxTransition = updateRank(max, length, maxTransition, transition, setMaxSuffix,
						setNewSuffix.iterator().next());
			}
		}
		if (maxTransition != null) {
			maxSuffix = setMaxSuffix.iterator().next();
			maxSuffix.push(maxTransition.getFirst() + " (" + maxTransition.getSecond() + ")");
		}
		pathSuffix.clear();
		pathSuffix.add(maxSuffix);
		if (maxSuffix.size()%20 ==0 &&  maxSuffix.size()>=10)
			System.out.println("Suffix " + new Integer(maxSuffix.size()).toString() + " Prefix " + new Integer(path.size()).toString());
		
		if ( path.remove(state) == null)
			throw new RuntimeException("Deberiamos sacar el estado " + state + " pero sacamos ");
		max.increase();
		return max;
	}

	
	private Pair<String, Long> updateRank2(IntRank max, IntRank newMax, Pair<String, Long> transitionMax,
			Pair<String, Long> newTransitionMax) {
		if (newMax.compareTo(max) > 0) {
			max.set(newMax);
			return newTransitionMax;
		} else {
			return transitionMax;
		}
	}
	
	
	private Pair<String, Long> updateRank(IntRank max, IntRank newMax, Pair<String, Long> transitionMax,
			Pair<String, Long> newTransitionMax, Set<Stack<String>> maxSuffix, Stack<String> newSuffix) {
		if (newMax.compareTo(max) > 0) {
			max.set(newMax);
			if (maxSuffix != null) {
				maxSuffix.clear();
				maxSuffix.add(newSuffix);
			}
			return newTransitionMax;
		} else {
			return transitionMax;
		}
	}

	class IntRankFunction implements RankFunction<Long> {
		Map<Long, Rank> ranking = new HashMap<>();

		@Override
		public void increase(Long state) {
			this.ranking.get(state).increase();
		}

		@Override
		public boolean isInfinity(Long state) {
			return this.ranking.get(state).isInfinity();
		}

		@Override
		public void setRank(Long state, Rank rank) {
			if (this.ranking.get(state)==null) {
				this.ranking.put(state, rank);
			} else {
				this.ranking.get(state).set(rank);
			}
		}

		@Override
		public Rank getRank(Long state) {
			return this.ranking.get(state);
		}

		@Override
		public RankContext getContext() {
			throw new UnsupportedOperationException();
		}

		@Override
		public Rank getMinimum(Set<Long> states) {
			throw new UnsupportedOperationException();
		}

		@Override
		public Rank getMaximum(Set<Long> states) {
			throw new UnsupportedOperationException();
		}
		
	}

	class IntRank implements Rank {
		public Integer r = 0;
		boolean isInf = false;

		public IntRank(boolean b) {
			this.setToInfinity();
		}

		public IntRank() {
		}

		@Override
		public int compareTo(Rank aRank) {
			if (aRank == this) {
				return 0;
			}
			if (aRank instanceof IntRank) {
				IntRank o = (IntRank) aRank;
				if (o.isInfinity() && isInf)
					return 0;
				if (o.isInfinity())
					return 1;
				if (isInf)
					return -1;
				return this.r.compareTo(o.r);
			}
			throw new RuntimeException("incoparable");
		}

		@Override
		public void setToInfinity() {
			this.isInf = true;
		}

		@Override
		public void set(Rank rank) {
			if (rank instanceof IntRank) {
				IntRank irank = (IntRank) rank;
				this.r = irank.r;
				this.isInf = irank.isInf;
			} else {
				throw new RuntimeException("setRank fallo");
			}
		}

		@Override
		public boolean isInfinity() {
			return this.isInf;
		}

		@Override
		public void increase() {
			if (!this.isInf) {
				this.r++;
			} else {
				// Do nothing (-infinity + 1 = -infinity
				// throw new RuntimeException("increase fallo");
			}
		}

		@Override
		public String toString() {
			if (this.isInf) {
				return "- infty";
			} else {
				return "" + this.r;
			}
		}
	};
}