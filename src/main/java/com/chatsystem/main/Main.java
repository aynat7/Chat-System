package com.chatsystem.main;

import com.chatsystem.server.ChatServer;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;

public class Main {

    public static void main(String[] args) {
        try {
            // Ensure console output supports UTF-8 for Amharic characters
            System.setOut(new PrintStream(System.out, true, "UTF-8"));
        } catch (UnsupportedEncodingException e) {
            System.err.println("UTF-8 encoding not supported for console.");
        }

        ChatServer server = new ChatServer(1004);
        server.start();
    }
}
