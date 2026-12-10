package org.example;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ClientHandler implements Runnable, Recipient {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final Socket socket;
    private final BufferedReader in;
    private final PrintWriter out;
    private final ChatService chat;
    private final UserDao users;
    private final RoomDao rooms;
    private final MessageDao messages;
    private final CommandParser parser = new CommandParser();

    private User user;
    private Room currentRoom;

    public ClientHandler(Socket socket, ChatService chat, UserDao users, RoomDao rooms, MessageDao messages) throws IOException {
        this.socket = socket;
        this.in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        this.out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        this.chat = chat;
        this.users = users;
        this.rooms = rooms;
        this.messages = messages;
    }

    @Override
    public void run() {
        try {
            String line;
            while ((line = in.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                try {
                    Command cmd = parser.parse(line);
                    dispatch(cmd);
                    if ("QUIT".equals(cmd.getName())) {
                        break;
                    }
                } catch (InvalidCommandException e) {
                    send("ERROR " + e.getMessage());
                } catch (SQLException e) {
                    send("ERROR Database error");
                }
            }
        } catch (IOException ignored) {
        } finally {
            logout();
            try {
                socket.close();
            } catch (IOException ignored) {
            }
        }
    }

    @Override
    public void send(String line) {
        out.println(line);
    }

    @Override
    public String getUsername() {
        if (user != null) return user.getUsername();
        return null;
    }

    @Override
    public String getCurrentRoom() {
        if (currentRoom != null) return currentRoom.getName();
        return null;
    }

    private void dispatch(Command cmd) throws SQLException {
        String name = cmd.getName();

        if ("QUIT".equals(name)) {
            handleQuit(cmd);
            return;
        }

        if (user == null && !"REGISTER".equals(name) && !"LOGIN".equals(name)) {
            send("ERROR Please log in first");
            return;
        }

        switch (name) {
            case "REGISTER" -> handleRegister(cmd);
            case "LOGIN" -> handleLogin(cmd);
            case "MSG" -> handleMsg(cmd);
            case "HISTORY" -> handleHistory(cmd);
            case "USERS" -> handleUsers(cmd);
            case "JOIN" -> handleJoin(cmd);
            case "ROOMS" -> handleRooms(cmd);
            case "W" -> handleWhisper(cmd);
            default -> send("ERROR Unknown command: " + name);
        }
    }

    private void handleRegister(Command cmd) throws SQLException {
        if (user != null) {
            send("ERROR You are already logged in");
            return;
        }
        String username = cmd.getArg(0);
        String password = cmd.getArg(1);

        if (!username.matches("[A-Za-z0-9_]{3,30}")) {
            send("ERROR Username must be 3-30 letters, digits or _");
            return;
        }
        if (password.length() < 4) {
            send("ERROR Password must be at least 4 characters");
            return;
        }

        try {
            users.register(username, password);
            send("OK Registered. Please log in.");
        } catch (UsernameTakenException e) {
            send("ERROR Username " + username + " is taken");
        }
    }

    private void handleLogin(Command cmd) throws SQLException {
        if (user != null) {
            send("ERROR You are already logged in");
            return;
        }
        String username = cmd.getArg(0);
        String password = cmd.getArg(1);

        User found = users.checkLogin(username, password);
        if (found == null) {
            send("ERROR Wrong username or password");
            return;
        }
        if (chat.isOnline(found.getUsername())) {
            send("ERROR " + found.getUsername() + " is already logged in");
            return;
        }

        Room general = rooms.findOrCreate("general");
        this.user = found;
        this.currentRoom = general;

        if (!chat.addOnline(this)) {
            this.user = null;
            this.currentRoom = null;
            send("ERROR " + found.getUsername() + " is already logged in");
            return;
        }

        int count = chat.countInRoom(general.getName());
        send("OK Welcome " + user.getUsername() + "! You are in general. " + count + " online here.");

        List<Message> history = messages.findLastInRoom(general.getId(), 20);
        for (Message m : history) {
            send("MSG " + formatMessage(m));
        }

        chat.broadcastToRoom(general.getName(), "INFO " + user.getUsername() + " joined general", user.getUsername());
    }

    private void handleMsg(Command cmd) throws SQLException {
        String text = cmd.getArg(0);
        if (text.length() > 500) {
            send("ERROR Message is too long (max 500)");
            return;
        }
        Message saved = messages.saveRoomMessage(user.getId(), currentRoom.getId(), text);
        chat.broadcastToRoom(currentRoom.getName(), "MSG " + formatMessage(saved), null);
    }

    private void handleHistory(Command cmd) throws SQLException {
        List<Message> history = messages.findLastInRoom(currentRoom.getId(), 20);
        if (history.isEmpty()) {
            send("INFO No messages yet");
            return;
        }
        for (Message m : history) {
            send("MSG " + formatMessage(m));
        }
    }

    private void handleUsers(Command cmd) {
        List<String> list = chat.onlineUsers();
        send("OK Online: " + String.join(", ", list));
    }

    private void handleJoin(Command cmd) throws SQLException {
        String targetName = cmd.getArg(0).toLowerCase();
        if (!targetName.matches("[a-z0-9-]{2,30}")) {
            send("ERROR Room name must be 2-30 letters, digits or -");
            return;
        }
        if (targetName.equals(currentRoom.getName())) {
            send("ERROR You are already in " + targetName);
            return;
        }

        Room oldRoom = currentRoom;
        Room newRoom = rooms.findOrCreate(targetName);

        chat.broadcastToRoom(oldRoom.getName(), "INFO " + user.getUsername() + " left " + oldRoom.getName(), user.getUsername());
        this.currentRoom = newRoom;
        send("OK You are now in " + newRoom.getName());

        List<Message> history = messages.findLastInRoom(newRoom.getId(), 20);
        for (Message m : history) {
            send("MSG " + formatMessage(m));
        }

        chat.broadcastToRoom(newRoom.getName(), "INFO " + user.getUsername() + " joined " + newRoom.getName(), user.getUsername());
    }

    private void handleRooms(Command cmd) throws SQLException {
        List<Room> all = rooms.findAll();
        List<String> names = all.stream().map(Room::getName).toList();
        send("OK Rooms: " + String.join(", ", names));
    }

    private void handleWhisper(Command cmd) throws SQLException {
        String targetUsername = cmd.getArg(0);
        String text = cmd.getArg(1);

        if (user.getUsername().equals(targetUsername)) {
            send("ERROR You cannot message yourself");
            return;
        }

        User targetUser = users.findByUsername(targetUsername);
        if (targetUser == null) {
            send("ERROR User " + targetUsername + " not found");
            return;
        }
        if (!chat.isOnline(targetUsername)) {
            send("ERROR " + targetUsername + " is not online");
            return;
        }
        if (text.length() > 500) {
            send("ERROR Message is too long (max 500)");
            return;
        }

        Message saved = messages.savePrivateMessage(user.getId(), targetUser.getId(), text);
        chat.sendPrivate(targetUsername, "PRIVATE " + formatMessage(saved));
        send("OK Sent to " + targetUsername);
    }

    private void handleQuit(Command cmd) {
        send("OK Bye!");
    }

    private void logout() {
        if (user != null) {
            String leftUser = user.getUsername();
            String leftRoom;
            if (currentRoom != null) leftRoom = currentRoom.getName();
            else leftRoom = null;
            chat.removeOnline(leftUser);
            if (leftRoom != null) {
                chat.broadcastToRoom(leftRoom, "INFO " + leftUser + " left " + leftRoom, leftUser);
            }
            user = null;
            currentRoom = null;
        }
    }

    private String formatMessage(Message m) {
        String time;
        if (m.getSentAt() != null) time = m.getSentAt().format(TIME_FORMAT);
        else time = "00:00";
        return "[" + time + "] " + m.getSenderName() + ": " + m.getText();
    }
}