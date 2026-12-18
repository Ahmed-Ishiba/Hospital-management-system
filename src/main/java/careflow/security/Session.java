/*
this file is for session creation and logging in, the current user holds the user that is currently
logged in, use voltaile to ensure that it is present during multiple threads

*/

package com.careflow.security;

public class Session {

    private volatile User currentUser;
    public void login(User user) {

        if (user == null) {
            throw new IllegalArgumentException(
                    "User cannot be null"
            );
        }

        if (!user.isActive()) {
            throw new IllegalArgumentException(
                    "Inactive users cannot start a session"
            );
        }

        currentUser = user;
    }

    public void logout() { currentUser = null;}


    public User getCurrentUser() {return currentUser;}

    public boolean isLoggedIn() {return currentUser != null;}

}