package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js;

import MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js.util.Angles;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js.util.Maths;
import de.devoxx4kids.dronecontroller.command.movement.Pcmd;
import de.devoxx4kids.dronecontroller.network.DroneConnection;

/**
 * Handles the physical movement of the drone.
 * 
 * @author Timo G&uuml;nther
 */
public class JsMovement implements Runnable {

	/** The connection to the drone. */
	private final DroneConnection conn;

	/** The longitudinal speed of the drone. */
	private double speed = 0;
	/** The yaw to turn by in radians. */
	private double turn = 0;

	/**
	 * Constructs a new instance of this class.
	 * @param conn connection to the drone
	 */
	public JsMovement(DroneConnection conn) {
		this.conn = conn;
	}

	/**
	 * Sends movement commands to the drone in regular intervals.
	 * This is necessary as otherwise the drone interprets the lack of movement commands as a drop in bandwidth,
	 * causing the frame rate of the {@link JsCamera video stream} to drop.
	 */
	@Override
	public void run() {
		try {
			long next = System.currentTimeMillis();
			while (!Thread.interrupted()) {
				conn.sendCommand(Pcmd.pcmd(getSpeedAsByte(), getTurnInDegrees(), 0));
				next += 10;
				Thread.sleep(Math.max(0, next - System.currentTimeMillis()));
			}
		} catch (InterruptedException e) {}
	}

	/**
	 * Sets the longitudinal speed of the drone.
	 * <ul>
	 * <li>A value of 0 causes the drone to stop moving longitudinally.</li>
	 * <li>A value greater than 0 causes the drone to move forward, with maximum speed at 1.</li>
	 * <li>A value smaller than 0 causes the drone to move backward, with maximum speed at -1.</li>
	 * </ul>
	 * @param speed longitudinal speed; automatically clamped to be in [-1, 1]
	 */
	public synchronized void setSpeed(double speed) {
		speed = Maths.clamp(speed, 0, 1);
		this.speed = speed;
	}

	/**
	 * Returns the longitudinal speed of the drone.
	 * @return the longitudinal speed of the drone; in [-1, 1]
	 */
	public synchronized double getSpeed() {
		return speed;
	}

	/**
	 * Returns the longitudinal speed of the drone as a byte.
	 * This is the format used in the drone protocol.
	 * @return the longitudinal speed of the drone as a byte
	 */
	protected synchronized byte getSpeedAsByte() {
		return (byte) (speed * (speed < 0 ? Byte.MIN_VALUE : Byte.MAX_VALUE));
	}

	/**
	 * Yaws the drone clockwise by the given angle.
	 * @param turn angle in radians to turn
	 */
	public synchronized void setTurn(double turn) {
		this.turn = turn;
	}

	/**
	 * Returns the yaw to turn by in radians.
	 * @return the yaw to turn by in radians
	 */
	public synchronized double getTurn() {
		return turn;
	}

	/**
	 * Returns the yaw to turn by in degrees.
	 * This is the format used in the drone protocol.
	 * @return the yaw to turn by in degrees
	 */
	protected synchronized int getTurnInDegrees() {
		return Angles.radiansToDegreesInt(getTurn());
	}

	/**
	 * Returns the physical velocity that would be reached after setting the drone to the given speed for long enough.
	 * @param speed speed of the drone; in [-1, 1]
	 * @return physical velocity in meters per second
	 */
	public static double getVelocity(double speed) {
		return speed * 1.7;
	}
}
