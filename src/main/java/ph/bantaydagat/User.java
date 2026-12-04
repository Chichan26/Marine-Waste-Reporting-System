package ph.bantaydagat;

import java.io.Serializable;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.List;
import java.util.UUID;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

// Base class for user accounts with salted PBKDF2 password hashing
public abstract class User implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final String REPORT = "report";
    public static final String MY_REPORTS = "my_reports";
    public static final String MANAGE = "manage";
    private final String id = UUID.randomUUID().toString();
    private final String username;

    private final byte[] salt = new byte[16];
    private final byte[] passwordHash;

    protected User(String username, String password) {
        this.username = username;
        new SecureRandom().nextBytes(salt);
        passwordHash = hash(password);
    }

    // Hashes a password with this user's unique salt
    private byte[] hash(String password) {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 120_000, 256);
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Java password hashing is unavailable.", e);
        } finally {
            spec.clearPassword();
        }
    }

    // Compares the given password against the stored hash in constant time
    public final boolean matchesPassword(String password) {
        return password != null && MessageDigest.isEqual(passwordHash, hash(password));
    }

    public final String getId() { return id; }
    public final String getUsername() { return username; }
    public abstract List<String> getPermissions();
}
