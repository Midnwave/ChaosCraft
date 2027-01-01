package com.blockforge.chaoscraft.services.badges;

import com.blockforge.chaoscraft.api.mode.Notes;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.imageio.ImageIO;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Instant;
import java.time.ZoneId;
import java.util.*;
import java.util.logging.Handler;
import java.util.logging.LogRecord;
import java.util.logging.Logger;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.jupiter.api.Assertions.*;

class BadgesTest {

    private static final ZoneId ZONE = ZoneId.of("America/Chicago");
    private static BadgeIcons icons;

    @TempDir
    Path folder;

    /** What was logged, so a test can say nothing should have been. */
    private final List<String> logged = new ArrayList<>();
    private final Logger log = quiet(logged);

    @BeforeAll
    static void readIcons() throws IOException {
        icons = BadgeIcons.read();
    }

    private static Logger quiet(List<String> into) {
        Logger log = Logger.getAnonymousLogger();
        log.setUseParentHandlers(false);
        log.addHandler(new Handler() {
            @Override
            public void publish(LogRecord record) {
                into.add(record.getMessage());
            }

            @Override
            public void flush() {
            }

            @Override
            public void close() {
            }
        });
        return log;
    }

    private BadgeStore store() {
        return new BadgeStore(folder.toFile(), log, icons, ZONE);
    }

    private static Badge parse(Object... pairs) {
        Map<String, Object> map = new HashMap<>(Map.of("name", "Test"));
        for (int i = 0; i < pairs.length; i += 2) map.put((String) pairs[i], pairs[i + 1]);
        return Badge.parse("test", map, ZONE, icons.ids());
    }

    // ---- The badges to start with ----

    @Test
    void everyBadgeToStartWithWorks() throws IOException {
        BadgeStore store = store();
        assertTrue(store.load(), "a new list was made");
        assertEquals(List.of(), logged, "nothing was skipped");
        assertTrue(store.all().size() >= 30, "there are " + store.all().size());

        JsonObject modes = JsonParser.parseReader(new InputStreamReader(
                resource("/web/modes.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        for (String mode : modes.keySet()) {
            boolean show = modes.getAsJsonObject(mode).has("show");
            assertEquals(show ? 0 : 1, store.all().stream().filter(b -> b.ofMode() && b.mode().equals(mode)).count(),
                    "one badge for surviving " + mode + ", and none when there is nothing to survive");
        }
        for (Badge badge : store.all()) {
            assertTrue(badge.mode().isEmpty() || modes.has(badge.mode()), badge.id() + " is about a mode there is");
            assertFalse(badge.description().isEmpty(), badge.id() + " says what it is");
        }
        Instant later = Instant.parse("2030-01-01T00:00:00Z");
        for (String old : List.of("calamity_event_1", "calamity_event_2", "blue_moon_event_2023", "hallows_2023",
                "hallows_2024", "anniversary_2024", "april_fools_2025")) {
            assertNotNull(store.get(old), old + " is still there");
            assertTrue(store.get(old).over(later), old + " cannot be earned");
            assertEquals(Badge.Group.LIMITED, store.get(old).group());
        }
    }

    @Test
    void savingKeepsEveryBadgeAsItWas() {
        BadgeStore store = store();
        store.load();
        List<Badge> before = List.copyOf(store.all());
        BadgeStore again = store();
        assertFalse(again.load(), "the file was already there");
        assertEquals(before, List.copyOf(again.all()));
        assertEquals(store.options(), again.options());
        assertEquals(List.of(), logged);
    }

    @Test
    void theFileSaysWhatItsSettingsDo() throws Exception {
        store().load();
        File file = folder.resolve("badges.yml").toFile();
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        for (String path : List.of("version", "badges", "options.sound", "options.announce-from", "options.show-by-name",
                "options.count-stopped-rounds")) {
            assertTrue(Notes.has(yaml, path), path + " has no description");
            yaml.setComments(path, null);
        }
        yaml.save(file);
        store().load();
        assertTrue(Notes.has(YamlConfiguration.loadConfiguration(file), "options.sound"), "a file that is there gets them too");
    }

    @Test
    void theOldListIsKeptNextToTheNewOne() throws IOException {
        String old = "config-version: 1\nsound-on-grant: minecraft:chaoscraft.badgegrant\nbadges:\n  fish:\n    display-name: Fish\n";
        Files.writeString(folder.resolve("badges.yml"), old);
        BadgeStore store = store();
        assertTrue(store.load());
        assertEquals(old, Files.readString(folder.resolve("badges-old.yml")));
        assertEquals("minecraft:chaoscraft.badgegrant", store.options().sound());
        assertNull(store.get("fish"));
        assertNotNull(store.get("blue_moon"));
    }

    @Test
    void aFileWithAMistakeIsNeverWrittenOver() throws IOException {
        String broken = "version: 2\nbadges: [\n";
        Files.writeString(folder.resolve("badges.yml"), broken);
        BadgeStore store = store();
        assertFalse(store.load());
        assertNotNull(store.save(parse()), "saving is refused");
        assertEquals(broken, Files.readString(folder.resolve("badges.yml")));
    }

    @Test
    void oneBadBadgeDoesNotLoseTheOthers() throws IOException {
        Files.writeString(folder.resolve("badges.yml"), """
                version: 2
                badges:
                  good: {name: Good, icon: star}
                  bad: {name: Bad, how: magic, icon: star}
                """);
        BadgeStore store = store();
        store.load();
        assertNotNull(store.get("good"));
        assertNull(store.get("bad"));
        assertNull(store.save(parse("name", "Third")), "saved");
        assertTrue(Files.readString(folder.resolve("badges.yml")).contains("magic"), "the bad one is still in the file");
        assertNull(store.delete("good"));
        assertNull(store.get("good"));
    }

    // ---- One badge ----

    @Test
    void datesAreReadInEveryWayTheyCanBeWritten() {
        Instant evening = Instant.parse("2027-01-01T00:00:00Z"); // 18:00 in Chicago
        assertEquals(evening, parse("from", "2026-12-31 18:00").from());
        assertEquals(evening, parse("from", "2026-12-31T18:00").from());
        assertEquals(evening, parse("from", "2027-01-01T00:00:00.000Z").from());
        Instant midnight = Instant.parse("2026-12-31T06:00:00Z");
        assertEquals(midnight, parse("from", "2026-12-31").from());
        // YAML turns a bare date into this
        assertEquals(midnight, parse("from", Date.from(Instant.parse("2026-12-31T00:00:00Z"))).from());
        assertNull(parse("from", "").from());
        assertThrows(IllegalArgumentException.class, () -> parse("from", "tomorrow"));
        assertThrows(IllegalArgumentException.class, () -> parse("from", "2027-01-02", "until", "2027-01-01"));
    }

    @Test
    void aLimitedBadgeOpensAndCloses() {
        Badge badge = parse("how", "join", "from", "2026-12-31", "until", "2027-01-04");
        Instant before = badge.from().minusSeconds(3 * 3600);
        assertFalse(badge.open(before));
        assertEquals("Starts in 3 hours", badge.timing(before));
        assertTrue(badge.open(badge.from()));
        assertEquals("Only 4 days left", badge.timing(badge.from()));
        assertEquals("Only 1 minute left", badge.timing(badge.until().minusSeconds(20)));
        assertFalse(badge.open(badge.until()));
        assertTrue(badge.over(badge.until()));
        assertEquals("Unobtainable", badge.timing(badge.until()));
        assertFalse(parse("closed", true).open(before));
        assertEquals("", parse().timing(before));
    }

    @Test
    void badSettingsAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> parse("how", "survive", "amount", 0));
        assertThrows(IllegalArgumentException.class, () -> parse("how", "survive", "amount", 2.5));
        assertThrows(IllegalArgumentException.class, () -> parse("how", "survive", "amount", "many"));
        assertThrows(IllegalArgumentException.class, () -> parse("how", "placeholder", "placeholder", "money"));
        assertThrows(IllegalArgumentException.class, () -> parse("rarity", "shiny"));
        assertThrows(IllegalArgumentException.class, () -> parse("icon", "../../x"));
        assertThrows(IllegalArgumentException.class, () -> parse("color", "red"));
        assertThrows(IllegalArgumentException.class, () -> parse("name", " "));
        assertThrows(IllegalArgumentException.class, () -> parse("name", "two\nlines"));
        assertEquals("night_owl_2", Badge.idFor(" Night Owl, 2! "));
    }

    @Test
    void whatToDoReadsLikeASentence() {
        assertEquals("Survive Blue Moon",
                parse("how", "survive", "mode", "bluemoon", "amount", 1).task(mode -> "Blue Moon"));
        assertEquals("Survive 10 modes", parse("how", "survive", "amount", 10).task(mode -> mode));
        assertEquals("Survive Blue Moon 5 times",
                parse("how", "survive", "mode", "bluemoon", "amount", 5).task(mode -> "Blue Moon"));
        assertEquals("Get through 2,500 attacks unhurt during modes",
                parse("how", "dodge", "amount", 2500).task(mode -> mode));
        assertEquals("Beat the boss of The Seer", parse("how", "boss", "mode", "seer", "amount", 1).task(mode -> "The Seer"));
        for (How how : How.values()) {
            String task = parse("how", how.id(), "placeholder", "%x%").task(mode -> mode);
            assertFalse(task.isBlank(), how.id());
            assertFalse(task.contains("round"), task);
        }
    }

    // ---- A round ----

    @Test
    void theRoundIsCountedPerPlayer() {
        UUID early = new UUID(0, 1);
        UUID late = new UUID(0, 2);
        UUID boss = new UUID(0, 3);
        RoundTally round = new RoundTally();
        for (int i = 0; i < 100; i++) round.second(i < 60 ? List.of(early) : List.of(early, late));
        assertTrue(round.played(early));
        assertFalse(round.played(late), "40 of 100 seconds is not half");
        assertEquals(1, round.players());

        assertEquals(1, round.dodged(early));
        assertEquals(2, round.dodged(early));
        assertEquals(2, round.untouched(early));
        round.hit(early);
        assertEquals(1, round.dodged(early), "the row starts again");
        assertEquals(0, round.untouched(early));

        round.fought(early, boss);
        assertEquals(Set.of(), round.beat(late));
        assertEquals(Set.of(early), round.beat(boss));
        assertEquals(Set.of(), round.beat(boss), "only once");
    }

    // ---- Who has what ----

    @Test
    void badgesAreRememberedAcrossRestarts() throws SQLException {
        File file = folder.resolve("data/badges.db").toFile();
        UUID ann = UUID.randomUUID();
        UUID bo = UUID.randomUUID();
        try (BadgeRecords records = new BadgeRecords(file, log)) {
            records.seen(ann, "Ann");
            records.seen(bo, "Bo");
            records.add(ann, "chain", 1000, null, true);
            records.add(ann, "helper", 2000, "Staff", false);
            records.add(bo, "chain", 3000, null, true);
            records.progress(ann, "survivor", new BadgeRecords.Progress("survive:", 4));
            records.wear(ann, "chain");
        }
        try (BadgeRecords records = new BadgeRecords(file, log)) {
            BadgeRecords.Shelf shelf = records.load(ann);
            assertEquals(List.of("chain", "helper"), List.copyOf(shelf.owned.keySet()), "oldest first");
            assertEquals(List.of("helper"), shelf.news, "still has to hear about it");
            assertEquals(Set.of("helper"), shelf.given, "only the one the staff gave");
            assertEquals(new BadgeRecords.Progress("survive:", 4), shelf.progress.get("survivor"));
            assertEquals("chain", shelf.worn);
            assertEquals(1.0, records.share("chain"));
            assertEquals(0.5, records.share("helper"));
            assertEquals(ann, records.find("aNN"));
            assertNull(records.find("Cy"));
            assertEquals(List.of("Ann", "Bo"), records.holders("chain", 10).stream().map(BadgeService.Holder::name).toList());

            records.earned(ann, "helper", 4000);
            shelf = records.load(ann);
            assertEquals(Set.of(), shelf.given, "earned it after all");
            assertEquals(Map.of("chain", 1000L, "helper", 4000L), shelf.owned);
            assertNull(records.holders("helper", 10).getFirst().by());

            records.told(ann);
            records.remove(ann, "chain");
            shelf = records.load(ann);
            assertEquals(Set.of("helper"), shelf.owned.keySet());
            assertNull(shelf.worn, "nobody wears a badge they do not have");
            assertEquals(List.of(), shelf.news);
            records.forget("helper");
            assertEquals(Map.of(), records.load(ann).owned);
            assertEquals(0, records.count("helper"));
        }
        assertEquals(List.of(), logged);
    }

    @Test
    void badgesFromBeforeAreStillThere() throws SQLException {
        File file = folder.resolve("badges.db").toFile();
        UUID ann = UUID.randomUUID();
        try (var old = DriverManager.getConnection("jdbc:sqlite:" + file.getAbsolutePath()); Statement sql = old.createStatement()) {
            sql.execute("CREATE TABLE player_badges (player_uuid TEXT NOT NULL, badge_id TEXT NOT NULL, "
                    + "earned_at INTEGER NOT NULL, PRIMARY KEY (player_uuid, badge_id))");
            sql.execute("INSERT INTO player_badges VALUES ('" + ann + "', 'blue_moon', 5)");
        }
        try (BadgeRecords records = new BadgeRecords(file, log)) {
            BadgeRecords.Shelf shelf = records.load(ann);
            assertEquals(Map.of("blue_moon", 5L), shelf.owned);
            assertEquals(List.of(), shelf.news, "they knew already");
            assertEquals(Set.of(), shelf.given);
            assertEquals(1, records.count("blue_moon"));
        }
        assertEquals(List.of(), logged);
    }

    // ---- The pictures ----

    @Test
    void everyPictureIsInThePackAndOnTheSheet() throws IOException {
        Map<String, byte[]> pack = new HashMap<>();
        try (ZipInputStream zip = new ZipInputStream(resource("/badges/pack.zip"))) {
            for (ZipEntry entry; (entry = zip.getNextEntry()) != null; ) pack.put(entry.getName(), zip.readAllBytes());
        }
        assertTrue(pack.containsKey("pack.mcmeta"));
        String font = new String(pack.get("assets/minecraft/font/default.json"), StandardCharsets.UTF_8);
        StringBuilder letters = new StringBuilder();
        for (var provider : JsonParser.parseString(font).getAsJsonObject().getAsJsonArray("providers")) {
            provider.getAsJsonObject().getAsJsonArray("chars").forEach(row -> letters.append(row.getAsString()));
        }

        List<Rarity> looks = new ArrayList<>(List.of(Rarity.values()));
        looks.add(null);
        Set<String> used = new HashSet<>();
        for (BadgeIcons.Icon icon : icons.all()) {
            for (Rarity look : looks) {
                String model = BadgeIcons.model(icon, look).getKey();
                assertTrue(pack.containsKey("assets/chaoscraft/items/" + model + ".json"), model);
                if (look == null) continue;
                String letter = BadgeIcons.letter(icon, look);
                assertTrue(letters.indexOf(letter) >= 0, "no letter for " + model);
                assertTrue(used.add(letter), "two pictures share the letter of " + model);
            }
        }
        var sheet = ImageIO.read(new ByteArrayInputStream(resource("/web/badges.png").readAllBytes()));
        assertEquals(16 * looks.size(), sheet.getWidth());
        assertEquals(16 * icons.all().size(), sheet.getHeight());
    }

    private static InputStream resource(String path) {
        InputStream in = BadgesTest.class.getResourceAsStream(path);
        assertNotNull(in, path + " is in the jar");
        return in;
    }
}
