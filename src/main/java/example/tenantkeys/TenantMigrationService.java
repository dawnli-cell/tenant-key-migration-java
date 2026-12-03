package example.tenantkeys;

import java.io.IOException;
import java.util.UUID;

public final class TenantMigrationService {
    private final InfraiAccountClient client;

    public TenantMigrationService(InfraiAccountClient client) { this.client = client; }

    public MigrationResult migrate(String email) throws IOException, InterruptedException {
        String userId = "";
        String activeKeyId = "";
        String temporaryKeyId = "";
        String replacementKeyId = "";
        boolean temporaryKeyRevoked = false;
        boolean replacementKeyRevoked = false;
        try {
            userId = userId(client.createUser(email, UUID.randomUUID().toString()));
            String scopes = "[\"player.assets\",\"live.events\",\"moderation.queues\"]";
            activeKeyId = keyId(client.createKey(email, "game-tenant-active", scopes, UUID.randomUUID().toString()));
            client.setBudget("500", "monthly", UUID.randomUUID().toString());
            String temporary = client.createKey(email, "migration-rotation-check", scopes, UUID.randomUUID().toString());
            temporaryKeyId = keyId(temporary);
            if (temporaryKeyId.isEmpty()) throw new IllegalStateException("temporary key response did not include data.id");
            replacementKeyId = rotatedKeyId(client.rotateKey(temporaryKeyId, 2, UUID.randomUUID().toString()));
            if (replacementKeyId.isEmpty()) throw new IllegalStateException("rotation response did not include replacement data.id");
            client.revokeKey(replacementKeyId);
            replacementKeyRevoked = true;
            client.revokeKey(temporaryKeyId);
            temporaryKeyRevoked = true;
            return new MigrationResult(userId, activeKeyId);
        } finally {
            if (!temporaryKeyId.isEmpty() && !temporaryKeyRevoked) client.revokeKey(temporaryKeyId);
            if (!replacementKeyId.isEmpty() && !replacementKeyRevoked) client.revokeKey(replacementKeyId);
            if (!userId.isEmpty()) client.deleteUser(userId);
        }
    }

    static String field(String json, String name) {
        String marker = "\"" + name + "\":\"";
        int start = json.indexOf(marker);
        if (start < 0) return "";
        int valueStart = start + marker.length();
        int end = json.indexOf('"', valueStart);
        return end < 0 ? "" : json.substring(valueStart, end);
    }

    private static String keyId(String json) {
        String id = field(json, "id");
        return id.isEmpty() ? field(json, "key_id") : id;
    }

    static String rotatedKeyId(String json) {
        String id = field(json, "new_key_id");
        if (id.isEmpty()) id = field(json, "replacement_key_id");
        return id.isEmpty() ? keyId(json) : id;
    }

    private static String userId(String json) {
        String id = field(json, "id");
        return id.isEmpty() ? field(json, "user_id") : id;
    }

    public record MigrationResult(String userId, String activeKeyId) {}
}
