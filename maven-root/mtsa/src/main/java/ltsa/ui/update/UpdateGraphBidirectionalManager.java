package ltsa.ui.update;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import MTSAEnactment.ar.uba.dc.lafhis.enactment.BaseController;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.ITransitionEventListener;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.TransitionEvent;
import MTSSynthesis.ar.dc.uba.model.condition.Fluent;
import MTSSynthesis.ar.dc.uba.model.condition.FluentUtils;
import MTSTools.ac.ic.doc.mtstools.model.LTS;
import MTSTools.ac.ic.doc.mtstools.model.MTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.ControllerUpdateMTS;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSImpl;
import MTSTools.ac.ic.doc.mtstools.model.impl.MTSQuickClone;
import MTSTools.ac.ic.doc.mtstools.utils.MTSUtils;
import ltsa.enactment.SchedulerFactory;
import ltsa.lts.util.LTSUtils;
import ltsa.ui.update.events.EndedEvent;
import ltsa.ui.update.events.NodeClickedEvent;
import ltsa.ui.update.events.StartedEvent;
import ltsa.ui.update.utilities.ExceptionHandler;
import ltsa.ui.update.utilities.UpdateStatusHelper;
import ltsa.updatingControllers.structures.graph.UpdateNode;
import ltsa.updatingControllers.structures.graph.UpdateTransition;
import ltsa.updatingControllers.synthesis.UpdatingControllersUtils;

/**
 * Created by Victor Wjugow on 18/06/15.
 */
public class UpdateGraphBidirectionalManager implements ITransitionEventListener<String>, UpdateGraphEventListener {

	public static final String MULTIPLE_MAPPED_STATES_ERROR_MSG =
			"There's %d possible corresponding states in the next controller.";
	private static final String HOTSWAP_ERROR_STRING =
			"There was a problem switching the Controllers. Please check the logs and start again.";
	private BaseController<Long, String> scheduler;
	private final UpdateGraphGUI graphGUI;
	private final SchedulerFactory<Long, String> schedFactory;
	private UpdateStatusHelper updateStatusHelper = new UpdateStatusHelper();
	private MTS<Long, String> currentController;
	private UpdateTransition lastUpdateTransition;
	private final Set<String> controllableActions;
	private UpdateTransition updateTransition;
	private UpdateNode nextUpdateNode;
	private final FluentUtils fluentUtils;
	private ExceptionHandler exceptionHandler;
	private List<String> takenTransitions = new ArrayList<>();
	private Logger logger = Logger.getLogger(getClass().getName());

	public UpdateGraphBidirectionalManager(SchedulerFactory<Long, String> schedulerFactory, UpdateGraphGUI graphGUI) {
		this.schedFactory = schedulerFactory;
		this.graphGUI = graphGUI;
		this.graphGUI.addUpdateGraphEventListener(this);
		this.fluentUtils = FluentUtils.getInstance();
		controllableActions = new HashSet<String>();
	}

	@Override
	public void handleTransitionEvent(TransitionEvent<String> transitionEvent) throws Exception {
		takenTransitions.add(transitionEvent.getAction());
		if (updateStatusHelper.maybeAdvanceStatus(transitionEvent.getAction())) {
			if (this.updateStatusHelper.hasFinishedAndReset()) {
				this.controllableActions.clear();
				this.controllableActions.addAll(updateTransition.getControllableActions());
				this.takenTransitions.clear();
				MTSImpl<Long, String> chopped = this.cutController(updateTransition.getUpdateController());
				this.currentController = chopped;
				this.doControllerHotSwap(chopped, this.scheduler.getCurrentState(), this.controllableActions);
				this.nextUpdateNode = null;
				this.graphGUI.updateFinished();
			}
		}
	}

	@Override
	public void handleUpdateGraphEvent(StartedEvent event) {
		//Start UIcontroller with the machine in the initial node
		UpdateNode initialNode = event.getInitialNode();
		LTS<Long, String> c$$e = LTSUtils.toLts(initialNode.getController$environment());
		try {
			this.scheduler = schedFactory.getScheduler("UI Controller", c$$e, initialNode.getControllableActions());
			this.scheduler.setUp();
		} catch (Exception e) {
			e.printStackTrace();
		}
		this.scheduler.addTransitionEventListener(this);
		this.currentController = initialNode.getController$environment();
		this.scheduler.start();
		try {
			this.scheduler.takeNextAction();
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	private Long getCurrentStateInNextController(UpdateTransition lastUpdateTransition, UpdateTransition nextUpdateTransition, Long currentState) {
		Long nextState;
		ControllerUpdateMTS<Long> nextUpdateController = nextUpdateTransition.getUpdateController();
		if (lastUpdateTransition == null) {
			//If this is the first update, take the clean, currently being executed, C
			nextState = MTSUtils.getFinalStateAfterTrace(nextUpdateController, nextUpdateController.getInitialState(), takenTransitions);
		} else {
			// Else take the last Cu used, which was actually chopped to the marked states, and make the initial state
			// be the one calculated in the last update. This way the fluents will reflect the correct values when
			// mapping states.
			Map<Long, Set<Long>> mapping = lastUpdateTransition.getMapping(nextUpdateTransition);
			Set<Long> possibleNextStates = mapping.get(currentState);
			logger.log(Level.INFO, String.format("Possible next states: %d", possibleNextStates.size()));
			nextState = possibleNextStates.iterator().next();
		}
		return nextState;
	}

	@Override
	public void handleUpdateGraphEvent(NodeClickedEvent event) {
		this.lastUpdateTransition = this.updateTransition;
		this.updateTransition = event.getUpdateTransition();
		this.nextUpdateNode = event.getNextNode();
		this.controllableActions.clear();
		this.controllableActions.addAll(updateTransition.getControllableActions());
		Long nextState = getCurrentStateInNextController(lastUpdateTransition, updateTransition, scheduler.getCurrentState());
		this.doControllerHotSwap(updateTransition.getUpdateController(), nextState, controllableActions);
	}

	@Override
	public void handleUpdateGraphEvent(EndedEvent event) {
		if (this.scheduler != null) {
			this.scheduler.stop();
			this.scheduler.tearDown();
			this.scheduler.removeAllTransitionEventListener();
			this.scheduler = null;
		}
		this.graphGUI.removeAllListeners();
	}

	private void doControllerHotSwap(MTS<Long, String> updateController, Long nextState, Set<String> controllable) {
		MTSImpl<Long, String> updateControllerCopy = new MTSQuickClone<>(updateController);
		updateControllerCopy.setInitialState(nextState);
		this.scheduler.setLts(LTSUtils.toLts(updateControllerCopy));
		this.scheduler.setControllableActions(controllable);
		try {
			this.scheduler.takeNextAction();
		} catch (Exception e) {
			RuntimeException re = new RuntimeException(HOTSWAP_ERROR_STRING, e);
			exceptionHandler.onException(re);
		}
	}

	/*
	 * Cut the current Cu states to those strictly necessary for it to behave as C'.
	 * This method is called when an update finishes.
	 * @param currentController
	 * @return
	 */
	private MTSImpl<Long, String> cutController(ControllerUpdateMTS<Long> currentController) {
		Long currentState = this.scheduler.getCurrentState();

		MTSImpl<Long, String> chopped = currentController.chopToFinishedStates(currentState);
		this.removeUnusedActions(chopped);
		return chopped;
	}

	private void removeUnusedActions(MTSImpl<Long, String> chopped) {
		for (Iterator<String> it = this.controllableActions.iterator(); it.hasNext(); ) {
			String action = it.next();
			if (!chopped.getActions().contains(action)) {
				it.remove();
			}
		}
	}

	/*
	 *
	 * @param updtController
	 * @param fluentsList
	 * @param c$$e
	 * @return one of the states in updtController that has the same fluent values as the C' it mimics,
	 * which is the c$$e parameter. If no state can be found, just retrieve a state where all the fluents that
	 * are initially true have the same value in both machines (heuristic that can be improved). This solves
	 * the problem fluents that are initially true and turn to false at some point, but after the update
	 * if we don't do this, we could be in a state where the fluent is true, but should be false.
	 */
	private Long mapUpdateInitialState(MTS<Long, String> c$$e, ControllerUpdateMTS<Long> updtController,
			Collection<Long> markedStates, List<Fluent> fluentList) {
		Set<Long> sameStates = fluentUtils.mapStatesByFluents(c$$e, c$$e.getInitialState(), updtController, markedStates, fluentList);
		if (sameStates.isEmpty()) {
			ArrayList<Fluent> newFluents = new ArrayList<Fluent>();
			for (Iterator<Fluent> it = fluentList.iterator(); it.hasNext(); ) {
				Fluent fluent = it.next();
				//TODO use a better heuristic
				if (fluent.isInitialValue()) {
					newFluents.add(fluent);
				}
			}
			sameStates = fluentUtils
					.mapStatesByFluents(c$$e, c$$e.getInitialState(), updtController, markedStates, newFluents);
		}
		validateReturningSet(sameStates);
		return sameStates.iterator().next();
	}

	private Long mapStartingStateToUpdateController(MTS<Long, String> currentController,
			ControllerUpdateMTS<Long> updateController, List<Fluent> fluents, List<String> trace) {
		Set<Long> correspondingStates = fluentUtils.mapStatesByFluents(currentController, currentController
				.getInitialState(), updateController, updateController.getUpdateNotStartedStates(), fluents);
		try {
			validateReturningSet(correspondingStates);
		} catch (RuntimeException e) {
			exceptionHandler.onException(e);
		}
		return correspondingStates.iterator().next();
	}

	private Long mapCurrentStateToUpdateController(MTS<Long, String> previousCu, Long currentState,
			ControllerUpdateMTS<Long> updtController, List<Fluent> fluents, Long mappedStartingState) {

		Set<Long> matchingFluentStates = fluentUtils.mapStatesByFluents(previousCu, currentState, updtController,
				updtController.getUpdateNotStartedStates(), fluents);
		// Since we're using the previous Cu instead of the current chopped C (previousCu parameter),
		// there will surely be more than 1  matching state.
		matchingFluentStates = maybeFilterAfterUpdateStates(updtController, matchingFluentStates);
		Long mappedState = MTSUtils.getFinalStateAfterTrace(updtController, mappedStartingState, takenTransitions);
		return matchingFluentStates.contains(mappedState) ? mappedState : null;
	}

	private Set<Long> maybeFilterAfterUpdateStates(MTS<Long, String> updtController, Set<Long> states) {
		if (states.size() > 1) {
			ArrayList<Fluent> updateFluents = new ArrayList<Fluent>(UpdatingControllersUtils.UPDATE_FLUENTS);
			MTSImpl<Long, String> updateFalse = new MTSImpl<Long, String>(0l);
			states = fluentUtils.mapStatesByFluents(updateFalse, 0l, updtController, states, updateFluents);
		}
		return states;
	}

	private void validateReturningSet(Set<Long> set) {
		if (set.isEmpty()) {
			throw new RuntimeException("Could not find corresponding state for next controller.");
		}
		if (set.size() > 1) {
			throw new RuntimeException(String.format(MULTIPLE_MAPPED_STATES_ERROR_MSG, set.size()));
		}
	}

	public void setExceptionHandler(ExceptionHandler exceptionHandler) {
		this.exceptionHandler = exceptionHandler;
	}
}