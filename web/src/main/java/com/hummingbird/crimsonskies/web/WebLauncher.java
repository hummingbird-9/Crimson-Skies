package com.hummingbird.crimsonskies.web;

import com.github.xpenatan.gdx.teavm.backends.web.WebApplication;
import com.github.xpenatan.gdx.teavm.backends.web.WebApplicationConfiguration;
import com.hummingbird.crimsonskies.CrimsonSkiesGame;

public final class WebLauncher {
    private WebLauncher() {
    }

    public static void main(String[] args) {
        WebApplicationConfiguration config = new WebApplicationConfiguration();
        config.width = 0;
        config.height = 0;
        config.useGL30 = true;
        config.powerPreference = "high-performance";
        new WebApplication(new CrimsonSkiesGame(new CloudflareMultiplayerTransport()), config);
    }
}
