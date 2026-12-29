package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

/** A comet that breaks apart in the air. Its pieces fly outwards, so the only quiet place is right under it. */
final class SplittingComet extends FireAttack {
    private static final double HIGH = 15;

    private Shot comet;
    private Location below;
    private int came, next = 1;

    SplittingComet(DaybreakMode mode) {
        super(mode, "splitting_comet", "A comet breaks apart and its pieces fly outwards. Stand right under it and stay there.", 45);
        blasts(15, 27, 2.8, 24);
        config.defineOption("comets", 2, 1, 10, "How many comets, one after the other");
        config.defineOption("pieces", 7, 3, 24, "Pieces in the first ring; the second ring has twice as many");
        config.defineOption("quiet", 2.6, 0, 12, "Nothing comes down this near to the place under it (blocks)");
        config.defineOption("fall-ticks", 46, 10, 200, "Ticks until it breaks apart");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SplittingComet(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        // The first one comes with the first tick
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null) return;
        if (comet == null && ticks >= next && came < whole("comets")) {
            Location to = around(target, 3, 8);
            if (to == null) {
                finish();
                return;
            }
            came++;
            below = to;
            Location breaks = to.clone().add(0, HIGH, 0);
            comet = shot(Kind.MAGMA, 2.4, sky(breaks, 48));
            comet.aim(breaks, warning(get("fall-ticks")));
            play(to, Sound.ENTITY_GHAST_SHOOT, 2, 0.5);
        }
        if (comet != null && ticks % 5 == 0) ring(below, Math.max(1, get("quiet")), WHITE, 1.4f);
        if (comet != null && comet.at.getY() <= below.getY() + HIGH + 0.5) apart(ticks);
        fly((shot, hit) -> {
            if (shot == comet) {
                comet = null;
                next = ticks + 40;
            }
            blast(hit.at(), shot.size > 2 ? 1.6 : 1, "was hit by a piece of a comet");
        });
        if (comet == null && came >= whole("comets") && shots.isEmpty()) over();
    }

    private void apart(int ticks) {
        Location at = comet.at;
        comet.remove();
        shots.remove(comet);
        comet = null;
        next = ticks + 50;
        burst(at, 3);
        double blast = get("blast");
        int pieces = whole("pieces");
        throwRing(at, pieces, get("quiet") + blast, 24);
        throwRing(at, pieces * 2, get("quiet") + blast * 2.8, 32);
    }

    private void throwRing(Location from, int pieces, double wide, int ticks) {
        double first = random(0, Math.PI);
        for (int i = 0; i < pieces; i++) {
            double angle = first + 2 * Math.PI * i / pieces;
            Location to = ground(below.getX() + Math.cos(angle) * wide, below.getZ() + Math.sin(angle) * wide);
            if (to == null) continue;
            Shot piece = shot(Kind.CHARGE, 1.1, from);
            piece.lob(to.clone().subtract(0, 0.6, 0), ticks, 0.03);
            piece.mark = to;
        }
    }
}
