package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js;

import java.awt.geom.Point2D;

/**
 * {@link JsMovement Moves} the drone to the target {@link JsVision located using the camera}.
 * 
 * @author Timo G&uuml;nther
 */
public class JsVisionMovement {

	/** The speed at which to travel. */
	private static final double SPEED = 0.25;
	/** The yaw that needs to be achieved to be considered on target. */
	private static final double TARGET_YAW = Math.PI / 128;
	/** The distance that needs to be achieved to be considered close to the target. */
	private static final double TARGET_DISTANCE = 0.2;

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

	/** The lock for {@link #targetAngles} and {@link #targetDistance}. */
	private final Object targetLock = new Object();
	/** The angles to the target. */
	private volatile Point2D.Double targetAngles;
	/** The distance from the drone to the target. */
	private volatile double targetDistance;

	/**
	 * Constructs a new instance of this class
	 * @param vis drone vision
	 * @param move drone movement
	 */
	public JsVisionMovement(JsVision vis, JsMovement move) {
		this.move = move;
		vis.addListener((imgOut, targetPos, targetAngles) -> {
			synchronized (targetLock) {
				this.targetAngles = targetAngles;
				if (targetAngles == null) {
					onTargetNotFound();
				} else {
					onTargetFound();
				}
				targetLock.notifyAll();
			}
		});
	}

	/**
	 * Called when a target was found.
	 */
	private void onTargetFound() {
		synchronized (faceTargetLock) {
			if (faceTarget) {
				if (Math.abs(targetAngles.x) <= TARGET_YAW) { // on target
					move.setTurn(0);
					faceTarget = false;
					faceTargetLock.notifyAll();
				} else { // not on target
					move.setTurn(targetAngles.x);
				}
			}
		}
		synchronized (moveToTargetLock) {
			if (moveToTarget) {
				synchronized (targetLock) {
					targetDistance = JsVision.getDistance(targetAngles);
					onTargetDistanceChanged();
				}
			}
		}
	}

	/**
	 * Called when an image was processed but no target was found.
	 */
	private void onTargetNotFound() {
		synchronized (faceTargetLock) {
			if (faceTarget) {
				move.setTurn(0);
			}
		}
		synchronized (moveToTargetLock) {
			if (moveToTarget) {
				move.setSpeed(0);
			}
		}
	}

	/**
	 * Called when the distance to the target changed.
	 */
	private void onTargetDistanceChanged() {
		synchronized (moveToTargetLock) {
			if (moveToTarget) {
				synchronized (targetLock) {
					if (targetDistance < TARGET_DISTANCE) { // close to target
						move.setSpeed(SPEED);
						final double velocity = JsMovement.getVelocity(SPEED);
						final double time = targetDistance / velocity;
						try {
							Thread.sleep((long) (time * 1000));
						} catch (InterruptedException e) {}
						move.setSpeed(0);
						moveToTarget = false;
						moveToTargetLock.notifyAll();
					} else { // far away from target
						move.setSpeed(SPEED);
					}
				}
			}
		}
	}

	/**
	 * Moves the drone to the target straight ahead of the drone.
	 */
	public void moveToTarget() {
		synchronized (moveToTargetLock) {
			moveToTarget = true;
			try {
				while (moveToTarget) {
					moveToTargetLock.wait();
				}
			} catch (InterruptedException e) {}
		}
	}

	/**
	 * Turns the drone towards the target.
	 */
	public void faceTarget() {
		synchronized (faceTargetLock) {
			faceTarget = true;
			try {
				while (faceTarget) {
					faceTargetLock.wait();
				}
			} catch (InterruptedException e) {}
		}
	}
}
