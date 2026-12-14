package com.ndagani.dao.jdbc;

import com.ndagani.dao.DaoException;
import com.ndagani.dao.UserDao;
import com.ndagani.model.Role;
import com.ndagani.model.User;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** JDBC implementation of {@link UserDao}. Every query uses a PreparedStatement. */
public class JdbcUserDao implements UserDao {
    private static final String SELECT =
            "SELECT user_id, username, password_hash, role FROM users";

    private final Database db;

    public JdbcUserDao(Database db) {
        this.db = db;
    }

    @Override
    public Optional<User> findByUsername(String username) {
        String sql = SELECT + " WHERE username = ?";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not look up the user: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<User> findById(int userId) {
        String sql = SELECT + " WHERE user_id = ?";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DaoException("Could not load the user: " + e.getMessage(), e);
        }
    }

    @Override
    public List<User> findAll() {
        String sql = SELECT + " ORDER BY username";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            List<User> users = new ArrayList<>();
            while (rs.next()) {
                users.add(map(rs));
            }
            return users;
        } catch (SQLException e) {
            throw new DaoException("Could not load the users: " + e.getMessage(), e);
        }
    }

    @Override
    public int insert(User user) {
        String sql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?)";
        try (Connection con = db.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, user.getUsername());
            ps.setString(2, user.getPasswordHash());
            ps.setString(3, user.getRole().name());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                keys.next();
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DaoException("Could not save the user: " + e.getMessage(), e);
        }
    }

    private static User map(ResultSet rs) throws SQLException {
        return new User(rs.getInt("user_id"), rs.getString("username"),
                rs.getString("password_hash"), Role.valueOf(rs.getString("role")));
    }
}
