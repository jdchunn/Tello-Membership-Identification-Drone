package tello;

import org.opencv.core.Mat;
import org.opencv.core.Rect;
import org.opencv.core.Size;
import org.opencv.face.LBPHFaceRecognizer;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.imgproc.Imgproc;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

/**
 * DatabaseManager handles face recognition by storing known faces,
 * training an OpenCV face recognizer, and comparing detected faces against the database
 */
public class DatabaseManager {
    // Directory where known faces are stored
    private static final String KNOWN_FACES_DIR = System.getProperty("user.dir") + "/known_faces";
    private final Logger logger = Logger.getGlobal();

    // OpenCV face recognizer (LBPH - Local Binary Patterns Histogram)
    private LBPHFaceRecognizer recognizer;
    private boolean hasTrainedModel = false;

    /**
     * Constructor: Initializes the recognizer and trains it with stored face images
     */
    public DatabaseManager() {
        try {
            recognizer = LBPHFaceRecognizer.create(); // Create LBPH-based face recognizer

            // Create directory if it doesn't exist
            File dir = new File(KNOWN_FACES_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
                logger.info("Created known faces directory: " + KNOWN_FACES_DIR);
            }

            // Train the recognizer with available face images
            trainRecognizer();
        } catch (Exception e) {
            logger.severe("Error initializing face recognizer: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Trains the face recognizer using images in the "known_faces" directory
     * Each image is assigned a unique label for recognition
     */
    private void trainRecognizer() {
        File dir = new File(KNOWN_FACES_DIR);

        // Log directory status
        logger.info("Checking for known faces in: " + dir.getAbsolutePath());
        if (!dir.exists()) {
            logger.warning("Known faces directory does not exist");
            return;
        }

        File[] files = dir.listFiles();
        if (files == null || files.length == 0) {
            logger.warning("No face images found for training. Add images to the known_faces directory.");
            return;
        }

        logger.info("Found " + files.length + " images for training");

        List<Mat> images = new ArrayList<>();
        List<Integer> labels = new ArrayList<>();

        int label = 0; // Assign each known face a unique label

        for (File file : files) {
            // Skip non-image files
            if (!file.getName().toLowerCase().endsWith(".jpg") &&
                    !file.getName().toLowerCase().endsWith(".jpeg") &&
                    !file.getName().toLowerCase().endsWith(".png")) {
                continue;
            }

            try {
                // Read the face image in grayscale mode
                Mat img = Imgcodecs.imread(file.getAbsolutePath(), Imgcodecs.IMREAD_GRAYSCALE);

                if (img.empty()) {
                    logger.warning("Could not read image: " + file.getName());
                    continue;
                }

                // Resize image to standard size for better recognition
                Mat resizedImg = new Mat();
                Imgproc.resize(img, resizedImg, new Size(100, 100));

                // Store the image and its corresponding label
                images.add(resizedImg);
                labels.add(label);

                logger.info("Added face image: " + file.getName() + " with label " + label);
                label++;
            } catch (Exception e) {
                logger.warning("Error processing image " + file.getName() + ": " + e.getMessage());
            }
        }

        // Only train if we have found images
        if (!images.isEmpty()) {
            try {
                // Convert labels to CV_32SC1 format
                Mat labelsMat = new Mat(labels.size(), 1, org.opencv.core.CvType.CV_32SC1);
                for (int i = 0; i < labels.size(); i++) {
                    labelsMat.put(i, 0, labels.get(i));
                }

                // Train the recognizer using the stored face images and their labels
                recognizer.train(images, labelsMat);
                hasTrainedModel = true;
                logger.info("Successfully trained face recognizer with " + images.size() + " images");
            } catch (Exception e) {
                logger.severe("Error training face recognizer: " + e.getMessage());
                e.printStackTrace();
            }
        } else {
            logger.warning("No valid images found for training");
        }
    }

    /**
     * Checks if a detected face matches any known face
     * @param face The detected face as an OpenCV Mat object
     * @return true if the face is recognized, false otherwise
     */
    public boolean isRecognized(Mat face) {
        if (!hasTrainedModel) {
            logger.warning("Face recognizer not trained - cannot recognize faces");
            return false;
        }

        if (face == null || face.empty()) {
            logger.warning("Empty face provided to recognizer");
            return false;
        }

        try {
            // Resize face for consistent recognition
            Mat resizedFace = new Mat();
            Imgproc.resize(face, resizedFace, new Size(100, 100));

            int[] label = new int[1]; // Stores the predicted label
            double[] confidence = new double[1]; // Stores the confidence score

            // Compare the detected face with the trained model
            recognizer.predict(resizedFace, label, confidence);

            logger.info("Face recognition result: Label=" + label[0] + ", Confidence=" + confidence[0]);

            // If confidence score is below 80, it's considered a match (lower is better)
            boolean recognized = confidence[0] < 140.0;
            logger.info("Face is " + (recognized ? "recognized" : "unknown"));
            return recognized;
        } catch (Exception e) {
            logger.severe("Error during face recognition: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }

    /**
     * Adds a new face to the database
     * @param face The face image to add
     * @param name A name for the person (used for filename)
     * @return true if successful, false otherwise
     */
    public boolean addFace(Mat face, String name) {
        if (face == null || face.empty()) {
            logger.warning("Cannot add empty face to database");
            return false;
        }

        try {
            // Create directory if it doesn't exist
            File dir = new File(KNOWN_FACES_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }

            // Generate filename based on name and timestamp
            String timestamp = String.valueOf(System.currentTimeMillis());
            String filename = KNOWN_FACES_DIR + "/" + name + "_" + timestamp + ".jpg";

            // Resize and save the face image
            Mat resizedFace = new Mat();
            Imgproc.resize(face, resizedFace, new Size(100, 100));
            Imgcodecs.imwrite(filename, resizedFace);

            logger.info("Added new face to database: " + filename);

            // Retrain the recognizer to include the new face
            trainRecognizer();

            return true;
        } catch (Exception e) {
            logger.severe("Error adding face to database: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
}