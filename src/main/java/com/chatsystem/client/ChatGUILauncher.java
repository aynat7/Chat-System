package com.chatsystem.client;

/**
 * A wrapper class to launch the JavaFX application.
 * This prevents the "JavaFX runtime components are missing" error
 * when running the application from an IDE or JAR without module configuration.
 */
public class ChatGUILauncher {
    public static void main(String[] args) {
        ChatGUI.main(args);
    }
}
