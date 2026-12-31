package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Physique;
import com.blockforge.chaoscraft.api.path.Physique.Room;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.api.path.Toughness;

import java.util.function.ToDoubleFunction;

/** How the giant goes about getting somewhere. */
enum Gait {
    /** On two legs and in no hurry, around whatever is hard. */
    WANDER,
    /** On all fours, faster than anybody can run, and through walls only when there is no way around. */
    PROWL,
    /** As fast as it can and through everything. */
    HUNT;

    /** The room it takes at its usual size, in blocks: on its feet, on all fours, and in a shaft it digs. */
    private static final Room FEET = new Room(5, 11, 3, 15), HANDS = new Room(5, 6, 2, 3), SHAFT = new Room(5, 11, 0, 0);
    /** So high above the floor of a tunnel its claws and its jaws still get at somebody. */
    private static final int LOW = 3;
    /** How much of its strength it uses when it is in no hurry. */
    private static final double GENTLY = 1.0 / 30, SPARINGLY = 0.3;
    /** Next to its usual speed: through something it tears down while it runs, and close to the ground when it is in no hurry. */
    private static final double WADES = 0.3, CREEPS = 0.8;
    /** Seconds until it tears into something, and until it is up or down, also when nothing slows it down. */
    private static final double WIND_UP = 0.5, CHANGE = 0.3, QUICKLY = 0.15;
    /** So much of it is under water when it swims, at its usual size and at the most, in blocks. */
    private static final int DRAFT = 4, DEEPEST = 3;

    /** How big it is like that, how fast and how strong. @param of what the settings say */
    Physique physique(ToDoubleFunction<BloodSetting> of) {
        double size = of.applyAsDouble(BloodSetting.GIANT_SIZE);
        double walks = of.applyAsDouble(BloodSetting.WALKS), runs = of.applyAsDouble(BloodSetting.RUNS), prowls = of.applyAsDouble(BloodSetting.PROWLS);
        double tunnels = on(of, BloodSetting.FULL_TUNNEL) ? of.applyAsDouble(BloodSetting.TUNNELS) : 0, crawls = on(of, BloodSetting.FLAT_TUNNEL) ? of.applyAsDouble(BloodSetting.CRAWLS) : 0;
        double part = this == WANDER ? GENTLY : this == PROWL ? SPARINGLY : 1;
        boolean breaks = on(of, BloodSetting.BREAKS);
        // Without any strength it would take forever, and that is not a number
        double strength = breaks ? Toughness.STONE * of.applyAsDouble(BloodSetting.STRENGTH) * part : 1;
        int shove = breaks ? (int) Math.round(Toughness.STONE * of.applyAsDouble(BloodSetting.SHOVES) * (this == WANDER ? GENTLY : 1)) : 0;
        double wades = this == WANDER ? walks : runs * WADES, swims = of.applyAsDouble(BloodSetting.SWIMS);
        // Only when it is after somebody, and not while it walks around
        boolean rips = breaks && this != WANDER && on(of, BloodSetting.RIPS);
        Physique body = new Physique(of.applyAsDouble(BloodSetting.CLIMBS), wades, strength, shove, WIND_UP, rips ? QUICKLY : CHANGE).rips(rips)
                .swims(this == WANDER ? Math.min(walks, swims) : swims, Math.clamp(scaled(DRAFT, size), 1, DEEPEST)).turns(of.applyAsDouble(BloodSetting.TURNS))
                .with(Stance.UPRIGHT, scaled(FEET, size), switch (this) {
                    case WANDER -> walks;
                    case PROWL -> Math.min(runs, prowls * CREEPS);
                    case HUNT -> runs;
                })
                .with(Stance.FOURS, scaled(HANDS, size), this == WANDER ? walks * CREEPS : prowls)
                .with(Stance.TUNNEL, tunnel(of, BloodSetting.FULL_WIDTH, BloodSetting.FULL_HEIGHT, size), slowly(tunnels, walks))
                .with(Stance.FLAT, tunnel(of, BloodSetting.FLAT_WIDTH, BloodSetting.FLAT_HEIGHT, size), slowly(crawls, walks));
        return body.with(Stance.SHAFT, scaled(SHAFT, size), breaks && this != WANDER ? of.applyAsDouble(BloodSetting.DIGS) : 0);
    }

    /** Out of a tunnel it still gets, but it does not go into one because that is quicker. */
    private double slowly(double speed, double walks) {
        return this == WANDER ? Math.min(speed, walks * CREEPS) : speed;
    }

    private static boolean on(ToDoubleFunction<BloodSetting> of, BloodSetting setting) {
        return of.applyAsDouble(setting) != 0;
    }

    private static Room tunnel(ToDoubleFunction<BloodSetting> of, BloodSetting width, BloodSetting height, double size) {
        int high = (int) of.applyAsDouble(height);
        return scaled(new Room((int) of.applyAsDouble(width), high, 0, Math.min(high, LOW)), size);
    }

    /** The whole blocks of that. It never says that it reaches somebody who is a little too high up. */
    private static Room scaled(Room room, double size) {
        return new Room(Math.max(3, scaled(room.width(), size)), Math.max(2, scaled(room.height(), size)), scaled(room.clear(), size), (int) (room.reach() * size + 0.001));
    }

    static int scaled(int blocks, double size) {
        return (int) Math.round(blocks * size);
    }
}
