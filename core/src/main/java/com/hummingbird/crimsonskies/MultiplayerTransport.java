package com.hummingbird.crimsonskies;

/**
 * Small transport boundary for real-time multiplayer.
 *
 * The shared game only deals in JSON messages. Browser builds provide a
 * WebSocket implementation backed by Cloudflare Durable Object rooms.
 */
public interface MultiplayerTransport {
    void connect();
    void send(String message);
    String poll();
    boolean isConnected();
    String status();
    String room();
    void close();
}
