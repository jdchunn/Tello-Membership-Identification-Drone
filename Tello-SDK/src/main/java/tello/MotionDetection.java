package tello;

import tellolib.camera.TelloCamera;
import org.opencv.core.Mat;
import org.opencv.imgproc.Imgproc;
import org.opencv.core.Core;
import java.util.logging.Logger;

/**
 * MotionDetection detects movement in the drone's camera feed
 * It compares the current frame with the previous frame to determine changes
 */
public class MotionDetection {
    // Reference to the drone's camera
    private TelloCamera camera;
    private final Logger logger = Logger.getGlobal();

    // Stores the previous frame to compare with the current frame
    private Mat previousFrame;

    // Motion threshold - how much change is required to detect motion
    private double motionThreshold = 10000.0;

    /**
     * Constructor: Initializes the camera and sets up an empty previous frame
     */
    public MotionDetection() {
        camera = TelloCamera.getInstance(); // Get the camera instance
        previousFrame = new Mat(); // Initialize an empty frame
        logger.info("Motion detection initialized");
    }

    /**
     * Detects motion by comparing the current camera frame with the previous one
     * @return true if motion is detected, false otherwise
     */
    public boolean detectMotion() {
        // Get the current frame from the drone's camera
        Mat currentFrame = camera.getImage();

        // If the frame is empty, return false (no motion)
        if (currentFrame == null || currentFrame.empty()) {
            logger.fine("No frame available for motion detection");
            return false;
        }

        try {
            // Convert the current frame to grayscale for easier comparison
            Mat gray = new Mat();
            Imgproc.cvtColor(currentFrame, gray, Imgproc.COLOR_BGR2GRAY);

            // Apply Gaussian blur to reduce noise
            Imgproc.GaussianBlur(gray, gray, new org.opencv.core.Size(21, 21), 0);

            // If we already have a previous frame, compare it with the current one
            if (!previousFrame.empty()) {
                Mat diff = new Mat();

                // Compute the absolute difference between the two frames
                Core.absdiff(previousFrame, gray, diff);

                // Apply a threshold to highlight significant changes
                Imgproc.threshold(diff, diff, 25, 255, Imgproc.THRESH_BINARY);

                // Calculate the total pixel difference (sum of changes)
                double motion = Core.sumElems(diff).val[0];

                logger.fine("Motion value: " + motion);

                // Update the previous frame with the current frame
                gray.copyTo(previousFrame);

                // If the pixel difference exceeds threshold, motion is detected
                boolean motionDetected = motion > motionThreshold;
                if (motionDetected) {
                    logger.info("Motion detected! Value: " + motion);
                }
                return motionDetected;
            }

            // Store the first frame as the "previous" frame for the next comparison
            gray.copyTo(previousFrame);
            logger.fine("First frame captured for motion detection");
            return false;
        } catch (Exception e) {
            logger.warning("Error in motion detection: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Set the motion detection threshold
     * @param threshold New threshold value (higher = less sensitive)
     */
    public void setMotionThreshold(double threshold) {
        this.motionThreshold = threshold;
        logger.info("Motion detection threshold set to: " + threshold);
    }
}