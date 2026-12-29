package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.Deque;

/** Every place where you walk goes off a moment later. Where the holes are is up to you. */
final class EchoBlasts extends FireAttack {
    private record Step(Location at, int when) {}

    private final Deque<Step> trail = new ArrayDeque<>();

    EchoBlasts(DaybreakMode mode) {
        super(mode, "echo_blasts", "Where you walk goes off a moment later. Never turn back, lead it away from your house, or shut yourself in.", 45);
        blasts(17, 30, 2.7, 26);
        config.defineOption("seconds", 12, 2, 80, "How long your steps glow (seconds)");
        config.defineOption("delay-ticks", 34, 5, 200, "Ticks until a step goes off");
        config.defineOption("gap-ticks", 8, 1, 60, "Ticks between two steps that go off");
    }

    @Override
    public AbstractAttack newInstance() {
        return new EchoBlasts(mode);
    }

    @Override
    boolean findsCaves() {
        return true;
    }

    /** It cannot follow anyone into a closed house. */
    @Override
    boolean possible(Player target) {
        return !sealed(target);
    }

    @Override
    protected void onSpawn(Location center) {
        play(center, Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 1.8, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        boolean walking = ticks <= get("seconds") * 20;
        if (walking && ticks % Math.max(1, whole("gap-ticks")) == 0 && !sealed(target)) {
            trail.add(new Step(target.getLocation().add(0, 0.4, 0), ticks));
            play(target.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 0.8, 0.6);
        }
        int delay = Math.max(5, warning(get("delay-ticks")));
        if (ticks % 3 == 0) {
            for (Step step : trail) {
                double near = Math.min(1, (double) (ticks - step.when) / delay);
                world().spawnParticle(Particle.FLAME, step.at, 1 + (int) (4 * near), 0.2, 0.05, 0.2, 0.02);
            }
        }
        while (!trail.isEmpty() && ticks - trail.peek().when >= delay) blast(trail.poll().at, "went back the way they came");
        if (!walking && trail.isEmpty()) over();
    }
}
