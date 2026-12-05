package org.example;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatService {
    private Map<String, Recipient> online = new HashMap<>();

    public synchronized boolean addOnline(Recipient r) {
        if (r == null || r.getUsername() == null || online.containsKey(r.getUsername())) {
            return false;
        }
        online.put(r.getUsername(), r);
        return true;
    }

    public synchronized void removeOnline(String username) {
        if (username != null) {
            online.remove(username);
        }
    }

    public synchronized boolean isOnline(String username) {
        return username != null && online.containsKey(username);
    }

    public synchronized void broadcastToRoom(String room, String line, String exceptUsername) {
        if (room == null) {
            return;
        }
        for (Recipient r : online.values()) {
            if (room.equals(r.getCurrentRoom())) {
                if (exceptUsername == null || !exceptUsername.equals(r.getUsername())) {
                    r.send(line);
                }
            }
        }
    }

    public synchronized boolean sendPrivate(String toUsername, String line) {
        Recipient target = online.get(toUsername);
        if (target == null) {
            return false;
        }
        target.send(line);
        return true;
    }

    public synchronized int countInRoom(String room) {
        if (room == null) {
            return 0;
        }
        int count = 0;
        for (Recipient r : online.values()) {
            if (room.equals(r.getCurrentRoom())) {
                count++;
            }
        }
        return count;
    }

    public synchronized List<String> onlineUsers() {
        List<String> list = new ArrayList<>();
        for (Recipient r : online.values()) {
            list.add(r.getUsername() + " (" + r.getCurrentRoom() + ")");
        }
        Collections.sort(list);
        return list;
    }
}