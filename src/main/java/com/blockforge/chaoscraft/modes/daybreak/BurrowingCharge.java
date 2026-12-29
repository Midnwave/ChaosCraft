package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** A fire charge that digs itself in, tunnels after you and comes up under your feet, also in a cave. */
final class BurrowingCharge extends FireAttack {
    private static final double DEEP = 4;
    private static final int COMES_UP = 14;

    private Location at;
    private int dives, dug, rising = -1;

    BurrowingCharge(DaybreakMode mode) {
        super(mode, "burrowing_charge", "It digs after you and comes up under your feet. Keep moving when the ground shakes, or stand on something hard.", 45);
        blasts(20, 36, 3.4, 34);
        config.defineOption("dives", 3, 1, 12, "How often it comes up");
        config.defineOption("speed", 4.6, 0.5, 14, "How fast it digs (blocks a second; players walk 4.3)");
        config.defineOption("seconds", 9, 1, 60, "It comes up after this long at the latest (seconds)");
        config.defineOption("too-hard", 40, 1, 3600, "A floor of blocks that last at least this long stops it (seconds in the block table; obsidian 75)");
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
        at = target.getLocation().add(Math.cos(angle) * 14, -DEEP, Math.sin(angle) * 14);
        dug = 0;
        rising = -1;
        play(at, Sound.BLOCK_DEEPSLATE_BREAK, 2, 0.5);
        Location top = ground(at.getX(), at.getZ());
        if (top != null && Math.abs(top.getY() - at.getY()) < 12) burst(top, 2.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        if (rising >= 0) {
            rise(target);
            return;
        }
        dug++;
        Vector to = target.getLocation().subtract(0, DEEP, 0).toVector().subtract(at.toVector());
        double step = speed(get("speed")) / 20, sideways = Math.hypot(to.getX(), to.getZ());
        if (to.length() > step) at.add(to.normalize().multiply(step));
        if (dug % 3 == 0) dig(at, 1.7, get("power") * 0.7);
        if (dug % 2 == 0) shake(5);
        if (dug % 7 == 0) play(at.clone().add(0, DEEP, 0), Sound.BLOCK_ROOTED_DIRT_BREAK, 1.8, 0.5);
        if (sideways > 1 && dug < get("seconds") * 20) return;
        rising = 0;
        play(at, Sound.ENTITY_WARDEN_DIG, 1.6, 1.4);
    }

    /** The floor above it jumps, so everyone can see where it is. */
    private void shake(int many) {
        Location above = at.clone().add(0, DEEP + 1, 0);
        for (int down = 0; down < DEEP + 2; down++, above.subtract(0, 1, 0)) {
            BlockData floor = world().getBlockData(above);
            if (!floor.getMaterial().isOccluding()) continue;
            above.setY(above.getBlockY() + 1.1);
            world().spawnParticle(Particle.BLOCK, above, many, 0.5, 0.1, 0.5, 0, floor);
            return;
        }
    }

    private void rise(Player target) {
        shake(12);
        if (rising++ < COMES_UP) return;
        Location out = at.clone().add(0, DEEP + 0.6, 0);
        if (floorHolds()) {
            play(out, Sound.BLOCK_ANVIL_LAND, 1.4, 0.5);
            world().spawnParticle(Particle.LARGE_SMOKE, out, 12, 0.5, 0.1, 0.5, 0.02);
        } else {
            blast(out, "had something come up under their feet");
            glow(out, 2, 0.4);
        }
        if (++dives >= whole("dives")) over();
        else dive(target);
    }

    private boolean floorHolds() {
        for (int up = 0; up <= DEEP; up++) {
            var stuff = mode.land().at(at.getBlockX(), at.getBlockY() + up, at.getBlockZ());
            if (stuff != null && stuff.seconds() >= get("too-hard")) return true;
        }
        return false;
    }
}
