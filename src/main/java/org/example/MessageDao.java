package org.example;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MessageDao {
    private DataBase db;

    public MessageDao(DataBase db) {
        this.db = db;
    }

    public Message saveRoomMessage(int senderId, int roomId, String text) throws SQLException {
        String sql = "INSERT INTO messages (sender_id, room_id, receiver_id, text) VALUES (?, ?, NULL, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, senderId);
            ps.setInt(2, roomId);
            ps.setString(3, text);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                return findById(keys.getInt(1));
            }
            throw new SQLException("No generated ID returned");
        }
    }

    public Message savePrivateMessage(int senderId, int receiverId, String text) throws SQLException {
        String sql = "INSERT INTO messages (sender_id, room_id, receiver_id, text) VALUES (?, NULL, ?, ?)";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, senderId);
            ps.setInt(2, receiverId);
            ps.setString(3, text);
            ps.executeUpdate();
            ResultSet keys = ps.getGeneratedKeys();
            if (keys.next()) {
                return findById(keys.getInt(1));
            }
            throw new SQLException("No generated ID returned");
        }
    }

    public Message findById(int id) throws SQLException {
        String sql = "SELECT m.id, m.sender_id, u.username AS sender_name, m.room_id, m.receiver_id, m.text, m.sent_at " +
                "FROM messages m JOIN users u ON m.sender_id = u.id WHERE m.id = ?";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapMessage(rs);
            return null;
        }
    }

    public List<Message> findLastInRoom(int roomId, int limit) throws SQLException {
        if (limit <= 0) {
            return List.of();
        }
        String sql = "SELECT m.id, m.sender_id, u.username AS sender_name, m.room_id, m.receiver_id, m.text, m.sent_at " +
                "FROM messages m JOIN users u ON m.sender_id = u.id " +
                "WHERE m.room_id = ? ORDER BY m.id DESC LIMIT ?";
        List<Message> list = new ArrayList<>();
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, roomId);
            ps.setInt(2, limit);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapMessage(rs));
            }
        }
        Collections.reverse(list);
        return list;
    }

    public int count() throws SQLException {
        String sql = "SELECT COUNT(*) FROM messages";
        try (Connection conn = db.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) return rs.getInt(1);
            return 0;
        }
    }

    private Message mapMessage(ResultSet rs) throws SQLException {
        int rVal = rs.getInt("room_id");
        Integer roomId;
        if (rs.wasNull()) roomId = null;
        else roomId = rVal;

        int pVal = rs.getInt("receiver_id");
        Integer receiverId;
        if (rs.wasNull()) receiverId = null;
        else receiverId = pVal;

        Timestamp ts = rs.getTimestamp("sent_at");
        LocalDateTime sentAt;
        if (ts != null) sentAt = ts.toLocalDateTime();
        else sentAt = null;

        return new Message(
                rs.getInt("id"),
                rs.getInt("sender_id"),
                rs.getString("sender_name"),
                roomId,
                receiverId,
                rs.getString("text"),
                sentAt
        );
    }
}