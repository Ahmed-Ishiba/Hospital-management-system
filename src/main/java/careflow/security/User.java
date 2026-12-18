/*
 * User.java - staff account: id, username, display name, role, password salt/hash and
 * an active flag. Deactivated accounts cannot sign in; hashes are produced by PasswordHasher.
 */
package careflow.security;

public class User {

    private final String id;
    private final String username;
    private final String fullName;
    private final Role role;

    private final String passwordSalt;
    private final String passwordHash;

    private boolean active;

    public User(
            String id,
            String username,
            String fullName,
            Role role,
            String passwordSalt,
            String passwordHash,
            boolean active) {

        if (id == null || id.isBlank()
                || username == null || username.isBlank()
                || fullName == null || fullName.isBlank()
                || role == null
                || passwordSalt == null
                || passwordHash == null) {
            throw new IllegalArgumentException("Invalid user data");
        }

        this.id = id;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
        this.passwordSalt = passwordSalt;
        this.passwordHash = passwordHash;
        this.active = active;
    }

    //getters
    public String getId() { return id; }
    public String getUsername() { return username; }
    public String getFullName() { return fullName; }
    public Role getRole() { return role; }
    public String getPasswordSalt() { return passwordSalt; }
    public String getPasswordHash() { return passwordHash; }
    public boolean isActive() { return active; }

    //setters
    public void setActive(boolean active) {
        this.active = active;
    }
}