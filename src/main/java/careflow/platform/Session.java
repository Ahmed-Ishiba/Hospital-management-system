package careflow.platform;

// Holds the identity and permissions of the current application session.
//different from the securoty one which continues to manage the user
import careflow.core.exception.NotAuthorizedException;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Set;

public class Session {

    private final String userId;
    private final String username;
    private final String role;
    private final Set<String> permissions;

    public Session(
            String userId,
            String username,
            String role,
            Set<String> permissions) {

        if (userId == null || userId.isBlank()
                || username == null || username.isBlank()
                || role == null || role.isBlank()
                || permissions == null) {
            throw new IllegalArgumentException("Invalid session data");
        }

        this.userId = userId;
        this.username = username;
        this.role = role;
        this.permissions = Collections.unmodifiableSet(
                new LinkedHashSet<>(permissions)
        );
    }

    public String getUserId() {
        return userId;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public Set<String> getPermissions() {
        return permissions;
    }

    public boolean has(String permission) {
        return permission != null && permissions.contains(permission);
    }

    public void require(String permission) {
        if (!has(permission)) {
            throw new NotAuthorizedException(
                    "User " + username
                    + " does not have permission: " + permission
            );
        }
    }
}