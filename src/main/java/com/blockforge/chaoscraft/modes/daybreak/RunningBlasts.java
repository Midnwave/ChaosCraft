package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Blasts that run over the ground towards you like fire along a fuse. They cannot get over a gap or up a wall. */
final class RunningBlasts extends FireAttack {
    /** So big a step up or down is the end of a line. */
    private static final double STEP = 2;

    private static final class Fuse {
        private Location at;
        private int steps;
    }

    private final List<Fuse> fuses = new ArrayList<>();

    RunningBlasts(DaybreakMode mode) {
        super(mode, "running_blasts", "Blasts run over the ground towards you. Dig a gap two blocks deep in their way, or put up a wall two high.", 40);
        blasts(15, 27, 2.4, 24);
        config.defineOption("lines", 4, 1, 16, "How many lines, from all sides");
        config.defineOption("gap-ticks", 6, 1, 60, "Ticks between two blasts of a line");
        config.defineOption("step", 2.4, 0.5, 8, "Blocks from one blast to the next");
        config.defineOption("begins", 22, 4, 48, "How far away they begin (blocks)");
        config.defineOption("blasts", 16, 1, 80, "A line ends after so many blasts");
    }

    @Override
    public AbstractAttack newInstance() {
        return new RunningBlasts(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        double first = random(0, Math.PI), far = get("begins");
        int lines = whole("lines");
        for (int i = 0; i < lines; i++) {
            double angle = first + 2 * Math.PI * i / lines;
            Fuse fuse = new Fuse();
            fuse.at = ground(center.getX() + Math.cos(angle) * far, center.getZ() + Math.sin(angle) * far);
            if (fuse.at != null) fuses.add(fuse);
        }
        play(center, Sound.ENTITY_TNT_PRIMED, 2, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        int from = warning(24), gap = Math.max(1, whole("gap-ticks"));
        for (Iterator<Fuse> all = fuses.iterator(); all.hasNext(); ) {
            Fuse fuse = all.next();
            world().spawnParticle(Particle.FLAME, fuse.at, 3, 0.3, 0.2, 0.3, 0.03);
            if (ticks < from || ticks % gap != 0) continue;
            if (!runOn(fuse, target)) all.remove();
        }
        if (fuses.isEmpty()) over();
    }

    /** @return whether it goes on after this blast */
    private boolean runOn(Fuse fuse, Player target) {
        Vector to = target.getLocation().toVector().subtract(fuse.at.toVector()).setY(0);
        double left = to.length(), step = get("step");
        boolean there = left <= step;
        Vector side = new Vector(-to.getZ(), 0, to.getX());
        if (left > 0.01) to.multiply(Math.min(step, left) / left).add(side.multiply(random(-0.8, 0.8) / left));
        Location next = ground(fuse.at.getX() + to.getX(), fuse.at.getZ() + to.getZ());
        if (next == null) return false;
        double up = next.getY() - fuse.at.getY();
        if (Math.abs(up) >= STEP) {
            // It goes off at the foot of the wall, or at the edge
            blast(fuse.at.clone().add(0, 0.6, 0), "was at the end of the fuse");
            return false;
        }
        fuse.at = next;
        blast(next.clone().add(0, 0.6, 0), "was at the end of the fuse");
        return !there && ++fuse.steps < whole("blasts");
    }
}
