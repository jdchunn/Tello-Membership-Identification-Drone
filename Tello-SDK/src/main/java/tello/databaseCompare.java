package tello;

import org.opencv.core.Mat;
import org.opencv.core.Rect;
import org.opencv.imgproc.Imgproc;
import tellolib.camera.FaceDetection;
import tellolib.camera.TelloCamera;

import java.util.logging.Logger;

public class databaseCompare {
    private final Logger logger = Logger.getGlobal();

    private final TelloCamera camera;
    private final FaceDetection faceDetector;
    private final DatabaseManager dbManager;

    public databaseCompare(TelloCamera camera, FaceDetection faceDetector, DatabaseManager dbManager) {
        this.camera = camera;
        this.faceDetector = faceDetector;
        this.dbManager = dbManager;
    }

    public boolean compareCurrentFrameToDatabase() {
        // Check if components are properly initialized
        if (camera == null) {
            logger.severe("Camera is null in databaseCompare");
            return false;
        }
        if (faceDetector == null) {
            logger.severe("FaceDetector is null in databaseCompare");
            return false;
        }
        if (dbManager == null) {
            logger.severe("DatabaseManager is null in databaseCompare");
            return false;
        }

        try {
            Mat frame = camera.getImage();
            System.out.println("test");
            if (frame == null || frame.empty()) {
                System.out.println("the frame was null or empty");
                return false;
            }

            Mat grayFrame = new Mat();
            Imgproc.cvtColor(frame, grayFrame, Imgproc.COLOR_BGR2GRAY);

            if (!faceDetector.detectFaces() || faceDetector.getFaceCount() == 0) {
                System.out.println("no face detected");
                return false;
            }

            Rect[] faces = faceDetector.getFaces();
            for (Rect faceRect : faces) {
                Mat faceROI = new Mat(grayFrame, faceRect);
                if (dbManager.isRecognized(faceROI)) {
                    System.out.println("face found");
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            logger.severe("Error in compareCurrentFrameToDatabase: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
}