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
    /** So far away from somebody it can do that, and so high above their feet there has to be a ceiling, in blocks. */
    private static final double FAR = 45;
    private static final int CEILING = 12;
    /** It digs for so many ticks, and they hear it each time after so many. */
    static final int DIGS = 60;
    private static final int SCRATCHES = 4;
    /** So far to each side of its middle and so far up it digs, and so many layers over their head stay until the end. */
    private static final int SIDE = 2, HIGH = 12, STAYS = 2;
    private static final Push PUSH = new Push(1, 0, 0.45);
    private static final int NONE = Integer.MIN_VALUE;

    /** Where it comes down, and the lowest block of the ceiling there. */
    private Location spot;
    private int ceiling, dug;
    /** The number of its way down, or -1 before that, and how far into it it was the last time. */
    private int act = -1;
    private double before;

    CeilingDrop(BloodNightMode mode) {
        super(mode, "ceiling_drop", "It scratches at the ceiling right above you. Get away from there.", 2000, 2, 30);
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
        return !aim.reaches() && aim.off() * giant().size() <= FAR && mode.config().on(BloodSetting.BREAKS) && mode.mind().teleports().isReady(who) && ceiling(who.getLocation()) != NONE;
    }

    /** The lowest firm block over somebody's head, or {@link #NONE}. */
    private int ceiling(Location at) {
        for (int y = at.getBlockY() + 2; y <= at.getBlockY() + CEILING; y++) if (isFirm(at.getBlockX(), y, at.getBlockZ())) return y;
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
        ceiling = ceiling(at) == NONE ? floor + CEILING : ceiling(at);
        mode.mind().teleports().went(prey);
        giant().dive();
    }

    @Override
    protected void onTick(int age) {
        if (act < 0) {
            if (age % SCRATCHES == 0) scratch();
            int layers = Math.max(0, spot.getBlockY() + HIGH - ceiling + 1), most = age < DIGS ? Math.min(layers * age / DIGS, layers - STAYS) : layers;
            while (dug < most) dig(spot.getBlockY() + HIGH - dug++);
            if (age >= DIGS && giant().isGone()) act = giant().drop(spot, Text.BIG_SCREAM);
            return;
        }
        double now = giant().moment(act);
        if (now < 0) {
            finish();
            return;
        }
        lands(Pose.DROP, before, now, false, Melee.ABOVE, "was under the ceiling that ??? came through", PUSH);
        before = now;
    }

    private void scratch() {
        Location at = spot.clone();
        at.setY(ceiling);
        mode.noise(Text.SCRATCHES, at, Math.random() * 0.3 - 0.15);
        var what = mode.land().state(spot.getBlockX(), ceiling, spot.getBlockZ());
        if (!mode.isFast() && what != null && !what.isAir()) at.getWorld().spawnParticle(Particle.FALLING_DUST, at.subtract(0, 0.1, 0), 12, 1.2, 0, 1.2, 0, what.asBlockData());
    }

    private void dig(int y) {
        for (int dx = -SIDE; dx <= SIDE; dx++) {
            for (int dz = -SIDE; dz <= SIDE; dz++) giant().tear(spot.getBlockX() + dx, y, spot.getBlockZ() + dz);
        }
    }
}
