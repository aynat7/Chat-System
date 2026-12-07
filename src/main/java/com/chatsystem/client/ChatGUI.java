package com.chatsystem.client;

import com.chatsystem.rmi.AuthService;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.io.*;
import java.net.Socket;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;

public class ChatGUI extends Application {
    private AuthService authService;
    private Stage primaryStage;
    private String username;
    private Socket socket;
    private DataInputStream dataIn;
    private DataOutputStream dataOut;
    private static final String ENCRYPTION_KEY = "CHATSYS_KEY";
    private String serverIP;
    private static final int SERVER_PORT = 1004;
    private static final int RMI_PORT = 1099;

    private enum Language {
        ENGLISH, AMHARIC
    }

    private Language currentLanguage = Language.AMHARIC;

    private AuthService getAuthService() {
        if (authService == null) {
            try {
                if (serverIP == null || serverIP.isEmpty())
                    return null;
                Registry registry = LocateRegistry.getRegistry(serverIP, RMI_PORT);
                authService = (AuthService) registry.lookup("AuthService");
            } catch (Exception e) {
                System.err.println("Could not connect to AuthService: " + e.getMessage());
            }
        }
        return authService;
    }

    private String t(String key) {
        switch (key) {
            case "welcome":
                return currentLanguage == Language.AMHARIC ? "እንኳን ደህና መጡ" : "Welcome";
            case "username":
                return currentLanguage == Language.AMHARIC ? "የተጠቃሚ ስም" : "Username";
            case "password":
                return currentLanguage == Language.AMHARIC ? "የይለፍ ቃል" : "Password";
            case "login":
                return currentLanguage == Language.AMHARIC ? "ግባ" : "Login";
            case "register":
                return currentLanguage == Language.AMHARIC ? "ተመዝገብ" : "Register";
            case "error":
                return currentLanguage == Language.AMHARIC ? "ስህተት" : "Error";
            case "success":
                return currentLanguage == Language.AMHARIC ? "ተሳክቷል" : "Success";
            case "login_failed":
                return currentLanguage == Language.AMHARIC ? "የተጠቃሚ ስም ወይም የይለፍ ቃል ተሳስቷል::"
                        : "Invalid username or password.";
            case "conn_failed":
                return currentLanguage == Language.AMHARIC ? "ግንኙነት አልተሳካም::" : "Connection failed.";
            case "reg_success":
                return currentLanguage == Language.AMHARIC ? "በተሳካ ሁኔታ ተመዝግበዋል::" : "Registered successfully.";
            case "reg_failed":
                return currentLanguage == Language.AMHARIC ? "መመዝገብ አልተቻለም:: (ምናልባት ስሙ ቀድሞ ተይዞ ሊሆን ይችላል)"
                        : "Registration failed. (Username might be taken)";
            case "empty_fields":
                return currentLanguage == Language.AMHARIC ? "እባክዎ ሁሉንም ሳጥኖች ይሙሉ::" : "Please fill in all fields.";
            case "service_error":
                return currentLanguage == Language.AMHARIC ? "የማረጋገጫ አገልግሎት አልተገኘም:: እባክዎ ሰርቨሩ መከፈቱን ያረጋግጡ::"
                        : "Auth service not available. Please ensure the server is running.";
            case "chat_room":
                return currentLanguage == Language.AMHARIC ? "የውይይት ክፍል" : "Chat Room";
            case "type_msg":
                return currentLanguage == Language.AMHARIC ? "መልእክትዎን እዚህ ይጻፉ..." : "Type your message here...";
            case "send":
                return currentLanguage == Language.AMHARIC ? "ላክ" : "Send";
            case "file":
                return currentLanguage == Language.AMHARIC ? "ፋይል" : "File";
            case "disconnected":
                return currentLanguage == Language.AMHARIC ? "ግንኙነት ተቋርጧል" : "Disconnected";
            case "file_sent":
                return currentLanguage == Language.AMHARIC ? "ፋይሉ ተልኳል::" : "File sent successfully.";
            case "server_conn_error":
                return currentLanguage == Language.AMHARIC ? "ከአገልጋዩ ጋር መገናኘት አልተቻለም::"
                        : "Could not connect to server.";
            case "history":
                return currentLanguage == Language.AMHARIC ? "ታሪክ" : "History";
            case "history_received":
                return currentLanguage == Language.AMHARIC ? "የውይይት ታሪክ ወርዷል::" : "Chat history retrieved.";
            case "help_to":
                return currentLanguage == Language.AMHARIC ? "የግል መልእክት ለመላክ: /to ስም መልእክት" : "To PM: /to name message";
            case "server_ip":
                return currentLanguage == Language.AMHARIC ? "የአገልጋይ አይፒ (Server IP)" : "Server IP Address";
            default:
                return key;
        }
    }

    private Node createLanguageSwitcher() {
        Button langBtn = new Button(currentLanguage == Language.AMHARIC ? "EN" : "አማ");
        langBtn.setStyle(
                "-fx-background-color: #f3f4f6; -fx-border-color: #d1d5db; -fx-background-radius: 20px; -fx-border-radius: 20px; -fx-padding: 5px 12px; -fx-font-weight: bold;");
        langBtn.setOnAction(e -> {
            currentLanguage = (currentLanguage == Language.AMHARIC) ? Language.ENGLISH : Language.AMHARIC;
            if (username == null) {
                showLoginScreen();
            } else {
                showChatDashboard();
            }
        });
        HBox container = new HBox(langBtn);
        container.setPadding(new Insets(10));
        container.setAlignment(javafx.geometry.Pos.TOP_RIGHT);
        container.setPickOnBounds(false); // FIXED: Prevents invisible areas from blocking clicks
        return container;
    }

    @Override
    public void start(Stage primaryStage) {
        this.primaryStage = primaryStage;
        primaryStage.setTitle("Chat System");
        getAuthService();
        showLoginScreen();
    }

    private String encryptDecrypt(String input) {
        StringBuilder output = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            output.append((char) (input.charAt(i) ^ ENCRYPTION_KEY.charAt(i % ENCRYPTION_KEY.length())));
        }
        return output.toString();
    }

    private void showLoginScreen() {
        StackPane outerRoot = new StackPane();
        outerRoot.getStyleClass().add("main-container");

        VBox loginCard = new VBox(20);
        loginCard.getStyleClass().add("login-card");
        loginCard.setMaxSize(400, 500);
        loginCard.setAlignment(javafx.geometry.Pos.CENTER);

        Label titleLabel = new Label(t("welcome"));
        titleLabel.getStyleClass().add("title-label");

        Label subtitleLabel = new Label("Connect with your friends and share files.");
        subtitleLabel.getStyleClass().add("subtitle-label");

        VBox form = new VBox(15);
        form.setPadding(new Insets(10, 0, 0, 0));

        TextField userField = new TextField();
        userField.setPromptText(t("username"));
        userField.setPrefHeight(45);

        PasswordField passField = new PasswordField();
        passField.setPromptText(t("password"));
        passField.setPrefHeight(45);

        TextField ipField = new TextField("localhost"); // Default to localhost
        ipField.setPromptText(t("server_ip"));
        ipField.setPrefHeight(45);

        Button loginBtn = new Button(t("login"));
        loginBtn.getStyleClass().add("primary-button");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setPrefHeight(45);

        Button regBtn = new Button(t("register"));
        regBtn.getStyleClass().add("secondary-button");
        regBtn.setMaxWidth(Double.MAX_VALUE);
        regBtn.setPrefHeight(45);

        form.getChildren().addAll(userField, passField, ipField, loginBtn, regBtn);
        loginCard.getChildren().addAll(titleLabel, subtitleLabel, form);

        outerRoot.getChildren().addAll(loginCard, createLanguageSwitcher());

        Scene scene = new Scene(outerRoot, 900, 650);
        try {
            scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        } catch (Exception e) {
        }

        primaryStage.setScene(scene);
        primaryStage.show();

        loginBtn.setOnAction(e -> {
            String user = userField.getText().trim();
            String pass = passField.getText().trim();
            if (user.isEmpty() || pass.isEmpty()) {
                showAlert(t("error"), t("empty_fields"));
                return;
            }
            try {
                this.serverIP = ipField.getText().trim();
                if (serverIP.isEmpty()) {
                    showAlert(t("error"), "Please enter Server IP");
                    return;
                }
                authService = null; // Re-init service with new IP
                AuthService service = getAuthService();
                if (service != null && service.login(user, pass)) {
                    this.username = user;
                    connectToServer();
                } else if (service == null) {
                    showAlert(t("error"), t("service_error"));
                } else {
                    showAlert(t("error"), t("login_failed"));
                }
            } catch (Exception ex) {
                showAlert(t("error"), t("conn_failed") + " " + ex.getMessage());
            }
        });

        regBtn.setOnAction(e -> {
            String user = userField.getText().trim();
            String pass = passField.getText().trim();
            if (user.isEmpty() || pass.isEmpty()) {
                showAlert(t("error"), t("empty_fields"));
                return;
            }
            try {
                this.serverIP = ipField.getText().trim();
                if (serverIP.isEmpty()) {
                    showAlert(t("error"), "Please enter Server IP");
                    return;
                }
                authService = null; // Re-init service with new IP
                AuthService service = getAuthService();
                if (service != null && service.register(user, pass)) {
                    showAlert(t("success"), t("reg_success"));
                    userField.clear();
                    passField.clear();
                } else if (service == null) {
                    showAlert(t("error"), t("service_error"));
                } else {
                    showAlert(t("error"), t("reg_failed"));
                }
            } catch (Exception ex) {
                showAlert(t("error"), t("error") + ": " + ex.getMessage());
                ex.printStackTrace();
            }
        });
    }

    private void connectToServer() {
        try {
            socket = new Socket(serverIP, SERVER_PORT);
            dataIn = new DataInputStream(socket.getInputStream());
            dataOut = new DataOutputStream(socket.getOutputStream());
            dataIn.readUTF();
            synchronized (dataOut) {
                dataOut.writeUTF(username);
                dataOut.flush();
            }
            showChatDashboard();
            // Thread to receive messages
            new Thread(() -> {
                try {
                    while (true) {
                        String msg = dataIn.readUTF();
                        if (msg.startsWith("/incoming_file")) {
                            handleIncomingFile(msg);
                        } else {
                            Platform.runLater(() -> chatArea.appendText(msg + "\n"));
                        }
                    }
                } catch (IOException e) {
                    Platform.runLater(() -> chatArea.appendText(t("disconnected") + "\n"));
                }
            }).start();
        } catch (IOException e) {
            showAlert(t("error"), t("server_conn_error"));
        }
    }

    private TextArea chatArea;

    private void showChatDashboard() {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("main-container");

        // Top Bar
        HBox topBar = new HBox();
        topBar.getStyleClass().add("sidebar"); // reusing sidebar styling for top bar consistency
        topBar.setAlignment(javafx.geometry.Pos.CENTER_LEFT);

        Label headerLabel = new Label(t("chat_room") + " - " + username);
        headerLabel.getStyleClass().add("title-label");
        headerLabel.setStyle("-fx-font-size: 18px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        topBar.getChildren().addAll(headerLabel, spacer, createLanguageSwitcher());
        root.setTop(topBar);

        // Sidebar (Users list placeholder)
        VBox sidebar = new VBox(10);
        sidebar.getStyleClass().add("sidebar");
        sidebar.setPrefWidth(200);
        Label onlineLabel = new Label("Online Users");
        onlineLabel.getStyleClass().add("subtitle-label");
        onlineLabel.setStyle("-fx-font-weight: bold;");

        VBox userList = new VBox(5);
        userList.getChildren().add(createUserItem(username, true));
        sidebar.getChildren().addAll(onlineLabel, userList);
        root.setLeft(sidebar);

        // Chat Area
        chatArea = new TextArea();
        chatArea.setEditable(false);
        chatArea.getStyleClass().add("chat-area");
        VBox chatContainer = new VBox(chatArea);
        chatContainer.setPadding(new Insets(15));
        VBox.setVgrow(chatArea, Priority.ALWAYS);
        root.setCenter(chatContainer);

        // Bottom Box
        HBox bottomBox = new HBox(12);
        bottomBox.getStyleClass().add("message-box");
        bottomBox.setAlignment(javafx.geometry.Pos.CENTER);

        TextField messageField = new TextField();
        messageField.setPromptText(t("type_msg"));
        messageField.setPrefHeight(40);
        HBox.setHgrow(messageField, Priority.ALWAYS);

        Button sendBtn = new Button(t("send"));
        sendBtn.getStyleClass().add("primary-button");
        sendBtn.setPrefHeight(40);

        Button fileBtn = new Button(t("file"));
        fileBtn.getStyleClass().add("upload-button");
        fileBtn.setPrefHeight(40);

        Button historyBtn = new Button(t("history"));
        historyBtn.getStyleClass().add("history-button");
        historyBtn.setPrefHeight(40);

        bottomBox.getChildren().addAll(messageField, sendBtn, fileBtn, historyBtn);
        root.setBottom(bottomBox);

        Platform.runLater(() -> chatArea.appendText("SYSTEM: " + t("help_to") + "\n"));

        Runnable sendAction = () -> {
            String rawMsg = messageField.getText().trim();
            if (!rawMsg.isEmpty()) {
                try {
                    synchronized (dataOut) {
                        if (rawMsg.startsWith("/")) {
                            // Send commands as plain text
                            dataOut.writeUTF(rawMsg);
                        } else {
                            // Send regular messages encrypted
                            dataOut.writeUTF(encryptDecrypt(rawMsg));
                        }
                        dataOut.flush();
                    }
                    messageField.clear();
                } catch (IOException ex) {
                    ex.printStackTrace();
                }
            }
        };

        sendBtn.setOnAction(e -> sendAction.run());
        messageField.setOnAction(e -> sendAction.run());

        fileBtn.setOnAction(e -> {
            javafx.stage.FileChooser fileChooser = new javafx.stage.FileChooser();
            File selectedFile = fileChooser.showOpenDialog(primaryStage);
            if (selectedFile != null)
                uploadFile(selectedFile);
        });

        historyBtn.setOnAction(e -> {
            try {
                synchronized (dataOut) {
                    dataOut.writeUTF("/history");
                    dataOut.flush();
                }
            } catch (IOException ex) {
                ex.printStackTrace();
            }
        });

        Scene scene = new Scene(root, 1000, 700);
        try {
            scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        } catch (Exception ex) {
        }
        primaryStage.setScene(scene);
    }

    private Node createUserItem(String name, boolean online) {
        HBox item = new HBox(10);
        item.getStyleClass().add("user-item");
        item.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        item.setCursor(javafx.scene.Cursor.HAND);

        // Click to auto-fill private chat command
        item.setOnMouseClicked(e -> {
            // we find the message field in the parent container
            Scene scene = item.getScene();
            if (scene != null) {
                TextField field = (TextField) scene.lookup(".text-field");
                if (field != null) {
                    field.setText("/to " + name + " ");
                    field.requestFocus();
                    field.positionCaret(field.getText().length());
                }
            }
        });

        javafx.scene.shape.Circle status = new javafx.scene.shape.Circle(5);
        status.getStyleClass().add(online ? "status-online" : "status-offline");

        Label nameLabel = new Label(name);
        nameLabel.getStyleClass().add("subtitle-label");

        item.getChildren().addAll(status, nameLabel);
        return item;
    }

    private void handleIncomingFile(String header) {
        try {
            String[] parts = header.split(" ");
            String fileName = parts[1];
            long fileSize = Long.parseLong(parts[2]);

            File folder = new File("downloads");
            if (!folder.exists())
                folder.mkdirs();

            File file = new File(folder, fileName);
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
            Platform.runLater(() -> chatArea.appendText("SYSTEM: File downloaded to downloads/" + fileName + "\n"));
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void uploadFile(File file) {
        new Thread(() -> {
            try {
                synchronized (dataOut) {
                    dataOut.writeUTF("/file " + file.getName() + " " + file.length());
                    try (FileInputStream fis = new FileInputStream(file)) {
                        byte[] buffer = new byte[4096];
                        int read;
                        while ((read = fis.read(buffer)) != -1)
                            dataOut.write(buffer, 0, read);
                    }
                    dataOut.flush();
                }
                Platform.runLater(() -> showAlert(t("success"), t("file_sent")));
            } catch (IOException ex) {
            }
        }).start();
    }

    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }

    @Override
    public void stop() {
        try {
            if (socket != null)
                socket.close();
        } catch (IOException e) {
        }
    }

    public static void main(String[] args) {
        launch(args);
    }
}
