package com.chatsystem.server;

import java.io.*;
import java.net.Socket;
import com.chatsystem.database.MessageDAO;

public class ClientHandler extends Thread {

    private Socket socket;
    private DataInputStream dataIn;
    private DataOutputStream dataOut;
    private String username = "Guest";
    private static final String ENCRYPTION_KEY = "CHATSYS_KEY";

    public ClientHandler(Socket socket) {
        this.socket = socket;
    }

    public synchronized void sendMessage(String message) {
        if (dataOut != null) {
            try {
                dataOut.writeUTF(message);
                dataOut.flush();
            } catch (IOException e) {
                // Connection might be closed, handled in run()
            }
        }
    }

    public DataOutputStream getOutputStream() {
        return dataOut;
    }

    public String getUsername() {
        return username;
    }

    private String encryptDecrypt(String input) {
        StringBuilder output = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            output.append((char) (input.charAt(i) ^ ENCRYPTION_KEY.charAt(i % ENCRYPTION_KEY.length())));
        }
        return output.toString();
    }

    @Override
    public void run() {
        try {
            dataIn = new DataInputStream(socket.getInputStream());
            dataOut = new DataOutputStream(socket.getOutputStream());

            // Initial Handshake for Username
            dataOut.writeUTF("Enter username:");
            dataOut.flush();
            username = dataIn.readUTF();
            if (username == null || username.trim().isEmpty()) {
                username = "Guest-" + (int) (Math.random() * 1000);
            }

            MessageDAO.updateStatus(username, "ONLINE");
            ChatServer.broadcast(username + " joined the chat", this);

            while (true) {
                String input = dataIn.readUTF();
                if (input.startsWith("/to")) {
                    handlePrivateMessage(input);
                } else if (input.startsWith("/file")) {
                    handleFileTransfer(input);
                } else if (input.startsWith("/get")) {
                    handleFileDownload(input);
                } else if (input.equals("/history")) {
                    sendMessage("Chat History:\n" + MessageDAO.getChatHistory());
                } else {
                    String decrypted = encryptDecrypt(input);
                    MessageDAO.saveMessage(username, decrypted);
                    ChatServer.broadcast(username + ": " + decrypted, this);
                }
            }

        } catch (IOException e) {
            System.out.println(username + " disconnected");
        } finally {
            MessageDAO.updateStatus(username, "OFFLINE");
            ChatServer.removeClient(this);
            ChatServer.broadcast(username + " left the chat", this);
            try {
                socket.close();
            } catch (IOException e) {
            }
        }
    }

    private void handlePrivateMessage(String input) {
        String[] parts = input.split(" ", 3);
        if (parts.length >= 3) {
            String recipient = parts[1];
            String message = parts[2];
            ChatServer.sendPrivateMessage(message, recipient, this);
        } else {
            sendMessage("Invalid format. Use: /to recipient message");
        }
    }

    private void handleFileTransfer(String input) {
        try {
            String[] parts = input.split(" ");
            if (parts.length < 3)
                return;
            String fileName = parts[1];
            long fileSize = Long.parseLong(parts[2]);

            File file = new File("shared_files/" + fileName);
            file.getParentFile().mkdirs();

            try (FileOutputStream fos = new FileOutputStream(file)) {
                byte[] buffer = new byte[4096];
                long remaining = fileSize;
                int read;
                while (remaining > 0
                        && (read = dataIn.read(buffer, 0, (int) Math.min(buffer.length, remaining))) != -1) {
                    fos.write(buffer, 0, read);
                    remaining -= read;
                }
            }
            MessageDAO.saveFileMessage(username, fileName + " (" + fileSize + " bytes)", "shared_files/" + fileName);
            ChatServer.broadcast("File shared: " + fileName + " (" + fileSize + " bytes) from " + username, this);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void handleFileDownload(String input) {
        try {
            String[] parts = input.split(" ");
            if (parts.length < 2)
                return;
            String fileName = parts[1];
            File file = new File("shared_files/" + fileName);

            if (file.exists()) {
                dataOut.writeUTF("/incoming_file " + fileName + " " + file.length());
                try (FileInputStream fis = new FileInputStream(file)) {
                    byte[] buffer = new byte[4096];
                    int read;
                    while ((read = fis.read(buffer)) != -1) {
                        dataOut.write(buffer, 0, read);
                    }
                }
                dataOut.flush();
            } else {
                sendMessage("Error: File not found.");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
