package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.packs.OwnPack;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Daybreak's resource pack: the drawn sun from the jar, and the music when the server has it. The music
 * is not in the jar; it is daybreak.ogg and daybreakprepare.ogg in plugins/ChaosCraft/sounds.
 */
public final class SunPack {
    static final String NAME = "daybreak";
    /** The song of the day, and the music while preparing. Their sounds are called chaoscraft.(name). */
    static final List<String> SONGS = List.of("daybreak", "daybreakprepare");
    /** Always the same, so a pack that did not change is the same file and nobody downloads it again. */
    private static final LocalDateTime MADE = LocalDateTime.of(2026, 1, 1, 0, 0);

    private final ChaosCraftPlugin plugin;
    private final OwnPack file;
    private boolean fresh;

    public SunPack(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
        this.file = new OwnPack(plugin, NAME);
    }

    /** Puts the pack where the pack list can send it from. */
    public void write() {
        try (InputStream drawn = getClass().getResourceAsStream("/daybreak/pack.zip")) {
            if (drawn == null) throw new IOException("it is not in the jar");
            fresh |= file.write(build(drawn.readAllBytes(), songs()));
        } catch (IOException e) {
            plugin.getLogger().warning("[Daybreak] The resource pack could not be written: " + e.getMessage());
        }
    }

    /** Adds it to the resource packs the first time it is made: after that it is up to staff. */
    public void list() {
        if (!fresh) return;
        fresh = false;
        file.list();
    }

    /** The songs the server has, by name. */
    private Map<String, byte[]> songs() throws IOException {
        Map<String, byte[]> songs = new LinkedHashMap<>();
        for (String name : SONGS) {
            Path song = plugin.getDataFolder().toPath().resolve("sounds/" + name + ".ogg");
            if (!Files.isRegularFile(song)) continue;
            byte[] sound = Files.readAllBytes(song);
            if (isOgg(sound)) songs.put(name, sound);
            else plugin.getLogger().warning("[Daybreak] sounds/" + name + ".ogg is not an .ogg file, so it is left out");
        }
        return songs;
    }

    static boolean isOgg(byte[] sound) {
        return sound.length > 4 && sound[0] == 'O' && sound[1] == 'g' && sound[2] == 'g' && sound[3] == 'S';
    }

    /** @param songs what to play, as .ogg, by name */
    static byte[] build(byte[] drawn, Map<String, byte[]> songs) throws IOException {
        int size = drawn.length + 2048;
        for (byte[] song : songs.values()) size += song.length;
        ByteArrayOutputStream result = new ByteArrayOutputStream(size);
        try (ZipInputStream from = new ZipInputStream(new ByteArrayInputStream(drawn));
             ZipOutputStream to = new ZipOutputStream(result)) {
            for (ZipEntry entry; (entry = from.getNextEntry()) != null; ) {
                put(to, entry.getName(), from.readAllBytes());
            }
            if (!songs.isEmpty()) {
                String sounds = songs.keySet().stream().map(name -> """
                        "chaoscraft.%1$s":{"replace":true,"sounds":[{"name":"chaoscraft:%1$s","stream":true}]}""".formatted(name))
                        .collect(Collectors.joining(",\n", "{", "}\n"));
                put(to, "assets/minecraft/sounds.json", sounds.getBytes(StandardCharsets.UTF_8));
                // Sound does not get any smaller by packing it
                to.setLevel(Deflater.NO_COMPRESSION);
                for (var song : songs.entrySet()) put(to, "assets/chaoscraft/sounds/" + song.getKey() + ".ogg", song.getValue());
            }
        }
        return result.toByteArray();
    }

    private static void put(ZipOutputStream to, String name, byte[] content) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        entry.setTimeLocal(MADE);
        to.putNextEntry(entry);
        to.write(content);
        to.closeEntry();
    }
}
