package com.chatsystem.client;

import java.io.*;
import java.net.Socket;
import java.util.Scanner;

public class ChatClient {

    private static final String ENCRYPTION_KEY = "CHATSYS_KEY";

    private static String encryptDecrypt(String input) {
        StringBuilder output = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            output.append((char) (input.charAt(i) ^ ENCRYPTION_KEY.charAt(i % ENCRYPTION_KEY.length())));
        }
        return output.toString();
    }

    public static void main(String[] args) {
        // Support UTF-8 for console output
        try {
            System.setOut(new PrintStream(System.out, true, "UTF-8"));
        } catch (UnsupportedEncodingException e) {
            System.err.println("UTF-8 not supported for console.");
        }

        try (Socket socket = new Socket("localhost", 1000);
                DataInputStream dataIn = new DataInputStream(socket.getInputStream());
                DataOutputStream dataOut = new DataOutputStream(socket.getOutputStream());
                Scanner scanner = new Scanner(System.in, "UTF-8")) {

            // Username handshake
            System.out.println(dataIn.readUTF());
            if (scanner.hasNextLine()) {
                String username = scanner.nextLine();
                dataOut.writeUTF(username);
            }

            // Thread to receive messages
            Thread receiverThread = new Thread(() -> {
                try {
                    while (true) {
                        String msg = dataIn.readUTF();
                        System.out.println(msg);
                    }
                } catch (IOException e) {
                    System.out.println("\nግንኙነት ተቋርጧል (Disconnected from server)");
                }
            });
            receiverThread.start();

            // Send messages
            while (true) {
                if (scanner.hasNextLine()) {
                    String msg = scanner.nextLine();
                    dataOut.writeUTF(encryptDecrypt(msg));
                } else {
                    break;
                }
            }

        } catch (IOException e) {
            System.err.println("Error connecting to server: " + e.getMessage());
        }
    }
}
