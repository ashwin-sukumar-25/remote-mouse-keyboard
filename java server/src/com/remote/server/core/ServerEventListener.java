package com.remote.server.core;

public interface ServerEventListener {
    void onServerStarted(int tcpPort, int udpPort);
    void onServerStopped();
    void onClientConnected(ClientSession client);
    void onClientDisconnected(ClientSession client);
    void onCommandExecuted(String clientIp, String commandCategory, String commandDetail);
    void onLogMessage(String level, String category, String message);
    void onError(String message, Throwable t);
}
