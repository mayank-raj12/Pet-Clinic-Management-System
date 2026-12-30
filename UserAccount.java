import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

/**
 * Represents a signed-up user account with its own isolated ClinicManager workspace
 * and a salted PBKDF2 password hash (Core Java only, no external dependencies).
 */
public class UserAccount {
    private static final int ITERATIONS = 65536;
    private static final int KEY_LENGTH = 256;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final String userId;
    private String displayName;
    private final byte[] salt;
    private final byte[] passwordHash;
    private final ClinicManager clinic;

    public UserAccount(String userId, String displayName, String rawPassword) throws InvalidInputException {
        String cleanId = validateUserId(userId);
        validatePassword(rawPassword);

        this.userId = cleanId;
        setDisplayName(displayName);
        this.salt = new byte[16];
        RANDOM.nextBytes(this.salt);
        this.passwordHash = hashPassword(rawPassword.toCharArray(), this.salt);
        this.clinic = new ClinicManager();
    }

    public static String validateUserId(String userId) throws InvalidInputException {
        if (userId == null || userId.trim().isEmpty()) {
            throw new InvalidInputException("User ID cannot be empty.");
        }
        String trimmed = userId.trim();
        if (!trimmed.matches("[A-Za-z0-9._-]{3,32}")) {
            throw new InvalidInputException("User ID must be 3-32 characters (letters, numbers, ., _, -).");
        }
        return trimmed;
    }

    public static void validatePassword(String rawPassword) throws InvalidInputException {
        if (rawPassword == null || rawPassword.length() < 4) {
            throw new InvalidInputException("Password must be at least 4 characters long.");
        }
        if (rawPassword.length() > 128) {
            throw new InvalidInputException("Password must be 128 characters or fewer.");
        }
    }

    public boolean verifyPassword(String candidate) {
        if (candidate == null || candidate.isEmpty()) {
            return false;
        }
        byte[] computed = hashPassword(candidate.toCharArray(), this.salt);
        return MessageDigest.isEqual(this.passwordHash, computed);
    }

    private static byte[] hashPassword(char[] password, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, KEY_LENGTH);
            SecretKeyFactory skf = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] encoded = skf.generateSecret(spec).getEncoded();
            spec.clearPassword();
            return encoded;
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Password hashing unavailable.", e);
        }
    }

    public String getUserId() { return userId; }
    public String getDisplayName() { return displayName; }
    public ClinicManager getClinic() { return clinic; }

    public void setDisplayName(String displayName) throws InvalidInputException {
        String cleanName = (displayName == null || displayName.trim().isEmpty()) ? this.userId : displayName.trim();
        if (cleanName.length() > 50) {
            throw new InvalidInputException("Display name must be 50 characters or fewer.");
        }
        this.displayName = cleanName;
    }
}
