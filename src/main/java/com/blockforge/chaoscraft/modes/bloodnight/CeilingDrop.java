package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Player;

/** It goes into the ground, digs its way to the ceiling over somebody's head and comes down through it. They hear it scratch up there until it does. */
final class CeilingDrop extends GiantAttack {
    private static final String FAR = "to-blocks", CEILING = "ceiling-within-blocks", DIGS = "scratches-for-seconds", SCRATCHES = "scratches-every-seconds", SIDE = "hole-blocks", THROWS = "throws-players";
    /** So far up it digs at least, and so many layers over their head stay until the end. */
    private static final int HIGH = 12, STAYS = 2;
    /** Where it throws somebody, in blocks a tick. */
    private static final double AWAY = 1, UP = 0.45;
    private static final int NONE = Integer.MIN_VALUE;

    /** Where it comes down, and the lowest block of the ceiling there. */
    private Location spot;
    private int ceiling, dug;
    /** The number of its way down, or -1 before that, and how far into it it was the last time. */
    private int act = -1;
    private double before;

    CeilingDrop(BloodNightMode mode) {
        super(mode, "ceiling_drop", "It scratches at the ceiling right above you. Get away from there.", 2000, 2, 30);
        config.defineOption(DIGS, 3, 0.25, 20, "Can be heard before that for (seconds)");
        config.defineOption(SCRATCHES, 0.2, 0.05, 5, "Scratches every (seconds)");
        config.defineOption(SIDE, 2, 1, 6, "How big the hole is that it comes through (blocks around the middle)");
        config.defineOption(THROWS, 1, 0, 5, "How far it throws players (1 = as usual, 0 = not at all)");
        config.defineOption(FAR, 45, 5, 200, "Does it when they are no further away than (blocks)");
        config.defineOption(CEILING, 12, 3, 40, "And their ceiling is no higher than (blocks)");
        // It goes into the ground for that, and players would rather have it after them all the time
        config.setEnabled(false);
    }

    @Override
    public AbstractAttack newInstance() {
        return new CeilingDrop(mode);
    }

    @Override
    boolean isOnlyForTheChase() {
        return true;
    }

    @Override
    int looksAgain() {
        return 10;
    }

    @Override
    boolean fits(Aim aim, Player who) {
        return !aim.reaches() && aim.off() * giant().size() <= get(FAR) && mode.config().on(BloodSetting.BREAKS) && mode.mind().teleports().isReady(who) && ceiling(who.getLocation()) != NONE;
    }

    /** The lowest firm block over somebody's head, or {@link #NONE}. */
    private int ceiling(Location at) {
        for (int y = at.getBlockY() + 2; y <= at.getBlockY() + get(CEILING); y++) if (isFirm(at.getBlockX(), y, at.getBlockZ())) return y;
        return NONE;
    }

    private boolean isFirm(int x, int y, int z) {
        return Toughness.firm(giant().cell(x, y, z)) > 0;
    }

    /** All of it, as it is nowhere until it comes down. */
    @Override
    boolean holds() {
        return isActive();
    }

    @Override
    protected void onSpawn(Location center) {
        Player prey = getTargetPlayer();
        Location at = prey.getLocation();
        int floor = at.getBlockY();
        while (floor > at.getBlockY() - 4 && !isFirm(at.getBlockX(), floor - 1, at.getBlockZ())) floor--;
        spot = new Location(at.getWorld(), at.getBlockX() + 0.5, floor, at.getBlockZ() + 0.5, giant().at().getYaw(), 0);
        ceiling = ceiling(at) == NONE ? floor + (int) get(CEILING) : ceiling(at);
        mode.mind().teleports().went(prey);
        giant().dive();
    }

    @Override
    protected void onTick(int age) {
        if (act < 0) {
            int digs = ticks(DIGS), high = spot.getBlockY() + Math.max(HIGH, (int) get(CEILING));
            if (age % ticks(SCRATCHES) == 0) scratch();
            int layers = Math.max(0, high - ceiling + 1), most = age < digs ? Math.min(layers * age / digs, layers - STAYS) : layers;
            while (dug < most) dig(high - dug++);
            if (age >= digs && giant().isGone()) act = giant().drop(spot, Text.BIG_SCREAM);
            return;
        }
        double now = giant().moment(act);
        if (now < 0) {
            finish();
            return;
        }
        lands(Pose.DROP, before, now, false, Melee.ABOVE, "was under the ceiling that ??? came through", new Push(AWAY * get(THROWS), 0, UP * get(THROWS)));
        before = now;
    }

    /** Something that is set in seconds, in ticks. */
    private int ticks(String option) {
        return Math.max(1, (int) Math.round(get(option) * 20));
    }

    private void scratch() {
        Location at = spot.clone();
        at.setY(ceiling);
        mode.noise(Text.SCRATCHES, at, Math.random() * 0.3 - 0.15);
        var what = mode.land().state(spot.getBlockX(), ceiling, spot.getBlockZ());
        if (!mode.isFast() && what != null && !what.isAir()) at.getWorld().spawnParticle(Particle.FALLING_DUST, at.subtract(0, 0.1, 0), 12, 1.2, 0, 1.2, 0, what.asBlockData());
    }

    private void dig(int y) {
        int side = (int) Math.round(get(SIDE));
        for (int dx = -side; dx <= side; dx++) {
            for (int dz = -side; dz <= side; dz++) giant().tear(spot.getBlockX() + dx, y, spot.getBlockZ() + dz);
        }
    }
}
