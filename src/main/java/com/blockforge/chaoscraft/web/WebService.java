package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

/** Starts and stops the web server with the settings in web.yml. */
public final class WebService {

    /** The pages' files: only these are ever served. */
    private static final Map<String, String> PAGES = Map.of(
            "/", "index.html",
            "/index.html", "index.html",
            "/app.css", "app.css",
            "/app.js", "app.js",
            "/preview.js", "preview.js",
            "/favicon.svg", "favicon.svg",
            "/badges.png", "badges.png");

    private final ChaosCraftPlugin plugin;
    private WebServer server;
    private PanelAuth auth;
    private String address = "";
    private String running = "";

    public WebService(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Reads web.yml and starts, or restarts if the port or sign-in length changed. Otherwise it is
     * left running, so /cc reload does not sign everyone out.
     */
    public void start() {
        File file = new File(plugin.getDataFolder(), "web.yml");
        if (!file.exists()) writeDefaults(file);
        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

        int port = config.getInt("port", 0);
        String bind = config.getString("bind", "0.0.0.0");
        int sessionSeconds = Math.max(1, Math.min(168, config.getInt("session-hours", 12))) * 3600;
        address = config.getString("address", "").trim();

        String wanted = port + "|" + bind + "|" + sessionSeconds;
        if (isRunning() && wanted.equals(running)) return;
        stop();
        if (port <= 0 || port > 65535) return;

        running = wanted;
        auth = new PanelAuth(sessionSeconds * 1000L, System::currentTimeMillis);
        server = new WebServer(plugin.getLogger());
        PanelApi api = new PanelApi(plugin, auth, sessionSeconds);
        server.route("/api/", api::handle);
        // Resource packs are downloaded by the game, which cannot sign in
        server.route("/pack/", request -> plugin.getPackService().serve(request));
        server.route("/", this::page);
        try {
            server.start(bind, port);
            plugin.getLogger().info("[Web] Panel is on port " + port + ". Run /cc panel for a sign-in link.");
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().warning("[Web] Could not open port " + port + " (" + e.getMessage()
                    + "). The panel is off; check web.yml.");
            server = null;
            auth = null;
        }
    }

    public void stop() {
        if (server != null) server.stop();
        server = null;
        auth = null;
    }

    public boolean isRunning() {
        return server != null && server.isRunning();
    }

    /** A link that signs one person in, once. Null when the panel is off. */
    public String signInLink(String who) {
        if (!isRunning()) return null;
        // The token sits after the '#', which browsers never send in the request or write to logs
        return baseUrl() + "/#t=" + auth.link(who);
    }

    public int signOutEveryone() {
        return auth == null ? 0 : auth.endAll();
    }

    /** Where players reach the server's web port. */
    public String baseUrl() {
        String host = !address.isEmpty() ? address
                : !plugin.getServer().getIp().isEmpty() ? plugin.getServer().getIp() : "localhost";
        if (host.startsWith("http://") || host.startsWith("https://")) {
            return host.replaceAll("/+$", "");
        }
        return "http://" + host + ":" + server.port();
    }

    private void page(WebServer.Request request) throws IOException {
        String name = PAGES.get(request.path());
        if (name == null) throw new WebServer.Refused(404, "Not found");
        try (InputStream in = getClass().getResourceAsStream("/web/" + name)) {
            if (in == null) throw new WebServer.Refused(404, "Not found");
            String type = name.endsWith(".html") ? "text/html; charset=utf-8"
                    : name.endsWith(".css") ? "text/css; charset=utf-8"
                    : name.endsWith(".svg") ? "image/svg+xml"
                    : name.endsWith(".png") ? "image/png"
                    : "text/javascript; charset=utf-8";
            request.send(200, type, in.readAllBytes());
        }
    }

    private void writeDefaults(File file) {
        YamlConfiguration config = new YamlConfiguration();
        config.options().setHeader(List.of(
                "The web panel. Open it with /cc panel in game.",
                "It is plain http (not encrypted), so don't sign in on Wi-Fi you don't trust."));
        config.set("port", 0);
        config.setComments("port", List.of(
                "The port to listen on. Your host must have opened it for this server. 0 = off.",
                "On UltraServers, tick \"Unfiltered Port\" when you create it, or web pages are cut off."));
        config.set("address", "");
        config.setComments("address", List.of(
                "What you type to reach the server, used in sign-in links, for example 203.0.113.5.",
                "A full address such as https://panel.example.net also works."));
        config.set("bind", "0.0.0.0");
        config.setComments("bind", List.of("Which network address to listen on. 0.0.0.0 means all of them."));
        config.set("session-hours", 12);
        config.setComments("session-hours", List.of("How long a sign-in lasts."));
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("[Web] Could not write web.yml: " + e.getMessage());
        }
    }
}
