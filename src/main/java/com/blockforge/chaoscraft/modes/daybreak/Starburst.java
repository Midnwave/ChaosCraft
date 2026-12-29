package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

/** A small sun that spins over your head and throws fire in long spirals. */
final class Starburst extends FireAttack {
    private Shot star;

    Starburst(DaybreakMode mode) {
        super(mode, "starburst", "A small sun spins over you and throws fire in spirals. Walk around with the spiral, or get something solid in between.", 45);
        blasts(10, 18, 1.7, 15);
        config.defineOption("arms", 3, 1, 12, "How many arms the spiral has");
        config.defineOption("gap-ticks", 4, 1, 40, "Ticks between two sparks of an arm");
        config.defineOption("turn", 11, -90, 90, "How far it turns in between (degrees)");
        config.defineOption("seconds", 10, 1, 60, "How long it burns (seconds)");
        config.defineOption("speed", 0.7, 0.1, 3, "How fast the sparks fly (blocks a tick)");
        config.defineOption("height", 8, 2, 24, "How high over the ground it floats (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new Starburst(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        Location below = target == null ? null : around(target, 2, 6);
        if (below == null) {
            finish();
            return;
        }
        star = shot(Kind.MAGMA, 1.6, below.add(0, get("height"), 0));
        // It stays where it is, so it does not fly with the others
        shots.remove(star);
        play(below, Sound.BLOCK_BEACON_ACTIVATE, 2, 1.4);
    }

    @Override
    protected void run(int ticks) {
        if (target() == null || star == null) return;
        int from = warning(30), gap = Math.max(1, whole("gap-ticks"));
        star.age++;
        star.size = ticks < from ? 0.4 + 1.2 * ticks / from : 1.6;
        move(star, star.at);
        boolean burns = ticks < from + get("seconds") * 20;
        if (ticks >= from && burns && ticks % gap == 0) {
            int volley = (ticks - from) / gap, arms = whole("arms");
            // Near, further, far and back again, so that no distance is always quiet
            double steep = 0.75 + 0.95 * Math.abs(volley % 12 - 6) / 6.0;
            for (int arm = 0; arm < arms; arm++) {
                double angle = Math.toRadians(get("turn")) * volley + 2 * Math.PI * arm / arms;
                Shot spark = shot(Kind.SPARK, 0.4, star.at);
                spark.way = new Vector(Math.cos(angle), -steep, Math.sin(angle)).normalize().multiply(speed(get("speed")));
            }
            if (volley % 2 == 0) play(star.at, Sound.ENTITY_BLAZE_SHOOT, 0.9, 1.5);
        }
        fly((shot, hit) -> blast(hit.at(), "got caught in the arms of a small sun"));
        if (burns || !shots.isEmpty()) return;
        burst(star.at, 3);
        star.remove();
        over();
    }
}
