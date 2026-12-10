package org.example;

import java.sql.*;
import java.time.LocalDateTime;

public class UserDao {
    private DataBase db;

    public UserDao(DataBase db) {
        this.db = db;
    }

    public User register(String username, String password) throws SQLException, UsernameTakenException {
        String sql = "INSERT INTO users (username, password) VALUES (?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                return findById(keys.getInt(1));
            }
            throw new SQLException("No generated ID returned");
        } catch (SQLIntegrityConstraintViolationException e) {
            throw new UsernameTakenException(username);
        }
    }

    public User findByUsername(String username) throws SQLException {
        String sql = "SELECT id, username, password, created_at FROM users WHERE username = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapUser(rs);
            return null;
        }
    }

    public User findById(int id) throws SQLException {
        String sql = "SELECT id, username, password, created_at FROM users WHERE id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapUser(rs);
            return null;
        }
    }

    public User checkLogin(String username, String password) throws SQLException {
        String sql = "SELECT id, username, password, created_at FROM users WHERE username = ? AND password = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapUser(rs);
            return null;
        }
    }

    private User mapUser(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        LocalDateTime createdAt;
        if (ts != null) createdAt = ts.toLocalDateTime();
        else createdAt = null;
        return new User(rs.getInt("id"), rs.getString("username"), rs.getString("password"), createdAt);
    }
}