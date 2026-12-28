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
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * Daybreak's resource pack: the drawn sun from the jar, and the song when the server has it. The song
 * is not in the jar; it is plugins/ChaosCraft/sounds/daybreak.ogg.
 */
public final class SunPack {
    static final String NAME = "daybreak";
    static final String SONG = "sounds/daybreak.ogg";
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
            fresh |= file.write(build(drawn.readAllBytes(), song()));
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

    private byte[] song() throws IOException {
        Path song = plugin.getDataFolder().toPath().resolve(SONG);
        if (!Files.isRegularFile(song)) return null;
        byte[] sound = Files.readAllBytes(song);
        if (isOgg(sound)) return sound;
        plugin.getLogger().warning("[Daybreak] " + SONG + " is not an .ogg file, so the song is left out");
        return null;
    }

    static boolean isOgg(byte[] sound) {
        return sound.length > 4 && sound[0] == 'O' && sound[1] == 'g' && sound[2] == 'g' && sound[3] == 'S';
    }

    /** @param song the song as .ogg, or null */
    static byte[] build(byte[] drawn, byte[] song) throws IOException {
        ByteArrayOutputStream result = new ByteArrayOutputStream(drawn.length + (song == null ? 0 : song.length) + 1024);
        try (ZipInputStream from = new ZipInputStream(new ByteArrayInputStream(drawn));
             ZipOutputStream to = new ZipOutputStream(result)) {
            for (ZipEntry entry; (entry = from.getNextEntry()) != null; ) {
                put(to, entry.getName(), from.readAllBytes());
            }
            if (song != null) {
                put(to, "assets/minecraft/sounds.json", """
                        {"chaoscraft.daybreak":{"replace":true,"sounds":[{"name":"chaoscraft:daybreak","stream":true}]}}
                        """.getBytes(StandardCharsets.UTF_8));
                // Sound does not get any smaller by packing it
                to.setLevel(Deflater.NO_COMPRESSION);
                put(to, "assets/chaoscraft/sounds/daybreak.ogg", song);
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
