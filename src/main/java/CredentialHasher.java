import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Versioned, salted password/PIN storage for this educational application. */
final class CredentialHasher {
    private static final String PREFIX = "pbkdf2-sha256";
    private static final int ITERATIONS = 600_000;
    private static final SecureRandom RANDOM = new SecureRandom();

    private CredentialHasher() {}

    static String hash(String value) {
        if (value == null || value.isEmpty()) throw new IllegalArgumentException("Credential is required");
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return PREFIX + "$" + ITERATIONS + "$" +
                Base64.getEncoder().encodeToString(salt) + "$" +
                Base64.getEncoder().encodeToString(derive(value, salt, ITERATIONS));
    }

    static boolean isLegacy(String stored) {
        return stored != null && !stored.startsWith(PREFIX + "$");
    }

    static boolean verify(String supplied, String stored) {
        if (supplied == null || stored == null || supplied.isEmpty()) return false;
        // Existing demo records are upgraded only after a successful match.
        if (isLegacy(stored)) {
            return MessageDigest.isEqual(supplied.getBytes(StandardCharsets.UTF_8),
                    stored.getBytes(StandardCharsets.UTF_8));
        }
        try {
            String[] fields = stored.split("\\$", -1);
            if (fields.length != 4 || !PREFIX.equals(fields[0])) return false;
            int iterations = Integer.parseInt(fields[1]);
            if (iterations < ITERATIONS || iterations > 2_000_000) return false;
            byte[] salt = Base64.getDecoder().decode(fields[2]);
            byte[] expected = Base64.getDecoder().decode(fields[3]);
            if (salt.length != 16 || expected.length != 32) return false;
            return MessageDigest.isEqual(expected, derive(supplied, salt, iterations));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] derive(String value, byte[] salt, int iterations) {
        PBEKeySpec spec = new PBEKeySpec(value.toCharArray(), salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Credential hashing unavailable", e);
        } finally {
            spec.clearPassword();
        }
    }
}
