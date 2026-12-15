package com.hummingbird.crimsonskies.web;

import com.hummingbird.crimsonskies.MultiplayerTransport;
import org.teavm.jso.JSBody;

/**
 * Browser WebSocket adapter. TeaVM JSO is supported by both JS and Wasm GC.
 */
public final class CloudflareMultiplayerTransport implements MultiplayerTransport {
    private static final String ENDPOINT =
        "wss://crimson-skies-multiplayer.humming6ird-9.workers.dev/room/";

    @Override
    public void connect() {
        openSocket(ENDPOINT + encodeRoom(room()));
    }

    @Override
    public void send(String message) {
        sendNative(message);
    }

    @Override
    public String poll() {
        return pollNative();
    }

    @Override
    public boolean isConnected() {
        return "ONLINE".equals(status());
    }

    @Override
    public String status() {
        return statusNative();
    }

    @Override
    public String room() {
        return roomNative();
    }

    @Override
    public void close() {
        closeNative();
    }

    private static String encodeRoom(String room) {
        // roomNative() already restricts the alphabet to URL-safe characters.
        return room;
    }

    @JSBody(script = "var raw = new URLSearchParams(window.location.search).get('room') || 'public';"
        + "return /^[a-zA-Z0-9_-]{1,32}$/.test(raw) ? raw.toLowerCase() : 'public';")
    private static native String roomNative();

    @JSBody(params = { "url" }, script = "var state = window.__crimsonSkiesMP;"
        + "if (state && state.socket && state.socket.readyState < 2) return;"
        + "state = window.__crimsonSkiesMP = { socket: null, inbox: [], status: 'CONNECTING' };"
        + "var socket = new WebSocket(url); state.socket = socket;"
        + "socket.onopen = function() { state.status = 'ONLINE'; };"
        + "socket.onmessage = function(event) { state.inbox.push(String(event.data)); };"
        + "socket.onerror = function() { state.status = 'ERROR'; };"
        + "socket.onclose = function() { state.status = 'OFFLINE'; };")
    private static native void openSocket(String url);

    @JSBody(params = { "message" }, script = "var state = window.__crimsonSkiesMP;"
        + "if (state && state.socket && state.socket.readyState === 1) state.socket.send(message);")
    private static native void sendNative(String message);

    @JSBody(script = "var state = window.__crimsonSkiesMP;"
        + "return state && state.inbox ? state.inbox.splice(0).join('\\n') : '';")
    private static native String pollNative();

    @JSBody(script = "var state = window.__crimsonSkiesMP;"
        + "return state && state.socket && state.socket.readyState === 1 ? 'ONLINE' : "
        + "(state && state.status ? state.status : 'CONNECTING');")
    private static native String statusNative();

    @JSBody(script = "var state = window.__crimsonSkiesMP;"
        + "if (state && state.socket) state.socket.close();")
    private static native void closeNative();
}
