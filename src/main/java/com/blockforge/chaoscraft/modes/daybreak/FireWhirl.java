package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/** A whirl of fire that hunts whoever it can hear. It tears the ground up and throws everyone in it into the air. */
final class FireWhirl extends FireAttack {
    private static final double HIGH = 9;
    /** How far it goes up or down in a tick. */
    private static final double CLIMB = 0.6;

    private final List<Shot> rocks = new ArrayList<>();
    private Location at;
    private Vector drift = new Vector(0.1, 0, 0);

    FireWhirl(DaybreakMode mode) {
        super(mode, "fire_whirl", "A whirl of fire hunts whoever it hears. Sneak and it loses you; run and it comes after you. Walls keep it out while they stand.", 55);
        hurts(10, 18);
        config.defineOption("radius", 3.2, 0.5, 12, "Who is within this many blocks of its middle is in it");
        config.defineOption("every-ticks", 8, 1, 100, "Who is in it is hurt every so many ticks");
        config.defineOption("speed", 5, 0.5, 16, "How fast it hunts (blocks a second; players walk 4.3 and sprint 5.6)");
        config.defineOption("seconds", 18, 2, 100, "How long it lasts (seconds)");
        config.defineOption("lift", 0.75, 0, 3, "How hard it throws players up");
        config.defineOption("power", 14, 0, 500, "What it does to the ground, in seconds of full sun, twice a second");
        config.defineOption("heat", 10, 0, 100, "Heat for who is in it, each time (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new FireWhirl(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        at = target == null ? null : around(target, 16, 20);
        if (at == null) {
            finish();
            return;
        }
        for (int i = 0; i < 4; i++) rocks.add(shot(Kind.MAGMA, 0.7, at));
        play(at, Sound.ENTITY_BREEZE_CHARGE, 2.5, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || at == null) return;
        hunt(target);
        whirl(ticks);
        if (ticks % 10 == 0) dig(at.clone().subtract(0, 0.3, 0), 1.9, get("power"));
        if (ticks % Math.max(1, whole("every-ticks")) == 0) {
            for (Player player : near(target)) {
                Location feet = player.getLocation();
                if (flat(feet, at) > get("radius") || feet.getY() < at.getY() - 2 || feet.getY() > at.getY() + HIGH
                        || !blowsAt(player)) continue;
                hurt(player, "was carried off by a whirl of fire");
                heat(player, get("heat"));
                if (!isExempt(player)) player.setVelocity(new Vector(random(-0.3, 0.3), get("lift"), random(-0.3, 0.3)));
            }
        }
        if (ticks > get("seconds") * 20) over();
    }

    /** Is there no wall and no roof between the middle of the whirl and a player? */
    private boolean blowsAt(Player player) {
        Location body = middle(player), axis = at.clone();
        axis.setY(Math.clamp(body.getY(), at.getY() + 0.5, at.getY() + HIGH));
        return reaches(axis, body);
    }

    private void hunt(Player target) {
        Player heard = null;
        double nearest = 45;
        for (Player player : near(target)) {
            double far = flat(player.getLocation(), at);
            if (player.isSneaking() || far >= nearest) continue;
            heard = player;
            nearest = far;
        }
        double step = speed(get("speed")) / 20;
        Vector wanted;
        if (heard == null) {
            // Nobody to be heard: it wanders
            wanted = drift.clone().rotateAroundY(random(-0.35, 0.35)).multiply(0.97);
            if (wanted.length() < step * 0.4) wanted.normalize().multiply(step * 0.4);
        } else {
            wanted = heard.getLocation().toVector().subtract(at.toVector()).setY(0);
            if (wanted.length() > step) wanted.normalize().multiply(step);
        }
        // It cannot turn on the spot
        drift = drift.multiply(0.88).add(wanted.multiply(0.12));
        Location next = ground(at.getX() + drift.getX(), at.getZ() + drift.getZ());
        if (next == null) return;
        double up = next.getY() - at.getY();
        if (up > CLIMB) {
            // It climbs a wall or a slope before it goes on, or else it would be inside of it on its way up
            at.setY(at.getY() + CLIMB);
            return;
        }
        next.setY(at.getY() + Math.max(up, -CLIMB));
        at = next;
    }

    private void whirl(int ticks) {
        double radius = get("radius");
        for (int i = 0; i < 14; i++) {
            double up = i / 14.0, angle = ticks * 0.42 + i * 0.75, wide = 0.5 + radius * up;
            Location spot = at.clone().add(Math.cos(angle) * wide, up * HIGH, Math.sin(angle) * wide);
            air().spawnParticle(Particle.FLAME, spot, 2, 0.12, 0.2, 0.12, 0.01, null, true);
            if (i % 3 == ticks % 3) air().spawnParticle(Particle.LARGE_SMOKE, spot, 1, 0.1, 0.1, 0.1, 0.01);
        }
        for (int i = 0; i < rocks.size(); i++) {
            Shot rock = rocks.get(i);
            double up = (ticks * 0.012 + i / 4.0) % 1, angle = ticks * 0.3 + i * Math.PI / 2, wide = 0.6 + radius * up;
            rock.age++;
            move(rock, at.clone().add(Math.cos(angle) * wide, 0.5 + up * (HIGH - 1), Math.sin(angle) * wide));
        }
        if (ticks % 9 == 0) play(at, Sound.ENTITY_BREEZE_IDLE_GROUND, 2, 0.5);
        if (ticks % 16 == 0) play(at, Sound.BLOCK_FIRE_AMBIENT, 2.5, 0.6);
    }
}
