package tellolib.camera;
import org.opencv.core.Mat;
import java.util.logging.Logger;

public class TakePicture {
    private static final Logger logger = Logger.getLogger("Tello");
    private final FaceDetection faceDetection;
    
    public TakePicture() {
        this.faceDetection = FaceDetection.getInstance();
    }
    
    public Mat captureImage() {
        System.out.println("capturing image");
        return TelloCamera.getInstance().getImage();

    }
    
    public boolean captureAndDetectFaces() {
        Mat image = captureImage();
        
        if (image == null) {
            return false;
        }
        
        boolean facesDetected = faceDetection.detectFaces(image);
        return facesDetected;
    }
}
