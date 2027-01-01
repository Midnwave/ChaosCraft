package com.blockforge.chaoscraft.api.mode;

import com.blockforge.chaoscraft.api.combat.DamageForAll;
import com.blockforge.chaoscraft.web.BossFields;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** The modes' files are only made on a server, so this looks for their settings in the code that writes them. */
class ModeNotesTest {

    private static final Path SOURCE = Path.of("src/main/java/com/blockforge/chaoscraft");
    private static final String KEY = "\"([a-z][\\w.-]*)\"";
    /** Writes a value, and not null, which takes an old setting away. */
    private static final String WRITES = "(?:\\b(?:config|target|defaults|to)\\.set|\\badd)\\((?:c, )?" + KEY + ",\\s*+(?!null)";

    private static final Map<String, String> CONFIGS = Map.of("chain", "ChainConfig", "freezingice", "FreezingIceConfig",
            "devilsdream", "DevilsDreamConfig", "doom", "DoomConfig", "corruption", "CorruptionConfig",
            "tutorial", "TutorialConfig", "seer", "SeerConfig", "bluemoon", "BlueMoonConfig", "fluffy", "FluffyConfig");

    private static Set<String> find(String pattern, String source) {
        Set<String> found = new TreeSet<>();
        Matcher matcher = Pattern.compile(pattern).matcher(source);
        while (matcher.find()) found.add(matcher.group(1));
        return found;
    }

    private static String read(String file) throws IOException {
        return Files.readString(SOURCE.resolve(file));
    }

    @Test
    void everySettingOfAModeIsDescribed() throws IOException {
        for (Map.Entry<String, String> config : CONFIGS.entrySet()) {
            String mode = config.getKey();
            Set<String> settings = find(WRITES, read("modes/" + mode + "/" + config.getValue() + ".java"));
            assertTrue(settings.size() > 30, mode + ": only found " + settings);
            settings.removeAll(ModeNotes.of(mode).keySet());
            assertEquals(Set.of(), settings, mode + ": these have no description");
        }
    }

    @Test
    void whatEveryModeHasIsDescribed() throws IOException {
        String shared = read("api/mode/ModeConfig.java");
        Set<String> settings = find(WRITES, shared + read("api/dodge/DirectorSettings.java"));
        assertTrue(settings.size() > 50, "only found " + settings);
        settings.removeAll(ModeNotes.of("").keySet());
        settings.removeAll(find("setComments\\(\\s*" + KEY, shared));
        assertEquals(Set.of(), settings, "these have no description");
    }

    @Test
    void everyEffectOfTheBlueMoonIsDescribed() throws IOException {
        String source = read("modes/bluemoon/LunarGimmickManager.java");
        int start = source.indexOf("ALL_GIMMICKS");
        Set<String> effects = find("\"([a-z_]+)\"", source.substring(start, source.indexOf(");", start)));
        assertEquals(52, effects.size());
        Set<String> described = new HashSet<>(ModeNotes.of("bluemoon").keySet());
        effects.forEach(effect -> assertTrue(described.contains("gimmicks." + effect), effect));
    }

    @Test
    void noDescriptionIsTakenForAnOldOne() {
        for (String mode : CONFIGS.keySet()) {
            ModeNotes.of(mode).forEach((path, note) -> {
                assertFalse(note.isBlank(), mode + ": " + path);
                assertTrue(ModeNotes.old(path).stream().noneMatch(note::startsWith), mode + ": " + path);
            });
        }
    }

    @Test
    void modesWithATabOfTheirOwnDescribeTheirSettings() {
        for (String mode : List.of("daybreak", "bloodnight", "oblivion")) {
            assertTrue(BossFields.ownTab(mode), mode);
            Set<String> described = ModeNotes.of(mode).keySet();
            BossFields.of(mode).forEach(field -> assertFalse(described.contains(field.path()), field.path()));
        }
        for (String mode : List.of("bloodnight", "oblivion")) {
            assertFalse(ModeNotes.of(mode).containsKey("on-start-commands"), mode);
            assertFalse(ModeNotes.of(mode).containsKey("on-player-ready-commands"), mode);
        }
        assertFalse(BossFields.ownTab("bluemoon"));
    }

    @Test
    void oneDamageForAllCountsForTheGiantToo() {
        for (String mode : List.of("chain", "bloodnight")) {
            YamlConfiguration file = new YamlConfiguration();
            DamageForAll.addTo(file);
            file.setComments(DamageForAll.ENABLED, List.of("Every hit of every attack does a random amount between the numbers below,",
                    "instead of what each attack is set to. Bosses, mobs, lava and the like keep their own damage."));
            assertTrue(ModeNotes.describe(mode, file), mode);
            List<String> now = file.getComments(DamageForAll.ENABLED);
            assertEquals(1, now.size(), mode + ": " + now);
            assertEquals(mode.equals("bloodnight"), now.getFirst().contains("the giant"), mode + ": " + now);
        }
    }

    @Test
    void aFileThatIsThereIsDescribedOnce() {
        YamlConfiguration file = new YamlConfiguration();
        ModeNotes.of("fluffy").keySet().forEach(path -> file.set(path, 7));
        file.setComments("world", List.of("Ours"));
        file.setComments("timer.max-seconds", List.of("Maximum timer value (seconds) allowed", "Ours as well"));
        assertTrue(ModeNotes.describe("fluffy", file));
        ModeNotes.of("fluffy").keySet().forEach(path -> {
            assertTrue(Notes.has(file, path), path);
            assertEquals(7, file.getInt(path), path);
        });
        assertEquals(List.of("Ours"), file.getComments("world"));
        assertEquals(List.of(ModeNotes.of("fluffy").get("timer.max-seconds"), "Ours as well"),
                file.getComments("timer.max-seconds"));
        assertFalse(ModeNotes.describe("fluffy", file), "nothing is left to do");
    }
}
