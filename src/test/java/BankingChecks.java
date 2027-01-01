import java.math.BigDecimal;

/** Self-contained tests, run with java -cp target/classes:target/test-classes BankingChecks. */
public class BankingChecks {
    private static int count;
    private static void check(boolean result, String description) {
        if (!result) throw new AssertionError(description);
        count++;
    }
    private static void invalid(String value) {
        try { Money.parse(value, false); throw new AssertionError("Accepted " + value); }
        catch (IllegalArgumentException expected) { count++; }
    }
    public static void main(String[] args) {
        String hash = CredentialHasher.hash("example-password");
        check(!hash.equals("example-password"), "No plaintext storage");
        check(CredentialHasher.verify("example-password", hash), "Correct password");
        check(!CredentialHasher.verify("different", hash), "Wrong password rejected");
        check(!hash.equals(CredentialHasher.hash("example-password")), "Unique salt");
        check(!CredentialHasher.verify("anything", "pbkdf2-sha256$invalid"), "Malformed hash rejected");
        check(CredentialHasher.isLegacy("old-demo-pin") && CredentialHasher.verify("old-demo-pin", "old-demo-pin"), "Legacy migration match");
        check(Money.parse("0.10", false).add(Money.parse("0.20", false)).equals(new BigDecimal("0.30")), "Exact decimal arithmetic");
        check(Money.parse("0", true).equals(new BigDecimal("0.00")), "Zero opening balance");
        for (String input : new String[]{"0", "-1", "NaN", "Infinity", "1.001", "1e4", "hi", "10000000000000000"}) invalid(input);
        System.out.println(count + " banking checks passed.");
    }
}
