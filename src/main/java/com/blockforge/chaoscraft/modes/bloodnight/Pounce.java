package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.path.Stance;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * Right behind somebody who runs it snaps with its jaws, and then it leaps at the place where they are about to be. It does not
 * look any more where they go after the snap, so whoever turns aside right then is somewhere else when it lands. It is still
 * right next to them, and goes on at once.
 */
final class Pounce extends GiantAttack {
    static final String ID = "pounce";
    private static final String AFTER = "lands-after-the-snap-seconds", REACH = "reaches-blocks", FROM = "from-blocks", TO = "to-blocks";

    /** It is in the air for so many ticks, and swings its claws so many ticks after it has taken off. So they are down in front of it when it lands. */
    static final int AIR = 9, SWINGS = 3;
    /** So far ahead of its middle its claws are then, at its usual size, in blocks. */
    private static final double CLAWS = 3.2;
    /** It hits for so many ticks before and after it lands, and goes on after so many. */
    private static final int HITS = 1, GOES_ON = 7;
    /** It gets whoever is so far below the place or above it, in blocks. */
    private static final double LOW = -2.6, HIGH = 3.4;
    /** The ground can be so much higher or lower there, in blocks. Otherwise it aims at the height they are at. */
    private static final double SLOPE = 5;
    /** They can be so much higher or lower than it is, in blocks. */
    private static final double LEVEL = 5;
    private static final Push FORTH = new Push(0.9, 0, 0.5);

    /** Where it leaps at, and for how many ticks it still runs after them. */
    private Location there;
    private int runs;
    private int act = -1;

    Pounce(BloodNightMode mode) {
        super(mode, ID, "When its jaws snap right behind you it leaps at where you are about to be. Turn aside at that very moment.", 1600, 5, 1.6);
        config.defineOption(AFTER, 0.8, 0.5, 5, "Lands so long after its jaws snap (seconds)");
        config.defineOption(REACH, 1.7, 0.5, 12, "Hits everybody within (blocks)");
        config.defineOption(FROM, 2, 0, 40, "Does it when they are no closer than (blocks)");
        config.defineOption(TO, 7.5, 1, 40, "And no further away than (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new Pounce(mode);
    }

    @Override
    boolean isOnlyForTheChase() {
        return true;
    }

    @Override
    boolean isOnTheRun() {
        return true;
    }

    /** Only when they run. Everybody else it can just strike. */
    @Override
    boolean fits(Aim aim, Player who) {
        double far = giant().distance(who.getLocation());
        return aim.stance() == Stance.UPRIGHT && aim.grounded() && aim.free() && aim.pace() >= mode.config().number(BloodSetting.RUNNERS)
                && far >= get(FROM) && far <= Math.max(get(FROM) + 1, get(TO)) && Math.abs(aim.up()) * aim.size() <= LEVEL;
    }

    @Override
    boolean holds() {
        return isActive();
    }

    @Override
    protected void onSpawn(Location center) {
        Player prey = prey();
        int ticks = Math.max(AIR + 1, (int) Math.round(get(AFTER) * 20));
        runs = ticks - AIR;
        if (prey == null) {
            finish();
            return;
        }
        there = mode.strikes().runsOn(prey, ticks);
        int ground = mode.land().ground(there.getBlockX(), there.getBlockZ()) + 1;
        if (!prey.isInWater() && Math.abs(ground - there.getY()) <= SLOPE) there.setY(ground);
        mode.noise(Text.JAWS, giant().at(), 0.1);
    }

    @Override
    protected void onTick(int age) {
        if (age < runs) {
            Player prey = prey();
            if (prey == null) finish();
            else mode.mind().pursuit().tick(prey);
            return;
        }
        if (age == runs) giant().leap(lands(giant().at(), there, CLAWS * giant().size()), AIR);
        if (age == runs + SWINGS) act = giant().act(Pose.SWIPE, null);
        int late = age - runs - AIR;
        if (Math.abs(late) <= HITS) hits();
        if (act < 0 || late < GOES_ON && giant().moment(act) >= 0) return;
        giant().breakOff();
        finish();
    }

    /** Where its middle is when its claws come down on a place. */
    static Location lands(Location from, Location there, double claws) {
        Vector way = there.toVector().subtract(from.toVector()).setY(0);
        double far = way.length();
        return far < 0.01 ? there.clone() : there.clone().subtract(way.multiply(Math.min(claws, far) / far));
    }

    private void hits() {
        double reach = get(REACH);
        for (Player who : all()) {
            Location at = who.getLocation();
            if (!gets(at.getX() - there.getX(), at.getY() - there.getY(), at.getZ() - there.getZ(), reach, who.getHeight())) continue;
            hit(who, 1, "was caught by ???", FORTH.of(giant(), who));
            if (!mode.isFast()) at.getWorld().spawnParticle(Particle.BLOCK, at.add(0, 1, 0), 30, 0.3, 0.5, 0.3, 0, Material.REDSTONE_BLOCK.createBlockData());
        }
    }

    /** Is somebody there when it lands? @param dx where they are, seen from the place it leaps at */
    static boolean gets(double dx, double dy, double dz, double reach, double tall) {
        return Math.hypot(dx, dz) <= reach + WIDE && dy + tall >= LOW && dy <= HIGH;
    }

    /** Where it leaps at, or null when it has landed. */
    Location leapsAt() {
        return isActive() && there != null && giant().moment(act) < 0.5 ? there.clone() : null;
    }
}
