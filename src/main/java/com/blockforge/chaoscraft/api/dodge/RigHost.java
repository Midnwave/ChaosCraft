package com.blockforge.chaoscraft.api.dodge;

import org.bukkit.Location;
import org.bukkit.entity.Player;

/** What a mode provides to its dodge attacks: round-wide tuning and what a hit does. */
public interface RigHost {

    /** Applies round-wide changes (difficulty settings) to one tuned value before the limits are applied. */
    double tune(String option, double value);

    /** 0 at the start of the round, 1 at the end. */
    float intensity();

    /** World heading (radians, 0 = +z) toward the next big threat as seen from a place, or NaN. */
    float nextThreat(Location from);

    /** A player who can be hurt was touched. */
    void hit(Player player, RigAttack attack);

    /** Take one shackle off a player. */
    void release(Player player);

    /** Whether to show players how to dodge. */
    boolean coaching();

    /** Ticks between visual updates (1 = smoothest). */
    int updateTicks();

    /** 1 = normal amount of particles, 0 = none. */
    double particleAmount();
}
