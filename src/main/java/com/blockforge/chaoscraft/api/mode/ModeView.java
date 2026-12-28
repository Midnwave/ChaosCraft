package com.blockforge.chaoscraft.api.mode;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

/** Gives everyone a mode's own view distance while it runs, and the server's own back afterwards. */
final class ModeView {
    /** Paper always keeps at least this many chunks loaded round a player; it can send fewer. */
    private static final int LEAST_LOADED = 2;
    /** Tells Paper to go by the server's own setting again. */
    private static final int USUAL = -1;

    /** Players whose distance was changed here, so nobody else's is ever touched. */
    private final Set<UUID> changed = new HashSet<>();

    /** @param chunks 1 to {@link ModeConfig#MOST_VIEW}, or 0 for the server's own */
    void show(int chunks) {
        for (Player player : Bukkit.getOnlinePlayers()) show(player, chunks);
    }

    void show(Player player, int chunks) {
        if (chunks <= 0) {
            if (changed.remove(player.getUniqueId())) set(player, USUAL, USUAL);
            return;
        }
        changed.add(player.getUniqueId());
        // Left to itself, Paper sends no more than the player's own render distance can show
        set(player, Math.max(LEAST_LOADED, chunks), chunks < LEAST_LOADED ? chunks : USUAL);
    }

    /** Everyone back to the server's own distance. */
    void reset() {
        show(0);
        changed.clear();
    }

    private static void set(Player player, int loaded, int sent) {
        player.setViewDistance(loaded);
        player.setSendViewDistance(sent);
    }
}