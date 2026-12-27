package com.blockforge.chaoscraft.web;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/** Who gets in, and what is turned away, checked against the real server on this computer. */
class PanelSecurityTest {
    private final AtomicLong now = new AtomicLong(1_000_000);
    private final PanelAuth auth = new PanelAuth(60_000, now::get);
    private final HttpClient client = HttpClient.newHttpClient();
    private WebServer server;
    private String base;

    @BeforeEach
    void start() throws Exception {
        server = new WebServer(Logger.getLogger("panel-test"));
        // No plugin: everything checked here has to be refused before the game is ever touched
        server.route("/api/", new PanelApi(null, auth, 60)::handle);
        server.start("127.0.0.1", 0);
        base = "http://127.0.0.1:" + server.port();
    }

    @AfterEach
    void stop() {
        server.stop();
    }

    private HttpRequest.Builder to(String path) {
        return HttpRequest.newBuilder(URI.create(base + path));
    }

    private HttpRequest.Builder post(String path, String body) {
        return to(path).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body));
    }

    private HttpResponse<String> send(HttpRequest.Builder request) throws Exception {
        return client.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void aLinkSignsInOnceAndOnlyForAWhile() {
        String token = auth.link("Alex");
        PanelAuth.Session session = auth.redeem(token);
        assertNotNull(session);
        assertEquals("Alex", session.who());
        assertNull(auth.redeem(token), "a link must work only once");
        assertNull(auth.redeem("made-up"));
        assertNull(auth.redeem(null));

        String unused = auth.link("Alex");
        now.addAndGet(PanelAuth.LINK_LIFE_MS);
        assertNull(auth.redeem(unused), "an old link must stop working");
        assertNull(auth.session(session.id()), "a sign-in must run out");
    }

    @Test
    void signingOutEndsIt() {
        PanelAuth.Session one = auth.redeem(auth.link("Alex"));
        PanelAuth.Session two = auth.redeem(auth.link("Sam"));
        auth.end(one.id());
        assertNull(auth.session(one.id()));
        assertNotNull(auth.session(two.id()));
        String waiting = auth.link("Kim");
        assertEquals(1, auth.endAll());
        assertNull(auth.session(two.id()));
        assertNull(auth.redeem(waiting), "unused links are cancelled too");
    }

    @Test
    void nothingIsReadWithoutSigningIn() throws Exception {
        for (String path : new String[]{"/api/state", "/api/mode?id=chain", "/api/settings?mode=chain",
                "/api/preview?id=ring_ripple"}) {
            assertEquals(401, send(to(path)).statusCode(), path);
        }
        assertEquals(401, send(to("/api/state").header("Cookie", "cc_panel=guess")).statusCode());
    }

    @Test
    void changesNeedThePanelsOwnPage() throws Exception {
        assertEquals(403, send(post("/api/setting", "{}")).statusCode(), "without the panel's header");
        assertEquals(403, send(post("/api/setting", "{}").header("X-CC-Panel", "1")
                .header("Origin", "http://elsewhere.example")).statusCode(), "from another site");
        assertEquals(401, send(post("/api/setting", "{}").header("X-CC-Panel", "1")
                .header("Origin", base)).statusCode(), "from the panel, but not signed in");
        assertEquals(401, send(post("/api/login", "{\"token\":\"wrong\"}").header("X-CC-Panel", "1")).statusCode());
        assertEquals(405, send(to("/api/state").DELETE()).statusCode());
    }

    @Test
    void oddRequestsAreTurnedAway() throws Exception {
        assertEquals(415, send(to("/api/login").header("X-CC-Panel", "1")
                .POST(HttpRequest.BodyPublishers.ofString("token=x"))).statusCode());
        assertEquals(400, send(post("/api/login", "not json").header("X-CC-Panel", "1")).statusCode());
        assertEquals(413, send(post("/api/login", "{\"token\":\"" + "a".repeat(70_000) + "\"}")
                .header("X-CC-Panel", "1")).statusCode());
        assertEquals(404, send(to("/somewhere-else")).statusCode());
    }

    @Test
    void everyAnswerCarriesTheProtectiveHeaders() throws Exception {
        HttpResponse<String> response = send(to("/api/state"));
        assertTrue(response.headers().firstValue("Content-Security-Policy").orElse("").contains("default-src 'self'"));
        assertEquals("nosniff", response.headers().firstValue("X-Content-Type-Options").orElse(""));
        assertEquals("DENY", response.headers().firstValue("X-Frame-Options").orElse(""));
        assertEquals("no-referrer", response.headers().firstValue("Referrer-Policy").orElse(""));
    }
}
