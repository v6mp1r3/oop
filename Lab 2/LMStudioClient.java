// AI-assisted: LM Studio integration
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

// Sends a list of messages to the LM Studio local server (OpenAI-compatible API)
// and returns the answer text, the token counts and how long the request took.
//
// On any problem (server not running, bad HTTP status, answer cannot be read)
// it throws LMStudioException. It does not log; the Agent decides what to log.
public class LMStudioClient {

    public static final String DEFAULT_URL = "http://localhost:1234";

    private final String baseUrl;
    private final String model;
    private final HttpClient http;

    public LMStudioClient(String baseUrl, String model) {
        this.baseUrl = baseUrl;
        this.model = model;
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    public String getModel() {
        return model;
    }

    // Asks the server which models are available (GET /v1/models) and returns the first id,
    // or null if the server is not running or the answer cannot be read.
    @SuppressWarnings("unchecked")
    public static String detectModel(String baseUrl) {
        try {
            HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/v1/models"))
                    .timeout(Duration.ofSeconds(5))
                    .GET()
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                return null;
            }
            Map<String, Object> root = (Map<String, Object>) Json.parse(response.body());
            List<Object> data = (List<Object>) root.get("data");
            if (data == null || data.isEmpty()) {
                return null;
            }
            return (String) ((Map<String, Object>) data.get(0)).get("id");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    public LMResponse send(List<Message> messages) throws LMStudioException {
        String body = buildRequestBody(messages);

        URI uri;
        try {
            uri = URI.create(baseUrl + "/v1/chat/completions");
        } catch (IllegalArgumentException e) {
            throw new LMStudioException("The server address \"" + baseUrl + "\" is not a valid URL", e);
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(uri)
                .timeout(Duration.ofMinutes(3))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        long start = System.nanoTime();
        HttpResponse<String> response;
        try {
            response = http.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (IOException e) {
            throw new LMStudioException("LM Studio is not reachable at " + baseUrl
                    + " (is the server started?): " + e.getClass().getSimpleName(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LMStudioException("Request was interrupted", e);
        }
        double seconds = (System.nanoTime() - start) / 1_000_000_000.0;

        if (response.statusCode() != 200) {
            throw new LMStudioException("LM Studio answered with HTTP " + response.statusCode()
                    + ": " + shorten(response.body()));
        }
        return readResponse(response.body(), seconds);
    }

    // {"model": "...", "messages": [{"role": "...", "content": "..."}, ...]}
    private String buildRequestBody(List<Message> messages) {
        StringBuilder json = new StringBuilder();
        json.append("{\"model\":").append(Json.quote(model));
        json.append(",\"temperature\":0.7");
        json.append(",\"messages\":[");
        for (int i = 0; i < messages.size(); i++) {
            Message m = messages.get(i);
            if (i > 0) json.append(',');
            json.append("{\"role\":").append(Json.quote(m.getRole()))
                .append(",\"content\":").append(Json.quote(m.getContent())).append('}');
        }
        json.append("]}");
        return json.toString();
    }

    // Reads choices[0].message.content and usage.prompt_tokens / usage.completion_tokens.
    @SuppressWarnings("unchecked")
    private LMResponse readResponse(String body, double seconds) throws LMStudioException {
        try {
            Map<String, Object> root = (Map<String, Object>) Json.parse(body);
            List<Object> choices = (List<Object>) root.get("choices");
            Map<String, Object> first = (Map<String, Object>) choices.get(0);
            Map<String, Object> message = (Map<String, Object>) first.get("message");
            String content = (String) message.get("content");
            if (content == null) {
                throw new LMStudioException("The answer has no text content");
            }

            int promptTokens = 0;
            int completionTokens = 0;
            Object usageObj = root.get("usage");
            if (usageObj instanceof Map) {
                Map<String, Object> usage = (Map<String, Object>) usageObj;
                promptTokens = toInt(usage.get("prompt_tokens"));
                completionTokens = toInt(usage.get("completion_tokens"));
            }
            return new LMResponse(content.trim(), promptTokens, completionTokens, seconds);
        } catch (LMStudioException e) {
            throw e;
        } catch (RuntimeException e) { // bad JSON, missing field, wrong type...
            throw new LMStudioException("The answer cannot be read: " + e.getMessage()
                    + " | body: " + shorten(body), e);
        }
    }

    private static int toInt(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private static String shorten(String s) {
        return s.length() > 200 ? s.substring(0, 200) + "..." : s;
    }
}
