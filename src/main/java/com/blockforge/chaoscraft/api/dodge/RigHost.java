package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.api.combat.DamageForAll;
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

    /** What one hit of this attack takes before armour, with everything the mode does to it: half hearts or percent. */
    DamageForAll.Range damageOf(RigAttack attack);

    /** A player who can be hurt was touched. */
    void hit(Player player, RigAttack attack);

    /** Take one shackle, or one stack of the mode's status, off a player. */
    void release(Player player);

    /** How many stacks of the mode's status a player carries. */
    default int stacks(Player player) {
        return 0;
    }

    /** Whether to show players how to dodge. */
    boolean coaching();

    /** Ticks between visual updates (1 = smoothest). */
    int updateTicks();

    /** 1 = normal amount of particles, 0 = none. */
    double particleAmount();

    /** Something only this mode knows how to do to a player, asked for by an attack. */
    default void affect(Player player, String key, double value) {
    }

    /** A boss was killed by these players. */
    default void slain(RigAttack boss, java.util.Set<java.util.UUID> fighters) {
    }
}
