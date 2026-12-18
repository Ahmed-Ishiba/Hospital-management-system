/*
this file is for session creation and logging in, the current user holds the user that is currently
logged in, use voltaile to ensure that it is present during multiple threads

*/

package careflow.security;

public class Session {

    private volatile User currentUser;

    private final AuthorizationService authorizationService;

    public Session(AuthorizationService authorizationService) {
        if (authorizationService == null) {
            throw new IllegalArgumentException(
                    "AuthorizationService cannot be null"
            );
        }

        this.authorizationService = authorizationService;
    }

    public void login(User user) {

        if (user == null) {
            throw new IllegalArgumentException("User cannot be null");
        }

        if (!user.isActive()) {
            throw new IllegalArgumentException(
                    "Inactive users cannot start a session"
            );
        }

        currentUser = user;
    }
    public void logout() {currentUser = null;}
    public User getCurrentUser() {return currentUser;}
    public boolean isLoggedIn() {return currentUser != null;}

    public void require(Permission permission) {

        User user = currentUser;

        if (user == null) {
            throw new SecurityException(
                    "Access denied: No user is currently logged in."
            );
        }

        if (!authorizationService.hasPermission(user, permission)) {

            throw new SecurityException(
                    "Access denied: Your role (" + user.getRole()
                    + ") does not have permission to perform this operation."
            );
        }
    }
}