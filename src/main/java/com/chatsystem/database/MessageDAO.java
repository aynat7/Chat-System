package com.chatsystem.database;

import java.sql.*;

public class MessageDAO {

    public static boolean registerUser(String username, String password) {
        String sql = "INSERT INTO users(username, password, status) VALUES (?, ?, 'OFFLINE')";
        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public static boolean authenticateUser(String username, String password) {
        String sql = "SELECT * FROM users WHERE username = ? AND password = ?";
        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, password);
            ResultSet rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            return false;
        }
    }

    public static void updateStatus(String username, String status) {
        String sql = "UPDATE users SET status = ? WHERE username = ?";
        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, username);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void saveMessage(String username, String message) {
        saveFileMessage(username, message, null);
    }

    public static void saveFileMessage(String username, String message, String filePath) {
        String sql = "INSERT INTO messages(username, message, file_path) VALUES (?, ?, ?)";
        try (Connection con = DBConnection.getConnection();
                PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, username);
            ps.setString(2, message);
            ps.setString(3, filePath);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static String getChatHistory() {
        StringBuilder history = new StringBuilder();
        String sql = "SELECT username, message, file_path FROM messages ORDER BY id ASC LIMIT 50";
        try (Connection con = DBConnection.getConnection();
                Statement st = con.createStatement();
                ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                String user = rs.getString("username");
                String msg = rs.getString("message");
                String path = rs.getString("file_path");

                history.append(user).append(": ");
                if (path != null && !path.isEmpty()) {
                    history.append("[FILE] ");
                }
                history.append(msg).append("\n");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return history.toString();
    }
}
