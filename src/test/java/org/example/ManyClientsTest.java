package org.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

public class ManyClientsTest {
    private DataBase db;
    private UserDao userDao;
    private MessageDao messageDao;

    @BeforeEach
    void setUp() throws SQLException {
        db = new DataBase("jdbc:mysql://localhost:3306/messenger_test", "root", "password");
        userDao = new UserDao(db);
        messageDao = new MessageDao(db);

        try (Connection conn = db.getConnection(); Statement st = conn.createStatement()) {
            st.executeUpdate("DELETE FROM messages");
            st.executeUpdate("DELETE FROM users");
            st.executeUpdate("DELETE FROM rooms WHERE name <> 'general'");
        }
    }

    @Test
    void tenClientsSendHundredMessagesConcurrently() throws Exception {
        int port = 5555;
        Thread serverThread = new Thread(() -> {
            try {
                new ChatServer(port, db).start();
            } catch (Exception ignored) {
            }
        });
        serverThread.setDaemon(true);
        serverThread.start();
        Thread.sleep(300);

        int clients = 10;
        int perClient = 100;
        int total = clients * perClient;

        for (int i = 0; i < clients; i++) {
            userDao.register("user" + i, "pass" + i);
        }

        List<Socket> sockets = new ArrayList<>();
        List<PrintWriter> writers = new ArrayList<>();
        List<AtomicInteger> counts = new ArrayList<>();
        CountDownLatch allReceived = new CountDownLatch(clients);

        for (int i = 0; i < clients; i++) {
            Socket socket = new Socket("localhost", port);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

            out.println("LOGIN user" + i + " pass" + i);
            String welcome = in.readLine();
            assertNotNull(welcome);
            assertTrue(welcome.startsWith("OK Welcome"));

            AtomicInteger count = new AtomicInteger(0);
            counts.add(count);

            Thread reader = new Thread(() -> {
                try {
                    String line;
                    while ((line = in.readLine()) != null) {
                        if (line.startsWith("MSG ")) {
                            if (count.incrementAndGet() == total) {
                                allReceived.countDown();
                            }
                        }
                    }
                } catch (Exception ignored) {
                }
            });
            reader.setDaemon(true);
            reader.start();

            sockets.add(socket);
            writers.add(out);
        }

        CountDownLatch startGate = new CountDownLatch(1);
        List<Thread> senders = new ArrayList<>();

        for (int i = 0; i < clients; i++) {
            final int id = i;
            final PrintWriter out = writers.get(i);
            Thread sender = new Thread(() -> {
                try {
                    startGate.await();
                    for (int m = 0; m < perClient; m++) {
                        out.println("MSG msg_" + id + "_" + m);
                    }
                } catch (InterruptedException ignored) {
                }
            });
            senders.add(sender);
            sender.start();
        }

        startGate.countDown();
        for (Thread s : senders) {
            s.join();
        }

        assertTrue(allReceived.await(10, TimeUnit.SECONDS));
        assertEquals(total, messageDao.count());

        for (AtomicInteger c : counts) {
            assertEquals(total, c.get());
        }

        for (int i = 0; i < clients; i++) {
            writers.get(i).println("QUIT");
            sockets.get(i).close();
        }
    }
}