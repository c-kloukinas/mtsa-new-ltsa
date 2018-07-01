package ltsa.ui.update.utilities;

import ltsa.updatingControllers.synthesis.UpdatingControllersUtils;

public class UpdateStatusHelper {

	public static final int UPDATE_NOT_STARTED = 0;
	public static final int UPDATE_ACTIONS_AMOUNT = 5;
	int currentStatusIndex = UPDATE_NOT_STARTED;

	public boolean maybeAdvanceStatus(String action) {
		boolean advance = UpdatingControllersUtils.isUpdateAction(action) && currentStatusIndex > 1
				|| UpdatingControllersUtils.isBegin(action) && currentStatusIndex == 1;
		if (advance) {
			nextStatus();
		} else if (UpdatingControllersUtils.isUpdateAction(action) && currentStatusIndex <= 1
				|| UpdatingControllersUtils.isBegin(action) && currentStatusIndex != 1) {
			throw new IllegalStateException("Wrong order of update actions");
		}
		return advance;
	}

	public boolean hasFinishedAndReset() {
		boolean shouldReset = currentStatusIndex == UPDATE_ACTIONS_AMOUNT;
		if (shouldReset) {
			currentStatusIndex = UPDATE_NOT_STARTED;
		}
		return shouldReset;
	}

	private void nextStatus() {
		currentStatusIndex = Math.min(currentStatusIndex + 1, UPDATE_ACTIONS_AMOUNT);
	}

	public boolean isNotUpdating() {
		return currentStatusIndex == UPDATE_NOT_STARTED;
	}

	public void startUpdate() {
		if (isNotUpdating()){
			nextStatus();
		}
	}

	public void reset() {
		this.currentStatusIndex = UPDATE_NOT_STARTED;
	}
}
