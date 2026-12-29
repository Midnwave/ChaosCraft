package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

/**
 * A fire charge that flies after you, sticks to you and burns down. It sticks to the next block you hit instead. What
 * is in its way it blows up, and the next one tries again.
 */
final class ClingingCharge extends FireAttack {
    private static final double FAR = 28;

    private Shot charge;
    private Player holder;
    private Location stuck;
    private int thrown, burns;

    ClingingCharge(DaybreakMode mode) {
        super(mode, "clinging_charge", "A fire charge wants to stick to you, and blows up what is in its way. When it has you, hit any block to stick it there instead, and get away from it.", 45);
        blasts(26, 46, 4.6, 48);
        config.defineOption("fuse-seconds", 7, 1, 40, "Until it goes off (seconds)");
        config.defineOption("size", 1.1, 0.3, 4, "How big it is (blocks)");
        config.defineOption("charges", 3, 1, 20, "So many come until one of them has got to you");
        config.defineOption("speed", 1.1, 0.2, 4, "How fast it flies (blocks a tick)");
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
        if (target != null) send(target);
    }

    private void send(Player target) {
        thrown++;
        charge = shot(Kind.CHARGE, get("size"), entrance(target, FAR));
        charge.ghost = !wallsHold();
        play(charge.at, Sound.ENTITY_BLAZE_SHOOT, 2.4, 0.6);
    }

    /** Over their head, where everyone can see it, but not in the ceiling. */
    private Location seat(Player holder) {
        Location eye = holder.getEyeLocation();
        RayTraceResult ceiling = block(eye, new Vector(0, 1, 0), 1.1);
        return eye.add(0, ceiling == null ? 0.9 : Math.max(0.1, ceiling.getHitPosition().getY() - eye.getY() - 0.2), 0);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        if (holder == null) {
            follow(target, ticks);
            return;
        }
        if (!players().contains(holder)) {
            over();
            return;
        }
        charge.age++;
        move(charge, stuck != null ? stuck : seat(holder));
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

    private void follow(Player target, int ticks) {
        if (charge == null) {
            if (ticks % 16 == 0) send(target);
            return;
        }
        if (charge.age % 3 == 0) {
            Vector way = towards(charge.at, target);
            if (way.lengthSquared() > 0.01) charge.way = way.normalize().multiply(Math.min(speed(get("speed")), Math.max(0.3, charge.at.distance(middle(target)))));
        }
        Hit hit = step(charge);
        if (hit == null) return;
        if (hit.player() != null) {
            holder = hit.player();
            play(charge.at, Sound.BLOCK_HONEY_BLOCK_PLACE, 1.6, 0.5);
            return;
        }
        charge.remove();
        shots.remove(charge);
        charge = null;
        blast(hit.at(), "did not get rid of it");
        if (thrown >= whole("charges")) over();
    }

    @Override
    boolean struck(Player player, int x, int y, int z) {
        if (holder == null || stuck != null || !player.equals(holder)) return false;
        Location block = new Location(world(), x + 0.5, y + 0.5, z + 0.5);
        // On the side they hit it from
        stuck = block.clone().add(player.getEyeLocation().toVector().subtract(block.toVector()).normalize().multiply(0.95));
        play(stuck, Sound.BLOCK_HONEY_BLOCK_PLACE, 1.6, 0.8);
        world().spawnParticle(Particle.LAVA, stuck, 6, 0.2, 0.2, 0.2, 0);
        return true;
    }
}
