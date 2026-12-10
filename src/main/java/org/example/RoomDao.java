package org.example;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class RoomDao {
    private DataBase db;

    public RoomDao(DataBase db) {
        this.db = db;
    }

    public Room findByName(String name) throws SQLException {
        String sql = "SELECT id, name, created_at FROM rooms WHERE name = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRoom(rs);
            return null;
        }
    }

    public Room create(String name) throws SQLException {
        String sql = "INSERT INTO rooms (name) VALUES (?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                Room created = findByName(name);
                if (created != null) return created;
                return new Room(keys.getInt(1), name, LocalDateTime.now());
            }
            throw new SQLException("No generated ID returned");
        }
    }

    public Room findOrCreate(String name) throws SQLException {
        Room existing = findByName(name);
        if (existing != null) {
            return existing;
        }
        try {
            return create(name);
        } catch (SQLIntegrityConstraintViolationException e) {
            Room raced = findByName(name);
            if (raced != null) {
                return raced;
            }
            throw e;
        }
    }

    public List<Room> findAll() throws SQLException {
        String sql = "SELECT id, name, created_at FROM rooms ORDER BY name ASC";
        List<Room> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRoom(rs));
            }
        }
        return list;
    }

    private Room mapRoom(ResultSet rs) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        LocalDateTime createdAt;
        if (ts != null) createdAt = ts.toLocalDateTime();
        else createdAt = null;
        return new Room(rs.getInt("id"), rs.getString("name"), createdAt);
    }
}