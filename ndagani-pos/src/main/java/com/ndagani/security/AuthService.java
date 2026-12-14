package com.ndagani.security;

import com.ndagani.dao.UserDao;
import com.ndagani.model.User;
import java.util.Optional;

/** Checks login credentials against the users table. */
public class AuthService {
    // A real hash used to waste the same time when the username does not exist,
    // so an attacker cannot tell "unknown user" from "wrong password" by timing.
    private static final String DUMMY_HASH = PasswordHasher.hash("dummy-password");

    private final UserDao userDao;

    public AuthService(UserDao userDao) {
        this.userDao = userDao;
    }

    /**
     * @param username the typed username
     * @param password the typed password (plain text, never stored or logged)
     * @return the user if the credentials are correct, otherwise empty
     */
    public Optional<User> login(String username, String password) {
        Optional<User> found = userDao.findByUsername(username);
        if (found.isEmpty()) {
            PasswordHasher.verify(password, DUMMY_HASH);
            return Optional.empty();
        }
        User user = found.get();
        return PasswordHasher.verify(password, user.getPasswordHash())
                ? Optional.of(user) : Optional.empty();
    }
}
