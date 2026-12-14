package com.ndagani.dao;

import com.ndagani.model.User;
import java.util.List;
import java.util.Optional;

/** Data access for the users table. */
public interface UserDao {

    /**
     * Finds a user by login name.
     * @param username the exact username
     * @return the user, or empty if no such username exists
     * @throws DaoException on a database error
     */
    Optional<User> findByUsername(String username);

    /**
     * Finds a user by primary key.
     * @param userId the user id
     * @return the user, or empty if not found
     * @throws DaoException on a database error
     */
    Optional<User> findById(int userId);

    /**
     * @return all users ordered by username
     * @throws DaoException on a database error
     */
    List<User> findAll();

    /**
     * Inserts a new user. The password must already be hashed.
     * @param user the user to insert (its id is ignored)
     * @return the generated user_id
     * @throws DaoException on a database error (e.g. duplicate username)
     */
    int insert(User user);
}
