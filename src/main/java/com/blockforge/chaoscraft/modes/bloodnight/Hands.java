package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * The giant can only be in one place, and with many players it has no time for each of them. While that is so, its hands look
 * after whoever stays where they are, all of them at once: red veins grow around their feet, and a little later a
 * {@link BuriedHand} comes out of the ground there. In places that are used up already it does not take as long.
 */
final class Hands {

    private final BloodNightMode mode;
    private final Spots spots = new Spots();
    private final Veins veins;

    Hands(BloodNightMode mode, Random random) {
        this.mode = mode;
        this.veins = new Veins(mode.land(), random);
    }

    /** Whoever only runs through a place that is used up does not see anything there: the veins need a moment. */
    private static Spots.Rules rules(BloodConfig config) {
        return new Spots.Rules(config.ticks(BloodSetting.HAND_VEINS), config.ticks(BloodSetting.HAND_COMES), config.number(BloodSetting.HAND_AROUND), 0, 1, 0, config.ticks(BloodSetting.HAND_LATE));
    }

    /** @param age ticks since the chase began */
    void tick(int age) {
        if (age % Senses.EVERY != 0) return;
        Set<UUID> here = new HashSet<>();
        Spots.Rules rules = rules(mode.config());
        if (rules.comes() > 0 && mode.mind().hurry() >= mode.config().number(BloodSetting.HAND_FROM) && mode.strikes().canGrab()) {
            for (Player player : mode.playing()) {
                here.add(player.getUniqueId());
                look(rules, player);
            }
        }
        veins.keep(here);
    }

    private void look(Spots.Rules rules, Player player) {
        UUID id = player.getUniqueId();
        Location at = player.getLocation();
        if (spots.stay(rules, id, at.getX(), at.getY(), at.getZ(), false, Senses.EVERY)) mode.strikes().grab(player);
        if (!veins.grow(player, spots.veins(rules, id))) return;
        for (Noise noise : Noise.of(mode.config().text(Text.VEINS))) noise.play(player, at, 0);
        mode.tip(player, "Veins grow around you. One of its hands is under you, so get far away from here.");
    }

    /** Is one of them about to come for somebody? */
    boolean isUnder(Player player) {
        return spots.veins(rules(mode.config()), player.getUniqueId()) > 0;
    }

    /** The night is over. */
    void clear() {
        veins.keep(Set.of());
    }
}
