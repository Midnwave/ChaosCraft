package com.blockforge.chaoscraft.packs;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.*;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;
import java.util.stream.Stream;
import java.util.zip.ZipFile;

/**
 * The server's own pack files. Each is copied aside and checked before it is offered, so players are
 * never sent a zip that is still being written, or a zip that is not a resource pack.
 */
final class PackShelf {

    /** What a file looked like, to notice when it changes. */
    record Stamp(long size, long modified) {}

    /** A checked copy of a pack file. */
    record Copy(String sha1, Path path, long size) {}

    /** The largest pack the game accepts. */
    private static final long LARGEST = 250L * 1024 * 1024;

    private final Path plugins;
    private final Path cache;

    PackShelf(Path plugins, Path cache) {
        this.plugins = plugins.toAbsolutePath().normalize();
        this.cache = cache.toAbsolutePath().normalize();
    }

    /** The file an entry names. Only zips inside the plugins folder are ever read. */
    Path locate(String name) throws IOException {
        Path path = plugins.resolve(name).normalize();
        if (!path.startsWith(plugins) || !name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
            throw new IOException("the file must be a .zip inside the plugins folder");
        }
        return path;
    }

    Stamp stamp(String name) {
        try {
            Path path = locate(name);
            return new Stamp(Files.size(path), Files.getLastModifiedTime(path).toMillis());
        } catch (IOException e) {
            return null;
        }
    }

    /** Copies the file aside, checks it and works out its SHA-1. */
    Copy take(String name) throws IOException {
        Path source = locate(name);
        if (!Files.isRegularFile(source)) throw new IOException("there is no file plugins/" + name);
        if (Files.size(source) > LARGEST) throw new IOException("it is over 250 MB, more than the game accepts");
        Files.createDirectories(cache);
        Path partial = Files.createTempFile(cache, "copy", ".tmp");
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            try (InputStream in = Files.newInputStream(source); OutputStream out = Files.newOutputStream(partial)) {
                byte[] buffer = new byte[64 * 1024];
                for (int read; (read = in.read(buffer)) > 0; ) {
                    digest.update(buffer, 0, read);
                    out.write(buffer, 0, read);
                }
            }
            if (!isPack(partial)) {
                throw new IOException("it is not a resource pack (no pack.mcmeta), or is still being written");
            }
            String sha1 = HexFormat.of().formatHex(digest.digest());
            Path kept = cache.resolve(sha1 + ".zip");
            if (!Files.exists(kept)) Files.move(partial, kept);
            return new Copy(sha1, kept, Files.size(kept));
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        } finally {
            Files.deleteIfExists(partial);
        }
    }

    /** Removes copies nobody is offered any more. */
    void keepOnly(Collection<String> sha1s) {
        if (!Files.isDirectory(cache)) return;
        try (Stream<Path> files = Files.list(cache)) {
            for (Path file : files.toList()) {
                String name = file.getFileName().toString();
                if (name.endsWith(".zip") && !sha1s.contains(name.substring(0, name.length() - 4))) {
                    try {
                        Files.delete(file);
                    } catch (IOException stillBeingDownloaded) {
                        // Removed next time
                    }
                }
            }
        } catch (IOException ignored) {
            // Nothing depends on the clean-up
        }
    }

    /** Resource packs found under the plugins folder, for choosing one in the panel. */
    List<String> findPacks() {
        try (Stream<Path> files = Files.find(plugins, 4, (path, attributes) -> attributes.isRegularFile()
                && !path.startsWith(cache) && path.toString().toLowerCase(Locale.ROOT).endsWith(".zip"))) {
            return files.filter(PackShelf::isPack)
                    .map(path -> plugins.relativize(path).toString().replace('\\', '/'))
                    .sorted().limit(50).toList();
        } catch (IOException | java.io.UncheckedIOException e) {
            return List.of();
        }
    }

    private static boolean isPack(Path zip) {
        try (ZipFile file = new ZipFile(zip.toFile())) {
            return file.getEntry("pack.mcmeta") != null;
        } catch (IOException e) {
            return false;
        }
    }
}
