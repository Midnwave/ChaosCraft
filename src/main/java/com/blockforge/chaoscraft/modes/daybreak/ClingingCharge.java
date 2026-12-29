package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** A fire charge that sticks to you and burns down. It sticks to the next block you hit instead. */
final class ClingingCharge extends FireAttack {
    private Shot charge;
    private Location stuck;
    private boolean caught;
    private int burns;

    ClingingCharge(DaybreakMode mode) {
        super(mode, "clinging_charge", "A fire charge sticks to you. Hit any block to stick it there instead, and get away from it.", 45);
        blasts(26, 46, 4.6, 48);
        config.defineOption("fuse-seconds", 7, 1, 40, "Until it goes off (seconds)");
        config.defineOption("size", 1.1, 0.3, 4, "How big it is (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new ClingingCharge(mode);
    }

    @Override
    boolean findsCaves() {
        return true;
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        charge = shot(Kind.CHARGE, get("size"), target.getEyeLocation().add(way().multiply(12)));
        play(center, Sound.ENTITY_BLAZE_SHOOT, 1.6, 0.6);
    }

    /** Over their head, where everyone can see it. */
    private Location seat(Player target) {
        return target.getEyeLocation().add(0, 0.9, 0);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || charge == null) return;
        charge.age++;
        if (!caught) {
            // It comes through walls, as it is only fire until it has somebody
            charge.aim(seat(target), Math.max(1, 14 - ticks));
            move(charge, charge.at.clone().add(charge.way));
            if (ticks < 14) return;
            caught = true;
            play(charge.at, Sound.BLOCK_HONEY_BLOCK_PLACE, 1.6, 0.5);
        }
        move(charge, stuck != null ? stuck : seat(target));
        int fuse = Math.max(20, warning(get("fuse-seconds") * 20)), left = fuse - burns++;
        if (left % (left > 80 ? 16 : left > 30 ? 8 : 3) == 0) {
            play(charge.at, Sound.BLOCK_NOTE_BLOCK_HAT, 1.6, 1 + (1 - (double) left / fuse));
            grow(charge, get("size") * (left % 2 == 0 ? 1.4 : 1));
        }
        if (stuck != null && ticks % 8 == 0) ring(stuck, get("blast"), FIRE, 1.2f);
        if (left > 0) return;
        blast(charge.at, "did not get rid of it");
        over();
    }

    @Override
    boolean struck(Player player, int x, int y, int z) {
        if (!caught || stuck != null || !player.equals(getTargetPlayer())) return false;
        Location block = new Location(world(), x + 0.5, y + 0.5, z + 0.5);
        // On the side they hit it from
        stuck = block.clone().add(player.getEyeLocation().toVector().subtract(block.toVector()).normalize().multiply(0.95));
        play(stuck, Sound.BLOCK_HONEY_BLOCK_PLACE, 1.6, 0.8);
        world().spawnParticle(Particle.LAVA, stuck, 6, 0.2, 0.2, 0.2, 0);
        return true;
    }
}
