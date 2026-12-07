package com.chatsystem.server;

import com.chatsystem.rmi.AuthServiceImpl;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.util.concurrent.CopyOnWriteArrayList;

public class ChatServer {

    private int port;
    private static CopyOnWriteArrayList<ClientHandler> clients = new CopyOnWriteArrayList<>();

    public ChatServer(int port) {
        this.port = port;
    }

    public void start() {
        try {
            // Automatically detect the reachable IP address for multi-device communication
            String localIP = java.net.InetAddress.getLocalHost().getHostAddress();
            System.setProperty("java.rmi.server.hostname", localIP);
            System.out.println("Detection: Server is running on IP: " + localIP);

            // Start or get RMI Registry for Authentication and Status services
            AuthServiceImpl authService = new AuthServiceImpl();
            Registry registry;
            try {
                registry = LocateRegistry.createRegistry(1099);
            } catch (Exception e) {
                // Registry already exists, just get it
                registry = LocateRegistry.getRegistry(1099);
            }
            registry.rebind("AuthService", authService);
            System.out.println("RMI Registry ready on port 1099");

            try (ServerSocket serverSocket = new ServerSocket(port)) {
                System.out.println("Chat Server successfully started on port " + port);
                while (true) {
                    Socket socket = serverSocket.accept();
                    ClientHandler client = new ClientHandler(socket);
                    clients.add(client);
                    client.start();
                }
            } catch (IOException e) {
                System.err.println("Error: Could not start Chat Server on port " + port);
                System.err.println("Reason: " + e.getMessage());
                if (e.getMessage().contains("Address already in use")) {
                    System.err.println(
                            "TIP: Port " + port + " is already occupied. Close any previous server instances.");
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    public static void broadcast(String message, ClientHandler sender) {
        for (ClientHandler client : clients) {
            client.sendMessage(message);
        }
        System.out.println(message);
    }

    public static void sendPrivateMessage(String message, String recipientUsername, ClientHandler sender) {
        boolean found = false;
        for (ClientHandler client : clients) {
            if (client.getUsername().equals(recipientUsername)) {
                client.sendMessage("(Private from " + sender.getUsername() + "): " + message);
                found = true;
                break;
            }
        }

        if (found) {
            // Also send a copy back to the sender so they can see it in their chat area
            sender.sendMessage("(To " + recipientUsername + "): " + message);
        } else {
            sender.sendMessage("User " + recipientUsername + " not found.");
        }
    }

    public static void removeClient(ClientHandler client) {
        clients.remove(client);
    }
}
