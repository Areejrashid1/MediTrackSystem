package meditrack.models;

import java.io.Serializable;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/**
 * Abstract base class providing authentication for all system users.
 * Passwords are never stored in plain text; they are hashed using SHA-256.
 *
 * UML inheritance hierarchy:
 *   User (abstract)
 *     └── Staff (abstract)
 *           ├── Doctor
 *           ├── Nurse
 *           └── DepartmentHead
 */
public abstract class User implements Serializable {

    private static final long serialVersionUID = 1L;

    // ── Fields ────────────────────────────────────────────────────────────────

    /** Unique login username. Corresponds to username in the UML class diagram. */
    private String username;

    /**
     * SHA-256 hash of the user's password. Never stored as plain text.
     * Corresponds to passwordHash in the UML class diagram.
     * Protected so subclasses can read it; set only via setPasswordHash().
     */
    protected String passwordHash;

    // ── Constructors ──────────────────────────────────────────────────────────

    /** No-arg constructor for deserialisation. */
    protected User() {}

    /** Constructor that immediately hashes the supplied plain-text password. */
    protected User(String username, String password) {
        this.username     = username;
        this.passwordHash = hashPassword(password);
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getUsername()               { return username; }
    public void   setUsername(String username){ this.username = username; }

    public String getPasswordHash()           { return passwordHash; }

    // ── Authentication ────────────────────────────────────────────────────────

    /**
     * Authenticates the user against stored credentials.
     * The password is hashed before comparison — plain text never persists.
     * Corresponds to login() in the UML class diagram.
     *
     * @param username Supplied username.
     * @param password Supplied plain-text password.
     * @return true if credentials match; false otherwise.
     */
    public boolean login(String username, String password) {
        return this.username.equals(username)
                && this.passwordHash.equals(hashPassword(password));
    }

    /**
     * Ends the current session for this user.
     * Session state is cleared externally by MediTrackSystem.
     * Corresponds to logout() in the UML class diagram.
     */
    public void logout() {
        // Session lifetime managed externally by MediTrackSystem.
    }

    /** Restores a pre-hashed password from storage without re-hashing. */
    public void setPasswordHash(String hash) {
        this.passwordHash = hash;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /**
     * Computes the SHA-256 hash of a plain-text password.
     * Returns a lowercase hexadecimal string (64 characters).
     * Static so it can be called before an instance exists (e.g. during login lookup).
     */
    public static String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] bytes = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes)
                sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not available.", e);
        }
    }
}