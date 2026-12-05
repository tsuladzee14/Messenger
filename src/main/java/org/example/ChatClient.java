package org.example;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class ChatClient {
    public static void main(String[] args) {
        String host = "localhost";
        int port = 5000;

    try (
            Socket socket = new Socket(host, port);
            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            PrintWriter out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
            Scanner scanner = new Scanner(System.in, StandardCharsets.UTF_8)
    ){
        System.out.println("Connected to localhost:5000");
        Thread listenerThread = new Thread(new ServerListener(in));
        listenerThread.setDaemon(true);
        listenerThread.start();

        while (scanner.hasNextLine()) {
            String line = scanner.nextLine();
            out.println(line);
            if (line.trim().equalsIgnoreCase("QUIT")) {
                break;
            }
        }

    }catch (IOException e) {
        System.out.println("Cannot connect to localhost:5000. Is the server running?");
    }

    }


}
