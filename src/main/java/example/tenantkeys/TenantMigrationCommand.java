package example.tenantkeys;

public final class TenantMigrationCommand {
    public static void main(String[] args) throws Exception {
        String key = System.getenv("INFRAI_API_KEY");
        String email = System.getenv("INFRAI_TENANT_EMAIL");
        if (key == null || key.isBlank() || email == null || email.isBlank()) throw new IllegalArgumentException("INFRAI_API_KEY and INFRAI_TENANT_EMAIL are required");
        TenantMigrationService.MigrationResult result = new TenantMigrationService(new InfraiAccountClient(key)).migrate(email);
        System.out.println("Tenant user=" + result.userId() + " active key=" + result.activeKeyId());
        System.out.println("Store the active key using the account key issuance response; it cannot be retrieved later.");
    }
}
