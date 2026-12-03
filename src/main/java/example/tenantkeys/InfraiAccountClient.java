package example.tenantkeys;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;

public final class InfraiAccountClient {
    private static final String base_url="https://api.infrai.cc/v1";
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final String key;

    public InfraiAccountClient(String key) { this.key = key; }

    public String createUser(String email, String idempotencyKey) throws IOException, InterruptedException {
        return call("POST", "/auth/user/create", "{\"email\":\"" + json(email) + "\",\"idempotency_key\":\"" + json(idempotencyKey) + "\"}");
    }

    public String createKey(String projectId, String name, String scopes, String idempotencyKey) throws IOException, InterruptedException {
        return call("POST", "/account/keys/create", "{\"project_id\":\"" + json(projectId) + "\",\"name\":\"" + json(name) + "\",\"scopes\":" + scopes + ",\"idempotency_key\":\"" + json(idempotencyKey) + "\"}");
    }

    public String setBudget(String hardCap, String period, String idempotencyKey) throws IOException, InterruptedException {
        return call("PUT", "/account/budget/set", "{\"hard_cap_usd\":" + hardCap + ",\"period\":\"" + json(period) + "\",\"idempotency_key\":\"" + json(idempotencyKey) + "\"}");
    }

    public String rotateKey(String id, int graceHours, String idempotencyKey) throws IOException, InterruptedException {
        return call("POST", "/account/keys/rotate/" + encode(id), "{\"grace_hours\":" + graceHours + ",\"idempotency_key\":\"" + json(idempotencyKey) + "\"}");
    }

    public String revokeKey(String id) throws IOException, InterruptedException {
        return call("DELETE", "/account/keys/revoke/" + encode(id), "");
    }

    public String deleteUser(String id) throws IOException, InterruptedException {
        return call("DELETE", "/auth/user/delete/" + encode(id), "");
    }

    private String call(String method, String path, String body) throws IOException, InterruptedException {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(base_url + path))
                .timeout(Duration.ofSeconds(30)).header("Authorization", "Bearer " + key)
                .header("Content-Type", "application/json");
        HttpRequest request = builder.method(method, HttpRequest.BodyPublishers.ofString(body)).build();
        int attempt = 0;
        while (true) {
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            String envelope = response.body();
            if (envelope.contains("\"ok\":false")) throw new IllegalStateException("Infrai rejected the request: " + envelope);
            if (response.statusCode() != 429 || attempt == 3) return envelope;
            long delay = retryAfter(response) > 0 ? retryAfter(response) : (long) Math.pow(2, attempt) * 250;
            Thread.sleep(delay);
            attempt++;
        }
    }

    private static long retryAfter(HttpResponse<String> response) {
        return response.headers().firstValue("Retry-After").map(v -> { try { return Long.parseLong(v) * 1000; } catch (NumberFormatException e) { return 0L; } }).orElse(0L);
    }
    private static String json(String value) { return value.replace("\\", "\\\\").replace("\"", "\\\""); }
    private static String encode(String value) { return value.replace("/", "%2F"); }
}
