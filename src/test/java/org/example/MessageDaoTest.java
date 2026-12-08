package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class MessageDaoTest {
    private DataBase db;
    private UserDao userDao;
    private RoomDao roomDao;
    private MessageDao messageDao;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DataBase("jdbc:mysql://localhost:3306/messenger_test", "root", "password");
        userDao = new UserDao(db);
        roomDao = new RoomDao(db);
        messageDao = new MessageDao(db);

        try (Connection conn = db.getConnection(); Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
    }

    @Test
    void savedMessagesAndFindLastInRoom() throws Exception {
        User u1 = userDao.register("u1", "pass1");
        User u2 = userDao.register("u2", "pass2");
        Room general = roomDao.findByName("general");
        Room room1 = roomDao.findOrCreate("room1");

        Message priv = messageDao.savePrivateMessage(u1.getId(), u2.getId(), "secret");
        assertTrue(priv.getId() > 0);
        assertEquals("u1", priv.getSenderName());
        assertNotNull(priv.getSentAt());
        assertTrue(priv.isPrivate());

        messageDao.saveRoomMessage(u2.getId(), room1.getId(), "other room");

        for (int i = 1; i <= 25; i++) {
            messageDao.saveRoomMessage(u1.getId(), general.getId(), "msg " + i);
        }

        List<Message> last20 = messageDao.findLastInRoom(general.getId(), 20);
        assertEquals(20, last20.size());
        assertEquals("msg 6", last20.get(0).getText());
        assertEquals("msg 25", last20.get(19).getText());
    }
}