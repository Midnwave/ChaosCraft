package com.blockforge.chaoscraft.packs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** The pack list, and which server files may be handed out to players. */
class PackTest {
    private static final String SHA = "0123456789abcdef0123456789abcdef01234567";

    @TempDir
    Path folder;

    private static Path zip(Path file, String entry) throws IOException {
        Files.createDirectories(file.getParent());
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(file))) {
            out.putNextEntry(new ZipEntry(entry));
            out.write("{}".getBytes());
            out.closeEntry();
        }
        return file;
    }

    private PackShelf shelf() {
        return new PackShelf(folder.resolve("plugins"), folder.resolve("plugins/ChaosCraft/packs-cache"));
    }

    @Test
    void takesACopyOfARealPackAndHashesIt() throws Exception {
        Path pack = zip(folder.resolve("plugins/Models/my pack.zip"), "pack.mcmeta");
        PackShelf shelf = shelf();
        PackShelf.Copy copy = shelf.take("Models/my pack.zip");
        String expected = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(pack)));
        assertEquals(expected, copy.sha1());
        assertArrayEquals(Files.readAllBytes(pack), Files.readAllBytes(copy.path()));
        assertEquals(copy.path(), shelf.take("Models/my pack.zip").path(), "the same file is copied once");
        assertEquals(List.of("Models/my pack.zip"), shelf.findPacks(), "its own copies are not offered");

        shelf.keepOnly(List.of());
        assertFalse(Files.exists(copy.path()));
    }

    @Test
    void handsOutNothingButResourcePacks() throws IOException {
        zip(folder.resolve("plugins/backup.zip"), "world/level.dat");
        zip(folder.resolve("outside.zip"), "pack.mcmeta");
        Files.writeString(folder.resolve("plugins/half.zip"), "not finished");
        PackShelf shelf = shelf();
        for (String name : new String[]{"backup.zip", "half.zip", "../outside.zip",
                folder.resolve("outside.zip").toString(), "ChaosCraft/config.yml", "missing.zip"}) {
            assertThrows(IOException.class, () -> shelf.take(name), name);
        }
        assertTrue(shelf.findPacks().isEmpty());
        try (var left = Files.list(folder.resolve("plugins/ChaosCraft/packs-cache"))) {
            assertEquals(0, left.count(), "nothing half-copied stays behind");
        }
    }

    @Test
    void theShippedListIsOffAndEmpty() throws IOException {
        Path file = folder.resolve("packs.yml");
        try (InputStream in = getClass().getResourceAsStream("/packs.yml")) {
            Files.copy(in, file);
        }
        PackBook book = PackBook.read(file.toFile());
        assertFalse(book.enabled);
        assertTrue(book.required);
        assertTrue(book.entries.isEmpty());
        assertTrue(book.mistakes.isEmpty());
    }

    @Test
    void savesTheListInOrderAndKeepsTheExplanations() throws IOException {
        Path file = folder.resolve("packs.yml");
        try (InputStream in = getClass().getResourceAsStream("/packs.yml")) {
            Files.copy(in, file);
        }
        PackBook book = PackBook.read(file.toFile());
        String link = "https://example.com/a/pack.zip?key=" + "k".repeat(120) + "&dl=1";
        book.entries.add(new PackBook.Entry("base", link, SHA, "", true));
        book.entries.add(new PackBook.Entry("models", "", "", "ModelEngine/resource pack.zip", false));
        book.enabled = true;
        book.save();

        String saved = Files.readString(file);
        assertTrue(saved.contains("# Resource packs ChaosCraft sends"), saved);
        assertTrue(saved.contains(link), "a long link stays on one line");
        PackBook again = PackBook.read(file.toFile());
        assertEquals(book.entries, again.entries);
        assertTrue(again.enabled);
    }

    @Test
    void leavesOutEntriesThatCannotWork() throws IOException {
        Path file = folder.resolve("packs.yml");
        Files.writeString(file, """
                packs:
                - name: ok
                  url: https://example.com/a.zip
                  sha1: %s
                - name: Bad Name
                  url: https://example.com/a.zip
                  sha1: %s
                - name: no-hash
                  url: https://example.com/a.zip
                - name: odd-link
                  url: file:///etc/passwd
                  sha1: %s
                - name: both
                  url: https://example.com/a.zip
                  file: a.zip
                - name: ok
                  file: a.zip
                - name: not-zip
                  file: server.properties
                """.formatted(SHA, SHA, SHA));
        PackBook book = PackBook.read(file.toFile());
        assertEquals(List.of("ok"), book.entries.stream().map(PackBook.Entry::name).toList());
        assertEquals(6, book.mistakes.size(), book.mistakes.toString());
    }
}
