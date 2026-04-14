import com.sun.net.httpserver.HttpServer;
import server.ApiHandler;
import server.StaticFileHandler;

import java.io.File;
import java.net.InetSocketAddress;

/**
 * Smart Resume Screening System — Entry Point.
 * 
 * Starts a lightweight HTTP server on port 8080 and registers
 * the API endpoints for health checking and resume screening.
 * Also serves the frontend static files at the root URL.
 */
public class Main {

    private static final int PORT = 8080;

    public static void main(String[] args) throws Exception {
        System.out.println("═══════════════════════════════════════════════════════");
        System.out.println("  Smart Resume Screening System v1.0");
        System.out.println("  DAA Mini Project — Algorithm Engine");
        System.out.println("═══════════════════════════════════════════════════════");
        System.out.println();

        // Resolve the frontend directory path
        // Look for 'frontend' folder relative to the working directory
        String frontendPath = resolveFrontendPath();
        System.out.println("  Frontend path: " + frontendPath);

        // Create HTTP server
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        // Register API endpoints (these take priority over the static handler)
        server.createContext("/api/health", ApiHandler.healthHandler());
        server.createContext("/api/screen", ApiHandler.screenHandler());

        // Serve frontend static files at root
        server.createContext("/", new StaticFileHandler(frontendPath));

        // Use default executor (single-threaded)
        server.setExecutor(null);

        // Start the server
        server.start();

        System.out.println();
        System.out.println("  ✓ Server started successfully!");
        System.out.println("  ✓ Dashboard:    http://localhost:" + PORT);
        System.out.println("  ✓ Health check: http://localhost:" + PORT + "/api/health");
        System.out.println("  ✓ Screen API:   http://localhost:" + PORT + "/api/screen");
        System.out.println();
        System.out.println("  Open http://localhost:" + PORT + " in your browser.");
        System.out.println("  Press Ctrl+C to stop the server.");
        System.out.println("═══════════════════════════════════════════════════════");
    }

    /**
     * Resolves the frontend directory path by checking common locations.
     */
    private static String resolveFrontendPath() {
        // Try relative to current working directory
        String[] candidates = {
            "frontend",
            "../frontend",
            "src/../frontend",
        };

        for (String candidate : candidates) {
            File dir = new File(candidate);
            if (dir.exists() && dir.isDirectory()) {
                try {
                    return dir.getCanonicalPath();
                } catch (Exception e) {
                    return dir.getAbsolutePath();
                }
            }
        }

        // Default fallback
        return new File("frontend").getAbsolutePath();
    }
}
