import org.opencv.core.*;
import org.opencv.imgproc.Imgproc;
import org.opencv.videoio.VideoCapture;
import org.opencv.imgcodecs.Imgcodecs;

public class VideoProcessor {
    private static Mat currentFrame = null;
    private final SignalController signalController;
    private volatile String currentVideoPath = "";
    private volatile String statusMessage = "Starting video...";
    private Mat previousGray = null;

    public VideoProcessor(SignalController signalController) {
        this.signalController = signalController;
    }

    public static Mat getCurrentFrame() {
        if (currentFrame == null) {
            currentFrame = new Mat();
        }
        return currentFrame;
    }

    public static byte[] getCurrentFrameBytes() {
        Mat frame = getCurrentFrame();
        if (frame.empty()) {
            return createPlaceholderFrame("Waiting for video...");
        }
        MatOfByte mob = new MatOfByte();
        Imgcodecs.imencode(".jpg", frame, mob);
        return mob.toArray();
    }

    public void startVideo(String path) {
        currentVideoPath = path;
        statusMessage = "Opening video";
        VideoCapture capture = new VideoCapture(path);
        if (!capture.isOpened()) {
            statusMessage = "Could not open video";
            currentFrame = createStatusMat("Could not open: " + path);
            return;
        }

        statusMessage = "Streaming";
        Mat frame = new Mat();
        while (true) {
            if (capture.read(frame) && !frame.empty()) {
                currentFrame = analyzeAndAnnotate(frame);
                try {
                    Thread.sleep(33);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
                continue;
            }

            capture.release();
            capture = new VideoCapture(path);
            if (!capture.isOpened()) {
                statusMessage = "Video stopped";
                currentFrame = createStatusMat("Video stopped: " + path);
                break;
            }
            statusMessage = "Looping video";
        }
        capture.release();
    }

    public String getCurrentVideoPath() {
        return currentVideoPath;
    }

    public String getStatusMessage() {
        return statusMessage;
    }

    private Mat analyzeAndAnnotate(Mat sourceFrame) {
        Mat frame = sourceFrame.clone();
        int north = 0;
        int east = 0;
        int south = 0;
        int west = 0;

        Mat gray = new Mat();
        Imgproc.cvtColor(frame, gray, Imgproc.COLOR_BGR2GRAY);
        Imgproc.GaussianBlur(gray, gray, new Size(9, 9), 0);

        if (previousGray != null && !previousGray.empty()) {
            Mat diff = new Mat();
            Core.absdiff(gray, previousGray, diff);
            Imgproc.threshold(diff, diff, 20, 255, Imgproc.THRESH_BINARY);

            north = scoreRegion(diff, northRegion(diff));
            east = scoreRegion(diff, eastRegion(diff));
            south = scoreRegion(diff, southRegion(diff));
            west = scoreRegion(diff, westRegion(diff));
        }

        previousGray = gray.clone();
        signalController.updateAutomaticTraffic(north, east, south, west);
        drawOverlay(frame, north, east, south, west);
        return frame;
    }

    private void drawOverlay(Mat frame, int north, int east, int south, int west) {
        drawRegion(frame, northRegion(frame), "North Avenue " + north);
        drawRegion(frame, eastRegion(frame), "Market Road " + east);
        drawRegion(frame, southRegion(frame), "Station Road " + south);
        drawRegion(frame, westRegion(frame), "Lake Road " + west);

        Imgproc.putText(frame, signalController.getMode(), new Point(24, 36),
            Imgproc.FONT_HERSHEY_SIMPLEX, 0.8, new Scalar(255, 255, 255), 2);

        drawSignal(frame, new Point(frame.cols() / 2.0, 65), signalController.getLane1State());
        drawSignal(frame, new Point(frame.cols() - 70, frame.rows() / 2.0), signalController.getLane2State());
        drawSignal(frame, new Point(frame.cols() / 2.0, frame.rows() - 65), signalController.getLane1State());
        drawSignal(frame, new Point(70, frame.rows() / 2.0), signalController.getLane2State());
    }

    private void drawRegion(Mat frame, Rect rect, String label) {
        Imgproc.rectangle(frame, rect, new Scalar(0, 255, 255), 2);
        Imgproc.putText(frame, label, new Point(rect.x, Math.max(18, rect.y - 8)),
            Imgproc.FONT_HERSHEY_SIMPLEX, 0.55, new Scalar(255, 255, 255), 2);
    }

    private void drawSignal(Mat frame, Point center, String state) {
        Scalar off = new Scalar(95, 95, 95);
        Scalar red = "RED".equals(state) ? new Scalar(0, 0, 255) : off;
        Scalar yellow = "YELLOW".equals(state) ? new Scalar(0, 215, 255) : off;
        Scalar green = "GREEN".equals(state) ? new Scalar(0, 200, 0) : off;
        Imgproc.circle(frame, center, 14, red, -1);
        Imgproc.circle(frame, new Point(center.x, center.y + 22), 14, yellow, -1);
        Imgproc.circle(frame, new Point(center.x, center.y + 44), 14, green, -1);
    }

    private int scoreRegion(Mat diff, Rect rect) {
        Mat roi = diff.submat(rect);
        int score = (int) Math.round(Core.countNonZero(roi) / 900.0);
        roi.release();
        return Math.max(score, 0);
    }

    private Rect northRegion(Mat frame) {
        int width = frame.cols();
        int height = frame.rows();
        return new Rect((int) (width * 0.36), (int) (height * 0.02), (int) (width * 0.28), (int) (height * 0.24));
    }

    private Rect eastRegion(Mat frame) {
        int width = frame.cols();
        int height = frame.rows();
        return new Rect((int) (width * 0.74), (int) (height * 0.34), (int) (width * 0.22), (int) (height * 0.28));
    }

    private Rect southRegion(Mat frame) {
        int width = frame.cols();
        int height = frame.rows();
        return new Rect((int) (width * 0.36), (int) (height * 0.74), (int) (width * 0.28), (int) (height * 0.22));
    }

    private Rect westRegion(Mat frame) {
        int width = frame.cols();
        int height = frame.rows();
        return new Rect((int) (width * 0.04), (int) (height * 0.34), (int) (width * 0.22), (int) (height * 0.28));
    }

    private static byte[] createPlaceholderFrame(String message) {
        Mat placeholder = createStatusMat(message);
        MatOfByte mob = new MatOfByte();
        Imgcodecs.imencode(".jpg", placeholder, mob);
        return mob.toArray();
    }

    private static Mat createStatusMat(String message) {
        Mat placeholder = Mat.zeros(480, 640, CvType.CV_8UC3);
        Imgproc.putText(
            placeholder,
            message,
            new Point(40, 240),
            Imgproc.FONT_HERSHEY_SIMPLEX,
            0.8,
            new Scalar(255, 255, 255),
            2
        );
        return placeholder;
    }
}
