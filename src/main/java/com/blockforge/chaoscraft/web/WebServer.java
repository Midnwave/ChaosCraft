package com.blockforge.chaoscraft.web;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Semaphore;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The plugin's own small web server: the panel, and the resource packs, share its one port.
 * Plain http on the JDK's built-in server, so there is nothing extra to install.
 */
public final class WebServer {

    /** Largest request body taken; the panel never sends anything near it. */
    private static final int MAX_BODY = 64 * 1024;
    private static final int MAX_AT_ONCE = 48;

    public interface Handler {
        void handle(Request request) throws Exception;
    }

    /** Thrown by a handler to answer with an error message. */
    public static final class Refused extends RuntimeException {
        private final int status;

        public Refused(int status, String message) {
            super(message);
            this.status = status;
        }

        public int status() {
            return status;
        }
    }

    private final Logger logger;
    private final Map<String, Handler> routes = new LinkedHashMap<>();
    private final Semaphore room = new Semaphore(MAX_AT_ONCE);
    private HttpServer server;
    private ExecutorService workers;

    public WebServer(Logger logger) {
        this.logger = logger;
    }

    /** Requests whose path starts with this go to this handler; the first match wins. */
    public void route(String prefix, Handler handler) {
        routes.put(prefix, handler);
    }

    public void start(String bind, int port) throws IOException {
        // Stops a client that sends its request very slowly from holding a connection open
        if (System.getProperty("sun.net.httpserver.maxReqTime") == null) {
            System.setProperty("sun.net.httpserver.maxReqTime", "30");
        }
        server = HttpServer.create(new InetSocketAddress(bind, port), 32);
        workers = Executors.newVirtualThreadPerTaskExecutor();
        server.setExecutor(workers);
        server.createContext("/", this::serve);
        server.start();
    }

    public void stop() {
        if (server != null) server.stop(0);
        if (workers != null) workers.shutdownNow();
        server = null;
        workers = null;
    }

    public boolean isRunning() {
        return server != null;
    }

    public int port() {
        return server == null ? 0 : server.getAddress().getPort();
    }

    private void serve(HttpExchange exchange) {
        Request request = new Request(exchange);
        boolean entered = room.tryAcquire();
        try (exchange) {
            if (!entered) {
                request.error(503, "Busy, try again");
                return;
            }
            secure(exchange);
            String path = request.path();
            for (Map.Entry<String, Handler> route : routes.entrySet()) {
                if (!path.startsWith(route.getKey())) continue;
                try {
                    route.getValue().handle(request);
                } catch (Refused refused) {
                    request.error(refused.status(), refused.getMessage());
                }
                return;
            }
            request.error(404, "Not found");
        } catch (IOException e) {
            // The browser or game closed the connection; nothing to do
        } catch (Exception e) {
            logger.log(Level.WARNING, "Web request " + request.path() + " failed", e);
            try {
                request.error(500, "Something went wrong; the server log has the details");
            } catch (IOException ignored) {
                // Already answered, or gone
            }
        } finally {
            if (entered) room.release();
        }
    }

    private static void secure(HttpExchange exchange) {
        var headers = exchange.getResponseHeaders();
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("X-Frame-Options", "DENY");
        headers.set("Referrer-Policy", "no-referrer");
        headers.set("Content-Security-Policy",
                "default-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; "
                        + "frame-ancestors 'none'; base-uri 'none'; form-action 'self'");
        headers.set("Cache-Control", "no-store");
    }

    /** One request and the ways to answer it. */
    public static final class Request {
        private final HttpExchange exchange;
        private boolean answered;

        Request(HttpExchange exchange) {
            this.exchange = exchange;
        }

        public String method() {
            return exchange.getRequestMethod();
        }

        public String path() {
            return exchange.getRequestURI().getPath();
        }

        public String header(String name) {
            return exchange.getRequestHeaders().getFirst(name);
        }

        public void header(String name, String value) {
            exchange.getResponseHeaders().set(name, value);
        }

        /** A value from the address's query, or null. */
        public String query(String name) {
            String raw = exchange.getRequestURI().getRawQuery();
            if (raw == null) return null;
            for (String pair : raw.split("&")) {
                int split = pair.indexOf('=');
                if (split < 0 || !pair.substring(0, split).equals(name)) continue;
                return java.net.URLDecoder.decode(pair.substring(split + 1), StandardCharsets.UTF_8);
            }
            return null;
        }

        public String cookie(String name) {
            String header = header("Cookie");
            if (header == null) return null;
            for (String part : header.split(";")) {
                int split = part.indexOf('=');
                if (split > 0 && part.substring(0, split).trim().equals(name)) return part.substring(split + 1).trim();
            }
            return null;
        }

        /** The body as a JSON object. */
        public JsonObject body() throws IOException {
            String type = header("Content-Type");
            if (type == null || !type.startsWith("application/json")) throw new Refused(415, "Send JSON");
            byte[] bytes;
            try (InputStream in = exchange.getRequestBody()) {
                bytes = in.readNBytes(MAX_BODY + 1);
            }
            if (bytes.length > MAX_BODY) throw new Refused(413, "Too much data");
            try {
                return JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (RuntimeException e) {
                throw new Refused(400, "Could not read that request");
            }
        }

        public void json(Object value) throws IOException {
            send(200, "application/json; charset=utf-8",
                    value.toString().getBytes(StandardCharsets.UTF_8));
        }

        public void error(int status, String message) throws IOException {
            JsonObject body = new JsonObject();
            body.addProperty("error", message);
            send(status, "application/json; charset=utf-8", body.toString().getBytes(StandardCharsets.UTF_8));
        }

        public void send(int status, String type, byte[] bytes) throws IOException {
            if (answered) return;
            answered = true;
            exchange.getResponseHeaders().set("Content-Type", type);
            boolean head = method().equals("HEAD");
            exchange.sendResponseHeaders(status, head || bytes.length == 0 ? -1 : bytes.length);
            if (head || bytes.length == 0) return;
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(bytes);
            }
        }

        /** Sends something that is already packed with gzip, which every browser can open by itself. */
        public void packed(String type, byte[] bytes) throws IOException {
            header("Content-Encoding", "gzip");
            send(200, type, bytes);
        }

        /** Sends a file of a known size without loading it all at once. */
        public void stream(String type, long size, InputStream from) throws IOException {
            if (answered) return;
            answered = true;
            exchange.getResponseHeaders().set("Content-Type", type);
            boolean head = method().equals("HEAD");
            exchange.sendResponseHeaders(200, head || size == 0 ? -1 : size);
            if (head || size == 0) return;
            try (OutputStream out = exchange.getResponseBody()) {
                from.transferTo(out);
            }
        }
    }
}
