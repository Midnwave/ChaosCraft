package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** A piece of the sun as big as a hut comes down, and the place where it will land creeps after you. */
final class SunBoulder extends FireAttack {
    private Location mark, from;
    private Shot boulder;

    SunBoulder(DaybreakMode mode) {
        super(mode, "sun_boulder", "A piece of the sun comes down and its ring follows you. Run, and turn away when the ring stops.", 70);
        blasts(32, 60, 7.5, 80);
        config.defineOption("fall-seconds", 6, 1, 30, "How long it falls (seconds)");
        config.defineOption("follow", 3.4, 0, 12, "How fast its ring follows (blocks a second; players walk 4.3)");
        config.defineOption("stops-ticks", 24, 0, 200, "Ticks before it lands in which the ring stands still");
        config.defineOption("size", 5, 1, 12, "How big it is (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SunBoulder(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        mark = ground(center.getX(), center.getZ());
        if (mark == null) {
            finish();
            return;
        }
        from = sky(mark, 66);
        boulder = shot(Kind.MAGMA, get("size"), from);
        play(mark, Sound.ENTITY_WITHER_SHOOT, 2, 0.5);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || boulder == null) return;
        int falls = Math.max(10, warning(get("fall-seconds") * 20));
        if (falls - ticks > get("stops-ticks")) follow(target);
        double done = Math.min(1, (double) ticks / falls);
        boulder.age++;
        // Slow at first, as if it only then found its way
        move(boulder, from.clone().add(mark.toVector().subtract(from.toVector()).multiply(done * done)));
        if (ticks % 4 == 0) {
            ring(mark, get("blast"), FIRE, 1.8f);
            ring(mark, get("blast") * (1 - done), GOLD, 1.4f);
        }
        if (ticks % 12 == 0) play(mark, Sound.ENTITY_BLAZE_BURN, 2, 0.5 + 0.5 * done);
        if (done < 1) return;
        blast(mark.clone().add(0, 0.6, 0), "was flattened by a piece of the sun");
        glow(mark, get("blast") * 0.7, 0.45);
        over();
    }

    private void follow(Player target) {
        Vector to = target.getLocation().toVector().subtract(mark.toVector()).setY(0);
        double step = speed(get("follow")) / 20;
        if (to.length() < step) return;
        to.normalize().multiply(step);
        Location next = ground(mark.getX() + to.getX(), mark.getZ() + to.getZ());
        if (next != null) mark = next;
    }
}
