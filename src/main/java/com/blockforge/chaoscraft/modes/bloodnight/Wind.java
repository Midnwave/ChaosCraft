package com.blockforge.chaoscraft.modes.bloodnight;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

import java.util.Random;

/** The wind of the night. It is the same for everybody, turns every now and then, and carries the smell of players along. */
final class Wind {
    /** By how much it turns at least and at most, to one side or the other, in degrees. */
    private static final double TURNS_FROM = 60, TURNS_TO = 180;
    /** The specks that show it: how far they drift, how far from somebody's way that is to each side, how much higher or lower than their eyes, in blocks, and for how many ticks they can be seen. */
    private static final double DRIFTS = 16, ASIDE = 6, LOW = -1.2, HIGH = 2.5;
    private static final int SEEN = 45;
    private static final Color SPECK = Color.fromRGB(190, 24, 24);

    private final Random random;
    /** Which way it blows, in degrees like the yaw of a player, and when it turns the next time. */
    private double way;
    private int next = -1;

    Wind(Random random) {
        this.random = random;
        this.way = random.nextDouble() * 360;
    }

    /** @param every it turns after so many ticks, or never when that is 0 @return whether it has just turned */
    boolean tick(int age, int every) {
        if (every <= 0) return false;
        if (next < 0) next = age + every;
        if (age < next) return false;
        next = age + every;
        turn(way + (random.nextBoolean() ? 1 : -1) * (TURNS_FROM + random.nextDouble() * (TURNS_TO - TURNS_FROM)));
        return true;
    }

    /** From now on it blows that way. @param way in degrees like the yaw of a player */
    void turn(double way) {
        this.way = way - 360 * Math.floor(way / 360);
    }

    double way() {
        return way;
    }

    /** Does it blow from one place to another? @param aside so many degrees to the side still count */
    boolean carries(Location from, Location to, double aside) {
        return Sight.aside(from.getX(), from.getZ(), (float) way, to.getX(), to.getZ()) <= aside;
    }

    /** Only they see it: a red speck that drifts past them. */
    void show(Player player) {
        double angle = Math.toRadians(way), dx = -Math.sin(angle), dz = Math.cos(angle), aside = (2 * random.nextDouble() - 1) * ASIDE;
        Location from = player.getEyeLocation().add(-dx * DRIFTS / 2 - dz * aside, LOW + random.nextDouble() * (HIGH - LOW), -dz * DRIFTS / 2 + dx * aside);
        player.spawnParticle(Particle.TRAIL, from, 1, 0, 0, 0, 0, new Particle.Trail(from.clone().add(dx * DRIFTS, 0, dz * DRIFTS), SPECK, SEEN));
    }
}
