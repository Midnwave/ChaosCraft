package com.blockforge.chaoscraft.modes.bloodnight;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;

/** Who has killed the giant, and what the placeholders of the other plugin say about that. */
class SlayersTest {
    private static final UUID ONE = new UUID(0, 1), TWO = new UUID(0, 2), THREE = new UUID(0, 3);
    /** Whoever has hit it so many ticks before has helped. */
    private static final int HELPED = (int) BloodSetting.HELPED.field().fallback() * 20;

    @TempDir
    Path folder;
    private File file, before;

    @BeforeEach
    void files() {
        file = folder.resolve(Slayers.FILE).toFile();
        before = folder.resolve("data.yml").toFile();
    }

    private Slayers read() {
        return new Slayers(file, before, Logger.getAnonymousLogger());
    }

    @Test
    void nobodyHasEverDoneIt() {
        Slayers slayers = read();
        assertEquals("false", slayers.placeholder(ONE, "killed"));
        assertEquals("0", slayers.placeholder(ONE, "kill_count"));
        assertEquals("0", slayers.placeholder(null, "assist_count"));
        assertEquals("", slayers.placeholder(ONE, "last_kill_time"));
        assertNull(slayers.placeholder(ONE, "spooky1"));
        assertFalse(file.exists());
    }

    @Test
    void theLastHitCountsAndWhoeverHitItJustBeforeHasHelped() {
        Slayers slayers = read();
        slayers.begin();
        slayers.hit(THREE, "Three", 100);
        slayers.hit(ONE, "One", 5000);
        slayers.hit(TWO, "Two", 5000 - HELPED + 100);
        slayers.hit(ONE, "One", 5100);
        slayers.killed(5100, HELPED, 1234, "2026-12-31");
        for (Slayers now : new Slayers[] {slayers, read()}) {
            assertEquals("1", now.placeholder(ONE, "kill_count"));
            assertEquals("0", now.placeholder(ONE, "assist_count"));
            assertEquals("One", now.placeholder(ONE, "last_killer"));
            assertEquals("1234", now.placeholder(ONE, "last_kill_time"));
            assertEquals("2026-12-31", now.placeholder(ONE, "last_session"));
            assertEquals("true", now.placeholder(TWO, "assisted"));
            assertEquals("false", now.placeholder(TWO, "killed"));
            assertEquals("0", now.placeholder(THREE, "assist_count"));
        }
    }

    /** What somebody did in another night does not count for this one. */
    @Test
    void eachNightBeginsAnew() {
        Slayers slayers = read();
        slayers.hit(TWO, "Two", 5000);
        slayers.begin();
        slayers.killed(5000, HELPED, 1, "nobody has hit it this night");
        slayers.hit(ONE, "One", 5000);
        slayers.killed(5000, HELPED, 1, "now somebody has");
        assertEquals("0", slayers.placeholder(TWO, "assist_count"));
        assertEquals("1", slayers.placeholder(ONE, "kill_count"));
    }

    @Test
    void whatTheOtherPluginKnewIsKept() throws IOException {
        Files.writeString(before.toPath(), """
                blocks:
                  sessions: {}
                players:
                  00000000-0000-0000-0000-000000000001:
                    kills: 3
                    assists: 2
                    lastKillTime: 99
                    lastSession: some-night
                    lastKiller: One
                  nobody:
                    kills: 1
                """);
        Slayers slayers = read();
        assertEquals("3", slayers.placeholder(ONE, "kill_count"));
        assertEquals("2", slayers.placeholder(ONE, "assist_count"));
        slayers.hit(TWO, "Two", 1);
        slayers.killed(1, HELPED, 2, "tonight");
        assertTrue(before.delete());
        assertEquals("3", read().placeholder(ONE, "kill_count"), "it was not written into our own file");
        assertEquals("1", read().placeholder(TWO, "kill_count"));
    }
}
