import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class WebServer {
    private SignalController signalController;
    private VideoProcessor videoProcessor;

    public WebServer(SignalController sc, VideoProcessor vp) {
        this.signalController = sc;
        this.videoProcessor = vp;
    }

    public void start() throws Exception {
        ServerBinding binding = createServer();
        int port = binding.port;
        HttpServer server = binding.server;

        server.createContext("/", (exchange) -> {
            byte[] response = readIndexHtml();
            exchange.getResponseHeaders().add("Content-Type", "text/html; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
        });

        server.createContext("/signal", (exchange) -> {
            String response = signalController.getSignalStateJSON();
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes(StandardCharsets.UTF_8));
            }
        });

        server.createContext("/status", (exchange) -> {
            String response = "{"
                + "\"signal\":" + signalController.getSignalStateJSON() + ","
                + "\"videoPath\":\"" + escapeJson(videoProcessor.getCurrentVideoPath()) + "\","
                + "\"videoStatus\":\"" + escapeJson(videoProcessor.getStatusMessage()) + "\""
                + "}";
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=UTF-8");
            exchange.sendResponseHeaders(200, response.length());
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response.getBytes(StandardCharsets.UTF_8));
            }
        });

        server.createContext("/video", (exchange) -> {
            byte[] frameBytes = VideoProcessor.getCurrentFrameBytes();
            exchange.getResponseHeaders().add("Content-Type", "image/jpeg");
            exchange.sendResponseHeaders(200, frameBytes.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(frameBytes);
            }
        });

        server.start();
        System.out.println("Web server running at http://localhost:" + port);
    }

    private byte[] readIndexHtml() throws IOException {
        Path[] candidates = new Path[] {
            Path.of("src", "index.html"),
            Path.of("index.html")
        };

        for (Path candidate : candidates) {
            if (Files.exists(candidate)) {
                return Files.readAllBytes(candidate);
            }
        }

        return "<h1>index.html not found</h1>".getBytes(StandardCharsets.UTF_8);
    }

    private ServerBinding createServer() throws IOException {
        int[] candidates = new int[] {8080, 0};

        for (int port : candidates) {
            try {
                HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
                return new ServerBinding(server, server.getAddress().getPort());
            } catch (BindException ignored) {
                // Try the next port when one is already in use.
            }
        }

        throw new IOException("No available port found for the web server.");
    }

    private String escapeJson(String value) {
        return value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"");
    }

    private static class ServerBinding {
        private final HttpServer server;
        private final int port;

        private ServerBinding(HttpServer server, int port) {
            this.server = server;
            this.port = port;
        }
    }
}
