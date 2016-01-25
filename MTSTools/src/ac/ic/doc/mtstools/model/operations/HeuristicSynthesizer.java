package ac.ic.doc.mtstools.model.operations;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.PriorityBlockingQueue;

import ac.ic.doc.commons.relations.BinaryRelation;
import ac.ic.doc.commons.relations.MapSetBinaryRelation;
import ac.ic.doc.commons.relations.Pair;
import ac.ic.doc.mtstools.model.LTS;
import ac.ic.doc.mtstools.model.impl.LTSImpl;



/** This class contains the logic to synthesize a controller for
 *  a deterministic environment using an heuristic procedure. */
public class HeuristicSynthesizer<State, Action> {

	/** Constant used to represent an infinite distance to the goal. */
	public static final int INF = Integer.MAX_VALUE;
	
	/** Constant used to represent an undefined distance to the goal. */
	public static final int UNDEF = -1;
	
	/** Number of threads into which distribute the load of computing the heuristic. */
	private static final int THREADS = 0;
	
	/** List of LTS names (used for debugging). */
	private List<String> names;
	
	/** List of LTS that compose the environment. */
	private List<LTS<State,Action>> ltss;
	
	/** Actions the controller has to reach (at least one). */
	private Set<Action> reach;
	
	/** Actions the controller has to avoid (all of them). */
	private Set<Action> avoid;
	
	/** Set of controllable actions. */
	private Set<Action> controllable;
	
	/** Set of transitions enabled by default by each LTS. */
	private TransitionSet base;
	
	/** Set of forced actions (i.e. uncontrollable and non-synchronizing). */
	private Set<Action> forced;
	
	/** Heuristic evaluator used to rank the transitions from a state. */
	private HeuristicEvaluator heuristicEvaluator;
	
	/** List of HeuristicEvaluators as threads. */
	private List<Thread> evaluatorThreads;
	
	/** Special message used to terminate threads. */
	private Compostate poison;
	
	/** Queue of open states, the most promising state should be expanded first. */
	private BlockingQueue<Compostate> open;
	
	/** Queue of states evaluated with the heuristic.*/
	private BlockingQueue<Compostate> evaluated;
	
	/** Cache of states mapped from their basic components. */
	private Map<List<State>,Compostate> compostates;
	
	/** List of recently expanded states but yet to be opened. */
	private Deque<Compostate> expanded;
	
	/** List of reachable states after a transition (used during expansion). */
	private Deque<Set<State>> transitions;
	
	/** List of ancestors of an state (used during propagation). */
	private Deque<BinaryRelation<Action,Compostate>> ancestors;
	
	/** Set of states to be closed after goal propagation. */
	private Set<Compostate> closed; // a set?
	
	/** List of descendants of an state (used to close unnecessary descendants). */
	private Deque<Compostate> descendants;
	
	/** Initial state. */
	private Compostate initial;
	
	/** Boolean that indicates if the procedure finished or not. */
	private boolean end;
	
	/** Keeps statistic information about the procedure. */
	private Statistics statistics;
	
	
	/** This method starts the heuristic synthesis of a controller.
	 *  @param ltss, a list of LTSs that compose the environment. 
	 *  @param controllalbe, the set of controllable actions.
	 *  @param goal, the action to be reached by the controller.
	 *  @return the controller for the environment in the form of an
	 *          LTS that when composed with the environment reaches the
	 *          goal, only by enabling or disabling controllable actions
	 *          and monitoring uncontrollable actions.
	 *          Or null if no such controller exists. */
	public LTS<Long,Action> synthesize(List<String> names, List<LTS<State,Action>> ltss, Set<Action> controllable, Set<Action> reach, Set<Action> avoid) {
		this.names = names;
		this.ltss = ltss;
		this.reach = reach;
		this.avoid = avoid;
		this.controllable = controllable;
		
		open = new PriorityBlockingQueue<Compostate>();
		evaluated = new LinkedBlockingQueue<Compostate>();
		
		compostates = new HashMap<>();
		expanded = new ArrayDeque<>();
		transitions = new ArrayDeque<>(ltss.size());
		ancestors = new ArrayDeque<>();
		closed = new HashSet<>();
		descendants = new ArrayDeque<>();

		{
			Set<Action> alphabet = buildAlphabet();
			base = new TransitionSet(alphabet);
			forced = buildForcedActions(alphabet);
		}

		statistics = new Statistics();
		poison = new Compostate(null);
		
		initial = buildInitialState();
		initial.open();
		
		LTS<Long,Action> result = null;

		evaluatorThreads = new ArrayList<>();
		for (int i = 0; i < THREADS; ++i) {
			Thread evaluator = new Thread(new HeuristicEvaluator());
			evaluatorThreads.add(evaluator);
			evaluator.start();
		}
		if (evaluatorThreads.isEmpty())
			heuristicEvaluator = new HeuristicEvaluator();
		
		try {
			statistics.start();
			
			if (evaluatorThreads.isEmpty()) {
				while (waitEnd()) {
					doEval();
					doOpen();
				}
			} else {
				while (waitEnd()) {
					doOpen();
				}
			}
			
			statistics.end();
			result = buildController();
			
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
		
		for (int i = 0; i < THREADS; ++i)
			open.add(poison);
			
		return result;
	}
	
	
	/** Returns the statistic information about the procedure. */
	public Statistics getStatistics() {
		return statistics;
	}
	
	
	/** Returns whether the synthesis procedure has finished. */
	private boolean waitEnd() throws InterruptedException {
		return !end;
	}
	
	
	/** Notifies that the synthesis procedure has finished. */
	private void notifyEnd() {
		end = true;
	}
	
	
	/** Creates (or retrieves from cache) a state in the composition given
	 *  a list with its base components.
	 *  @param states, a list of states with one state per LTS in the
	 *         environment, the position of each state in the list reflects
	 *         to which LTS that state belongs. */
	private Compostate buildCompostate(List<State> states) {
		Compostate result = compostates.get(states);
		if (result == null) {
			result = new Compostate(states);
			compostates.put(states, result);
			statistics.incExpanded();
		}
		return result;
	}
	
	
	/** Creates the controller's initial state. */
	private Compostate buildInitialState() {
		List<State> states = new ArrayList<>(ltss.size());
		for (LTS<State,Action> lts : ltss)
			states.add(lts.getInitialState());
		Compostate result = buildCompostate(states); // for non-deterministic LTS I need the tau-closure as a set of initial states
		return result;
	}
	
	
	/** Builds the environment alphabet, that is, the union of the alphabets
	 *  of each LTS in the composition. */
	private Set<Action> buildAlphabet() {
		Set<Action> alphabet = new HashSet<>();
		for (LTS<State,Action> lts : ltss)
			alphabet.addAll(lts.getActions());
		return alphabet;
	}
	
	
	/** Populates the set of forced actions. */
	private Set<Action> buildForcedActions(Set<Action> alphabet) {
		Set<Action> result = new HashSet<Action>();
		for (Action action : alphabet) {
			if (!isControllable(action)) {
				int count = 0;
				for (int i = 0; i < ltss.size() && count < 2; ++i) {
					if (ltss.get(i).getActions().contains(action))
						count++;
				}
				if (count == 1)
					result.add(action);
			}
		}
		return result;
	}
	
	
	/** Evaluates through the heuristic the next state to open (if necessary). */
	private void doEval() throws InterruptedException {
		Compostate compostate = open.remove();
		if (compostate.isLive()) {
			if (!compostate.isEvaluated()) { // redundant
				heuristicEvaluator.eval(compostate);
				statistics.incEvaluated();
			} else {
				statistics.incRevisited();
			}
		}
		evaluated.add(compostate);
	}
	
	
	/** Expands the next recommendation of an open state and opens its child.
	 *  If no further recommendations are available the state is marked as an
	 *  error, and the error is propagated to its ancestors.
	 *  If the state is controllable and has further recommendations the parent
	 *  state is left open and competes with its children in the open queue.
	 *  This avoids a DFS type of search. On the other hand, uncontrollable
	 *  states are never left opened since all its children need to be explored
	 *  eventually, thus a DFS to a failure seems like a better approach. */
	private void doOpen() throws InterruptedException {
		Compostate compostate = evaluated.remove();
		if (compostate.getStates() == null)
			return;
		compostate.inOpen = false;
		if (!compostate.hasValidRecommendation()) {
			if (isError(compostate) || compostate.getChildren().isEmpty())
				propagateError(compostate);
			else if (isGoal(compostate))
				propagateGoal(compostate);
			// what happens if it is a loop?
		} else {
			Recommendation recommendation = compostate.nextRecommendation();
			expand(compostate, recommendation);
			openChildren(compostate, recommendation);
			if (compostate.isControlled() && compostate.hasValidRecommendation() && !isGoal(compostate))
				compostate.open();
		}
	}
	
	
	/** Expands a state following a given recommendation.
	 *  Internally this populates the transitions and expanded lists. */
	private void expand(Compostate compostate, Recommendation recommendation) { // I am working in a compostate basis, but I could work in a bisimilar partition and produce a minimal controller. This would reduce repetition, but increase the cost of maintaining the partitions.
		Action action = recommendation.getAction();
		List<State> states = compostate.getStates();
		int size = states.size();
		for (int i = 0; i < size; ++i) {
			Set<State> image = ltss.get(i).getTransitions(states.get(i)).getImage(action);
			if (image == null || image.isEmpty()) {
				if (ltss.get(i).getActions().contains(action)) { // tau does not belong to the lts alphabet, yet it may have a valid image, but I do not want taus at this stage
					transitions.clear();
					System.err.println("Invalid action: " + action);
					return; // do not expand an state through an invalid action
				}
				image = Collections.singleton(states.get(i));
			}
			transitions.add(image);
		}
		List<State> childStates = new ArrayList<>();
		for (Set<State> singleton : transitions) // cartesian for non-deterministic states
			childStates.add(singleton.iterator().next());
		transitions.clear();
		Compostate child = buildCompostate(childStates);
		compostate.addChild(action, child);
		child.addParent(action, compostate);
		if (recommendation.getEstimate() == 1)
			compostate.setDistance(1);
		if (!isGoal(child))
			child.setEstimate(recommendation.getEstimate()-1);
		expanded.add(child);
	}
	
	
//	/** Computes the cartesian product between multiple sets of states.
//	 *  Internally this is used to consume transitions produced by the expand
//	 *  method, while producing the list of states of the new states. */
//	private Deque<List<State>> cartesian(Deque<Set<State>> statesByLTS) { // non-deterministic states should be modeled with a set of lists, thus cartesian should be used while expanding a new state
//		Deque<List<State>> result = new ArrayDeque<>();
//		Deque<List<State>> buffer = new ArrayDeque<>();
//		Deque<List<State>> swap;
//		result.add(new ArrayList<State>());
//		while (!statesByLTS.isEmpty()) {
//			Set<State> states = statesByLTS.pop();
//			while (!result.isEmpty()) {
//				List<State> list = result.pop();
//				for (State state : states) {
//					List<State> newList = new ArrayList<>(list);
//					newList.add(state);
//					buffer.add(newList);
//				}
//			}
//			swap = result;
//			result = buffer;
//			buffer = swap;
//		}
//		return result;
//	}
	
	
	/** Open the children of a given state following a recommendation.
	 *  Internally this consumes states from the expanded list produced by
	 *  the expand method and effectively opens them. This method also checks
	 *  if the children have already been flagged as errors or goals and
	 *  propagates the information accordingly. */
	private void openChildren(Compostate compostate, Recommendation recommendation) {
		while (!expanded.isEmpty()) {
			Compostate child = expanded.pop();
			//System.out.println(compostate + " --" + recommendation + "--> " + child);
			System.out.print(recommendation + " --> ");
			if (isError(child))
				propagateError(child);
			else if (isGoal(child)) {
				//setGoal(compostate, recommendation.getAction());
				//propagateGoal(compostate); // I should check why errors and goals propagate from different points...
				                             // Maybe I should always propagate from an action to a state, instead from the child alone
				propagateGoal(recommendation.getAction(), compostate);
			}
			else if (child.isLive()) // FIXME: I need to properly detect loops and not necessarily propagate error (i.e. fairness constraints)
				propagateError(child);
			else
				child.open();
		}

//		boolean error = false; // if one of the non-deterministic child is an error cut everything
//		Iterator<Compostate> it = expanded.iterator();
//		while (!error && it.hasNext()) {
//			Compostate child = it.next();
//			if (error = isError(child))
//				propagateError(child);
//		}
//		if (error) {
//			expanded.clear();
//		} else {
//			boolean goal = true;
//			while (!expanded.isEmpty()) {
//				Compostate child = expanded.pop();
//				System.out.println(compostate + " --" + recommendation + "--> " + child);
//				if (!isGoal(child)) {
//					child.open();
//					goal = false;
//				}
//			}
//			if (goal) {
//				System.out.println("Goal!");
//				setGoal(compostate, recommendation.getAction()); // wrong, should propagate from the child
//				propagateGoal(compostate);
//			}
//		}
	}
	
	
	/** Given a state known to be an error this method propagates this
	 *  information back to its ancestors. Uncontrollable ancestors are also
	 *  marked as errors since we need all of their children to be goals. Then
	 *  the other descendants are also closed. Controllable ancestors
	 *  with remaining options stop the propagation, since we only need one of
	 *  its children to reach the goal. However, exhausted controllable state
	 *  are marked as errors and continue the propagation. */
	private void propagateError(Compostate compostate) {
		addAncestors(compostate);
		setError(compostate);
		while (!ancestors.isEmpty()) {
			for (Pair<Action,Compostate> predecesor : ancestors.pop()) {
				Compostate predState = predecesor.getSecond();
				if (predState.isControlled()) { // controllable
					closeDescendants(predecesor.getFirst(), false, predState); // close non-deterministic children
					if (!predState.hasValidRecommendation() && predState.getChildren().isEmpty()) {
						addAncestors(predState);
						setError(predState);
					}
				} else { // uncontrollable
					closeDescendants(null, false, predState); // close all children
					addAncestors(predState);
					setError(predState);
				}
			}
		}
	}
	
	
	/** Given a state known to be a goal this method propagates this
	 *  information back to its ancestors. Controllable ancestors are marked
	 *  as goals and continue the propagation, since we need only one of its
	 *  children to reach the goal. Then the other descendants are closed.
	 *  Uncontrollable states with remaining options stop the propagation,
	 *  since we need all of their children to reach the goal. Thus, we
	 *  reopen them to allow the exploration to continue. Exhausted
	 *  uncontrollable states can be safely marked as goals and allow to
	 *  continue with the propagation. */
	private void propagateGoal(Compostate compostate) {
		addAncestors(compostate);
		propagateGoal();
	}
	
	
	/** Given an ancestor relation (action,parent) from a state known to be
	 *  a goal this method propagates this information back to its ancestors.
	 *  Controllable ancestors are marked as goals and continue the propagation,
	 *  since we need only one of its children to reach the goal.
	 *  Uncontrollable states with remaining options stop the propagation,
	 *  since we need all of their children to reach the goal. Thus, we
	 *  reopen them to allow the exploration to continue. Exhausted
	 *  uncontrollable states can be safely marked as goals and allow to
	 *  continue with the propagation. */
	private void propagateGoal(Action action, Compostate parent) {
		BinaryRelation<Action, Compostate> heir = new MapSetBinaryRelation<>();
		heir.addPair(action, parent);
		ancestors.addLast(heir);
		propagateGoal();
	}
	
	
	/** [INTERNAL] Given an ancestor relation in the ancestors internal
	 *  list from a state known to be a goal this method propagates this 
	 *  information back to its ancestors. */
	private void propagateGoal() {
		while (!ancestors.isEmpty()) {
			for (Pair<Action,Compostate> predecesor : ancestors.pop()) {
				Action predAction = predecesor.getFirst();
				Compostate predState = predecesor.getSecond();
				if (predState.isControlled()) { // controllable
					// if (isGoalParent(predState, predAction)) { // all non-deterministic children lead to a goal
						addAncestors(predState);
						setGoal(predState, predAction);
						closed.add(predState);
					// }
				} else { // uncontrollable
					// if (isGoalParent(predState, predAction)) { // all non-deterministic children lead to a goal
					if (predState.hasValidRecommendation()) {
							predState.open();
						} else {
							addAncestors(predState);
							setGoal(predState, predAction);
						}
					// }
				}
			}
		}
		for (Compostate state : closed) // after a sequence of goal states has been marked close the other children
			closeDescendants(null, true, state);
		closed.clear();
	}
	
	
	/** Adds the parents of a given state to the ancestor list (used during
	 *  goal and error propagation). */
	private void addAncestors(Compostate compostate) {
		BinaryRelation<Action,Compostate> parents = compostate.getParents();
		if (parents != null) {
			ancestors.add(parents);
			compostate.releaseParents();
		}
	}
	
	
//	/** Checks if a given state is the parent of a goal state following a given action. */
//	private boolean isGoalParent(Compostate compostate, Action action) {
//		boolean result = true;
//		Iterator<Compostate> it = compostate.getChildren().getImage(action).iterator();
//		while (result && it.hasNext())
//			result &= isGoal(it.next());
//		return result;		
//	}
	
	
	/** Closes, that is removes from the open list, all the states that descend
	 *  from a given ancestor. If this action is triggered by a goal propagation
	 *  only non-goal-reaching descendants are closed. On the other hand, if
	 *  triggered by an error propagation, only the error-reaching children are
	 *  closed. 
	 *  @param action, the action that lead to closing the descendants.
	 *         If the action leads to a goal all the other children are closed.
	 *         If the action leads to an error only those children are closed.
	 *         If the action is null all children are closed.
	 *  @param goal, boolean whether the action leads to a goal or an error.
	 *  @param compostate, the ancestor from which descendants are to be closed. */
	private void closeDescendants(Action action, boolean goal, Compostate compostate) {
		for (Pair<Action,Compostate> transition : compostate.getChildren()) {
			Action childAction = transition.getFirst();
			Compostate childState = transition.getSecond();
			if (compostate.isObjective(childAction)) // avoid closing children that lead to objectives
				continue;
			if (action == null || (childAction.equals(action) ? !goal : goal)) {
				compostate.removeChild(childAction);
				childState.removeParent(childAction, compostate);
				if (!childState.hasLiveParent())
					descendants.add(childState);
			}
		}
		while (!descendants.isEmpty()) {
			Compostate successor = descendants.pop();
			if (successor.isLive()) {
				successor.close();
				for (Pair<Action, Compostate> transition : successor.getChildren()) {
					Compostate succState = transition.getSecond();
					if (!succState.hasLiveParent())
						descendants.add(succState);
				}
			}
		}
	}
	
	
	/** Returns whether a given state is an error or not. */
	private boolean isError(Compostate compostate) {
		return compostate.getEstimate() == INF;
	}
	
	
	/** Marks a given state as an error. */
	private void setError(Compostate compostate) {
		setFinal(compostate, false);
	}
	
	
	/** Returns whether a given state is a goal or not. */
	private boolean isGoal(Compostate compostate) {
		return compostate.getEstimate() == 0;
	}
	
	
	/** Marks a given state as a goal. */
	private void setGoal(Compostate compostate, Action action) {
		compostate.updateDistance(action);
		compostate.addObjective(action);
		setFinal(compostate, true);
	}
	
	
	/** Marks a given state as final, closing it and releasing some resources. */
	private void setFinal(Compostate compostate, boolean goal) {
		compostate.close();
		compostate.setEstimate(goal ? 0 : INF);
		compostate.clearRecommendations();
		if (compostate == initial)
			notifyEnd();
	}
	
	
	/** Returns whether a given action is controllable or not. */
	private boolean isControllable(Action action) {
		return controllable.contains(action);
	}
	
	
	/** After the synthesis procedure this method builds a controller in the 
	 *  form of an LTS by starting in the initial state and following all the
	 *  non-closed descendants. If there is no controller for the given
	 *  environment this method returns null. */
	private LTS<Long, Action> buildController() {
		if (isError(initial))
			return null;
		long i = 0;
		LTSImpl<Long, Action> result = new LTSImpl<Long, Action>(i);
		Map<Compostate, Long> ids = new HashMap<>();
		ids.put(initial, i++);
		descendants.add(initial);
		Set<Pair<Action,Compostate>> transitions = new HashSet<>();
		while (!descendants.isEmpty()) {
			Compostate successor = descendants.poll();
			if (successor.isControlled() && successor.distance != 1) {
				Pair<Action,Compostate> best = null;
				int distance = INF;
				for (Pair<Action,Compostate> transition : successor.getChildren()) {
					int update = transition.getSecond().getDistance();
					if (distance > update) {
						distance = update;
						best = transition;
					}
				}
				if (best != null)
					transitions.add(best); // only add the best controllable action
			} else {
				transitions.addAll(successor.getChildren()); // add all uncontrollable actions
			}
			for (Pair<Action,Compostate> transition : transitions) {
				Action action = transition.getFirst();
				Compostate child = transition.getSecond();
				if (!ids.containsKey(child)) {
					ids.put(child, i++);
					descendants.add(child);
				}
				result.addState(ids.get(child));
				result.addAction(action); // I should add all the alphabet not only the reachable part...
				result.addTransition(ids.get(successor), action, ids.get(child));
			}
			transitions.clear();
		}
		statistics.setUsed(result.getStates().size());
		return result;
	}
	
	
//	/** This enum lists the possible types of a state. */
//	private enum Type {
//		CONTROLLABLE, UNCONTROLLABLE, MIXED, DEADLOCK
//	}
	
	
	
	/** This class holds the logic to make an heuristic evaluation of a given
	 *  state. This works by building an abstraction and computing an estimate
	 *  of the distance to a goal for each available action. The estimates can
	 *  then be used to rank the transitions to explore. */
	private class HeuristicEvaluator implements Runnable {
		
		// private List<LTS<State,Action>> ltss; // difficult to clone, if read only I refer to the global list
		
		/** Set of transitions enabled by each LTS. */
		private TransitionSet enabled;
		
		/** States considered during an execution of the evaluator. */
		private Set<HState> states;
		
		/** States from the "generation" in which back-propagation is working. */
		private Set<HState> update;
		
		/** States that have not been previously considered and that are now available. */
		private Set<HState> fresh;
		
		/** States known to be deadlocks. */
		private Set<HState> deadlocks;
		
		/** States known to be errors. */
		private Set<HState> errors;
		
		/** Set of actions that are enabled by all the LTSs. */
		private Set<Action> ready;
		
		
		private int generations; /// 
		
		/** Maps for each state known to be a goal the actions and parents that led to them. */
		private Map<HState, BinaryRelation<Action,HState>> goals;
		
		/** Pending transitions for a given action. */
		private Map<Action, Pair<Set<HState>,Set<HState>>> pending;
		
		
		private Map<Action, Pair<Set<HState>,Set<HState>>> enablers;
		
		/** Cache of heuristic states used to reduce dynamic allocations. */
		private Map<Integer, HashMap<State, HState>> cache;
		
		/** Maps each state with its most promising children (keeping the computed estimates). */
		private Map<HState, Map<Action, Pair<HState, Integer>>> suggestions;
		
		
		/** Constructor for an heuristic evaluator. */
		public HeuristicEvaluator() {
			states = new HashSet<>();
			update = new HashSet<>();
			fresh = new HashSet<>();
			deadlocks = new HashSet<>();
			errors = new HashSet<>();
			ready = new HashSet<>();
			goals = new HashMap<>();
			pending = new HashMap<>();
			enablers = new HashMap<>();
			cache = new HashMap<>();
			suggestions = new HashMap<>();
		}
		
		
		/** Evaluates the heuristic for a given state and sets the ranking of
		 *  recommendations. */
		private void eval(Compostate compostate) {
			if (!compostate.isEvaluated()) {
				init(compostate);
				buildMonotonic(compostate);
				if (!goals.isEmpty()) {
					backPropagateEstimates(compostate);
					compostate.sortRecommendations();
				} else { // goal unreachable (iff the heuristic proves to be admissible)
					compostate.setEstimate(INF);
				}
				clear();
			}
		}
		
		
		/** Initialize the heuristic evaluator state. */
		private void init(Compostate compostate) {
			enabled = base.clone();
		}
		
		
		/** Returns whether an action is a goal or not. */
		private boolean isGoal(Action action) {
			return reach.contains(action);
		}
		
		
		/** Returns whether an action is an error or not. */
		private boolean isError(Action action) {
			return avoid.contains(action);
		}
		
		
		/** Builds (or retrieves from cache) an heuristic state. */
		private HState buildHState(int lts, State state) {
			HashMap<State, HState> table = cache.get(lts); 
			if (table == null) {
				table = new HashMap<State, HState>();
				cache.put(lts, table);
			}
			HState hstate = table.get(state);
			if (hstate == null) {
				hstate = new HState(lts, state);
				table.put(state, hstate);
			}
			return hstate;
		}
		
		
		/** Builds the monotonic abstraction from a given state.
		 *  In this abstraction once an action is enabled is never disabled,
		 *  thus it exhausts all possible actions fast and allows to compute
		 *  an estimate distance to the goal action. */
		private void buildMonotonic(Compostate compostate) {
			for (int i = 0; i < compostate.getStates().size(); ++i)
				fresh.add(buildHState(i, compostate.getStates().get(i)).setGeneration(0));
			states.addAll(fresh);
			deadlocks.addAll(fresh);
			for (generations = 0; updatePending(); ++generations) {
				for (Action action : ready) {
					Pair<Set<HState>,Set<HState>> associations = pending.get(action);
					for (HState parent : associations.getFirst()) {
						for (HState child : associations.getSecond()) {
							if (parent.lts != child.lts || parent.getTransitions().getImage(action).contains(child.state))
								updateFresh(parent, action, child, generations);
						}
					}
					///
					Pair<Set<HState>,Set<HState>> enabler = enablers.get(action);
					if (enabler != null) {
//						for (HState parent : associations.getFirst()) { // Am I interested in these backwards transitions?
//							for (HState child : enabler.getSecond()) {
//								if (parent.lts != child.lts)
//									updateFresh(parent, action, child, generations);
//							}
//						}
						for (HState parent : enabler.getFirst()) {
							for (HState child: associations.getSecond()) {
								if (parent.lts != child.lts)
									updateFresh(parent, action, child, generations);
							}
						}
					}
					///
					//pending.remove(action); // I could clear both sets and cache the pair...
				}
				///
				for (Action action : ready) {
					Pair<Set<HState>,Set<HState>> enabler = enablers.get(action);
					if (enabler == null) {
						enablers.put(action, enabler =
							new Pair<Set<HState>,Set<HState>>(new HashSet<HState>(), new HashSet<HState>()));
					}
					enabler.getFirst().addAll(pending.get(action).getFirst());
					enabler.getSecond().addAll(pending.get(action).getSecond());
					pending.remove(action);
				}
				///
			}
			states.clear();
		}
		
		
		/** Updates pending transitions considering the last states added to
		 *  the abstraction. Internally consumes fresh states and produces
		 *  pending transitions. Returns true if pending transitions were
		 *  produced. */
		private boolean updatePending() {
			ready.clear();
			for (HState state : fresh) {
				for (Pair<Action,State> transition : state.getTransitions()) {
					Action action = transition.getFirst();
					HState target = buildHState(state.lts, transition.getSecond());
					addAssociation(action, state, target);
					if (enabled.contains(action) || enabled.add(state.lts, action))
						ready.add(action); // may be inefficient processing all associations, but we need this for correctness
				}
			}
			fresh.clear();
			// if starting isEmpty I can add each ready action here to the starting set to avoid the computation of the transitions of a compostate... dunno how that works with non-determinism
			return !ready.isEmpty();
		}
		
		
		/** If novel adds a state to the fresh queue. If this is the first child
		 *  of the given parent, the parent is removed from the error set and
		 *  assigned a generation in this step. */
		private void updateFresh(HState parent, Action action, HState child, int generation) {
			deadlocks.remove(parent);
			parent.setGeneration(generation);
			if (isGoal(action)) {
				addGoal(child, action, parent, generation);
			} else {
				boolean novel = states.add(child); // states does not necessarily contains goals
				child.addParent(action, parent);
//				System.out.println(parent + "--" + action + "-->" + child + " (" + generation + ")");
				///
				if (isError(action)) {
					errors.add(child); // I could end with the same state in goals and errors...
				} else
				///
				if (novel) {
					deadlocks.add(child);
					fresh.add(child); // I could detect other unavoidable error states and skip the add...
				}
			}
		}
		
		
		/** Returns the pending associations (non-performed transitions) for a given action. */
		private Pair<Set<HState>,Set<HState>> getAssociations(Action action) {
			Pair<Set<HState>,Set<HState>> associations = pending.get(action);
			if (associations == null)
				pending.put(action, associations = Pair.create(
					(Set<HState>)new HashSet<HState>(), (Set<HState>)new HashSet<HState>()));
			return associations;
		}
		
		
		/** Adds a pending association for two states. */
		private void addAssociation(Action action, HState source, HState target) {
			Pair<Set<HState>,Set<HState>> associations = getAssociations(action);
			associations.getFirst().add(source);
			associations.getSecond().add(target);
		}

		
		/** Propagates estimated distances from the states marked as goals/errors
		 *  during the abstraction procedure back to the initial states.
		 *  For controllable states we take the minimum of its children.
		 *  For uncontrollable and mixed states we optimistically take the minimum
		 *  to ensure admissibility. */
		private void backPropagateEstimates(Compostate compostate) {
			populateErrors(); // set the estimate of errors first just in case the same state is an error and a goal (optimistic)
			populateGoals(compostate);
			while (!update.isEmpty()) {
				for (HState current : update) {
					for (Pair<Action,HState> transition : current.getParents()) {
						Action action = transition.getFirst();
						HState parent = transition.getSecond();
						int estimate =
							current.estimate == INF ? INF :
							current.generation > parent.generation ? current.estimate + current.generation - parent.generation :
								current.estimate + parent.generation - current.generation;
							//current.estimate + Math.max(1, current.generation - parent.generation);
						///
						if (estimate < INF && estimate > generations)
							estimate = generations+1;
						///
						int changes = parent.updateDirection(action, current, estimate);
						if (changes != 0) // if the update may propagate changes
							deferPropagation(parent);
						if (contains(compostate, parent) && contains(compostate, action))
							updateSugestions(parent, action, current, estimate);
					}
				}
				promotePropagation();
			}
			extractRecommendations(compostate); // after reaching the fix-point set the recommendations
		}
		
		
		/** Populates the update list with goal states found during the
		 *  construction of the abstraction. */
		private void populateGoals(Compostate compostate) {
			for (Entry<HState,BinaryRelation<Action,HState>> entry : goals.entrySet()) {
				HState child = entry.getKey();
				for (Pair<Action,HState> transition : entry.getValue()) {
					Action action = transition.getFirst();
					HState parent = transition.getSecond();
					update.add(parent);
					if (contains(compostate, parent) && contains(compostate, action))
						updateSugestions(parent, action, child, parent.estimate);
				}
			}
		}
		
		
		/** Populates the update list with error states found during the
		 *  construction of the abstraction. */
		private void populateErrors() {
			for (HState state : deadlocks) {
				state.estimate = generations+1; // set biggest non-infinite estimate
				update.add(state);
			}
			for (HState	state : errors) {
				state.estimate = INF;
				update.add(state);
			}
		}
		
		
		/** Sets a parent state for further propagation but delays it until all
		 *  its children have been propagated or there are no other state to
		 *  propagate (which implies there is a loop in the abstraction). */
		private void deferPropagation(HState state) {
			if (state.unpropagated.isEmpty()) { // children propagation complete
				fresh.add(state);
				states.remove(state);
			} else { // delay states with pending children propagations
				states.add(state);
			} // should I send to INF a loop? No, loops in the abstraction may not be real...
		}
		
		
		/** Sets the update list with the next states to propagate from. */
		private void promotePropagation() {
			if (fresh.isEmpty()) {
				int missing = INF;
				for (HState state : states) {
					missing = Math.min(missing, state.unpropagated.size());
				}
				if (missing > 0) {
					for (HState state : states) {
						if (state.unpropagated.size() == missing)
							fresh.add(state);
					}
					states.removeAll(fresh);
				}
			}
			update.clear();
			Set<HState> swap = fresh;
			fresh = update;
			update = swap;
		}
		
		
		/** Extracts from the suggestions list actual recommendations for the composed state. */
		private void extractRecommendations(Compostate compostate) {
//			for (Map<Action, Pair<HState, Integer>> map : suggestions.values()) { // after reaching the fix-point set the recommendations
//				for (Entry<Action, Pair<HState, Integer>> sugestion : map.entrySet()) {
//					Pair<HState, Integer> pair = sugestion.getValue();
//					compostate.addRecommendation(sugestion.getKey(), pair.getSecond());
//				}
//			}
			Map<Action, Pair<HState,HState>> proposals = new HashMap<>();
			Map<Action, Integer> recommendations = new HashMap<>();
			for (Entry<HState, Map<Action, Pair<HState, Integer>>> suggestion : suggestions.entrySet()) {
				HState parent = suggestion.getKey();
				Map<Action, Pair<HState, Integer>> map = suggestion.getValue();
				for (Entry<Action, Pair<HState, Integer>> entry : map.entrySet()) {
					Action action = entry.getKey();
					HState child = entry.getValue().getFirst();
					Integer estimate = entry.getValue().getSecond();
					Pair<HState,HState> proposal = proposals.get(action);
					Integer guiadance = recommendations.get(action);
					if (proposal == null) {
						proposals.put(action, Pair.create(parent,child));
						recommendations.put(action, estimate);
					} else if (proposal.getFirst().lts == proposal.getSecond().lts && guiadance == INF) {
					} else if (parent.lts == child.lts && estimate == INF) {
						proposals.put(action, Pair.create(parent, child));
						recommendations.put(action, estimate);
					} else if (guiadance > estimate){
						proposals.put(action, Pair.create(parent, child));
						recommendations.put(action, estimate);
					}
				}
			}
			for (Entry<Action,Integer> recommendation : recommendations.entrySet()) {
				compostate.addRecommendation(recommendation.getKey(), recommendation.getValue());
//				System.out.println(path(proposals.get(recommendation.getKey()).getFirst()));
			}
		}
		
		private String path(HState state) {
			String result = "";
			if (state.direction != null) {
				result = state.toString() + "-" + state.direction + "(" + state.estimate + ")->" + path(state.debugchild);
			}
			return result;
		}
		
		
		/** Returns whether an heuristic state is considered to be part of a state. */
		private boolean contains(Compostate compostate, HState state) {
			return compostate.getStates().get(state.lts).equals(state.state);
		}
		
		
		/** Returns whether an action is available from a given state. */
		private boolean contains(Compostate compostate, Action action) {
			return compostate.getTransitions().contains(action);
		}
		
		
		/** Updates an heuristic state suggestion with a new transition if better. */
		private void updateSugestions(HState parent, Action action, HState child, int estimate) {
			Map<Action, Pair<HState, Integer>> sugestion = suggestions.get(parent);
			if (sugestion == null)
				suggestions.put(parent, sugestion = new HashMap<>());
			Pair<HState, Integer> pair = sugestion.get(action);
			HState original = null;
			Integer current = null;
			if (pair != null) {
				original = pair.getFirst();
				current = pair.getSecond();
			}
//			boolean keep = current == null ||                                                  // nothing assigned
//				(state.lts == target.lts && !target.equals(original) && current < estimate) || // pessimistic choice of non-deterministic action
//				((state.lts != target.lts || target.equals(original)) && current > estimate);  // optimistic choice of cross-lts action
			///
			boolean keep = current == null || // FIXME: Keep only generation 0 and 1 transitions. Use the best estimate unless there is at least one INF.
					                          // Be careful INFs can be overwritten if from the same parent I arrive to the same child.
				(original.equals(child) && current > estimate) ||
				(!original.equals(child) && current != INF && (estimate == INF || current > estimate));
			///
			if (keep) {
				sugestion.put(action, Pair.create(child, estimate));
				System.out.println(parent + " --" + action + "(" + (estimate == INF ? "INF" : estimate) + ")-> " + child + " {" + child.generation + "}"); ///
			} else {
				System.err.println(parent + " --" + action + "(" + (estimate == INF ? "INF" : estimate) + ")-> " + child + " {" + child.generation + "}"); ///
			}
		}
		
		
		/** Marks a given child state as a goal in the abstraction. */
		private void addGoal(HState child, Action action, HState parent, int generation) {
			BinaryRelation<Action,HState> relation = goals.get(child);
			if (relation == null)
				goals.put(child, relation = new MapSetBinaryRelation<Action,HState>());
			relation.addPair(action, parent);
			parent.estimate = 1 + generation - parent.generation; // can I set the estimate twice?
		}
		
		
		/** Clears the internal state of the heuristic evaluator. */
		private void clear() {
			for (Entry<Integer, HashMap<State, HState>> lts : cache.entrySet())
				for (Entry<State, HState> state : lts.getValue().entrySet())
					state.getValue().clear();
			update.clear();
			deadlocks.clear();
			errors.clear();
			suggestions.clear();
			goals.clear();
			enablers.clear(); ///
		}
		
		
		/** Runs the evaluator as a service that consumes states to evaluate from the
		 *  open queue and pushes the results into the evaluated queue. */
		@Override
		public void run() {
			try {
				while (true) {
					Compostate compostate = open.take();
					if (compostate.getStates() == null)
						return;
					if (compostate.isLive()) {
						if (!compostate.isEvaluated()) { // redundant
							eval(compostate);
							statistics.incEvaluated();
						} else {
							statistics.incRevisited();
						}
					}
					evaluated.add(compostate);
				}
			}
			catch (InterruptedException e) {}
		}
		
		
		
		/** This class represents an Heuristic State, that is a state in the
		 *  abstraction that is used to estimate the distance to the goal. */
		private class HState {
			
			/** The id of the LTS to which this state belongs. */
			private int lts;
			
			/** The original state this represents in the abstraction. */
			private State state;
			
			/** Iteration number when this state stopped being considered an error. */
			private int generation;
			
			/** Estimated distance to the goal. */
			private int estimate;
			
			/** Controllability type. */
			//private Type type;
			
			/** Most promising direction to reach the goal. */
			private Action direction;
			
			private HState debugchild;
			
			/** The LTS into which the direction points. */
			//private int machine;
			
			/** Parents of this state in the abstraction. */
			private BinaryRelation<Action, HState> parents;
			
			/** Parents this state has in the abstraction (pending back-propagation). */
			private Set<HState> unpropagated;
			
			/** States visited multiple times during back-propagation (loop states). */
			private Map<HState, Integer> repeated;
			
			
			/** Constructor for an Heuristic State. */
			public HState(int lts, State state) {
				this.lts = lts;
				this.state = state;
				this.parents = new MapSetBinaryRelation<Action,HState>();
				this.unpropagated = new HashSet<HState>();
				this.repeated = new HashMap<HState, Integer>();
				clear();
			}
			
			
			/** Returns the outgoing transitions from this state in its own LTS. */
			public BinaryRelation<Action,State> getTransitions() {
				return ltss.get(lts).getTransitions(state);
			}
			
			
//			/** Increases the count of explored directions from this state to its
//			 *  children. This is used to detect loops in the back-propagation. */
//			private int addDirection(HState child) {
//				Integer count = repeated.get(child);
//				repeated.put(child, count = (count == null ? 0 : count+1));
//				return count;				
//			}
			
			
			/** Updates the most promising direction of this state given a new
			 *  action and estimate. It takes into consideration the type of
			 *  the state, choosing the minimum action if controllable. For
			 *  mixed and uncontrollable states we also choose the minimum
			 *  in order to preserve admissibility despite that it may be
			 *  too optimistic. */
			public int updateDirection(Action action, HState child, int estimate) {
				int changes = 0;
				boolean equalActions = action.equals(direction);
				boolean upgrade = this.estimate == UNDEF || this.estimate > estimate;
//				boolean update = upgrade || // FIXED: uncontrollable states are treated optimistically to preserve admissibility
//					(equalActions && this.machine == child.lts && addDirection(child) < 2); // allow a loop to be updated twice
				if (upgrade) {
					this.estimate = estimate;
//					this.machine = child.lts;
					direction = action;
					debugchild = child;
					changes = equalActions ? 1 : 2;
					unpropagated.remove(child);
				}
				return changes;
			}
			
			
//			/** Updates the type of this state considering a new enabled action from it. */
//			public void updateType(Action action) {
//				switch (type) {
//					case DEADLOCK:
//						type = isControllable(action) ? Type.CONTROLLABLE : Type.UNCONTROLLABLE;
//						break;
//					case CONTROLLABLE:
//						type = isControllable(action) ? Type.CONTROLLABLE : Type.MIXED;
//						break;
//					case UNCONTROLLABLE:
//						type = isControllable(action) ? Type.MIXED : Type.UNCONTROLLABLE;
//						break;
//					default:
//				}
//			}
			
			
			/** Returns the parents of this state in the abstraction. */
			public BinaryRelation<Action,HState> getParents() {
				return parents;
			}
			
			
			/** Adds a new parent to this state. */
			public void addParent(Action action, HState state) {
				parents.addPair(action, state);
				unpropagated.add(state);
			}
			
			
			/** Sets the generation to this state if novel. */
			public HState setGeneration(int generation) {
				if (this.generation == UNDEF)
					this.generation = generation;
				return this;
			}
			
			
			/** Clears the information on this state to allow reusing it. */
			public void clear() {
				generation = UNDEF;
				estimate = UNDEF;
				unpropagated.clear();
				repeated.clear();
//				type = Type.DEADLOCK;
				direction = null;
				debugchild = null;
				parents.clear();
			}
			
			
			/** The hash code for this state. */
			@Override
			public int hashCode() { return Arrays.asList(state,lts).hashCode(); } // I could cache this since nor the state or the lts change until a clear is invoked
			
			
			/** Returns whether this state is equals to a given object. */
			@Override
			public boolean equals(Object obj) {
				return obj != null && obj.equals(Arrays.asList(state,lts));
			}
			
			
			/** Returns the string representation of this state. */
			@Override
			public String toString() {
				String machine = names.get(lts); 
				int dot = machine.lastIndexOf('.');
				if (dot != -1)
					machine = machine.substring(dot+1);
				return "[" + state.toString() + "]_" + machine;
			}
			
		}

	}
	
	
	
	/** This class represents a recommended course of action computed by the
	 *  heuristic procedure. */
	private class Recommendation implements Comparable<Recommendation> {

		/** The action recommended to explore. */
		private Action action;
		
		/** The estimated distance to the goal. */
		private int estimate;
		
		
		/** Constructor for a recommendation. */
		public Recommendation(Action action, int estimate) {
			this.action = action;
			this.estimate = estimate;
		}
		
		
		/** Returns the action this recommendation suggests. */
		public Action getAction() { return action; }
		
		
		/** Returns the estimate distance to the goal for this recommendation. */
		public int getEstimate() { return estimate; }
		
		
		/** Compares two recommendations by (<=). */
		@Override
		public int compareTo(Recommendation o) { return estimate - o.estimate; }
		
		
		/** Returns the string representation of this recommendation. */
		@Override
		public String toString() {
			return action.toString() + "(" + estimate + ")";
		}
		
	}
	
	
	
	/** This class represents a state in the parallel composition of the LTSs
	 *  in the environment. These states are used to build the fragment of the
	 *  environment required to reach the goal on-the-fly. The controller for
	 *  the given problem can then be extracted directly from the partial
	 *  construction achieved by using these states. */
	private class Compostate implements Comparable<Compostate> {
		
		/** States by each LTS in the environment that conform this state. */
		private List<State> states; // should be a set of lists for non-deterministic LTSs
		
		/** The estimated distance to the goal from this state. */
		private int estimate;
		
		/** The real distance to the goal state from this state. */
		private int distance;
		
		/** A ranking of the outgoing transitions from this state. */
		private Map<Action, Recommendation> recommendations;
		
		/** An iterator for the ranking of recommendations. */
		private Iterator<Recommendation> recommendit;
		
		/** Current recommendation (or null). */
		private Recommendation recommendation;
		
		/** Indicates whether the state is actively being used. */
		private boolean live;
		
		/** Indicates whether the state is in the open queue. */
		private boolean inOpen;
		
		/** Indicates whether the state is controlled or not. */
		private boolean controlled;
		
		/** Indicates whether the state has live parents or not. */
		private Boolean liveParent;
		
		/** Children states expanded following a recommendation of this state. */
		private BinaryRelation<Action, Compostate> children;
		
		/** Parents that expanded into this state. */
		private BinaryRelation<Action, Compostate> parents;
		
		/** Set of actions enabled from this state. */
		private Set<Action> transitions;
		
		/** Set of actions that are known to lead to goals. */
		private Set<Action> objective;
		
		
		/** Constructor for a Composed State. */
		public Compostate(List<State> states) {
			this.states = states;
			this.distance = INF;
			this.estimate = UNDEF;
			this.live = false;
			this.inOpen = false;
			this.controlled = true; // we assume the state is controlled until an uncontrollable recommendation is made
			this.children = new MapSetBinaryRelation<Action,Compostate>();
			this.parents = new MapSetBinaryRelation<Action,Compostate>();
			this.objective = new HashSet<>();
		}
		
		
		/** Returns the states that conform this composed state. */
		public List<State> getStates() {
			return states;
		}
		
		
		/** Returns the distance from this state to the goal state (INF if not yet computed). */
		public int getDistance() {
			return distance;
		}
		
		
		/** Sets the distance from this state to the goal state. */
		public void setDistance(int distance) {
			this.distance = distance;
		}
		
		
		/** Updates this state distance considering the distance of one of its children. */
		public void updateDistance(Action action) {
			int dist = getChild(action).getDistance();
			if (dist < INF)
				dist++;
			if (dist < distance)
				distance = dist;
		}
		
		
		/** Returns the estimated distance from this state to a goal state. */
		public int getEstimate() {
			return estimate;
		}
		
		
		/** Sets the estimated distance from this state to a goal state. */
		public void setEstimate(int estimate) {
			this.estimate = estimate;
		}
		
		
		/** Indicates whether this state has been evaluated, that is, if it has
		 *  a valid ranking of recommendations. */
		public boolean isEvaluated() {
			return recommendations != null;
		}
		
		
		/** Sorts this state's recommendations in order to be iterated properly. */
		public void sortRecommendations() {
			List<Recommendation> recommendationList = new ArrayList<>(recommendations.size());
			for (Entry<Action, Recommendation> entry : recommendations.entrySet()) {
				if (entry.getValue().getEstimate() != INF) { // assuming the heuristic is admissible we can ignore INF recommendations
					recommendationList.add(entry.getValue());
				} else if (!isControlled()) {
					recommendationList.clear();
					break;
				}
			}
			Collections.sort(recommendationList);
			if (!isControlled())
				Collections.reverse(recommendationList);
			System.out.println(recommendationList);
			recommendit = recommendationList.iterator();
			updateRecommendation(); ///
		}
		
		
		/** Adds a new recommendation to this state.
		 *  Recommendations should not be added after they have been sorted and
		 *  with an iterator in use. */
		public void addRecommendation(Action action, int estimate) {
			boolean uncontrollableAction = !isControllable(action);
			if (recommendations == null)
				recommendations = new HashMap<>();
			
			if (controlled) { // may not work with lists of recommendations 
				if (uncontrollableAction) {
					controlled = false;
					recommendations.clear(); // alternatively I could detect if the state is controllable or not and add only the corresponding recommendations
				}
			}
			
			if (controlled || uncontrollableAction) { // update recommendation
				recommendations.put(action, new Recommendation(action, estimate));
			}
		}
		
		
		/** Returns whether the iterator points to a valid recommendation. */
		public boolean hasValidRecommendation() {
			return isEvaluated() && recommendation != null;
		}
		
		
		/** Advances the iterator to the next recommendation. */
		public Recommendation nextRecommendation() {
			Recommendation recommendation = this.recommendation; ///
			updateRecommendation();
			return recommendation;
		}
		
		
		/** Initializes the recommendation iterator and current estimate for the state. */
		private void updateRecommendation() {
			if (recommendit.hasNext()) {
				this.recommendation = recommendit.next();
				setEstimate(this.recommendation.getEstimate()); // update this state estimate in case the state is reopened
			} else {
				this.recommendation = null;
			}
		}
		
		
		/** Clears all recommendations from this state. */
		public void clearRecommendations() {
			if (isEvaluated()) {
				recommendations.clear();
				recommendit = Collections.emptyIterator();
				recommendation = null;
			}
		}
		
		
		/** Returns whether this state is being actively used. */
		public boolean isLive() {
			return live;
		}
		
		
		/** Returns whether this state has a live parent. */
		public boolean hasLiveParent() {
			boolean valid = false;
			if (liveParent != null) { // cache the result while the parent set does not change
				valid = liveParent;
			} else {
				Iterator<Pair<Action, Compostate>> pit = parents.iterator();
				while (!valid && pit.hasNext())
					valid |= pit.next().getSecond().isLive();
			}
			return valid;
		}
		
		
		/** Adds this state to the open queue (reopening it if previously closed). */
		public void open() {
			live = true;
			if (!inOpen) {
				if (getChildren().isEmpty()) {
					inOpen = true;
					open.add(this);
				} else { // we are reopening a state, thus we reestablish it's children instead
					boolean empty = true;
					for (Pair<Action,Compostate> transition : getChildren()) {
						Compostate child = transition.getSecond();
						if (!child.isLive() && !isGoal(child)) {
							child.open();
							empty = false;
						}
					}
					if (inOpen = (empty || isControlled()))
						open.add(this);
				}
			}
		}
		
		
		/** Closes this state to avoid further exploration. */
		public void close() {
			live = false;
			// open.remove(this);
		}
		
		
		/** Returns whether this state is controllable or not. */
		public boolean isControlled() {
			return controlled;
		}
		
		
		/** Returns the set of actions enabled from this composed state. */
		public Set<Action> getTransitions() { // here I can code the wia and ia behaviour for non-deterministic ltss
			if (transitions == null) {
				transitions = new HashSet<>();
				TransitionSet enabled = base.clone();
				for (int i = 0; i < states.size(); ++i) {
					for (Pair<Action,State> transition : ltss.get(i).getTransitions(states.get(i))) {
						Action action = transition.getFirst();
						if (enabled.add(i, action))
							transitions.add(action);
					}
				}
			}
			return transitions;
		}
		
		
		/** Adds an expanded child to this state. */
		public void addChild(Action action, Compostate child) {
			children.addPair(action, child);
		}
		
		
		/** Removes a closed child from this state. */
		public void removeChild(Action action) {
			for (Compostate child : children.getImage(action)) // remove all non-deterministic children
				children.removePair(action, child);
		}
		
		
		/** Returns all transition leading to children of this state. */
		public BinaryRelation<Action,Compostate> getChildren() {
			return children;
		}
		
		
		/** Returns one child following a given action (not sensible in non-deterministic environments). */
		public Compostate getChild(Action action) {
			return children.getImage(action).iterator().next();
		}
		
		
		/** Adds an expanded parent to this state. */
		public void addParent(Action action, Compostate parent) {
			parents.addPair(action, parent);
		}
		
		
		/** Removes a closed parent from this state. */
		public void removeParent(Action action, Compostate parent) {
			parents.removePair(action, parent);
			liveParent = null;
		}
		
		
		/** Clears all parents for this state. */
		public void releaseParents() {
			parents = new MapSetBinaryRelation<Action,Compostate>();
			liveParent = null; // unnecessary
		}
		
		
		/** Returns the inverse transition leading to parents of this state. */
		public BinaryRelation<Action,Compostate> getParents() {
			return parents;
		}
		
		
		/** Marks an action as a step in the path to a goal state. */
		public void addObjective(Action action) {
			objective.add(action);
		}
		
		
		/** Returns whether a given action leads to a goal from this state. */
		public boolean isObjective(Action action) {
			return objective.contains(action);
		}
		
		
		/** Compares two composed states by their estimated distance to a goal by (<=). */
		@Override
		public int compareTo(Compostate o) {
			return estimate - o.estimate;
		}
		
		
		/** Returns the string representation of a composed state. */
		@Override
		public String toString() {
			return states.toString();
		}
		
	}
	
	
	
	/** This class represents a set of synchronized transitions, that is to say,
	 *  that a transition belongs to the set if all intervening LTSs allow the
	 *  action. */
	public class TransitionSet implements Cloneable {
		
		/** The set of enabled transitions. */
		private Set<Action> enabled;
		
		/** The set of enabled transitions by each LTS. */
		private List<Set<Action>> enabledByLTS;
		
		
		/** Constructor for a Transition Set (avoids initialization if alphabet is null). */
		public TransitionSet(Set<Action> alphabet) {
			if (alphabet != null)
				init(alphabet);
		}
		
		
		/** Initialization for a Transition Set, marks as enabled for each LTS
		 *  all the actions that do not belong to its alphabet. */
		private void init(Set<Action> alphabet) {
			enabled = new HashSet<>();
			enabledByLTS = new ArrayList<>(ltss.size());
			for (int i = 0; i < ltss.size(); ++i)
				enabledByLTS.add(new HashSet<Action>());
			for (Action action : alphabet) {
				boolean ready = true;
				for (int i = 0; i < ltss.size(); ++i) {
					Set<Action> actionsOf_i = ltss.get(i).getActions();
					if (!actionsOf_i.contains(action))
						enabledByLTS.get(i).add(action);
					else
						ready = false;
				}
				if (ready)
					enabled.add(action);
			}
		}
		
		
		/** Adds an action enabled by the given LTS.
		 *  Returns true if the action was not enabled and it became enabled
		 *  as a consequence of this addition. */
		public boolean add(int lts, Action action) {
			enabledByLTS.get(lts).add(action);
			boolean ready = true;
			for (int i = 0; i < enabledByLTS.size() && ready; ++i)
				ready &= enabledByLTS.get(i).contains(action); // assuming that tau does not belong to the alphabet but can occur
			return ready && enabled.add(action);
		}
		
		
		/** Returns whether an action belongs to this Transition Set.
		 *  That is, if all intervening LTSs allow the action. */
		public boolean contains(Action action) {
			return enabled.contains(action);
		}
		
		
		/** Returns a new instance of a Transition Set by deep copying this. */
		@Override
		public TransitionSet clone() {
			TransitionSet result = new TransitionSet(null);
			result.enabled = new HashSet<>();
			result.enabled.addAll(this.enabled);
			result.enabledByLTS = new ArrayList<>(this.enabledByLTS.size());
			for (int i = 0; i < this.enabledByLTS.size(); ++i) {
				Set<Action> enabledBy_i = new HashSet<Action>();
				enabledBy_i.addAll(enabledByLTS.get(i));
				result.enabledByLTS.add(enabledBy_i);
			}
			return result;
		}
		
		
		/** Returns a string representation of this set. */
		@Override
		public String toString() {
			return enabled.toString();
		}
		
	}
	
	
	
	/** This class holds statistic information about the heuristic procedure. */
	public class Statistics {
		
		/** Number of expanded states. */
		private int expanded;
		
		/** Number of actually evaluated states. */
		private int evaluated;
		
		/** Number of revisited nodes, that is the number of additional
		 *  recommendations beyond the first were used. */
		private int revisited;
		
		/** Number of states in the generated controller. */
		private int used;
		
		/** System wall clock in milliseconds at the start of the procedure. */
		private long started;
		
		/** System wall clock in milliseconds at the end of the procedure. */
		private long ended;
		
		
		/** Increments the number of expended states. */
		public synchronized void incExpanded() {
			expanded++;
		}

		/** Increments the number of evaluated states. */
		public synchronized void incEvaluated() {
			evaluated++;
		}
		
		
		/** Increments the number of revisited states, that is states for which
		 *  a recommendation beyond the first were used. */
		public synchronized void incRevisited() {
			revisited++;
		}
		
		
		/** Sets the number of states used in the generated controller. */
		public synchronized void setUsed(int used) {
			this.used = used;
		}
		
		/** Marks the start of the procedure to measure elapsed time. */
		public synchronized void start() {
			started = System.currentTimeMillis();
		}

		/** Marks the end of the procedure to measure elapsed time. */
		public synchronized void end() {
			ended = System.currentTimeMillis();
		}
		
		
		/** Returns a string with the statistic data. */
		@Override
		public String toString() {
			return  "Expanded: " + expanded + "\n" +
					"Evaluated: " + evaluated + "\n" +
					"Revisited: " + revisited + "\n" +
					"Used: " + used + "\n" +
					"Elapsed: " + (ended - started) + " ms\n";
		}
		
		public String toTSV() {
			return expanded + "\t" + evaluated + "\t" + revisited + "\t" + used + "\t" + (ended - started) + "\n";
		}
		
	}
	
	
}
