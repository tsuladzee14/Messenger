package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class RoomDaoTest {
    private DataBase db;
    private RoomDao roomDao;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DataBase("jdbc:mysql://localhost:3306/messenger_test", "root", "password");
        roomDao = new RoomDao(db);

        try (Connection conn = db.getConnection(); Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
    }

    @Test
    void generalExistsFindOrCreateOnceAndFindAllSorted() throws SQLException {
        assertNotNull(roomDao.findByName("general"));

        Room r1 = roomDao.findOrCreate("room-b");
        Room r2 = roomDao.findOrCreate("room-b");
        assertEquals(r1.getId(), r2.getId());

        roomDao.findOrCreate("room-a");

        List<Room> all = roomDao.findAll();
        assertEquals(
                List.of("general", "room-a", "room-b"),
                all.stream().map(Room::getName).toList()
        );
    }
}