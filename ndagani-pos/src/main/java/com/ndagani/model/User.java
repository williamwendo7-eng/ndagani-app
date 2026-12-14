package com.ndagani.model;

// A system user
public class User {
    private final int userId;
    private final String username;
    private final String passwordHash;
    private final Role role;

    public User(int userId, String username, String passwordHash, Role role) {
        this.userId = userId;
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }

    @Override
    public String toString() { return username + " (" + role + ")"; }
}
