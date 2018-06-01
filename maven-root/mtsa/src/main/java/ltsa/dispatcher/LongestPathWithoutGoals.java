package ltsa.dispatcher;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import MTSTools.ac.ic.doc.commons.relations.BinaryRelation;
import MTSTools.ac.ic.doc.commons.relations.Pair;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS.TransitionType;
import ltsa.lts.LTSOutput;

public class LongestPathWithoutGoals {

	private Set<Long> goalStates;
	MTS<Long, String> environment;

	// Graph
	Map<Integer, Set<Integer>> graph;
	int graphSize;
	// int startingVertex;
	// int count;

	// Search
	boolean[] discovered;
	int[] parent;
	int time;

	// Topological sort
	ArrayDeque<Integer> sort;
	private LTSOutput output;

	public LongestPathWithoutGoals(MTS<Long, String> environment, Set<Long> goalStates, LTSOutput output) {
		this.goalStates = goalStates;
		this.output = output;
		this.environment = environment;
		this.graph = new HashMap<Integer, Set<Integer>>();
		this.graphSize = environment.getStates().size();
		this.graph.put(0, new HashSet<>()); //inicializo el error state
		for (Long state : environment.getStates()) {
			int stateGraph = state.intValue() + 1;
			Set<Integer> tos = graph.get(stateGraph);
			if (tos == null) {
				tos = new HashSet<>();
				graph.put(stateGraph, tos);
			}
			for (Pair<String, Long> transition : environment.getTransitions(state, TransitionType.POSSIBLE)) {
				int stateGraphTo = transition.getSecond().intValue() + 1;
				tos.add(stateGraphTo);
			}
		}
	}

	public void longestDistance() {
		int realInitialState = this.environment.getInitialState().intValue() + 1;
		int max = this.longestDistance(realInitialState);

		for (Long goalState : this.goalStates) {
			int realGoalState = goalState.intValue() + 1;
			int newMax = this.longestDistance(realGoalState);
			if (newMax > max) {
				max = newMax;
			}
		}
		output.outln(" ");
		output.outln("Distance = " + max);
		output.outln(" ");

	}

	public int longestDistance(int startingVertex) {
		// initiate DFS and topological sort
		discovered = new boolean[graphSize + 1];
		parent = new int[graphSize + 1];
		sort = new ArrayDeque<Integer>();

		// do topological sort
		depthFirstSearch(startingVertex, startingVertex);

		// Compute the length of the longest path ending at v by looking at its incoming
		// neighbors and adding one to the maximum length recorded for those neighbors.
		int[] longestDistance = new int[graphSize + 1];
		BitSet visited = new BitSet();
		for (int from : sort) {
			long longFrom = from-1;
			visited.set(from);
			if (!(this.goalStates.contains(longFrom) && from!=startingVertex)) {
				for (int to : graph.get(from))
					if (!visited.get(to)) 
						longestDistance[to] = Math.max(longestDistance[to], longestDistance[from] + 1);
			}

		}

		// Starting from longest distance, step back to node with next highest distance
		int max = 0;
		int endPoint = startingVertex;
		for (int i = 0; i < longestDistance.length; i++) {
			long longI = i - 1;
			if (longestDistance[i] > max && goalStates.contains(longI)) {
				max = longestDistance[i];
				endPoint = i;
			}
		}
		System.out.printf("The longest path from %d has length %d, finishing at %d.\n", startingVertex, max, endPoint);
		System.out.print("The path is: ");

		// Vamos a implementar esto cuando ande lo otro.
		 printPath(startingVertex, longestDistance, endPoint);
		System.out.println();
		return max;
	}

	public void printPath(int startingVertex, int[] longestDistance, int endPoint) {
		if (endPoint == startingVertex) {
			System.out.printf("%d ", startingVertex);
			return;
		}
		// find back-edge of highest length
		int nextDistance = -1;
		int next = startingVertex;
		for (int i = 0; i < graph.size(); i++)
			if (graph.get(i).contains(endPoint) && longestDistance[i] == longestDistance[endPoint]-1) {
				nextDistance = longestDistance[i];
				next = i;
			} 
		printPath(startingVertex, longestDistance, next);
		long i = next-1;
		BinaryRelation<String, Long> transitions = this.environment.getTransitions(i, TransitionType.POSSIBLE);
		boolean found = false;
		for (Pair<String, Long> t : transitions) {
			int longEndPoint = endPoint-1;
			if (t.getSecond()==longEndPoint) {
				System.out.print(t.getFirst() + " ");
				found = true;
			}
		}
//		if (!found) throw new RuntimeException(" Didnt find a successor for ");
		System.out.printf("%d ", endPoint);
	}

	public void depthFirstSearch(int current, int start) {
		discovered[current] = true;
		long longCurrent = current - 1;
		if (!(this.goalStates.contains(longCurrent) && current != start)) {
			for (int node : graph.get(current)) {
				if (!discovered[node]) { // if new child, add to queue
					parent[node] = current; // remember parents, for paths
					depthFirstSearch(node, start);
				}
			}
		}
		sort.push(current);
	}
}
