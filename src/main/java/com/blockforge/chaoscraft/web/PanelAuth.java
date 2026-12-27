package com.blockforge.chaoscraft.web;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongSupplier;

/** Who may use the panel: one-time links handed out in game, and the sign-ins they turn into. */
public final class PanelAuth {
    /** How long an unused link works. */
    static final long LINK_LIFE_MS = 5 * 60_000L;
    private static final int MOST = 50;

    /** A sign-in. */
    public record Session(String id, String who, long expires) {}

    private record Link(String who, long expires) {}

    private final SecureRandom random = new SecureRandom();
    private final Map<String, Link> links = new LinkedHashMap<>();
    private final Map<String, Session> sessions = new LinkedHashMap<>();
    private final LongSupplier clock;
    private final long sessionMs;

    public PanelAuth(long sessionMs, LongSupplier clock) {
        this.sessionMs = sessionMs;
        this.clock = clock;
    }

    /** A token for a link that signs {@code who} in once. */
    public synchronized String link(String who) {
        prune();
        String token = secret();
        links.put(token, new Link(who, clock.getAsLong() + LINK_LIFE_MS));
        trim(links);
        return token;
    }

    /** Uses up a link's token. Null if it was never real, was already used or is too old. */
    public synchronized Session redeem(String token) {
        prune();
        Link link = token == null ? null : links.remove(token);
        if (link == null) return null;
        Session session = new Session(secret(), link.who(), clock.getAsLong() + sessionMs);
        sessions.put(session.id(), session);
        trim(sessions);
        return session;
    }

    public synchronized Session session(String id) {
        prune();
        return id == null ? null : sessions.get(id);
    }

    public synchronized void end(String id) {
        if (id != null) sessions.remove(id);
    }

    /** Signs everyone out and cancels unused links. Returns how many were signed in. */
    public synchronized int endAll() {
        prune();
        int count = sessions.size();
        sessions.clear();
        links.clear();
        return count;
    }

    private String secret() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private void prune() {
        long now = clock.getAsLong();
        links.values().removeIf(link -> link.expires() <= now);
        sessions.values().removeIf(session -> session.expires() <= now);
    }

    private static void trim(Map<?, ?> map) {
        Iterator<?> oldest = map.keySet().iterator();
        while (map.size() > MOST && oldest.hasNext()) {
            oldest.next();
            oldest.remove();
        }
    }
}
