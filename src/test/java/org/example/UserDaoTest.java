package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import static org.junit.jupiter.api.Assertions.*;

public class UserDaoTest {
    private DataBase db;
    private UserDao userDao;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DataBase("jdbc:mysql://localhost:3306/messenger_test", "root", "password");
        userDao = new UserDao(db);

        try (Connection conn = db.getConnection(); Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
    }

    @Test
    void registerDuplicateFindAndCheckLogin() throws Exception {
        User created = userDao.register("u1", "pass1");
        assertTrue(created.getId() > 0);
        assertEquals("u1", created.getUsername());

        assertThrows(UsernameTakenException.class, () -> userDao.register("u1", "pass2"));
        assertNull(userDao.findByUsername("unknown"));

        assertNotNull(userDao.checkLogin("u1", "pass1"));
        assertNull(userDao.checkLogin("u1", "wrong"));
    }
}