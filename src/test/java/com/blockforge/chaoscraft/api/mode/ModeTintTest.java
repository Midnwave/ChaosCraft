package com.blockforge.chaoscraft.api.mode;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

/** A mode's light colors, and the dials in the datapack they are set with. */
class ModeTintTest {
    @Test
    void aColorSetsAllFourDials() {
        assertArrayEquals(new int[]{255, 0x2E, 0x5B, 0xFF}, ModeTint.dials("#2E5BFF"));
        assertArrayEquals(new int[]{255, 0, 0, 0}, ModeTint.dials("#000000"), "black is a color, not off");
    }

    @Test
    void anythingElseIsOff() {
        for (String text : new String[]{null, "", "blue", "#12", "#12345G", "2E5BFF", "#2E5BFF "}) {
            assertArrayEquals(new int[4], ModeTint.dials(text), String.valueOf(text));
        }
    }

    @Test
    void fadesFromOneToTheOther() {
        assertEquals(40, ModeColors.between(40, 200, 0));
        assertEquals(120, ModeColors.between(40, 200, 0.5f));
        assertEquals(200, ModeColors.between(40, 200, 1));
    }

    @Test
    void withNoModeEveryDialIsOff() {
        assertTrue(ModeColors.usual().values().stream().allMatch(at -> at == 0));
    }

    @Test
    void theSkyIsAsBrightAsItShouldBe() {
        for (int level = 0; level <= ModeConfig.FULL_LIGHT; level++) {
            var dials = ModeColors.dials(tint -> null, ModeConfig.USUAL_STARS, level);
            assertEquals(255, dials.get(ModeColors.SKY_LIGHT_BASE), "the usual light is gone");
            assertEquals(17 * level, dials.get(ModeColors.SKY_LIGHT_LEVEL));
            assertEquals(0, dials.get(ModeColors.DARK_PLACES), "nothing has made dark places lighter");
        }
        assertEquals(255, ModeColors.dials(tint -> "#FF8C82", ModeConfig.USUAL_STARS, 1).get(ModeColors.DARK_PLACES));
        assertEquals(0, ModeColors.dials(tint -> "#FF8C82", ModeConfig.USUAL_STARS, ModeConfig.USUAL_SKY).get(ModeColors.DARK_PLACES), "every other mode stays as it is");
    }

    /** The game makes light of some level so bright. */
    private static double brightness(int level) {
        double share = level / 15.0;
        return share / (4 - 3 * share);
    }

    @Test
    void theDatapackKnowsHowBrightEachLevelIs() throws Exception {
        var track = track(ModeColors.SKY_LIGHT_LEVEL, "minecraft:visual/sky_light_factor");
        for (int level = 0; level <= ModeConfig.FULL_LIGHT; level++) {
            int tick = 17 * level;
            assertEquals(brightness(level), track.get(tick), 0.0001, "level " + level);
        }
        assertEquals(0, track.get(300), "a dial that is all the way around is off as well");
        var base = track(ModeColors.SKY_LIGHT_BASE, "minecraft:visual/sky_light_factor");
        assertEquals(1, base.get(0));
        assertEquals(0, base.get(255));
    }

    /** What a timeline of the datapack says about a number, at each of its ticks. */
    private static java.util.Map<Integer, Double> track(String dial, String attribute) throws Exception {
        var file = com.google.gson.JsonParser.parseString(Files.readString(Path.of("datapacks/chaoscraft_biomes/data/chaoscraft/timeline", dial + ".json"))).getAsJsonObject();
        assertEquals("chaoscraft:" + dial, file.get("clock").getAsString());
        var track = new java.util.HashMap<Integer, Double>();
        for (var frame : file.getAsJsonObject("tracks").getAsJsonObject(attribute).getAsJsonArray("keyframes")) {
            track.put(frame.getAsJsonObject().get("ticks").getAsInt(), frame.getAsJsonObject().get("value").getAsDouble());
        }
        return track;
    }

    @Test
    void theDatapackHasEveryDial() throws Exception {
        Path pack = Path.of("datapacks/chaoscraft_biomes/data/chaoscraft");
        var dials = new java.util.ArrayList<>(ModeColors.usual().keySet());
        dials.add(ModeFog.CLOCK);
        assertEquals(22, dials.size());
        String overworld = Files.readString(Path.of("datapacks/chaoscraft_biomes/data/minecraft/tags/timeline/in_overworld.json"));
        for (String dial : dials) {
            assertTrue(Files.exists(pack.resolve("world_clock").resolve(dial + ".json")), "clock " + dial);
            assertTrue(Files.exists(pack.resolve("timeline").resolve(dial + ".json")), "timeline " + dial);
            assertTrue(overworld.contains("\"chaoscraft:" + dial + "\""), "the world does not use " + dial);
        }
        // First the tint makes them lighter, then this makes them darker again
        assertTrue(overworld.indexOf(ModeColors.DARK_PLACES) > overworld.indexOf("chaoscraft:world_blue"));
    }
}