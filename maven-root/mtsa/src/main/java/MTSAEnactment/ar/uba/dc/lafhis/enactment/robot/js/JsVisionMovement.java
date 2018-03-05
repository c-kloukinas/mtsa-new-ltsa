package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js;

import java.util.LinkedList;
import java.util.List;

import MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js.JsVision.ImageProcessedEvent;

/**
 * {@link JsMovement Moves} the drone to the target {@link JsVision located using the camera}.
 * 
 * @author Timo G&uuml;nther
 */
public class JsVisionMovement {

	/**
	 * Listens to {@link JsVisionMovement}.
	 * 
	 * @author Timo G&uuml;nther
	 */
	public interface Listener {

		/**
		 * Called when the drone has arrived at the target.
		 * @param e event
		 */
		public void onArrivedAtTarget(ArrivedAtTargetEvent e);

		/**
		 * Called when the drone has turned towards the target.
		 * @param e event
		 */
		public void onFacingTarget(FacingTargetEvent e);
	}

	/**
	 * An event fired by {@link JsVisionMovement}.
	 * 
	 * @author Timo G&uuml;nther
	 */
	public abstract class Event extends JsEvent<JsVisionMovement> {

		/**
		 * Constructs a new instance of this class.
		 * @param time the time in milliseconds when the event was fired
		 */
		public Event(long time) {
			super(JsVisionMovement.this, time);
		}
	}

	/**
	 * An event indicating arrival at a target.
	 * 
	 * @author Timo G&uuml;nther
	 */
	public class ArrivedAtTargetEvent extends Event {

		/**
		 * Constructs a new instance of this class.
		 * @param time the time in milliseconds of the arrival
		 */
		public ArrivedAtTargetEvent(long time) {
			super(time);
		}
	}

	/**
	 * An event indicating that the drone is facing the target.
	 * 
	 * @author Timo G&uuml;nther
	 */
	public class FacingTargetEvent extends Event {

		/**
		 * Constructs a new instance of this class.
		 * @param time the time in milliseconds when the drone faced the target
		 */
		public FacingTargetEvent(long time) {
			super(time);
		}
	}

	/** The speed at which the drone is to travel. */
	private static final double SPEED = 0.25;
	/** The yaw that needs to be achieved (in either direction) to be considered on target. */
	private static final double TARGET_YAW = Math.PI / 128;
	/** The distance in meters that needs to be achieved to be considered close to the target. */
	private static final double TARGET_DISTANCE = 0.2;

	/** The listeners to notify. */
	private final List<Listener> listeners = new LinkedList<>();

	/** Lower-level drone movement. */
	private final JsMovement move;
	
	/** The lock for {@link #faceTarget}. */
	private final Object faceTargetLock = new Object();
	/** True to use the camera to fine adjust the target. */
	private volatile boolean faceTarget;
	/** The lock for {@link #moveToTarget}. */
	private final Object moveToTargetLock = new Object();
	/** True to move towards the target. */
	private volatile boolean moveToTarget;
	/** True iff close to the target. */
	private volatile boolean closeToTarget;

	/** The lock for {@link #onTargetFound(ImageProcessedEvent)}. */
	private final Object targetLock = new Object();

	/**
	 * Constructs a new instance of this class
	 * @param vis drone vision
	 * @param move drone movement
	 */
	public JsVisionMovement(JsVision vis, JsMovement move) {
		this.move = move;
		vis.addListener(e -> {
			synchronized (targetLock) {
				if (!e.isTargetFound()) {
					return;
				}
				onTargetFound(e);
			}
		});
		move.addListener(e -> {
			synchronized (targetLock) {
				synchronized (moveToTargetLock) {
					if (!moveToTarget || !closeToTarget) {
						return;
					}
					notifyArrivedAtTarget(new ArrivedAtTargetEvent(System.currentTimeMillis()));
				}
			}
		});
	}

	/**
	 * Called when a target was found.
	 * @param e event
	 */
	private void onTargetFound(ImageProcessedEvent e) {
		synchronized (faceTargetLock) {
			if (faceTarget) {
				final double yaw = e.getTargetYaw();
				if (Math.abs(yaw) <= TARGET_YAW) { // on target
					move.setTurn(0);
					faceTarget = false;
					notifyFacingTarget(new FacingTargetEvent(System.currentTimeMillis()));
				} else { // not on target
					move.setTurn(yaw);
				}
			}
		}
		synchronized (moveToTargetLock) {
			if (moveToTarget) {
				final double ds = e.getTargetDistance();
				if (closeToTarget || ds < TARGET_DISTANCE) { // close to target
					closeToTarget = true; // stop considering camera input to avoid skipping over the target
				} else { // far away from target
					final long t = e.getImageReceivedEvent().getTime();
					final double s = move.getDistance(t) + ds;
					move.setDestination(s, SPEED, 0);
				}
			}
		}
	}

	/**
	 * Moves the drone to the target straight ahead of the drone.
	 * @param moveToTarget true to move
	 */
	public void setMoveToTarget(boolean moveToTarget) {
		synchronized (moveToTargetLock) {
			this.moveToTarget = moveToTarget;
			this.closeToTarget = false;
		}
	}

	/**
	 * Turns the drone towards the target.
	 * @param faceTarget true to turn
	 */
	public void setFaceTarget(boolean faceTarget) {
		synchronized (faceTargetLock) {
			this.faceTarget = faceTarget;
		}
	}

	/**
	 * Adds the given listener.
	 * @param l listener to add
	 */
	public void addListener(Listener l) {
		synchronized (listeners) {
			listeners.add(l);
		}
	}

	/**
	 * Removes the given listener.
	 * @param l listener to remove
	 * @return true iff removed
	 */
	public boolean removeListener(Listener l) {
		synchronized (listeners) {
			return listeners.remove(l);
		}
	}

	/**
	 * Notifies each listener of arrival at the target.
	 * @param e event
	 */
	protected void notifyArrivedAtTarget(ArrivedAtTargetEvent e) {
		synchronized (listeners) {
			for (final Listener l : listeners) {
				l.onArrivedAtTarget(e);
			}
		}
	}

	/**
	 * Notifies each listener that the drone is facing the target.
	 * @param e event
	 */
	protected void notifyFacingTarget(FacingTargetEvent e) {
		synchronized (listeners) {
			for (final Listener l : listeners) {
				l.onFacingTarget(e);
			}
		}
	}
}
