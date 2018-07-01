package ltsa.ui.update;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.logging.Level;
import java.util.logging.Logger;

import MTSAEnactment.ar.uba.dc.lafhis.enactment.BaseController;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.ITransitionEventListener;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.TransitionEvent;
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
import ltsa.updatingControllers.synthesis.StateMapping;

/**
 * Created by Victor Wjugow on 18/06/15.
 */
public class UpdateGraphBidirectionalManager implements ITransitionEventListener<String>, UpdateGraphEventListener {

	private static final String HOTSWAP_ERROR_STRING =
			"There was a problem switching the Controllers. Please check the logs and start again.";
	private BaseController<Long, String> scheduler;
	private final UpdateGraphGUI graphGUI;
	private final SchedulerFactory<Long, String> schedFactory;
	private UpdateStatusHelper updateStatusHelper = new UpdateStatusHelper();
	private UpdateTransition lastUpdateTransition;
	private final Set<String> controllableActions;
	private UpdateTransition updateTransition;
	private ExceptionHandler exceptionHandler;
	private List<String> takenTransitions;
	private Logger logger = Logger.getLogger(getClass().getName());
	private boolean wasNotUpdatableBefore;

	public UpdateGraphBidirectionalManager(SchedulerFactory<Long, String> schedulerFactory, UpdateGraphGUI graphGUI) {
		this.schedFactory = schedulerFactory;
		this.graphGUI = graphGUI;
		this.graphGUI.addUpdateGraphEventListener(this);
		controllableActions = new HashSet<String>();
	}

	@Override
	public void handleTransitionEvent(TransitionEvent<String> transitionEvent) throws Exception {
		String action = transitionEvent.getAction();
		takenTransitions.add(action);
		if (updateStatusHelper.maybeAdvanceStatus(action)) {
			if (this.updateStatusHelper.hasFinishedAndReset()) {
				this.controllableActions.clear();
				this.controllableActions.addAll(updateTransition.getControllableActions());
				this.lastUpdateTransition = this.updateTransition;
				this.takenTransitions.clear();
				MTSImpl<Long, String> chopped = this.cutController(updateTransition.getUpdateController());
				this.doControllerHotSwap(chopped, this.scheduler.getCurrentState(), this.controllableActions);
				this.graphGUI.updateFinished();
			}
		}
		if (updateStatusHelper.isNotUpdating()) {
			boolean updatable = graphGUI.checkUpdateableStates(lastUpdateTransition, scheduler.getCurrentState());
			if (updatable && wasNotUpdatableBefore) {
				takenTransitions.clear();
			}
			wasNotUpdatableBefore = !updatable;
		}
	}

	@Override
	public void handleUpdateGraphEvent(StartedEvent event) {
		//Start UIcontroller with the machine in the initial node
		UpdateNode initialNode = event.getInitialNode();
		LTS<Long, String> c$$e = LTSUtils.toLts(initialNode.getController$environment());

		if (this.scheduler != null) {
			this.scheduler.stop();
		}
		try {
			this.scheduler = schedFactory.getScheduler("UI Controller", c$$e, initialNode.getControllableActions());
			reset();
		} catch (Exception e) {
			e.printStackTrace();
		}
		this.scheduler.addTransitionEventListener(this);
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
			StateMapping<Long> mapping = lastUpdateTransition.getMapping(nextUpdateTransition);
			Set<Long> possibleNextStates = mapping.getMapped(currentState, takenTransitions);
			logger.log(Level.FINE, String.format("Possible next states: %d", possibleNextStates.size()));
			nextState = possibleNextStates.iterator().next();
		}
		return nextState;
	}

	@Override
	public void handleUpdateGraphEvent(NodeClickedEvent event) {
		if (updateStatusHelper.isNotUpdating()) {
			this.updateStatusHelper.startUpdate();
			startUpdate(event);
		}
	}

	private void startUpdate(NodeClickedEvent event) {
		this.updateTransition = event.getUpdateTransition();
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

	public void setExceptionHandler(ExceptionHandler exceptionHandler) {
		this.exceptionHandler = exceptionHandler;
	}

	private void reset() {
		this.scheduler.setUp();
		this.takenTransitions = new ArrayList<>();
		this.wasNotUpdatableBefore = false;
		this.lastUpdateTransition = null;
		this.updateTransition = null;
		this.controllableActions.clear();
		updateStatusHelper.reset();
	}
}
