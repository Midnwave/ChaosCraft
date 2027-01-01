package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.NightScreen.Moment;
import com.blockforge.chaoscraft.modes.bloodnight.NightScreen.Spot;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** What Blood Night puts on the screen: always something BetterHud can draw, and nothing that flickers for whoever does not want that. */
class NightScreenTest {
    private static final int TELEPORT = 50, FLASH = 1200;
    private static final YamlConfiguration FILE = new YamlConfiguration();

    static {
        BloodConfig.complete(FILE);
    }

    private static ScreenLook look(int realTicks, boolean earlyBar) {
        return new ScreenLook(2, 10, 3, 6, realTicks, FLASH, TELEPORT, true, earlyBar, words("screen"), words("bar"), words("teleport"));
    }

    private static List<HudWord> words(String part) {
        List<String> words = FILE.getStringList("words." + part);
        assertFalse(words.isEmpty(), part);
        return HudWord.of(words);
    }

    private static NightScreen screen() {
        return new NightScreen(look(5, false), new Random(7));
    }

    private static Moment at(Phase phase, long left) {
        return new Moment(phase, left, false);
    }

    private static boolean has(Map<String, String> up, String what) {
        return ScreenCheck.has(up::get, what);
    }

    @Test
    void whateverHappensItMakesSense() {
        for (boolean calm : new boolean[]{false, true}) {
            for (Phase phase : Phase.values()) {
                for (int strength = 0; strength <= NightScreen.STRENGTHS; strength++) {
                    NightScreen screen = new NightScreen(look(5, strength % 2 == 0), new Random(strength));
                    for (int age = 0; age < 600; age++) {
                        if (age % 170 == 100) screen.teleport();
                        if (age % 130 == 50) screen.burst(1 + age % 3, 12);
                        if (age % 190 == 10) screen.shout("FOUND YOU", 15);
                        if (age % 90 == 20) screen.blink(4);
                        Map<String, String> up = screen.tick(at(phase, phase == Phase.WARNING ? -1 : 599 - age), strength, strength, calm, "Some_Player_2");
                        assertEquals("true", up.get("hud"));
                        assertNull(ScreenCheck.wrong(up::get), phase + ", tick " + age);
                    }
                }
            }
        }
        assertNull(ScreenCheck.wrong(NightScreen.NOTHING::get));
    }

    @Test
    void theClockCanBeReadForAMomentOfEachSecond() {
        NightScreen screen = screen();
        int readable = 0;
        String lastTime = "";
        for (int left = 3_019; left >= 2_820; left--) {
            Map<String, String> up = screen.tick(at(Phase.STEALTH, left), 1, 1, false, "Somebody");
            boolean first = left % 20 >= 15;
            assertEquals(first, has(up, "time"), "with " + left + " ticks left");
            assertEquals(!first, has(up, "clock"));
            if (!first) {
                assertEquals(lastTime.length(), up.get("clock").length());
                continue;
            }
            readable++;
            lastTime = up.get("time");
            assertEquals("2:" + (left / 20 - 120), lastTime);
        }
        assertEquals(50, readable, "a quarter of ten seconds");
    }

    @Test
    void theClockIsRedNearTheEndAndRightWhenItIsOver() {
        NightScreen screen = screen();
        assertEquals("0:59", screen.tick(at(Phase.CHASE, FLASH - 1), 2, 2, false, "Somebody").get("time_red"));
        assertEquals("1:00", screen.tick(at(Phase.CHASE, FLASH + 19), 2, 2, false, "Somebody").get("time"));
        assertEquals("0:00", screen.tick(at(Phase.OVER, 0), 0, 0, false, "Somebody").get("time_red"));
        assertEquals("2:00", screen.tick(new Moment(Phase.CHASE, 2_400, true), 2, 2, false, "Somebody").get("time"), "paused");
        assertEquals("10:05", screen.tick(at(Phase.CHASE, 605 * 20 + 19), 2, 2, false, "Somebody").get("time"));
        Map<String, String> warning = screen.tick(at(Phase.WARNING, -1), 0, 0, false, "Somebody");
        for (String what : List.of("title", "clock", "time", "time_red", "bar")) assertFalse(has(warning, what), what);
    }

    @Test
    void itStaysOnTheScreenWhileItTeleports() {
        NightScreen screen = screen();
        assertEquals(TELEPORT, screen.teleport());
        Set<String> words = new HashSet<>(), behind = new HashSet<>();
        int whole = 0;
        for (int age = 0; age < TELEPORT; age++) {
            assertTrue(screen.isTeleporting());
            Map<String, String> up = screen.tick(at(Phase.CHASE, 2_000 - age), 2, 2, false, "Somebody2");
            assertTrue(has(up, "screen") && has(up, "edges"), "tick " + age);
            assertEquals(0, ScreenCheck.words(up::get), "nothing else is in the way");
            assertTrue(has(up, "giant"), "it is gone for a moment");
            if (up.get("giant").equals("1")) whole++;
            behind.add(up.get("screen"));
            words.add(up.get("screen_word"));
            assertEquals(age == TELEPORT - 1, screen.arrives());
        }
        assertTrue(whole > TELEPORT / 2 && whole < TELEPORT, "it is only torn now and then");
        assertEquals(NightScreen.SCREENS, behind.size());
        assertTrue(words.size() > 10, "the word changes fast");
        assertFalse(words.stream().anyMatch(word -> word.contains("2") && !word.contains("<")), "a name with digits is not there in scratchy letters");
        Map<String, String> after = screen.tick(at(Phase.CHASE, 1_900), 1, 1, false, "Somebody2");
        assertFalse(has(after, "screen"));
        assertTrue(has(after, "static_3"), "the static is strong for a moment");
        assertFalse(screen.arrives());
    }

    @Test
    void nothingFlickersForWhoeverDoesNotWantIt() {
        NightScreen screen = new NightScreen(look(5, true), new Random(3));
        List<String> pictures = List.of("static_1", "static_2", "static_3", "noise_1", "noise_2", "noise_3", "title", "fill", "screen", "veil", "edges",
                "giant", "screen_word", "black", "bar");
        Set<List<String>> seen = new HashSet<>();
        for (int age = 0; age < 800; age++) {
            if (age == 300) screen.teleport();
            if (age % 60 == 0) screen.burst(3, 5);
            if (age % 50 == 0) screen.blink(4);
            Map<String, String> up = screen.tick(at(Phase.CHASE, 4_000 - age), 3, 3, true, "Somebody");
            seen.add(pictures.stream().map(up::get).toList());
            assertTrue(has(up, "time"), "the clock can always be read");
        }
        assertEquals(2, seen.size(), "only the teleport changes the picture");
    }

    @Test
    void wordsStayLongEnoughToReadForWhoeverIsCalm() {
        NightScreen screen = new NightScreen(look(5, true), new Random(3));
        int changes = 0;
        String before = "";
        for (int age = 0; age < 2_000; age++) {
            Map<String, String> up = screen.tick(at(Phase.CHASE, 4_000 - age), 3, 3, true, "Somebody");
            StringBuilder now = new StringBuilder();
            for (int place = 1; place <= NightScreen.SPOTS.size(); place++) now.append(up.get("word_" + place)).append(up.get("scary_" + place));
            if (!before.contentEquals(now)) changes++;
            before = now.toString();
        }
        assertTrue(changes <= 2 * 2_000 / 160 + 1, changes + " changes in 100 seconds");
    }

    /** What is too long for any place is in the middle, where most of it can be seen. */
    @Test
    void everyWordComesAndFitsWhereItIs() {
        String name = "Somebody";
        NightScreen screen = screen();
        Set<String> missing = new HashSet<>();
        words("screen").forEach(word -> missing.add(word.to(name)));
        missing.remove("");
        for (int age = 0; age < 4_000; age++) {
            Map<String, String> up = screen.tick(at(Phase.CHASE, 10_000 - age), 3, 3, false, name);
            List<Spot> taken = new ArrayList<>();
            for (int place = 1; place <= NightScreen.SPOTS.size(); place++) {
                boolean scratchy = has(up, "scary_" + place);
                if (!scratchy && !has(up, "word_" + place)) continue;
                String word = up.get((scratchy ? "scary_" : "word_") + place).replaceAll("<space:\\d+>", " ");
                missing.remove(word);
                Spot spot = NightScreen.SPOTS.get(place - 1);
                double half = word.length() * (scratchy ? 2.8 : 1.9) / 2;
                assertTrue(half <= spot.room() || spot.x() == 50, word + " at " + spot);
                for (Spot other : taken) assertTrue(Math.abs(other.y() - spot.y()) >= 20, "two words in one line");
                taken.add(spot);
            }
        }
        assertEquals(Set.of(), missing);
    }

    @Test
    void thereAreFewWordsWhileItIsFarAway() {
        int far = wordTicks(Phase.STEALTH, 1), near = wordTicks(Phase.STEALTH, 3), chase = wordTicks(Phase.CHASE, 2);
        assertTrue(far > 0 && far < near / 4, far + " and " + near);
        assertTrue(chase > 1_500, "nearly always during the chase: " + chase);
        assertEquals(0, wordTicks(Phase.SILENCE, 0));
        assertEquals(0, wordTicks(Phase.WARNING, 2));
    }

    private static int wordTicks(Phase phase, int close) {
        NightScreen screen = screen();
        int ticks = 0;
        for (int age = 0; age < 2_000; age++) if (ScreenCheck.words(screen.tick(at(phase, 9_000 - age), 1, close, false, "Somebody")::get) > 0) ticks++;
        return ticks;
    }

    @Test
    void theHealthBarFillsUpWhenTheChaseBegins() {
        NightScreen screen = screen();
        assertFalse(has(screen.tick(at(Phase.STEALTH, 5_000), 1, 1, false, "Somebody"), "bar"));
        int before = 0;
        for (int age = 0; age < 20; age++) {
            Map<String, String> up = screen.tick(at(Phase.CHASE, 4_000 - age), 2, 2, false, "Somebody");
            assertEquals("true", up.get("bar"));
            assertFalse(up.get("bar_word").contains("<"));
            int fill = Integer.parseInt(up.get("fill"));
            assertTrue(fill > before, fill + " after " + before);
            before = fill;
        }
        assertEquals(100, before);
        Set<String> fills = new HashSet<>();
        for (int age = 20; age < 40; age++) fills.add(screen.tick(at(Phase.CHASE, 4_000 - age), 2, 2, false, "Somebody").get("fill"));
        assertTrue(fills.size() > 14, "it jumps about in every tick");
    }

    /** As in Armageddon. */
    @Test
    void theWordsOnTheHealthBarChangeInEveryTick() {
        assertEquals(1, BloodSetting.BAR_TICKS.field().fallback());
        NightScreen screen = new NightScreen(new ScreenLook(2, 10, 3, 1, 5, FLASH, TELEPORT, true, true, words("screen"), words("bar"), words("teleport")), new Random(7));
        Set<String> seen = new HashSet<>();
        for (int age = 0; age < 20; age++) seen.add(screen.tick(at(Phase.CHASE, 4_000 - age), 2, 2, false, "Somebody").get("bar_word"));
        assertTrue(seen.size() >= 15, "only " + seen.size() + " words in 20 ticks");
    }

    @Test
    void wordsGetTheLettersThatHaveAllOfThem() {
        assertTrue(HudWord.of("DO NOT FIGHT").isScratchy("x"));
        assertFalse(HudWord.of("java.lang.Error").isScratchy("x"));
        assertFalse(HudWord.of("404").isScratchy("x"), "the scratchy letters have no digits");
        HudWord name = HudWord.of("%player% IS NEXT");
        assertTrue(name.isScratchy("Somebody"));
        assertEquals("SOMEBODY<space:16>IS<space:16>NEXT", name.shown("Somebody", 16));
        assertFalse(name.isScratchy("some_1"));
        assertEquals("SOME_1 IS NEXT", name.to("some_1"));
        assertEquals("Somebody moved", HudWord.of("%player% moved").to("Somebody"));
        assertEquals("REDHI", HudWord.of("<RED>HI").to("x"), "no colors or other tricks");
        assertEquals("bold", HudWord.of("%player%").to("<bold>").toLowerCase());
        assertSame(HudWord.NONE, HudWord.of(""));
        for (HudWord word : words("bar")) assertTrue(word.text().length() <= 16, word.text() + " is too long for the bar");
        for (HudWord word : words("teleport")) assertTrue(word.isScratchy("Somebody") && word.to("Somebody").length() <= 13, word.text());
    }
}
