package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.test.StandIn;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The films of the attacks for the panel. */
class SunFilmsTest {
    @Test
    void aFilmComesBackAsItWas(@TempDir Path folder) throws IOException {
        SunFilms films = new SunFilms(folder);
        JsonObject film = new JsonObject();
        film.addProperty("ticks", 40);
        film.add("frames", new JsonArray());
        assertFalse(films.has("no_such_attack"));
        assertNull(films.read("no_such_attack"));
        films.write("no_such_attack", film);
        assertTrue(films.has("no_such_attack"));
        byte[] packed = films.read("no_such_attack");
        String text = new String(new GZIPInputStream(new ByteArrayInputStream(packed)).readAllBytes(), StandardCharsets.UTF_8);
        assertEquals(film, JsonParser.parseString(text));
    }

    /** The name comes from the browser, so it must not lead to any other file. */
    @Test
    void onlyNamesOfAttacksAreLookedUp(@TempDir Path folder) throws IOException {
        SunFilms films = new SunFilms(folder);
        for (String name : new String[]{"../secret", "..", "", "a/b", "a\\b", "Sun", "sun.spear", null}) {
            assertFalse(films.has(name), String.valueOf(name));
            assertNull(films.read(name), String.valueOf(name));
        }
    }

    @Test
    void whatOnlyTheStandInWouldSeeIsHandedOn() {
        StandIn nobody = new StandIn(new Location(null, 1, 2, 3));
        nobody.player.spawnParticle(Particle.FLAME, 1.0, 2.0, 3.0, 4);
        List<Object[]> seen = new ArrayList<>();
        nobody.watch = seen::add;
        nobody.player.spawnParticle(Particle.FLAME, 1.0, 2.0, 3.0, 4);
        assertEquals(1, seen.size());
        assertEquals(Particle.FLAME, seen.getFirst()[0]);
    }

    @Test
    void anEmptyFilmIsNotShown() {
        JsonObject film = JsonParser.parseString("{\"frames\":[{\"b\":[],\"a\":[[0,0,0,0,0,0]]}]}").getAsJsonObject();
        assertTrue(SunFilm.isEmpty(film));
        film = JsonParser.parseString("{\"frames\":[{\"b\":[],\"d\":[[0,0,0,0,0,1]]}]}").getAsJsonObject();
        assertFalse(SunFilm.isEmpty(film));
    }
}