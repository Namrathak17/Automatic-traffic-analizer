import nu.pattern.OpenCV;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    static {
        OpenCV.loadShared();
    }

    public static void main(String[] args) throws Exception {
        SignalController sc = new SignalController();
        VideoProcessor vp = new VideoProcessor(sc);
        Path videoPath = resolveVideoPath();

        // Start video in a separate thread
        new Thread(() -> vp.startVideo(videoPath.toString())).start();

        // Start web server
        WebServer server = new WebServer(sc, vp);
        server.start();
    }

    private static Path resolveVideoPath() {
        Path[] candidates = new Path[] {
            Path.of("src", "roundabout_auto.mp4"),
            Path.of("roundabout_auto.mp4"),
            Path.of("src", "online_traffic.mp4"),
            Path.of("online_traffic.mp4"),
            Path.of("src", "traffic_vedio.mp4"),
            Path.of("src", "traffic_video.mp4"),
            Path.of("traffic_vedio.mp4"),
            Path.of("traffic_video.mp4")
        };

        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return candidate;
            }
        }

        throw new IllegalStateException("Traffic video file not found.");
    }
}
