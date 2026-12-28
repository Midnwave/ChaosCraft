package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.FireworkEffect;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Fireworks out of the sun itself, from where it really stands. They come after you; something solid stops them. */
class SunRockets extends SunAttack {
    private static final double FAR = 58;
    private static final int GIVE_UP = 90;

    /** One firework. The game draws it, and where it goes and what it hits is worked out here. */
    static final class Rocket {
        final Firework firework;
        Location at;
        Vector way;
        int age;

        Rocket(Firework firework, Location at, Vector way) {
            this.firework = firework;
            this.at = at;
            this.way = way;
        }
    }

    private final List<Rocket> flying = new ArrayList<>();
    private int launched;

    SunRockets(DaybreakMode mode) {
        super(mode, "sun_rockets", "Have something solid between you and the sun. They hit what is in the way, so not a thin wall.", 25);
        hurts(8, 18);
        config.defineOption("rockets", 6, 1, 60, "How many rockets");
        config.defineOption("gap-ticks", 8, 1, 100, "Ticks between two rockets");
        config.defineOption("warning-ticks", 40, 0, 200, "Ticks the sun flares before the first");
        config.defineOption("speed", 2.2, 0.5, 3.8, "How fast they fly (blocks a tick)");
        config.defineOption("turning", 0.07, 0, 0.5, "How well they follow (0 = straight ahead)");
        config.defineOption("blast", 2.5, 0.5, 10, "Width of the blast (blocks from its middle)");
        config.defineOption("block-heat", 0.3, 0, 1, "How much of a block's life one hit burns away (1 = all of it)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SunRockets(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        play(target.getLocation(), Sound.ENTITY_BLAZE_AMBIENT, 1.5, 0.5);
        play(target.getLocation(), Sound.BLOCK_BEACON_POWER_SELECT, 1, 0.7);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        int from = warning(get("warning-ticks"));
        if (ticks < from) {
            if (ticks % 3 == 0) flare(target);
            return;
        }
        if (launched < whole("rockets") && (ticks - from) % Math.max(1, whole("gap-ticks")) == 0) {
            launched++;
            launch(middle(target));
        }
        for (Iterator<Rocket> all = flying.iterator(); all.hasNext(); ) {
            if (!fly(all.next(), target)) all.remove();
        }
        if (launched >= whole("rockets") && flying.isEmpty()) finish();
    }

    /** Sparks on the face of the sun. */
    private void flare(Player target) {
        Location sun = target.getEyeLocation().add(way().multiply(24));
        target.spawnParticle(Particle.FIREWORK, sun, 6, 1.5, 1.5, 1.5, 0.12);
        target.spawnParticle(Particle.LAVA, sun, 2, 1.5, 1.5, 1.5, 0);
    }

    private void launch(Location aim) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        Location from = sunward(aim, FAR).add(0, random.nextDouble(-1, 2), random.nextDouble(-5, 5));
        Vector way = aim.toVector().subtract(from.toVector()).normalize().multiply(speed(get("speed")));
        flying.add(new Rocket(firework(from, way, FireworkEffect.Type.BALL), from, way));
        play(aim, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.6, 0.6);
    }

    /** @return false when it has gone off */
    private boolean fly(Rocket rocket, Player target) {
        double speed = rocket.way.length();
        Vector wanted = middle(target).toVector().subtract(rocket.at.toVector());
        if (wanted.lengthSquared() > 4) {
            rocket.way.multiply(1 - get("turning")).add(wanted.normalize().multiply(get("turning") * speed));
            rocket.way.normalize().multiply(speed);
            if (rocket.firework.isValid()) rocket.firework.setVelocity(rocket.way);
        }
        RayTraceResult hit = block(rocket.at, rocket.way, speed);
        for (Player player : players()) {
            Vector to = middle(player).toVector().subtract(rocket.at.toVector());
            double along = to.dot(rocket.way) / speed;
            if (along < 0 || along > speed || hit != null && along > hit.getHitPosition().distance(rocket.at.toVector())) continue;
            if (to.subtract(rocket.way.clone().multiply(along / speed)).length() > 1.1) continue;
            burst(rocket, rocket.at.clone().add(rocket.way.clone().multiply(along / speed)));
            return false;
        }
        if (hit != null) {
            var block = hit.getHitBlock();
            // A little before the wall, so the blast is outside of it
            burst(rocket, hit.getHitPosition().toLocation(world()).subtract(rocket.way.clone().normalize().multiply(0.2)));
            if (block != null) mode.heat().map().heat(block.getX(), block.getY(), block.getZ(), get("block-heat"));
            return false;
        }
        rocket.at.add(rocket.way);
        if (rocket.age++ < GIVE_UP) return true;
        burst(rocket, rocket.at);
        return false;
    }

    private void burst(Rocket rocket, Location at) {
        if (rocket.firework.isValid()) {
            rocket.firework.teleport(at);
            rocket.firework.detonate();
        }
        double wide = get("blast");
        for (Player player : players()) {
            double far = middle(player).distance(at);
            if (far > wide || !clear(at, middle(player))) continue;
            hurt(player, 1 - 0.5 * far / wide, "was shot down by the sun");
            heat(player, 12);
        }
    }
}
