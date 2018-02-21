package MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js;

import static MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js.JsCamera.IMG_SIZE;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.util.LinkedList;
import java.util.List;

import org.opencv.core.Core;
import org.opencv.core.CvType;
import org.opencv.core.Mat;
import org.opencv.core.MatOfByte;
import org.opencv.core.MatOfDouble;
import org.opencv.core.Scalar;
import org.opencv.core.Size;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;

import MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js.JsCamera.ImageReceivedEvent;
import MTSAEnactment.ar.uba.dc.lafhis.enactment.robot.js.util.Mats;
import nu.pattern.OpenCV;

/**
 * Processes images from the drone's {@link JsCamera camera}.
 * Finds target locations in the image.
 * A target is identified through a color range.
 * 
 * @author Timo G&uuml;nther
 */
public class JsVision {

	static {
		OpenCV.loadShared();
	}

	/**
	 * Listens to {@link JsVision image processing}.
	 * 
	 * @author Timo G&uuml;nther
	 */
	public interface Listener extends JsCamera.Listener {

		@Override
		public default void onImageReceived(ImageReceivedEvent e) {}

		/**
		 * Called when an image was received but ignored (i.e., not processed) due to time constraints.
		 * @param e event
		 */
		public default void onImageIgnored(ImageIgnoredEvent e) {};

		/**
		 * Called when an image was processed.
		 * @param e event
		 */
		public void onImageProcessed(ImageProcessedEvent e);
	}

	/**
	 * An event fired by {@link JsVision}.
	 * 
	 * @author Timo G&uuml;nther
	 */
	public abstract class Event extends JsEvent<JsVision> {

		/** The event that caused this event. */
		private final ImageReceivedEvent imageReceivedEvent;

		/**
		 * Constructs a new instance of this class.
		 * @param origin the object that fired the event
		 * @param time the time in milliseconds when the event was fired
		 * @param imageReceivedEvent the event that caused this event
		 */
		public Event(JsVision origin, long time, ImageReceivedEvent imageReceivedEvent) {
			super(origin, time);
			this.imageReceivedEvent = imageReceivedEvent;
		}

		/**
		 * Returns the event that caused this event.
		 * @return the event that caused this event
		 */
		public ImageReceivedEvent getImageReceivedEvent() {
			return imageReceivedEvent;
		}
	}

	/**
	 * An event indicating that an image was ignored due to time constraints.
	 * 
	 * @author Timo G&uuml;nther
	 */
	public class ImageIgnoredEvent extends Event {

		/**
		 * Constructs a new instance of this class.
		 * @param origin the object that fired this event
		 * @param time the time in milliseconds when the image was ignored
		 * @param imageReceivedEvent the event that caused this event
		 */
		public ImageIgnoredEvent(JsVision origin, long time, ImageReceivedEvent imageReceivedEvent) {
			super(origin, time, imageReceivedEvent);
		}
	}

	/**
	 * An event indicating that an image was processed.
	 * 
	 * @author Timo G&uuml;nther
	 */
	public class ImageProcessedEvent extends Event {

		/** The processed output image. */
		private final Mat imgOut;
		/** The position of the target in the image. */
		private final Point2D.Double targetPos;
		/** The angles to the target. */
		private final Point2D.Double targetAngles;

		/**
		 * Constructs a new instance of this class.
		 * @param origin the object that fired this event
		 * @param time the time in milliseconds when the image was processed
		 * @param imageReceivedEvent the event that caused this event
		 * @param imgOut the processed output image
		 * @param targetPos the position of the target in the image
		 * @param targetAngles the angles to the target
		 */
		public ImageProcessedEvent(
				JsVision origin,
				long time,
				ImageReceivedEvent imageReceivedEvent,
				Mat imgOut,
				Point2D.Double targetPos,
				Point2D.Double targetAngles) {
			super(origin, time, imageReceivedEvent);
			this.imgOut = imgOut;
			this.targetPos = targetPos;
			this.targetAngles = targetAngles;
		}

		/**
		 * Returns the processed output image.
		 * @return the processed output image
		 */
		public Mat getOutputImage() {
			return imgOut;
		}

		/**
		 * Returns the position of the target in the image.
		 * @return the position of the target in the image
		 */
		public Point2D.Double getTargetPosition() {
			return targetPos;
		}

		/**
		 * Returns the angles to the target.
		 * @return the angles to the target
		 */
		public Point2D.Double getTargetAngles() {
			return targetAngles;
		}
	}

	/** The listeners to notify. */
	private final List<Listener> listeners = new LinkedList<>();

	// camera calibration (from 5 images (of a chessboard pattern with 7x9 corners distanced 0.024 m) with an error of 0.872 px)
	/** Describes camera parameters. */
	private static final Mat CAMERA_MATRIX = Mat.zeros(3, 3, CvType.CV_64F);
	static {
		CAMERA_MATRIX.put(0, 0, 285.0859217219308); // fx
		CAMERA_MATRIX.put(0, 2, 339.2970239366815); // cx
		CAMERA_MATRIX.put(1, 1, 324.21183171823304); // fy
		CAMERA_MATRIX.put(1, 2, 239.54725391710372); // cy
		CAMERA_MATRIX.put(2, 2, 1.0);
	}
	/** Describes camera distortion. */
	private static final MatOfDouble DIST_COEFFS = new MatOfDouble(
		0.08529977331193267, // k1
		-0.44184902165842965, // k2
		-0.01072571910034638, // p1
		0.012234133790647984, // p2
		0.3573057904679015); // k3

	// input: image
	/** The unprocessed image from the camera. */
	private Mat img = new Mat();

	// image processing
	/** The origin of the drone for rough measurements of distance for image points. */
	private static final Point2D.Double DRONE_ORIGIN = new Point2D.Double(IMG_SIZE.getWidth() / 2, IMG_SIZE.getHeight() * 1.25);
	/** The kernel used for morphological opening and closing. */
	private static final Mat MORPH_KERNEL = Imgproc.getStructuringElement(Imgproc.MORPH_RECT, new Size(5, 3));
	/** The undistorted image. */
	private Mat imgUndistort = new Mat();
	/** The camera image in HSV (hue, saturation, value). */
	private Mat imgHsv = new Mat();
	/** The thresholded image (white if the pixel is within the color range, black otherwise). */
	private Mat imgRange = new Mat();
	/** The image after morphological opening and closing. */
	private Mat imgMorph = new Mat();
	/** The image labeled with connected components. */
	private Mat imgLabels = new Mat();
	/** The minimum color of the color range to detect. */
	private Scalar minColor = new Scalar(0);
	/** The maximum color of the color range to detect. */
	private Scalar maxColor = new Scalar(0);

	// output: target
	/** The position of the target in the image. */
	private Point2D.Double targetPos;
	/** The angles to the target. */
	private Point2D.Double targetAngles;

	// rate limiting
	/** The lock for accessing the processing flag. */
	private final Object processingLock = new Object();
	/** True iff this is busy processing an image, causing incoming frames to be dropped. */
	private volatile boolean processing = false;

	/**
	 * Constructs a new instance of this class.
	 * @param cam camera
	 */
	public JsVision(JsCamera cam) {
		cam.addListener(e -> {
			synchronized (processingLock) {
				if (processing) { // Already busy processing, so drop the frame.
					notifyImageIgnored(new ImageIgnoredEvent(this, System.currentTimeMillis(), e));
					return;
				}
				processing = true;
			}
			new Thread(() -> {
				try {
					processImage(e);
				} finally {
					synchronized (processingLock) {
						processing = false;
					}
				}
			}, "Image Processor").start(); // Process without blocking.
		});
	}

	/**
	 * Processes an image from the video stream.
	 * @param imageReceivedEvent the event that caused the image processing to activate
	 */
	private void processImage(ImageReceivedEvent imageReceivedEvent) {
		final byte[] imgData = imageReceivedEvent.getImageData();
		img = Imgcodecs.imdecode(new MatOfByte(imgData), Imgcodecs.IMREAD_COLOR);
		targetPos = findTargetPos();
		targetAngles = findTargetAngles();
		notifyImageProcessed(new ImageProcessedEvent(
				this,
				System.currentTimeMillis(),
				imageReceivedEvent,
				imgMorph,
				targetPos,
				targetAngles));
	}

	/**
	 * Finds the pixel coordinates of the target in the image.
	 * @return target position; null if not found
	 */
	private Point2D.Double findTargetPos() {
		// Undistort.
		Imgproc.undistort(img, imgUndistort, CAMERA_MATRIX, DIST_COEFFS);

		// Threshold in HSV.
		Imgproc.cvtColor(img, imgHsv, Imgproc.COLOR_BGR2HSV);
		Core.inRange(imgHsv, minColor, maxColor, imgRange);

		// Do morphological opening.
		Imgproc.erode(imgRange, imgMorph, MORPH_KERNEL);
		Imgproc.dilate(imgMorph, imgMorph, MORPH_KERNEL);
		
		// Do morphological closing.
		Imgproc.dilate(imgMorph, imgMorph, MORPH_KERNEL);
		Imgproc.erode(imgMorph, imgMorph, MORPH_KERNEL);

		// Find the connected components.
		final Mat stats = new Mat();
		final Mat centroids = new Mat();
		final int labelCount = Imgproc.connectedComponentsWithStats(imgMorph, imgLabels, stats, centroids);

		// Return the most likely component.
		Point2D.Double target = null;
		double targetScore = 0;
		for (int label = 1; label < labelCount; label++) {
			final double area = stats.get(label, Imgproc.CC_STAT_AREA)[0];
			if (area < 100) {
				continue;
			}
			final Point2D.Double centroid = new Point2D.Double(
					centroids.get(label, 0)[0],
					centroids.get(label, 1)[0]);
			final double distance = DRONE_ORIGIN.distance(centroid);
			final double score = area / distance;
			if (target == null || score > targetScore) {
				target = centroid;
				targetScore = score;
			}
		}
		return target;
	}

	/**
	 * Finds the angles from the drone's camera to the target in the image.
	 * The origin of the angles is the center of the image (i.e., straight ahead).
	 * Angles increase towards the top right.
	 * @return target angles in radians; null if not found
	 */
	private Point2D.Double findTargetAngles() {
		if (targetPos == null) {
			return null;
		}
		double x = targetPos.x; // [0, w]
		x -= IMG_SIZE.width / 2.0; // [-w / 2, w / 2]
		x /= 360; // radians (estimate)
		double y = targetPos.y; // [0, h]
		y -= IMG_SIZE.height / 2.0; // [-h / 2, w / 2]
		y /= 360; // radians (estimate)
		y = -y;
		return new Point2D.Double(x, y);
	}

	/**
	 * Returns the distance from the drone's base to the target.
	 * Assumes that the target is straight ahead on a flat floor.
	 * @param targetAngles angles to the target
	 * @return distance to the target in meters
	 */
	public static double getDistance(Point2D.Double targetAngles) {
		if (targetAngles.y >= 0) {
			return Double.POSITIVE_INFINITY;
		}
		return 0.06 / Math.tan(-targetAngles.y);
	}

	/**
	 * Returns the minimum color of the color range to detect.
	 * @return the minimum color
	 */
	public Color getMinColor() {
		return Mats.scalarHsvToColorRgb(minColor);
	}

	/**
	 * Sets the minimum color of the color range to detect.
	 * @param minColor the minimum color
	 */
	public void setMinColor(Color minColor) {
		this.minColor = Mats.colorRgbToScalarHsv(minColor);
	}

	/**
	 * Returns the maximum color of the color range to detect.
	 * @param the maximum color
	 */
	public Color getMaxColor() {
		return Mats.scalarHsvToColorRgb(maxColor);
	}

	/**
	 * Sets the maximum color of the color range to detect.
	 * @param maxColor the maximum color
	 */
	public void setMaxColor(Color maxColor) {
		this.maxColor = Mats.colorRgbToScalarHsv(maxColor);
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
	 * Notifies each listener that an image was ignored.
	 * @param e event
	 */
	protected void notifyImageIgnored(ImageIgnoredEvent e) {
		synchronized (listeners) {
			for (final Listener l : listeners) {
				l.onImageIgnored(e);
			}
		}
	}

	/**
	 * Notifies each listener of the results of image processing.
	 * @param e event
	 */
	protected void notifyImageProcessed(ImageProcessedEvent e) {
		synchronized (listeners) {
			for (final Listener l : listeners) {
				l.onImageProcessed(e);
			}
		}
	}
}
