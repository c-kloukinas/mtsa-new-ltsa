package ltsa.updatingControllers.synthesis;

import java.text.ParseException;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.stream.Collectors;

import com.google.common.base.Preconditions;

import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSTools.ac.ic.doc.mtstools.model.GraphWithInitialNode;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.ControllerUpdateMTS;
import MTSTools.ac.ic.doc.mtstools.utils.GraphUtils;
import ltsa.control.util.ControlConstants;
import ltsa.dispatcher.TransitionSystemDispatcher;
import ltsa.lts.CompositionExpression;
import ltsa.lts.Diagnostics;
import ltsa.lts.LTSCompiler;
import ltsa.lts.LTSException;
import ltsa.lts.LTSOutput;
import ltsa.lts.Symbol;
import ltsa.lts.UpdatingControllersDefinition;
import ltsa.updatingControllers.UpdateConstants;
import ltsa.updatingControllers.structures.UpdateGraphDefinition;
import ltsa.updatingControllers.structures.UpdatingControllerCompositeState;
import ltsa.updatingControllers.structures.graph.UpdateGraph;
import ltsa.updatingControllers.structures.graph.UpdateNode;
import ltsa.updatingControllers.structures.graph.UpdateTransition;

import static ltsa.updatingControllers.UpdateConstants.BEGIN_UPDATE;

/**
 * Created by Victor Wjugow on 10/06/15.
 */
public class UpdateGraphGenerator {

	private static final String MAPPED_INITIAL_STATES_MSG = "Initial states mapped in the target controller: %d";
	private static Map<String, UpdateGraphDefinition> graphDefinitions = new HashMap<String, UpdateGraphDefinition>();
	private static Map<String, UpdateGraph> graphs = new HashMap<String, UpdateGraph>();
	private Logger logger = Logger.getLogger(getClass().getName());

	public UpdateGraph generateGraph(String name, LTSCompiler comp, LTSOutput output) throws Throwable {
		final UpdateGraph updateGraph;
		UpdateGraphDefinition updateGraphDef = graphDefinitions.get(name);
		if (updateGraphDef != null) {
			updateGraph = new UpdateGraph();
			validateInitialTransitionPresent(updateGraphDef.getInitialProblem(), updateGraphDef.getTransitions());
			validateGraphConnected(updateGraphDef.getInitialProblem(), updateGraphDef.getTransitions());
			List<Throwable> throwables = generateNodes(name, comp, output, updateGraph, updateGraphDef);
			if (throwables.isEmpty()) {
				output.outln("Graph generated successfully!");
				graphs.put(updateGraphDef.getName(), updateGraph);
			} else {
				output.outln("Graph could not be generated.");
				throw throwables.get(0);
			}
		} else {
			throw new ParseException("Could not find Graph definition: " + name, -1);
		}
		mapUpdateControllers(updateGraph);
		return updateGraph;
	}

	private List<Throwable> generateNodes(String name, LTSCompiler comp, LTSOutput output, UpdateGraph updateGraph, UpdateGraphDefinition updateGraphDef) {
		//		ExecutorService threadPool = java.util.concurrent.Executors.newFixedThreadPool(2);
		List<Throwable> uncaughtExceptions = Collections.synchronizedList(new LinkedList<Throwable>());
		ThreadPoolExecutor threadPool = createThreadPool(uncaughtExceptions, 2);
		for (Symbol controllerSpecSymbol : updateGraphDef.getTransitions()) {
			threadPool.execute(() -> resolveUpdateNode(name, comp, output, updateGraph, updateGraphDef.getInitialProblem(), controllerSpecSymbol));
		}
		threadPool.shutdown();
		try {
			threadPool.awaitTermination(2, TimeUnit.HOURS);
		} catch (InterruptedException e) {
			e.printStackTrace();
		}
		return uncaughtExceptions;
	}

	private void resolveUpdateNode(String name, LTSCompiler comp, LTSOutput output, UpdateGraph updateGraph, Symbol initialProblem, Symbol controllerSpec) {
		UpdatingControllersDefinition updateSpec = getUpdateControllerSpec(controllerSpec);
		UpdatingControllerCompositeState updateController = (UpdatingControllerCompositeState) comp.continueCompilation(updateSpec.getName().getName());
		TransitionSystemDispatcher.applyComposition(updateController, output);
		if (updateController.getComposition().getName().endsWith(ControlConstants.NO_CONTROLLER)) {
			throw new LTSException("Graph could not be generated because controller " + name + " could not be generated");
		}
		updateController.minimise(output);
		updateController.minimiseOldController(output);
		UpdateTransition transition = buildTransition(updateController);
		UpdateNode fromNode = buildFromNode(updateSpec, updateController);
		UpdateNode toNode = buildToNode(updateSpec, updateController);
		updateFromNode(updateGraph, fromNode);
		updateGraph.addEdge(transition, fromNode, toNode);
		if (controllerSpec.equals(initialProblem)) {
			updateGraph.setInitialState(fromNode);
		}
	}

	public static void addGraphDefinition(UpdateGraphDefinition graphDefinition) {
		if (graphDefinition != null) {
			graphDefinitions.put(graphDefinition.getName(), graphDefinition);
		}
	}

	public static Set<String> getGraphNames() {
		return graphDefinitions.keySet();
	}

	public static UpdateGraph getGraph(String name) {
		return graphs.get(name);
	}

	/*
		Compiles the given Update Controller symbol
	 */

	private UpdatingControllersDefinition getUpdateControllerSpec(Symbol controllerSpecSymbol) {
		CompositionExpression composite = LTSCompiler.getComposite(controllerSpecSymbol.getName());
		validate(composite, controllerSpecSymbol);
		UpdatingControllersDefinition updateSpec = (UpdatingControllersDefinition) composite;
		return updateSpec;
	}
	private void validate(CompositionExpression composite, Symbol symbol) {
		if (composite == null) {
			Diagnostics.fatal("Updating Controller not found", symbol);
		} else if (!(composite instanceof UpdatingControllersDefinition)) {
			Diagnostics.fatal("Transitions of 'graphUpdate' should be 'updatingControllers'", symbol);
		}
	}

	private UpdateTransition buildTransition(UpdatingControllerCompositeState updtControllerCS) {
		UpdateTransition transition = new UpdateTransition();
		List<Fluent> filteredFluents = FluentUtils.getInstance().filterFluentsNotInBoth(updtControllerCS
				.getUpdateFluents(), updtControllerCS.getOldController(), updtControllerCS.getNewEnvironment());
		MTS<Long, String> updateController = updtControllerCS.getUpdateController();
		ControllerUpdateMTS<Long> cu = UpdatingControllersUtils.markCuFinishedUpdateStates(updateController);
		Logger.getLogger(Logger.GLOBAL_LOGGER_NAME).info(
				String.format("CU %s NS states: %d, UF states: %d, total states: %d", updtControllerCS.getName(), cu
						.getUpdateNotStartedStates()
						.size(), cu.getUpdateFinishedStates().size(), cu.getStates().size()));
		transition.setFluents(filteredFluents);
		transition.setUpdateController(cu);
		transition.setControllableActions(updtControllerCS.getUpdateGRGoal().getControllableActions());
		return transition;
	}

	private UpdateNode buildFromNode(UpdatingControllersDefinition spe, UpdatingControllerCompositeState uccs) {
		String goalName = spe.getOldGoal().toString();
		return buildNode(uccs.getOldController(), uccs.getControllableActions(), goalName);
	}

	private UpdateNode buildToNode(UpdatingControllersDefinition spec, UpdatingControllerCompositeState uccs) {
		//If there's a transition FROM this node, eventually this controller will be assigned.
		//If this node is a final one, then we don't need to generate the controller since it will run the marked Cu.
		//However, we do need at least the new environment to map the states when cutting down the Cu to C'.
		MTS<Long, String> newController = uccs.getNewEnvironment();
		String goalName = spec.getNewGoal().toString();
		return buildNode(newController, uccs.getControllableActions(), goalName);
	}

	private UpdateNode buildNode(MTS<Long, String> controller, Set<String>
			controllableActions, String goalName) {
		UpdateNode node = new UpdateNode();
		node.setController$environment(controller);
		node.setGoalName(goalName);
		//TODO think about removing update actions
		node.setControllableActions(controllableActions);
		return node;
	}

	/*
		Updates the From Node, in case it had previously been a To Node, in which case will have a null controller.
	 */

	private synchronized void updateFromNode(UpdateGraph updateGraph, UpdateNode fromNode) {
		if (updateGraph.containsVertex(fromNode)) {
			Iterator<UpdateNode> it = updateGraph.getVertices().iterator();
			UpdateNode node = null;
			while (it.hasNext() && node == null) {
				UpdateNode next = it.next();
				if (next.equals(fromNode)) {
					node = next;
				}
			}
			node.setController$environment(fromNode.getController$environment());
		}
	}
	private void validateInitialTransitionPresent(Symbol initialProblem, List<Symbol> transitions) throws ParseException {
		if (!transitions.contains(initialProblem)){
			throw new ParseException("Problem used as 'initialState' is not present in 'transitions'", -1);
		}
	}

	private void validateGraphConnected(Symbol initialProblem, List<Symbol> transitions) throws ParseException {
		GraphWithInitialNode<Symbol, String> symbolGraph = generateSymbolGraph(initialProblem, transitions);
		GraphUtils.validateIsConnected(symbolGraph);
	}

	private GraphWithInitialNode<Symbol, String> generateSymbolGraph(Symbol initialProblem, List<Symbol> transitions) {
		GraphWithInitialNode<Symbol, String> symbolGraph = new GraphWithInitialNode<>();
		for (Symbol controllerSpecSymbol : transitions) {
			UpdatingControllersDefinition updateSpec = getUpdateControllerSpec(controllerSpecSymbol);
			final Symbol oldGoal = updateSpec.getOldGoal();
			final Symbol newGoal = updateSpec.getNewGoal();
			symbolGraph.addEdge(oldGoal.getName() + newGoal.getName(), oldGoal, newGoal);
			if (initialProblem.equals(controllerSpecSymbol)) {
				symbolGraph.setInitialState(oldGoal);
			}
		}
		return symbolGraph;
	}

	protected void mapUpdateControllers(UpdateGraph updateGraph) {
		for (UpdateTransition edge : updateGraph.getEdges()) {
			UpdateNode targetNode = updateGraph.getDest(edge);
			for (UpdateTransition transitionsFromNode : updateGraph.getOutEdges(targetNode)) {
				ControllerUpdateMTS<Long> fromUpdtC = edge.getUpdateController();
				ControllerUpdateMTS<Long> toUpdtC = transitionsFromNode.getUpdateController();
				Set<Long> targetInitialStates = guessSecondInitialState(fromUpdtC);
				StateMapping<Long> map = mapReachableStatesByTrace(fromUpdtC, targetInitialStates, toUpdtC, toUpdtC.getInitialState());
				edge.addMap(transitionsFromNode, map);
			}
		}
	}

	protected <S> Set<S> guessSecondInitialState(final ControllerUpdateMTS<S> updateController) {
		Set<String> updateActions = UpdateConstants.UPDATE_ACTIONS.stream().filter(a -> !a.equals(BEGIN_UPDATE)).collect(Collectors.toSet());
		Set<S>[] statesByUpdateLevel = new Set[UpdateConstants.UPDATE_ACTIONS.size()];
		statesByUpdateLevel[0] = updateController.getStates(updateController.getInitialState(), BEGIN_UPDATE);
		for (int i = 1; i < statesByUpdateLevel.length; i++) {
			statesByUpdateLevel[i] = new HashSet<>();
			for (S s : statesByUpdateLevel[i - 1]) {
				for (String updateAction : updateActions) {
					statesByUpdateLevel[i].addAll(updateController.getStates(s, updateAction));
				}
			}
		}
		// there's potentially 6 initial statesByUpdateLevel after a quick clean update, just pick one.
		logger.log(Level.INFO, String.format(MAPPED_INITIAL_STATES_MSG, statesByUpdateLevel[statesByUpdateLevel.length-1].size()));
		return statesByUpdateLevel[statesByUpdateLevel.length-1];
	}

	protected <S> StateMapping<S> mapReachableStatesByTrace(ControllerUpdateMTS<S> from, Set<S> startingStates, ControllerUpdateMTS<S> to, S toInitialState) {
		validateArguments(from, startingStates, to, toInitialState);
		StateMapping<S> map = new StateMapping<>(to);
		Queue<S> fromStatesQueue = new LinkedList<>();
		fromStatesQueue.addAll(startingStates);
		for (S nextFromState : startingStates) {
			map.map(nextFromState, null, null, toInitialState);
		}

		while (!fromStatesQueue.isEmpty()) {
			S fromState = fromStatesQueue.poll();
			Set<S> targetStates = map.getAllMappedTo(fromState);
			Set<String> fromActions = UpdatingControllersUtils.removeUpdateActions(from.getTransitions(fromState));
			advanceActionInBoth(from, to, map, fromStatesQueue, fromState, targetStates, fromActions);
		}
		return map;
	}

	private <S> void advanceActionInBoth(ControllerUpdateMTS<S> from, ControllerUpdateMTS<S> to, StateMapping<S> map, Queue<S> fromStatesQueue, S fromState,
			Set<S> mappedStates, Set<String> fromActions) {
		for (String fromTransition : fromActions) {
			Set<S> nextFromStates = from.getStates(fromState, fromTransition);
			Set<S> nextToStates = mappedStates.stream().map(s -> to.getStates(s, fromTransition)).flatMap(set -> set.stream()).collect(Collectors.toSet());
			if (nextToStates.isEmpty()) {
				throw new IllegalStateException("Target Update Controller does not simulate the given Controller");
			}

			for (S nextFromState : nextFromStates) {
				for (S nextToState : nextToStates) {
					if (map.map(nextFromState, fromState, fromTransition, nextToState)) {
						fromStatesQueue.add(nextFromState);
					}
				}
			}
		}
	}

	private <S> void validateArguments(ControllerUpdateMTS<S> from, Set<S> startingStates, ControllerUpdateMTS<S> to, S toInitialState) {
		Preconditions.checkNotNull(from);
		Preconditions.checkNotNull(to);
		Preconditions.checkNotNull(startingStates);
		Preconditions.checkNotNull(toInitialState);
		Preconditions.checkArgument(from.getUpdateFinishedStates().containsAll(startingStates));
		Preconditions.checkArgument(to.getUpdateNotStartedStates().contains(toInitialState));
	}

	private ThreadPoolExecutor createThreadPool(final List<Throwable> uncaughtExceptions, int concurrentThreadAmount) {
		return new ThreadPoolExecutor(concurrentThreadAmount, concurrentThreadAmount, 0L, TimeUnit.MILLISECONDS, new LinkedBlockingQueue()) {
			@Override
			protected void afterExecute(Runnable r, Throwable e) {
				if (e != null) {
					uncaughtExceptions.add(e);
					e.printStackTrace();
					this.shutdownNow();
				}
			}
		};
	}
}