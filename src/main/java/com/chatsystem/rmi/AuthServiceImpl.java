package com.chatsystem.rmi;

import com.chatsystem.database.MessageDAO;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

public class AuthServiceImpl extends UnicastRemoteObject implements AuthService {

    public AuthServiceImpl() throws RemoteException {
        super();
    }

    @Override
    public boolean login(String username, String password) throws RemoteException {
        boolean success = MessageDAO.authenticateUser(username, password);
        if (success) {
            MessageDAO.updateStatus(username, "ONLINE");
        }
        return success;
    }

    @Override
    public boolean register(String username, String password) throws RemoteException {
        return MessageDAO.registerUser(username, password);
    }

    @Override
    public void updateStatus(String username, String status) throws RemoteException {
        MessageDAO.updateStatus(username, status);
    }
}
