package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/**
 * A fire charge that digs itself in, tunnels after you and comes up under your feet, also in a cave. It stays in the
 * ground, goes deeper where something is built, and has to break each block over it to get out.
 */
final class BurrowingCharge extends FireAttack {
    private static final double DEEP = 4;
    private static final int COMES_UP = 14;
    /** Ticks between two bites at what is over it, and how long it tries at most. */
    private static final int BITE = 4, TRIES = 200;

    private Location at;
    private int dives, dug, rising = -1;

    BurrowingCharge(DaybreakMode mode) {
        super(mode, "burrowing_charge", "It digs after you and breaks up through the floor under your feet. Keep moving when the ground shakes, or stand on something hard.", 45);
        blasts(20, 36, 3.4, 34);
        config.defineOption("dives", 3, 1, 12, "How often it comes up");
        config.defineOption("speed", 4.6, 0.5, 14, "How fast it digs (blocks a second; players walk 4.3)");
        config.defineOption("seconds", 9, 1, 60, "It comes up after this long at the latest (seconds)");
        config.defineOption("too-hard", 40, 1, 3600, "A block that lasts at least this long stops it on its way up (seconds in the block table; obsidian 75)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new BurrowingCharge(mode);
    }

    @Override
    boolean findsCaves() {
        return true;
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target != null) dive(target);
    }

    private void dive(Player target) {
        double angle = random(0, 2 * Math.PI);
        at = sunk(target.getLocation().add(Math.cos(angle) * 14, -DEEP, Math.sin(angle) * 14));
        dug = 0;
        rising = -1;
        if (at == null) return;
        play(at, Sound.BLOCK_DEEPSLATE_BREAK, 2, 0.5);
        Location top = ground(at.getX(), at.getZ());
        if (top != null && Math.abs(top.getY() - at.getY()) < 12) burst(top, 2.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        if (at == null) {
            // There is no ground here to dig in
            next(target);
            return;
        }
        if (rising >= 0) {
            rise(target);
            return;
        }
        dug++;
        Vector to = target.getLocation().subtract(0, DEEP, 0).toVector().subtract(at.toVector());
        double step = speed(get("speed")) / 20, sideways = Math.hypot(to.getX(), to.getZ());
        if (to.length() > step) {
            Vector ahead = to.normalize();
            Location under = sunk(at.clone().add(ahead.clone().multiply(step)));
            if (under != null) at = under;
            // Behind it, so that there is still something to dig in ahead of it
            if (dug % 3 == 0) dig(at.clone().subtract(ahead.multiply(2)), 1.7, get("power") * 0.7);
        }
        if (dug % 2 == 0) shake(5);
        if (dug % 7 == 0) play(at.clone().add(0, DEEP, 0), Sound.BLOCK_ROOTED_DIRT_BREAK, 1.8, 0.5);
        if (sideways > 1 && dug < get("seconds") * 20) return;
        rising = 0;
        play(at, Sound.ENTITY_WARDEN_DIG, 1.6, 1.4);
    }

    /** The floor above it jumps, so everyone can see where it is. */
    private void shake(int many) {
        Location above = at.clone();
        for (int up = 0; up < 16; up++) {
            above.setY(at.getBlockY() + up + 1.1);
            if (mode.land().at(above.getBlockX(), above.getBlockY(), above.getBlockZ()) != null) continue;
            BlockData floor = world().getBlockData(above.getBlockX(), above.getBlockY() - 1, above.getBlockZ());
            if (floor.getMaterial().isOccluding()) world().spawnParticle(Particle.BLOCK, above, many, 0.5, 0.1, 0.5, 0, floor);
            return;
        }
    }

    /** Breaks its way up, block by block, until it is out in the open or in a room. */
    private void rise(Player target) {
        shake(12);
        if (rising++ < COMES_UP || rising % BITE != 0) return;
        if (!wallsHold()) {
            burstThrough(target);
            return;
        }
        Land land = mode.land();
        int x = at.getBlockX(), y = at.getBlockY(), z = at.getBlockZ();
        // The one it is in comes first
        if (land.at(x, y, z) == null && land.at(x, ++y, z) == null) {
            Location out = new Location(world(), x + 0.5, y + 0.4, z + 0.5);
            blast(out, "had something come up under their feet");
            glow(out, 2, 0.4);
            next(target);
            return;
        }
        var over = land.at(x, y, z);
        if (over.seconds() >= get("too-hard") || rising > TRIES) {
            Location floor = new Location(world(), x + 0.5, y + 1.1, z + 0.5);
            play(floor, Sound.BLOCK_ANVIL_LAND, 1.4, 0.5);
            world().spawnParticle(Particle.LARGE_SMOKE, floor, 12, 0.5, 0.1, 0.5, 0.02);
            next(target);
            return;
        }
        Location bitten = new Location(world(), x + 0.5, y + 0.5, z + 0.5);
        play(bitten, world().getBlockData(x, y, z).getSoundGroup().getBreakSound(), 1.6, 0.5);
        melt(x, y, z, get("power"));
        if (land.at(x, y, z) == null) at = bitten;
    }

    /** Comes out over the floor without breaking it first, unless it is hard. */
    private void burstThrough(Player target) {
        Location out = at.clone().add(0, DEEP + 0.6, 0);
        boolean holds = false;
        for (int up = 0; up <= DEEP; up++) {
            var stuff = mode.land().at(at.getBlockX(), at.getBlockY() + up, at.getBlockZ());
            holds |= stuff != null && stuff.seconds() >= get("too-hard");
        }
        if (holds) {
            play(out, Sound.BLOCK_ANVIL_LAND, 1.4, 0.5);
        } else {
            blast(out, "had something come up under their feet");
            glow(out, 2, 0.4);
        }
        next(target);
    }

    private void next(Player target) {
        if (++dives >= whole("dives")) over();
        else dive(target);
    }
}
