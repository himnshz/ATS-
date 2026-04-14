package server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import engine.ScreeningEngine;
import model.Resume;
import model.ScreeningResult;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;

/**
 * HTTP API Handler for the Smart Resume Screening System.
 * 
 * Routes:
 *   GET  /api/health  → { "status": "online", "engine": "Smart Resume Screener" }
 *   POST /api/screen  → Accepts JD + resumes JSON, returns ranked results
 */
public class ApiHandler {

    /**
     * Creates the health check handler.
     */
    public static HttpHandler healthHandler() {
        return exchange -> {
            try {
                addCorsHeaders(exchange);

                if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(204, -1);
                    return;
                }

                String response = SimpleJsonParser.object()
                        .put("status", "online")
                        .put("engine", "Smart Resume Screener v1.0")
                        .put("algorithms", Arrays.asList("KMP", "Trie", "TF-IDF", "Min-Heap"))
                        .put("timestamp", System.currentTimeMillis())
                        .toJson();

                sendResponse(exchange, 200, response);
            } catch (Exception e) {
                sendError(exchange, 500, "Internal server error: " + e.getMessage());
            }
        };
    }

    /**
     * Creates the screening handler.
     * 
     * Expected JSON input:
     * {
     *   "jobDescription": "...",
     *   "topK": 5,
     *   "resumes": [
     *     { "name": "Alice", "text": "..." },
     *     { "name": "Bob", "text": "..." }
     *   ]
     * }
     */
    public static HttpHandler screenHandler() {
        return exchange -> {
            try {
                addCorsHeaders(exchange);

                if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(204, -1);
                    return;
                }

                if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    sendError(exchange, 405, "Method not allowed. Use POST.");
                    return;
                }

                // Read request body
                String body = readRequestBody(exchange);
                if (body == null || body.isEmpty()) {
                    sendError(exchange, 400, "Request body is empty.");
                    return;
                }

                // Parse JSON
                SimpleJsonParser parser = new SimpleJsonParser();
                @SuppressWarnings("unchecked")
                Map<String, Object> request = (Map<String, Object>) parser.parse(body);

                String jobDescription = (String) request.get("jobDescription");
                if (jobDescription == null || jobDescription.trim().isEmpty()) {
                    sendError(exchange, 400, "Missing or empty 'jobDescription'.");
                    return;
                }

                @SuppressWarnings("unchecked")
                List<Object> resumeList = (List<Object>) request.get("resumes");
                if (resumeList == null || resumeList.isEmpty()) {
                    sendError(exchange, 400, "Missing or empty 'resumes' array.");
                    return;
                }

                int topK = 0;
                Object topKObj = request.get("topK");
                if (topKObj instanceof Number) {
                    topK = ((Number) topKObj).intValue();
                }

                // Build Resume objects
                List<Resume> resumes = new ArrayList<>();
                for (Object obj : resumeList) {
                    @SuppressWarnings("unchecked")
                    Map<String, Object> resumeMap = (Map<String, Object>) obj;
                    String name = (String) resumeMap.get("name");
                    String text = (String) resumeMap.get("text");
                    if (name != null && text != null) {
                        resumes.add(new Resume(name.trim(), text.trim()));
                    }
                }

                if (resumes.isEmpty()) {
                    sendError(exchange, 400, "No valid resumes provided.");
                    return;
                }

                // Run screening engine
                ScreeningEngine engine = new ScreeningEngine();
                List<ScreeningResult> results = engine.screen(jobDescription, resumes, topK);
                List<String> traceLogs = engine.getTraceLogs();

                // Build response
                List<Object> resultList = new ArrayList<>();
                for (ScreeningResult result : results) {
                    Map<String, Object> resultMap = new LinkedHashMap<>();
                    resultMap.put("rank", result.getRank());
                    resultMap.put("candidateName", result.getCandidateName());
                    resultMap.put("overallScore", Math.round(result.getOverallScore() * 1000000.0) / 1000000.0);
                    resultMap.put("kmpMatches", result.getKmpMatches());

                    // Round TF-IDF scores for readability
                    Map<String, Object> roundedTfidf = new LinkedHashMap<>();
                    for (Map.Entry<String, Double> entry : result.getTfidfScores().entrySet()) {
                        roundedTfidf.put(entry.getKey(), Math.round(entry.getValue() * 1000000.0) / 1000000.0);
                    }
                    resultMap.put("tfidfScores", roundedTfidf);

                    resultList.add(resultMap);
                }

                String response = SimpleJsonParser.object()
                        .put("success", true)
                        .put("candidatesProcessed", resumes.size())
                        .put("resultsReturned", results.size())
                        .put("results", resultList)
                        .put("traceLogs", traceLogs)
                        .toJson();

                System.out.println("[API] Screening complete: " + resumes.size() 
                        + " candidates processed, " + results.size() + " returned.");

                sendResponse(exchange, 200, response);

            } catch (Exception e) {
                e.printStackTrace();
                sendError(exchange, 500, "Screening failed: " + e.getMessage());
            }
        };
    }

    /**
     * Creates a root handler that returns a welcome message.
     */
    public static HttpHandler rootHandler() {
        return exchange -> {
            try {
                addCorsHeaders(exchange);

                if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
                    exchange.sendResponseHeaders(204, -1);
                    return;
                }

                String response = SimpleJsonParser.object()
                        .put("message", "Smart Resume Screening System API")
                        .put("version", "1.0")
                        .put("endpoints", Arrays.asList(
                            "GET /api/health - Health check",
                            "POST /api/screen - Screen resumes"
                        ))
                        .toJson();

                sendResponse(exchange, 200, response);
            } catch (Exception e) {
                sendError(exchange, 500, "Internal server error: " + e.getMessage());
            }
        };
    }

    // ──────── Helper Methods ────────

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        try (InputStream is = exchange.getRequestBody();
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            return reader.lines().collect(Collectors.joining("\n"));
        }
    }

    private static void sendResponse(HttpExchange exchange, int statusCode, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendError(HttpExchange exchange, int statusCode, String message) throws IOException {
        String response = SimpleJsonParser.object()
                .put("success", false)
                .put("error", message)
                .toJson();
        sendResponse(exchange, statusCode, response);
    }
}
