package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** A small star falls in on itself and drags the land and everyone in it along. Then it goes off. */
final class DyingStar extends FireAttack {
    private static final double HIGH = 6;

    private Shot star;

    DyingStar(DaybreakMode mode) {
        super(mode, "dying_star", "A dying star pulls everything in and then goes off. Sneak to hold on, and get behind something thick.", 70);
        blasts(34, 62, 8, 75);
        config.defineOption("seconds", 6, 1, 30, "How long it pulls (seconds)");
        config.defineOption("reach", 17, 2, 40, "How far it pulls (blocks)");
        config.defineOption("pull", 0.12, 0, 1, "How hard it pulls who does not sneak");
        config.defineOption("size", 3.4, 0.5, 10, "How big it is at first (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new DyingStar(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        Location below = target == null ? null : around(target, 7, 10);
        if (below == null) {
            finish();
            return;
        }
        star = shot(Kind.MAGMA, get("size"), below.add(0, HIGH, 0));
        play(below, Sound.BLOCK_BEACON_ACTIVATE, 2.5, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || star == null) return;
        double all = Math.max(20, warning(get("seconds") * 20)), done = ticks / all;
        star.age++;
        star.size = get("size") * (1 - 0.8 * done);
        move(star, star.at);
        if (ticks % 6 == 0) {
            ring(star.at.clone().subtract(0, HIGH - 0.2, 0), get("blast"), FIRE, 1.5f);
            play(star.at, Sound.BLOCK_BEACON_AMBIENT, 2.5, 0.5 + 1.4 * done);
        }
        // Light runs into it from all sides
        for (int i = 0; i < 6; i++) {
            Vector out = new Vector(random(-1, 1), random(-0.8, 1), random(-1, 1)).normalize();
            Location from = star.at.clone().add(out.clone().multiply(5));
            world().spawnParticle(Particle.FLAME, from, 0, -out.getX(), -out.getY(), -out.getZ(), 0.35);
        }
        if (ticks % 3 == 0) tear();
        pull(target);
        if (done < 1) return;
        world().spawnParticle(Particle.FLASH, star.at, 3, 0, 0, 0, 0, Color.fromRGB(0xFFE2C0));
        // Low enough to dig a crater
        Location at = star.at.clone().subtract(0, HIGH - 1.5, 0);
        blast(clear(star.at, at) ? at : star.at, "was next to a star when it died");
        glow(at, get("blast") * 0.8, 0.4);
        over();
    }

    /** Pulls a piece out of the land. */
    private void tear() {
        double reach = get("reach") * 0.7;
        Location spot = ground(star.at.getX() + random(-reach, reach), star.at.getZ() + random(-reach, reach));
        if (spot == null) return;
        var block = spot.subtract(0, 1, 0).getBlock();
        if (!canCrack(block.getX(), block.getY(), block.getZ()) || !clear(spot.add(0, 1.2, 0), star.at)) return;
        pulled(block, star.at, 14);
        melt(block.getX(), block.getY(), block.getZ(), get("power") / 2);
    }

    private void pull(Player target) {
        for (Player player : near(target)) {
            Location body = middle(player);
            Vector to = star.at.toVector().subtract(body.toVector());
            double far = to.length();
            if (far > get("reach") || far < 1.5 || player.isSneaking() || isExempt(player) || !clear(body, star.at)) continue;
            player.setVelocity(player.getVelocity().add(to.multiply(get("pull") * (1.2 - far / get("reach")) / far)));
        }
    }
}
