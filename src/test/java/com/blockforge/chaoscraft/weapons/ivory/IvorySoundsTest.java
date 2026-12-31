package com.blockforge.chaoscraft.weapons.ivory;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

/** The sounds of Celestial Ivory are called like those in the resource pack, or nobody hears them. */
class IvorySoundsTest {
    /** What the pack has for it. */
    private static final Set<String> SOUNDS = Set.of("minecraft:chaoscraft.ivoryattack", "minecraft:chaoscraft.ivoryswing", "minecraft:chaoscraft.ivorycharging", "minecraft:chaoscraft.ivorystellarrage");
    private static final Pattern PLAYED = Pattern.compile("playsound (\\S+)");

    private static String file() throws IOException {
        try (InputStream in = IvorySoundsTest.class.getResourceAsStream("/weapons/celestial_ivory.yml")) {
            assertNotNull(in);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void everySoundInItsFileIsInThePack() throws Exception {
        String text = file();
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.loadFromString(text);
        IvoryConfig config = new IvoryConfig(yaml);
        List<String> all = new ArrayList<>(List.of(config.getSoundSwing(), config.getSoundHit()));
        Matcher played = PLAYED.matcher(text);
        while (played.find()) all.add(played.group(1));
        assertEquals(4, all.size(), "one for each: " + all);
        for (String sound : all) assertTrue(SOUNDS.contains(sound), sound);
    }

    @Test
    void soAreThoseItHasWithoutAFile() {
        IvoryConfig config = new IvoryConfig(new YamlConfiguration());
        assertTrue(SOUNDS.contains(config.getSoundSwing()), config.getSoundSwing());
        assertTrue(SOUNDS.contains(config.getSoundHit()), config.getSoundHit());
    }

    /** The file that is on a server already has the wrong name in it. */
    @Test
    void anOldFileIsPutRight() throws IOException {
        String now = file(), before = now.replace("minecraft:chaoscraft.ivorystellarrage", "minecraft:chaoscraft:ivory.stellarrage");
        assertNotEquals(now, before);
        assertEquals(now, IvoryConfig.repaired(before));
        assertEquals(now, IvoryConfig.repaired(now), "nothing else is changed");
    }
}