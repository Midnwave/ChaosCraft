package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Stance;
import org.bukkit.Location;
import org.bukkit.entity.Player;

/**
 * Keeps the giant right behind somebody, wherever they turn. As long as there is a straight way to them it steers at them again
 * all the time, and is just as fast as it has to be to stay close. When there is none it goes the quickest way there is.
 */
final class Pursuit {
    /** It steers at them again after so many ticks, and when they are further away than this only after so many, in blocks. */
    private static final int STEERS = 2, SELDOM = 6;
    private static final double FAR = 40;
    /** A straight way has to get it so close to them, in blocks. */
    private static final double MISSES = 2;
    /** It does not guess any further ahead than this where they are going, in ticks. */
    private static final double GUESSES = 12;

    private final BloodNightMode mode;
    private final Giant giant;
    private int age, looksAt;
    private boolean straight;

    Pursuit(BloodNightMode mode, Giant giant) {
        this.mode = mode;
        this.giant = giant;
    }

    /**
     * One tick after somebody.
     *
     * @param behind so close to them it wants to be, in blocks
     * @param near   the same when it has to look for a way, see {@link Giant#go}
     */
    void tick(Player who, double behind, int near) {
        age++;
        Location at = who.getLocation();
        double far = giant.distance(at), pace = pace(mode.strikes().flees(who), far, behind, mode.config().number(BloodSetting.CATCHES_UP));
        if (giant.stance() != Stance.UPRIGHT || !giant.isGrounded()) {
            straight = false;
        } else if (age >= looksAt) {
            looksAt = age + (far > FAR ? SELDOM : STEERS);
            // From further away it runs to where they are about to be, so it cuts every corner
            straight = giant.steers(Gait.HUNT, mode.strikes().soon(who, Math.clamp((far - behind) / giant.speed() * 20, 0, GUESSES)), MISSES, pace);
        }
        if (straight) giant.pace(pace);
        else giant.go(Gait.HUNT, at.getBlockX(), at.getBlockY(), at.getBlockZ(), near);
        giant.watch(who.getEyeLocation());
    }

    /** The same as close to them as staff want it to be. */
    void tick(Player who) {
        tick(who, mode.config().number(BloodSetting.HEELS), giant.near());
    }

    /**
     * One tick after somebody it has found while it looks for players. It is on all fours then, and as fast as it is like that:
     * once it is there it has them.
     *
     * @param near so close it wants to be when it has to look for a way, see {@link Giant#go}
     */
    void prowl(Player who, int near) {
        age++;
        Location at = who.getLocation();
        if (giant.stance() != Stance.FOURS || !giant.isGrounded()) {
            straight = false;
        } else if (age >= looksAt) {
            looksAt = age + STEERS;
            double soon = giant.distance(at) / Math.max(1, mode.config().number(BloodSetting.PROWLS)) * 20;
            straight = giant.steers(Gait.PROWL, mode.strikes().soon(who, Math.min(soon, GUESSES)), MISSES, Double.MAX_VALUE);
        }
        if (!straight) giant.go(Gait.PROWL, at.getBlockX(), at.getBlockY(), at.getBlockZ(), near);
    }

    /**
     * How fast it has to be to stay behind somebody, in blocks a second.
     *
     * @param flees     how fast they get away from it
     * @param far       how far away they are, in blocks
     * @param behind    how far away they should be
     * @param catchesUp so much faster than they are for each block that is too much
     */
    static double pace(double flees, double far, double behind, double catchesUp) {
        return Math.max(0, flees + (far - behind) * catchesUp);
    }

    /** It is after somebody else, or it was busy with something. */
    void stop() {
        straight = false;
        looksAt = 0;
    }

    /** Does it run right at them, with nothing on the way that it has to go around? */
    boolean isStraight() {
        return straight;
    }
}
