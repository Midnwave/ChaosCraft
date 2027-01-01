package com.blockforge.chaoscraft.packs;

import com.blockforge.chaoscraft.ChaosCraftPlugin;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.zip.Deflater;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

/**
 * The resource pack of a mode: what is drawn for it, from the jar, and its sounds. Whatever has a file in
 * plugins/ChaosCraft/sounds is taken from there, so songs do not have to be in the jar and staff can put
 * their own sound in place of any of ours.
 */
public final class SoundPack {
    /** Always the same, so a pack that did not change is the same file and nobody downloads it again. */
    private static final LocalDateTime MADE = LocalDateTime.of(2026, 1, 1, 0, 0);

    /**
     * A sound that can be in the pack.
     *
     * @param name its file without .ogg. Players hear it as minecraft:chaoscraft.(name)
     * @param song it is long, so the game reads it while it plays. A short one is kept ready instead, or it would start late
     * @param from it can also begin at these parts of it, in percent, as (name)_(percent): a sound always plays from the
     *             beginning of its file, so there is one more file for each of them
     */
    public record Sound(String name, boolean song, List<Integer> from) {
        public Sound(String name, boolean song) {
            this(name, song, List.of());
        }
    }

    /** A sound and its file. */
    record Track(Sound sound, byte[] file) {}

    private final ChaosCraftPlugin plugin;
    private final String mode, folder;
    private final List<Sound> sounds;
    private final OwnPack file;
    private boolean fresh;

    /**
     * @param mode   what the mode is called in the log
     * @param name   what packs.yml calls the pack
     * @param folder where the jar has its pack.zip, and maybe a folder with sounds of ours
     */
    public SoundPack(ChaosCraftPlugin plugin, String mode, String name, String folder, List<Sound> sounds) {
        this.plugin = plugin;
        this.mode = mode;
        this.folder = folder;
        this.sounds = sounds;
        this.file = new OwnPack(plugin, name);
    }

    /** Puts the pack where the pack list can send it from. */
    public void write() {
        try (InputStream drawn = getClass().getResourceAsStream(folder + "/pack.zip")) {
            if (drawn == null) throw new IOException("it is not in the jar");
            fresh |= file.write(build(drawn.readAllBytes(), tracks()));
        } catch (IOException e) {
            plugin.getLogger().warning("[" + mode + "] The resource pack could not be written: " + e.getMessage());
        }
    }

    /** Adds it to the resource packs the first time it is made: after that it is up to staff. */
    public void list() {
        if (!fresh) return;
        fresh = false;
        file.list();
    }

    /** The file staff can put a sound in. */
    public static Path file(ChaosCraftPlugin plugin, String sound) {
        return plugin.getDataFolder().toPath().resolve("sounds/" + sound + ".ogg");
    }

    private List<Track> tracks() throws IOException {
        List<Track> tracks = new ArrayList<>();
        for (Sound sound : sounds) {
            Path theirs = file(plugin, sound.name());
            byte[] track = Files.isRegularFile(theirs) ? Files.readAllBytes(theirs) : null;
            if (track != null && !OggSound.isOgg(track)) {
                plugin.getLogger().warning("[" + mode + "] sounds/" + sound.name() + ".ogg is not an .ogg file, so it is left out");
                track = null;
            }
            if (track == null) track = ours(sound);
            if (track != null) add(tracks, sound, track);
        }
        return tracks;
    }

    static void add(List<Track> tracks, Sound sound, byte[] file) {
        tracks.add(new Track(sound, file));
        for (int percent : sound.from()) {
            byte[] rest = OggCut.from(file, percent / 100.0);
            if (rest != null) tracks.add(new Track(new Sound(sound.name() + "_" + percent, sound.song()), rest));
        }
    }

    private byte[] ours(Sound sound) throws IOException {
        try (InputStream in = getClass().getResourceAsStream(folder + "/sounds/" + sound.name() + ".ogg")) {
            return in == null ? null : in.readAllBytes();
        }
    }

    static byte[] build(byte[] drawn, List<Track> tracks) throws IOException {
        int size = drawn.length + 2048;
        for (Track track : tracks) size += track.file().length;
        ByteArrayOutputStream result = new ByteArrayOutputStream(size);
        try (ZipInputStream from = new ZipInputStream(new ByteArrayInputStream(drawn));
             ZipOutputStream to = new ZipOutputStream(result)) {
            for (ZipEntry entry; (entry = from.getNextEntry()) != null; ) {
                put(to, entry.getName(), from.readAllBytes());
            }
            if (!tracks.isEmpty()) {
                // The game reads a song while it plays. A short sound is read before that, so it is there the moment it is needed
                String list = tracks.stream().map(track -> """
                        "chaoscraft.%1$s":{"replace":true,"sounds":[{"name":"chaoscraft:%1$s","stream":%2$s,"preload":%3$s}]}"""
                        .formatted(track.sound().name(), track.sound().song(), !track.sound().song())).collect(Collectors.joining(",\n", "{", "}\n"));
                put(to, "assets/minecraft/sounds.json", list.getBytes(StandardCharsets.UTF_8));
                // Sound does not get any smaller by packing it
                to.setLevel(Deflater.NO_COMPRESSION);
                for (Track track : tracks) put(to, "assets/chaoscraft/sounds/" + track.sound().name() + ".ogg", track.file());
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
