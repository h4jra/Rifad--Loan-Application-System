package rifad.model;

import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public abstract class User {
    private String userId;
    private String fullName;
    private String email;
    private String password;          // stored as a hash, never plain text
    private int failedLoginAttempts;
    private LocalDateTime lockedUntil;

    public User(String userId, String fullName, String email, String plainPassword) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.password = hash(plainPassword);
        this.failedLoginAttempts = 0;
        this.lockedUntil = null;
    }

    /** Re-creates a stored user: the password is already a hash, so it is kept as it is. */
    protected User(String userId, String fullName, String email, String passwordHash, boolean alreadyHashed) {
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
        this.password = alreadyHashed ? passwordHash : hash(passwordHash);
    }

    /** The data to store, as column-name -> value. Subclasses add their own fields (polymorphism). */
    public Map<String, Object> toRecord() {
        Map<String, Object> record = new LinkedHashMap<String, Object>();
        record.put("user_id", userId);
        record.put("role", getRole());
        record.put("full_name", fullName);
        record.put("email", email);
        record.put("password_hash", password);
        return record;
    }

    public boolean passwordMatches(String plainPassword) {
        return password.equals(hash(plainPassword));
    }

    public void recordFailedAttempt() {
        failedLoginAttempts++;
        if (failedLoginAttempts >= 3) {              // third wrong attempt in a row (UC2)
            lockedUntil = LocalDateTime.now().plusMinutes(5);
            failedLoginAttempts = 0;
        }
    }

    public void resetFailedAttempts() {              // called after a successful login
        failedLoginAttempts = 0;
    }

    public boolean isLocked() {
        return lockedUntil != null && LocalDateTime.now().isBefore(lockedUntil);
    }

    public abstract String getRole();

    private static String hash(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest(text.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (Exception e) {
            return text;
        }
    }

    public String getUserId()   { return userId; }
    public String getFullName() { return fullName; }
    public String getEmail()    { return email; }
    protected void setEmail(String email) { this.email = email; }
}
