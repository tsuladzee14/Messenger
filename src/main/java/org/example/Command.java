package org.example;

import java.util.List;

public class Command {
    private final String name;
    private final List<String> args;

    public Command(String name, List<String> args) {
        this.name = name.toUpperCase();
        this.args = args == null ? List.of() : List.copyOf(args);
    }

    public String getName() { return name; }
    public List<String> getArgs() { return args; }
    public String getArg(int index) { return args.get(index); }
}