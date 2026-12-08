package org.example;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class ChatServiceTest {

    static class FakeRecipient implements Recipient {
        private final String username;
        private final String room;
        final List<String> received = new ArrayList<>();

        FakeRecipient(String username, String room) {
            this.username = username;
            this.room = room;
        }

        @Override
        public String getUsername() {
            return username;
        }

        @Override
        public String getCurrentRoom() {
            return room;
        }

        @Override
        public void send(String line) {
            received.add(line);
        }
    }

    @Test
    void addOnlineTwiceWithSameNameReturnsFalse() {
        ChatService service = new ChatService();
        FakeRecipient first = new FakeRecipient("u1", "general");
        FakeRecipient duplicate = new FakeRecipient("u1", "room1");

        assertTrue(service.addOnline(first));
        assertFalse(service.addOnline(duplicate));
    }

    @Test
    void broadcastToRoomReachesOnlyThatRoomAndSkipsExceptUsername() {
        ChatService service = new ChatService();
        FakeRecipient sender = new FakeRecipient("u1", "general");
        FakeRecipient sameRoom = new FakeRecipient("u2", "general");
        FakeRecipient otherRoom = new FakeRecipient("u3", "room1");

        service.addOnline(sender);
        service.addOnline(sameRoom);
        service.addOnline(otherRoom);

        service.broadcastToRoom("general", "MSG test", "u1");

        assertTrue(sender.received.isEmpty());
        assertEquals(List.of("MSG test"), sameRoom.received);
        assertTrue(otherRoom.received.isEmpty());
    }

    @Test
    void sendPrivateToOfflineUserReturnsFalse() {
        ChatService service = new ChatService();
        FakeRecipient online = new FakeRecipient("u1", "general");
        service.addOnline(online);

        assertFalse(service.sendPrivate("u2", "PRIVATE hi"));
        assertTrue(service.sendPrivate("u1", "PRIVATE hi"));
        assertEquals(List.of("PRIVATE hi"), online.received);
    }

    @Test
    void onlineUsersIsSortedAndModifyingReturnedListDoesNotChangeService() {
        ChatService service = new ChatService();
        service.addOnline(new FakeRecipient("u3", "room1"));
        service.addOnline(new FakeRecipient("u1", "general"));
        service.addOnline(new FakeRecipient("u2", "general"));

        List<String> list = service.onlineUsers();
        assertEquals(List.of("u1 (general)", "u2 (general)", "u3 (room1)"), list);

        list.clear();
        assertEquals(3, service.onlineUsers().size());
    }
}