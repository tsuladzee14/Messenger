package org.example;

import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

public class CommandParserTest {
    private final CommandParser parser = new CommandParser();

    @Test
    void parsesAllCommandsWithNameAndArgs() throws InvalidCommandException {
        Command reg = parser.parse("REGISTER u1 pass1");
        assertEquals("REGISTER", reg.getName());
        assertEquals(List.of("u1", "pass1"), reg.getArgs());

        Command login = parser.parse("LOGIN u1 pass1");
        assertEquals("LOGIN", login.getName());
        assertEquals(List.of("u1", "pass1"), login.getArgs());

        Command msg = parser.parse("MSG hello");
        assertEquals("MSG", msg.getName());
        assertEquals(List.of("hello"), msg.getArgs());

        Command history = parser.parse("HISTORY");
        assertEquals("HISTORY", history.getName());
        assertEquals(List.of(), history.getArgs());

        Command users = parser.parse("USERS");
        assertEquals("USERS", users.getName());
        assertEquals(List.of(), users.getArgs());

        Command quit = parser.parse("QUIT");
        assertEquals("QUIT", quit.getName());
        assertEquals(List.of(), quit.getArgs());

        Command join = parser.parse("JOIN room1");
        assertEquals("JOIN", join.getName());
        assertEquals(List.of("room1"), join.getArgs());

        Command rooms = parser.parse("ROOMS");
        assertEquals("ROOMS", rooms.getName());
        assertEquals(List.of(), rooms.getArgs());

        Command w = parser.parse("W u1 hello");
        assertEquals("W", w.getName());
        assertEquals(List.of("u1", "hello"), w.getArgs());
    }

    @Test
    void lowercaseLoginWorks() throws InvalidCommandException {
        Command cmd = parser.parse("login u1 pass1");
        assertEquals("LOGIN", cmd.getName());
        assertEquals(List.of("u1", "pass1"), cmd.getArgs());
    }

    @Test
    void msgAndWKeepSpacesInText() throws InvalidCommandException {
        Command msg = parser.parse("MSG   hello   world  ");
        assertEquals("MSG", msg.getName());
        assertEquals(List.of("hello   world  "), msg.getArgs());

        Command w = parser.parse("W u1   hello   world  ");
        assertEquals("W", w.getName());
        assertEquals(List.of("u1", "hello   world  "), w.getArgs());
    }

    @Test
    void invalidInputsThrowInvalidCommandException() {
        assertThrows(InvalidCommandException.class, () -> parser.parse(""));
        assertThrows(InvalidCommandException.class, () -> parser.parse("   "));
        assertThrows(InvalidCommandException.class, () -> parser.parse("NOPE"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("LOGIN u1"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("LOGIN u1 pass1 extra"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("USERS extra"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("MSG"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("W u1"));
        assertThrows(InvalidCommandException.class, () -> parser.parse("JOIN"));
    }
}