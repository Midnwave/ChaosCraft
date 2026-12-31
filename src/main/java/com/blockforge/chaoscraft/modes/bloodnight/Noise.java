package com.blockforge.chaoscraft.modes.bloodnight;

import org.bukkit.Location;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * A sound that comes from somewhere.
 *
 * @param loud  1 can be heard from 16 blocks away, 2 from 32, and so on
 * @param pitch how high it is: 0.5 is low, 1 is as it was made, 2 is high
 */
record Noise(String sound, float loud, float pitch) {
    /** So many blocks for each 1 of its loudness. */
    static final float REACH = 16;
    /** What it is when nothing is said about that. */
    private static final double USUAL_BLOCKS = 32, USUAL_PITCH = 1;
    private static final double FARTHEST = 512, LOWEST = 0.5, HIGHEST = 2;

    /** @param text sounds that are heard together, with commas between them, each like "minecraft:block.stone.break 48 0.5" */
    static List<Noise> of(String text) {
        List<Noise> noises = new ArrayList<>();
        for (String one : text.split(",")) {
            String[] words = one.trim().split("\\s+");
            if (words[0].isEmpty()) continue;
            noises.add(new Noise(words[0], (float) Math.clamp(number(words, 1, USUAL_BLOCKS), 1, FARTHEST) / REACH, (float) Math.clamp(number(words, 2, USUAL_PITCH), LOWEST, HIGHEST)));
        }
        return noises;
    }

    private static double number(String[] words, int at, double otherwise) {
        try {
            return at < words.length ? Double.parseDouble(words[at]) : otherwise;
        } catch (NumberFormatException e) {
            return otherwise;
        }
    }

    /** Everyone who is close enough hears it. @param off a little higher or lower than usual, so that it is not the same every time */
    void play(Collection<Player> players, Location from, double off) {
        double far = Math.max(1, loud) * REACH;
        for (Player player : players) {
            if (player.getLocation().distanceSquared(from) <= far * far) play(player, from, off);
        }
    }

    /** Only they hear it, however far away it is. */
    void play(Player player, Location from, double off) {
        player.playSound(from, sound, SoundCategory.MASTER, loud, (float) Math.clamp(pitch * (1 + off), LOWEST, HIGHEST));
    }
}
