package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** An ember that follows you, slower than you run, and grows all the time. The first thing it touches sets it off. */
final class GrowingEmber extends FireAttack {
    private Shot ember;

    GrowingEmber(DaybreakMode mode) {
        super(mode, "growing_ember", "An ember follows you and grows until it touches something. Lead it into a hill while it is still small.", 50);
        blasts(17, 30, 2.6, 24);
        config.defineOption("grows", 3.2, 1, 10, "How many times as big its blast gets");
        config.defineOption("grow-seconds", 15, 1, 90, "Until it is that big (seconds)");
        config.defineOption("speed", 3.5, 0.3, 14, "How fast it follows (blocks a second; players walk 4.3)");
        config.defineOption("seconds", 32, 3, 110, "It goes off by itself after (seconds)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new GrowingEmber(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        Location below = target == null ? null : around(target, 16, 20);
        if (below == null) {
            finish();
            return;
        }
        ember = shot(Kind.CHARGE, 0.6, below.add(0, 5, 0));
        play(below, Sound.ENTITY_BLAZE_AMBIENT, 2, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || ember == null) return;
        double grown = 1 + (get("grows") - 1) * Math.min(1, ticks / (get("grow-seconds") * 20));
        if (ticks % 6 == 0) grow(ember, 0.6 + 1.1 * (grown - 1));
        Vector to = middle(target).toVector().subtract(ember.at.toVector());
        double step = speed(get("speed")) / 20;
        // It swings round slowly, so it can be led past a corner or into one
        Vector wanted = to.lengthSquared() < 0.01 ? new Vector() : to.normalize().multiply(step);
        ember.way = ember.way.multiply(0.9).add(wanted.multiply(0.1));
        ember.age = Math.min(ember.age, 100 + ticks % 4);
        if (ticks % 14 == 0) play(ember.at, Sound.BLOCK_FIRE_AMBIENT, 1.4 + grown / 2, 1.3 - 0.2 * grown);
        if (ticks % 10 == 0) ring(ember.at.clone().subtract(0, ember.size / 2, 0), get("blast") * grown, GOLD, 1);
        Hit hit = step(ember);
        if (hit == null && ticks < get("seconds") * 20) return;
        Location at = hit == null ? ember.at : hit.at();
        blast(at, grown, "let the ember get too big");
        if (grown > 2) glow(at, get("blast") * grown * 0.7, 0.35);
        over();
    }
}
