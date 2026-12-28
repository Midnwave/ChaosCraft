package com.blockforge.chaoscraft.packs;

import com.blockforge.chaoscraft.ChaosCraftPlugin;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;

/** A resource pack ChaosCraft makes itself: the file it is sent from, and its place in packs.yml. */
public final class OwnPack {
    private final ChaosCraftPlugin plugin;
    private final String name;

    /** @param name what packs.yml calls it; its file is name-pack.zip in the plugin's folder */
    public OwnPack(ChaosCraftPlugin plugin, String name) {
        this.plugin = plugin;
        this.name = name;
    }

    /** @return true when there was no such file before */
    public boolean write(byte[] pack) throws IOException {
        Path file = plugin.getDataFolder().toPath().resolve(fileName());
        boolean there = Files.exists(file);
        if (there && Arrays.equals(Files.readAllBytes(file), pack)) return false;
        Path half = file.resolveSibling(fileName() + ".new");
        Files.write(half, pack);
        Files.move(half, file, StandardCopyOption.REPLACE_EXISTING);
        return !there;
    }

    /** Has it sent to players, unless packs.yml already says something about it. */
    public void list() {
        if (plugin.getPackService().has(name)) return;
        try {
            String problem = plugin.getPackService().add(name, "", "", plugin.getDataFolder().getName() + "/" + fileName());
            if (problem != null) plugin.getLogger().warning("[Packs] " + name + " is not in packs.yml: " + problem);
        } catch (IOException e) {
            plugin.getLogger().warning("[Packs] " + name + " is not in packs.yml: " + e.getMessage());
        }
    }

    private String fileName() {
        return name + "-pack.zip";
    }
}
