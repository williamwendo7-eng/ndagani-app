package com.ndagani.security;

import com.ndagani.model.User;

/** Remembers who is logged in for the lifetime of the JavaFX client. */
public final class Session {
    private static User currentUser;

    private Session() { }

    public static User getCurrentUser() { return currentUser; }
    public static void setCurrentUser(User user) { currentUser = user; }
    public static void clear() { currentUser = null; }
}
