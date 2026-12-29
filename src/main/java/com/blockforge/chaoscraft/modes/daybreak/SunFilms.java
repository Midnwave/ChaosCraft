package com.blockforge.chaoscraft.modes.daybreak;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.GZIPOutputStream;

/**
 * The films of the sun's attacks, for the panel. They come with the plugin. A server can film its own with
 * {@code /cc modes daybreak film}, with whatever staff have set, and those count instead.
 */
public final class SunFilms {
    private static final String END = ".json.gz";

    private final Path own;

    SunFilms(Path modeFolder) {
        this.own = modeFolder.resolve("films");
    }

    /** Is there a film of this attack? */
    public boolean has(String id) {
        return isName(id) && (Files.exists(own.resolve(id + END)) || SunFilms.class.getResource("/films/daybreak/" + id + END) != null);
    }

    /** The film, as JSON packed with gzip, or null when there is none. */
    public byte[] read(String id) throws IOException {
        if (!has(id)) return null;
        Path file = own.resolve(id + END);
        try (InputStream packed = Files.exists(file) ? Files.newInputStream(file) : SunFilms.class.getResourceAsStream("/films/daybreak/" + id + END)) {
            return packed.readAllBytes();
        }
    }

    /** @return how big it is on disk, in bytes */
    long write(String id, JsonObject film) throws IOException {
        Files.createDirectories(own);
        Path file = own.resolve(id + END);
        try (OutputStream out = Files.newOutputStream(file);
             Writer text = new OutputStreamWriter(new GZIPOutputStream(out), StandardCharsets.UTF_8)) {
            text.write(film.toString());
        }
        return Files.size(file);
    }

    /** What an attack may be called; anything else is no file of ours. */
    private static boolean isName(String id) {
        return id != null && id.matches("[a-z0-9_]{1,60}");
    }
}
