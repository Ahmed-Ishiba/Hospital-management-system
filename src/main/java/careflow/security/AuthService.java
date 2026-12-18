/* 
authenticate the user logins, handles the authentication in general
 */

package com.careflow.security;

import careflow.core.validation.OperationResult;
import careflow.core.validation.ResultCode;
import careflow.persistence.Repository;

import java.util.Optional;

public class AuthService {

    private final Repository<User, String> userRepository;
    private final PasswordHasher passwordHasher;
    private final Session session;

    public AuthService(
            Repository<User, String> userRepository,
            PasswordHasher passwordHasher,
            Session session) {

        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.session = session;
    }

    /**
     * Authenticates a user using their username and password.
     */
    public OperationResult<User> login(
            String username,
            char[] password) {

        if (username == null || username.isBlank()
                || password == null || password.length == 0) {

            return OperationResult.failure(
                    ResultCode.VALIDATION_ERROR,
                    "Please enter your username and password"
            );
        }

        // Find the user using their username.
        Optional<User> userResult = userRepository.findBy(
                user -> user.getUsername().equalsIgnoreCase(username)
        );

        // Do not reveal whether the username exists.
        if (userResult.isEmpty()) {

            return OperationResult.failure(
                    ResultCode.UNAUTHORIZED,
                    "Invalid username or password"
            );
        }

        User user = userResult.get();

        // Reject deactivated accounts.
        if (!user.isActive()) {

            return OperationResult.failure(
                    ResultCode.UNAUTHORIZED,
                    "Your account has been deactivated"
            );
        }

        // Verify the entered password against the stored hash.
        boolean passwordMatches = passwordHasher.verifyPassword(
                password,
                user.getPasswordSalt(),
                user.getPasswordHash()
        );

        if (!passwordMatches) {

            return OperationResult.failure(
                    ResultCode.UNAUTHORIZED,
                    "Invalid username or password"
            );
        }

        // Authentication succeeded: create the session.
        session.login(user);

        return OperationResult.success(
                user,
                "Login successful"
        );
    }
    public void logout() {session.logout();}
    public Session getSession() {return session;}

}