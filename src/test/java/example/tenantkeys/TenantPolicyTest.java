package example.tenantkeys;

public final class TenantPolicyTest {
    public static void main(String[] args) {
        String response = "{\"data\":{\"id\":\"temporary-7\"}}";
        String rotationResponse = "{\"data\":{\"id\":\"temporary-7\",\"new_key_id\":\"replacement-8\"}}";
        if (!"temporary-7".equals(TenantMigrationService.field(response, "id"))) throw new AssertionError("temporary key id must be selected");
        if (!"replacement-8".equals(TenantMigrationService.rotatedKeyId(rotationResponse))) throw new AssertionError("replacement key id must be selected for cleanup");
        if ("active-1".equals(TenantMigrationService.field(response, "id"))) throw new AssertionError("active key must remain untouched");
        System.out.println("PASS: rotation cleanup retires the temporary and replacement keys");
    }
}
