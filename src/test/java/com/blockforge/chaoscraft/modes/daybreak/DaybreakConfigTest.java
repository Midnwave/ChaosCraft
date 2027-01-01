package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.web.BossFields;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** The list every Daybreak setting comes from, and the file made from it. */
class DaybreakConfigTest {

    @Test
    void everySettingIsExplainedAndCanBeChangedOnThePanel() {
        YamlConfiguration file = new YamlConfiguration();
        DaybreakConfig.fill(file);
        Set<String> paths = new HashSet<>();
        for (SunSetting setting : SunSetting.values()) {
            BossFields.Field field = setting.field();
            assertTrue(paths.add(field.path()), field.path() + " is there twice");
            assertFalse(field.label().isBlank(), field.path());
            assertFalse(field.help().isBlank(), field.path() + " has no description");
            assertTrue(field.min() < field.max(), field.path());
            assertTrue(field.fallback() >= field.min() && field.fallback() <= field.max(), field.path());
            assertFalse(file.getComments(field.path()).isEmpty(), field.path() + " has no comment");
            assertEquals(field.fallback(), setting.read(file), 1e-9, field.path() + " is read back");

            Object now = BossFields.value(file, field);
            assertNull(BossFields.check(field, now), field.path());
            // The panel cannot change paths that look like they run something
            for (String word : List.of("command", "script", "actions")) {
                assertFalse(field.path().contains(word), field.path());
            }
        }
    }

    @Test
    void numbersOutOfRangeAreHeldInside() {
        YamlConfiguration file = new YamlConfiguration();
        file.set(SunSetting.LENGTH.path(), 999999);
        assertEquals(3600, SunSetting.LENGTH.read(file));
        file.set(SunSetting.LENGTH.path(), -5);
        assertEquals(60, SunSetting.LENGTH.read(file));
    }

    /** "world" and "world.something" cannot both be settings: the one is then a group with the other in it. */
    @Test
    void noSettingIsTheGroupOfAnother() {
        List<String> paths = new ArrayList<>();
        for (SunSetting setting : SunSetting.values()) paths.add(setting.path());
        for (DaybreakConfig.Text text : DaybreakConfig.Text.values()) paths.add(text.path);
        paths.add(SunBlocks.SECTION);
        for (SupplyTable.Of of : SupplyTable.Of.values()) paths.add(of.section);
        for (String path : paths) {
            assertEquals(1, paths.stream().filter(path::equals).count(), path + " is there twice");
            for (String other : paths) assertFalse(other.startsWith(path + "."), other + " is inside " + path);
        }
    }

    @Test
    void everyWordIsReadBackAsItWasWritten() {
        YamlConfiguration file = new YamlConfiguration();
        DaybreakConfig.fill(file);
        // As the first version wrote it
        file.set("world.heal-blocks-per-tick", 800);
        assertTrue(DaybreakConfig.words(file));
        for (DaybreakConfig.Text text : DaybreakConfig.Text.values()) assertEquals(text.usual, file.getString(text.path), text.path);
        assertEquals("", file.getString("world"), "empty means the main world");
        file.set("world", "elsewhere");
        assertFalse(DaybreakConfig.words(file), "nothing is missing any more");
        assertEquals("elsewhere", file.getString("world"));
    }

    @Test
    void whoComesInWhilePreparingSeesOneTimer() {
        YamlConfiguration file = new YamlConfiguration();
        DaybreakConfig.fill(file);
        List<String> now = file.getStringList("on-player-ready-commands");
        assertTrue(now.indexOf("wait 45") < now.indexOf("betterhud hud a %player% daybreak_timer_static"), now.toString());
        assertFalse(DaybreakConfig.renew(file), "it is new already");

        file.set("on-player-ready-commands", List.of("biome spoof %player% daybreak",
                "wait %chaoscraft_daybreak_prepare_ticks%", "betterhud hud a %player% daybreak_timer_static"));
        assertTrue(DaybreakConfig.renew(file));
        assertEquals(now, file.getStringList("on-player-ready-commands"));

        List<String> own = List.of("say hello");
        file.set("on-player-ready-commands", own);
        assertFalse(DaybreakConfig.renew(file), "what staff wrote stays");
        assertEquals(own, file.getStringList("on-player-ready-commands"));
    }

    @Test
    void anOlderFileGetsMoreAttacksUnlessStaffPickedTheirOwn() {
        YamlConfiguration file = new YamlConfiguration();
        DaybreakConfig.fill(file);
        file.set("config-version", 2);
        file.set(SunSetting.ATTACK_PAUSE.path(), 14.0);
        file.set(SunSetting.ATTACKS_MOST.path(), 1);
        file.set(SunSetting.ATTACK_FIRST.path(), 40.0);
        file.set(DaybreakConfig.OLD_LIMIT, 3_000_000);
        assertTrue(DaybreakConfig.renew(file));
        assertEquals(SunSetting.ATTACK_PAUSE.field().fallback(), file.getDouble(SunSetting.ATTACK_PAUSE.path()));
        assertEquals(SunSetting.ATTACKS_MOST.field().fallback(), file.getInt(SunSetting.ATTACKS_MOST.path()));
        assertEquals(40, file.getDouble(SunSetting.ATTACK_FIRST.path()), "what staff picked stays");
        assertFalse(file.contains(DaybreakConfig.OLD_LIMIT), "there is no limit any more");

        // Only once: whoever wants it as it was can have it
        file.set(SunSetting.ATTACK_PAUSE.path(), 14.0);
        assertFalse(DaybreakConfig.renew(file));
        assertEquals(14, file.getDouble(SunSetting.ATTACK_PAUSE.path()));
        DaybreakConfig.BEFORE.values().forEach(old -> old.forEach((setting, was) ->
                assertNotEquals(was, setting.field().fallback(), setting.path())));

        // What was picked with the newer numbers in the file already is no leftover of the older ones
        file.set("config-version", 3);
        assertTrue(DaybreakConfig.renew(file));
        assertEquals(14, file.getDouble(SunSetting.ATTACK_PAUSE.path()));
    }

    /** Staying in one place was not worth much until version 6. */
    @Test
    void anOlderFileGetsTheSunThatMindsWhoStays() {
        YamlConfiguration file = new YamlConfiguration();
        DaybreakConfig.fill(file);
        file.set("config-version", 5);
        file.set(SunSetting.CAMP_SECONDS.path(), 90.0);
        file.set(SunSetting.CAMP_REACH.path(), 12.0);
        file.set(SunSetting.CAMP_SPEED.path(), 1.5);
        assertTrue(DaybreakConfig.renew(file));
        assertEquals(60, file.getDouble(SunSetting.CAMP_SECONDS.path()));
        assertEquals(12, file.getDouble(SunSetting.CAMP_REACH.path()), "what staff picked stays");
        assertEquals(3, file.getDouble(SunSetting.CAMP_SPEED.path()));
        assertFalse(DaybreakConfig.renew(file), "only once");
    }

    @Test
    void theColorsOfTheDayWaitForTheSun() {
        YamlConfiguration file = new YamlConfiguration();
        DaybreakConfig.fill(file);
        List<String> start = file.getStringList("on-start-commands"), ready = file.getStringList("on-player-ready-commands");
        assertTrue(start.indexOf("done") < start.indexOf("biome spoof all daybreak"), start.toString());
        assertEquals("wait %chaoscraft_daybreak_prepare_ticks%", ready.getFirst());

        // As it was until version 3, with a line that staff have added
        file.set("config-version", 3);
        file.set("on-start-commands", List.of("effect clear @a minecraft:night_vision", "biome spoof all daybreak", "say soon",
                "wait %chaoscraft_daybreak_prepare_ticks%", "done", "say now"));
        file.set("on-player-ready-commands", List.of("biome spoof %player% daybreak", "wait %chaoscraft_daybreak_prepare_ticks%",
                "wait 45", "betterhud hud a %player% daybreak_timer_static"));
        assertTrue(DaybreakConfig.renew(file));
        assertEquals(List.of("effect clear @a minecraft:night_vision", "say soon", "wait %chaoscraft_daybreak_prepare_ticks%", "done",
                "biome spoof all daybreak", "say now"), file.getStringList("on-start-commands"));
        assertEquals(ready, file.getStringList("on-player-ready-commands"));
        assertFalse(DaybreakConfig.renew(file), "only once");
    }

    @Test
    void anOlderFileLearnsAboutTintedGlass() {
        YamlConfiguration file = new YamlConfiguration();
        DaybreakConfig.fill(file);
        file.set("config-version", 1);
        SunBlocks.write(file, java.util.Map.of("*GLASS*", 2.0, "BRICKS", 99.0));
        SupplyTable.write(file, SupplyTable.Of.CRATE, List.of(new SupplyTable.Row("BRICKS", 1, 2, 0.5)));
        assertTrue(DaybreakConfig.renew(file));
        SunBlocks blocks = new SunBlocks(SunBlocks.read(file), 10);
        assertEquals(50, blocks.of("TINTED_GLASS").seconds());
        assertEquals(2, blocks.of("RED_STAINED_GLASS").seconds());
        assertEquals(99, blocks.of("BRICKS").seconds(), "what staff picked stays");
        assertEquals(List.of("BRICKS", "TINTED_GLASS"), SupplyTable.read(file, SupplyTable.Of.CRATE).stream().map(SupplyTable.Row::item).toList());

        // Whoever takes it out again keeps it out
        SupplyTable.write(file, SupplyTable.Of.CRATE, List.of(new SupplyTable.Row("BRICKS", 1, 2, 0.5)));
        assertFalse(DaybreakConfig.renew(file));
    }

    /** The core of the Citadel counted as any deepslate before. */
    @Test
    void anOlderFileLearnsAboutTheStrongestBlock() {
        YamlConfiguration file = new YamlConfiguration();
        DaybreakConfig.fill(file);
        file.set("config-version", 4);
        SunBlocks.write(file, java.util.Map.of("*DEEPSLATE*", 31.0));
        assertTrue(DaybreakConfig.renew(file));
        SunBlocks blocks = new SunBlocks(SunBlocks.read(file), 10);
        assertEquals(200, blocks.of("REINFORCED_DEEPSLATE").seconds());
        assertEquals(31, blocks.of("DEEPSLATE_BRICKS").seconds());
        assertFalse(DaybreakConfig.renew(file), "only once");
    }

    @Test
    void theMusicForPreparingIsOverWhenTheSongBegins() {
        // It is 3:20 long, with an intro before the countdown, and the song's own intro is the end of the countdown
        assertEquals(200, SunSetting.OPENING.field().fallback() + SunSetting.PREPARE.field().fallback()
                - SunSetting.INTRO.field().fallback());
    }

    @Test
    void theStartCommandsTakeTheirTimesFromTheSettings() {
        YamlConfiguration file = new YamlConfiguration();
        DaybreakConfig.fill(file);
        List<String> start = file.getStringList("on-start-commands");
        int wait = start.indexOf("wait %chaoscraft_daybreak_prepare_ticks%");
        assertTrue(wait >= 0);
        assertEquals("done", start.get(wait + 1), "the sun comes up when the wait is over");
        assertTrue(start.get(wait + 3).contains("startmodetimer %chaoscraft_daybreak_length%"));
        assertTrue(start.stream().noneMatch(line -> line.matches(".*\\d:\\d\\d.*")), "no time is written out");
    }
}