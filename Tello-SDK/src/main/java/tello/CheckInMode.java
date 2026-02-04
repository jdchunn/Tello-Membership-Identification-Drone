package tello;

import java.io.File;
import java.util.logging.Logger;
import org.opencv.core.Mat;
import org.opencv.core.Rect;
import tellolib.control.TelloControl;
import tellolib.camera.TelloCamera;
import tellolib.camera.FaceDetection;

public class CheckInMode {
    private static CheckInMode instance = null;
    private static boolean active = false;
    private final Logger logger = Logger.getGlobal();

    private FaceDetection faceDetector;
    private MotionDetection motionDetector;
    private TelloCamera tellocamera;
    private TelloControl telloControl;
    private DatabaseManager dbManager;

    public static void setActive(boolean active) {
        CheckInMode.active = active;
    }

    public static boolean isActive() {
        return active;
    }

    public static CheckInMode getInstance() {
        if (instance == null) {
            instance = new CheckInMode();
        }
        return instance;
    }

    private CheckInMode() {
        try {
            tellocamera = TelloCamera.getInstance();
            faceDetector = FaceDetection.getInstance();
            motionDetector = new MotionDetection();
            telloControl = TelloControl.getInstance();
            dbManager = new DatabaseManager();

            File dir = new File(System.getProperty("user.dir") + "/UnknownFaces");
            if (!dir.exists()) {
                dir.mkdirs();
            }

            logger.info("CheckInMode initialized successfully");
        } catch (Exception e) {
            logger.severe("Error initializing CheckInMode: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public void startCheckIn() throws InterruptedException {
        active = true;
        logger.info("Check in mode active");
        detectAndScan();
    }

    public void stopCheckIn() {
        active = false;
        logger.info("Check in mode stopped");
    }

    private void detectAndScan() throws InterruptedException {
        Console.append("in detect and scan class");
        try {
            boolean motionDetected = motionDetector.detectMotion();
            if (motionDetected) {
                logger.warning("Motion detected");
                telloControl.stop();
                Thread.sleep(1000);
            }

            boolean faceDetected = faceDetector.detectFaces();
            if (!faceDetected) {
                tellocamera.addTarget(null);
                Console.append("no face detected.");
                active = false;
                return;
            }

            Console.append("A face was detected");
            databaseCompare comparison = new databaseCompare(tellocamera, faceDetector, dbManager);
            boolean found = comparison.compareCurrentFrameToDatabase();

            Rect[] faces = faceDetector.getFaces();
            if (faces != null && faces.length > 0) {
                tellocamera.addTarget(faces[0]);
            }

            if (found) {
                Console.append("Your face was found, entry granted!");
            } else {
                Console.append("No face found, please register");
                Console.append("Face saved in folder");
                tellocamera.takePicture(System.getProperty("user.dir") + "/UnknownFaces");
                logger.warning("Unknown face detected! Raising alert...");
            }
        } catch (Exception e) {
            logger.severe("Error in detectAndScan: " + e.getMessage());
            e.printStackTrace();
        } finally {
            active = false;
        }
    }
}