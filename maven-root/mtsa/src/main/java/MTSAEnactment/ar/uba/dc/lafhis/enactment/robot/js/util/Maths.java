package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js.util;

/**
 * Mathematical utilities.
 * 
 * @author Timo G&uuml;nther
 */
public abstract class Maths {

	/**
	 * Clamps the given value to be in [min, max].
	 * @param a value to clamp
	 * @param min minimum
	 * @param max maximum
	 * @return clamped value
	 */
	public static double clamp(double a, double min, double max) {
		return Math.max(min, Math.min(max, a));
	}
}
