package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** A piece of the sun that lands nearby, floats there and shoots at whoever it can see until it is broken. */
final class SunTurret extends FireAttack {
    private static final double FLOATS = 3;

    private Shot core;
    private Location seat;
    private Interaction handle;
    private int landed = -1, hits;

    SunTurret(DaybreakMode mode) {
        super(mode, "sun_turret", "A piece of the sun lands and shoots whoever it sees. Go and break it with a few hits, or hide behind something.", 55);
        blasts(14, 25, 2.2, 22);
        config.defineOption("hits", 8, 1, 100, "Hits to break it; arrows count");
        config.defineOption("gap-ticks", 22, 2, 200, "Ticks between two shots");
        config.defineOption("speed", 1.3, 0.2, 4, "How fast its shots fly (blocks a tick)");
        config.defineOption("range", 32, 5, 64, "How far it sees (blocks)");
        config.defineOption("seconds", 24, 3, 110, "It burns out after (seconds)");
        config.defineOption("size", 2, 0.5, 6, "How big it is (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SunTurret(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        Location to = target == null ? null : around(target, 11, 17);
        if (to == null) {
            finish();
            return;
        }
        seat = to.clone().add(0, FLOATS, 0);
        core = shot(Kind.MAGMA, get("size"), sky(to, 46));
        core.aim(to.clone().subtract(0, 0.6, 0), 26);
        core.mark = to;
        play(to, Sound.ENTITY_BLAZE_SHOOT, 2, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || core == null) return;
        if (landed < 0) {
            Hit hit = step(core);
            if (hit == null) return;
            blast(hit.at(), "was hit by a piece of the sun");
            landed = ticks;
            core.mark = null;
            handle = handle(seat.clone().subtract(0, core.size / 2 + 0.3, 0), core.size + 0.6, core.size + 0.6);
            return;
        }
        core.age++;
        move(core, seat.clone().add(0, 0.35 * Math.sin(ticks * 0.12), 0));
        hits += arrows(core.at, core.size);
        if (hits >= whole("hits") || ticks - landed > get("seconds") * 20) {
            burst(core.at, hits >= whole("hits") ? 4 : 1.5);
            play(core.at, Sound.ENTITY_BLAZE_DEATH, 2, 0.6);
            drop(handle);
            over();
            return;
        }
        if ((ticks - landed) % Math.max(2, whole("gap-ticks")) == 0) shoot(target);
        for (Shot shot : java.util.List.copyOf(shots)) {
            if (shot == core) continue;
            Hit hit = step(shot);
            if (hit == null) continue;
            shot.remove();
            shots.remove(shot);
            blast(hit.at(), "was shot by a piece of the sun");
        }
    }

    private void shoot(Player target) {
        Player seen = null;
        double nearest = get("range");
        for (Player player : near(target)) {
            double far = middle(player).distance(core.at);
            if (far >= nearest || !clear(core.at, middle(player))) continue;
            nearest = far;
            seen = player;
        }
        if (seen == null) return;
        Vector way = middle(seen).toVector().subtract(core.at.toVector()).normalize();
        Shot shot = shot(Kind.CHARGE, 0.9, core.at.clone().add(way.clone().multiply(core.size)));
        shot.way = way.multiply(speed(get("speed")));
        play(core.at, Sound.ENTITY_BLAZE_SHOOT, 1.6, 0.9);
        world().spawnParticle(Particle.FLAME, shot.at, 8, 0.2, 0.2, 0.2, 0.05);
    }

    @Override
    boolean touched(Player player, Entity entity) {
        if (handle == null || !entity.equals(handle)) return false;
        hits++;
        play(core.at, Sound.BLOCK_BASALT_BREAK, 1.6, 0.6);
        world().spawnParticle(Particle.LAVA, core.at, 8, 0.5, 0.5, 0.5, 0);
        return true;
    }
}
