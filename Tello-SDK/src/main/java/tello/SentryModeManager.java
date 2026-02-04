package tello;

import java.io.File;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

import org.opencv.core.Mat;
import org.opencv.core.Rect;
import org.opencv.imgproc.Imgproc;
import tellolib.camera.TakePicture;
import tellolib.control.TelloControl;
import tellolib.drone.TelloDrone;
import tellolib.camera.TelloCamera;
import tellolib.camera.FaceDetection;

/**
 * SentryModeManager orchestrates the drone's patrol, motion detection, and face recognition.
 * The drone will fly in a square pattern, stop if motion is detected, check for faces,
 * and compare them against a database. If an unknown face is found, an alert is triggered.
 */
public class SentryModeManager {
    // Logger for debugging and tracking events
    private final Logger logger = Logger.getGlobal();

    // Tello SDK objects for controlling the drone
    private TelloControl telloControl;
    private TelloDrone drone;
    private TelloCamera tellocamera;

    // Face and motion detection components
    private FaceDetection faceDetector;
    private MotionDetection motionDetector;
    private DatabaseManager dbManager;
    boolean isfound;
    // Flag to control the sentry mode loop
    private static boolean running = false;

    /**
     * Constructor: Initializes the drone control, camera, and detection systems.
     */
    public SentryModeManager() {
        try {
            telloControl = TelloControl.getInstance();
            drone = TelloDrone.getInstance();
            tellocamera = TelloCamera.getInstance();

            faceDetector = FaceDetection.getInstance();
            motionDetector = new MotionDetection();

            File knownFacesDir = new File(System.getProperty("user.dir") + "/known_faces");
            if (!knownFacesDir.exists()) {
                knownFacesDir.mkdirs();
                logger.info("Created directory for known faces at: " + knownFacesDir.getAbsolutePath());
            }

            dbManager = new DatabaseManager();
            logger.info("SentryModeManager initialized successfully");
        } catch (Exception e) {
            logger.severe("Error initializing SentryModeManager: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Starts the sentry mode: the drone takes off, patrols in a square,
     * and continuously scans for motion and faces.
     */
    public void startSentryMode() {
        logger.info("Starting Sentry Mode...");
        Console.append("Starting Sentry Mode...");

        try {
            // Connect to the drone and enter command mode
            telloControl.connect();
            telloControl.enterCommandMode();
            telloControl.startStatusMonitor();

            // Enable video streaming and camera capture
            telloControl.streamOn();
            tellocamera.startVideoCapture(true);

            logger.info("Waiting 5 seconds for camera to initialize...");
            Thread.sleep(5000); // Give time for camera to initialize

            // Take off and start patrolling.
            telloControl.takeOff();
            running = true;

            // Main sentry mode loop: keep patrolling and detecting threats
            while (running) {
                patrol();
                detectThreats();
                Thread.sleep(500); // Small delay to prevent CPU overuse
            }
        } catch (Exception e) {
            logger.severe("Error in sentry mode: " + e.getMessage());
            e.printStackTrace();
        } finally {
            // Ensure the drone lands safely when stopping sentry mode
            landDroneSafely();
        }
    }

    /**
     * The drone follows a simple patrol pattern by moving in a square.
     * It flies forward and turns 90 degrees four times to complete the loop.
     */
    public void patrol() throws InterruptedException {
        try {
            Matrix matrix = new Matrix(220, 220, 220);
            int patrolZ = 60;   // Normal patrol height
            int checkInZ = 80;  // Slightly higher for check-in
            int speed = 30;

            final int SENTRY = 1;
            final int CHECKIN = 2;

            matrix.set(0, 0, patrolZ, SENTRY);
            matrix.set(100, 100, checkInZ, CHECKIN);

            int[] sentryPoint = matrix.findPosition(SENTRY);
            int[] checkInPoint = matrix.findPosition(CHECKIN);

            telloControl.setCurrentPosition(0, 0, 0);

            // Lift to patrol altitude
            telloControl.goToAbsolute(sentryPoint[0], sentryPoint[1], sentryPoint[2], speed);
            Thread.sleep(2000);

            Console.append("Patrolling...");
            while (running) {
                // Patrol movement
                telloControl.forward(100);
                System.out.println("forward 55");
                Thread.sleep(1500);
                telloControl.rotateLeft(90);
                System.out.println("turn left");
                Thread.sleep(1000);

                // Check-in logic
                if (CheckInMode.isActive()) {
                    try {
                        Console.append("Going to check-in location");
                        telloControl.goToAbsolute(checkInPoint[0], checkInPoint[1], checkInPoint[2], speed);
                        Thread.sleep(10000); // 10 seconds
                        Console.append("At checkin, please align to the camera.");

                        CheckInMode.getInstance().startCheckIn();

                        Console.append("Check-in complete. Returning...");
                        telloControl.goToAbsolute(sentryPoint[0], sentryPoint[1], sentryPoint[2], speed);
                        Thread.sleep(2000);

                        Console.append("Resuming patrol...");
                        CheckInMode.setActive(false);
                    } catch (Exception e) {
                        logger.severe("Error during check-in: " + e.getMessage());
                        e.printStackTrace();
                        CheckInMode.setActive(false);
                    }
                }
            }
        } catch (Exception e) {
            logger.severe("Error in patrol: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * This method detects motion and faces in the video feed.
     * If motion is detected, the drone stops and takes a picture.
     * If a face is detected, it checks against the database.
     */
    private void detectThreats() throws InterruptedException {
        logger.info("Scanning for threats...");
        try {
            boolean motionDetected = motionDetector != null && motionDetector.detectMotion();

            if (motionDetected) {
                logger.warning("Motion detected! Capturing photo");
                //Console.append("Motion detected! Capturing photo");
                telloControl.stop(); // Stop the patrol
                Thread.sleep(4000); // Pause for 4 seconds to photo
              //  tellocamera.takePicture(System.getProperty("user.dir") + "/Motion");
               // Console.append("Unvalidated entry notifying authorities...");
            }
        } catch (Exception e) {
            logger.severe("Error in detectThreats: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Checks if the detected face exists in the database.
     * @return true if the face is recognized, false if unknown.
     */
    private boolean checkDatabase(Mat faceImage) {
        if (faceImage == null || faceImage.empty()) {
            logger.warning("Empty face image provided to checkDatabase");
            return false;
        }

        logger.info("Checking face against database...");
        return dbManager.isRecognized(faceImage);
    }

    /**
     * Stops sentry mode by setting `running = false` and landing the drone.
     */
    public void stopSentryMode() {
        running = false; // Exits the main sentry mode loop
        logger.info("Stopping Sentry Mode...");
    }

    /**
     * Ensures the drone lands safely before disconnecting.
     */
    private void landDroneSafely() {
        if (telloControl != null && telloControl.getConnection() == tellolib.communication.TelloConnection.CONNECTED && drone != null && drone.isFlying()) {
            try {
                telloControl.land(); // Command the drone to land
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
        if (telloControl != null) {
            telloControl.disconnect(); // Close the connection to the drone
        }
    }

    public boolean isRunning() {
        return running;
    }

    public boolean isIsfound() {
        return isfound;
    }
}