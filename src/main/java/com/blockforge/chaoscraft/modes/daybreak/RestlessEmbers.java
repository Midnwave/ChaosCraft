package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/** Fire charges that circle around you and wait for you to stand still. Then one of them dives. */
final class RestlessEmbers extends FireAttack {
    private final List<Shot> circling = new ArrayList<>();
    private Location last;
    private double still;

    RestlessEmbers(DaybreakMode mode) {
        super(mode, "restless_embers", "Fire charges circle around you and dive when you stand still. Keep moving until they burn out.", 45);
        blasts(13, 24, 2, 18);
        config.defineOption("embers", 8, 1, 24, "How many circle around you");
        config.defineOption("still-ticks", 14, 2, 100, "Stand still for so many ticks and one dives");
        config.defineOption("seconds", 14, 2, 90, "They burn out after (seconds)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new RestlessEmbers(mode);
    }

    @Override
    boolean findsCaves() {
        return true;
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        last = target.getLocation();
        for (int i = 0; i < whole("embers"); i++) circling.add(shot(Kind.CHARGE, 0.8, middle(target)));
        play(center, Sound.ENTITY_BLAZE_AMBIENT, 1.4, 1.3);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || last == null) return;
        Location now = target.getLocation();
        // Turning on the spot or jumping does not count as moving
        still = flat(now, last) > 0.07 ? Math.max(0, still - 2) : still + 1;
        last = now;
        circle(target, ticks);
        if (ticks > 20 && still >= get("still-ticks") && !circling.isEmpty()) {
            still = 0;
            Shot one = circling.removeLast();
            one.age = 0;
            one.aim(now.clone().subtract(0, 0.4, 0), 9);
            one.mark = now;
            play(one.at, Sound.ENTITY_BLAZE_SHOOT, 1.2, 1.2);
        }
        for (Shot one : List.copyOf(shots)) {
            if (circling.contains(one)) continue;
            Hit hit = step(one);
            if (hit == null) continue;
            one.remove();
            shots.remove(one);
            blast(hit.at(), "stood still for too long");
        }
        if (ticks > get("seconds") * 20) {
            for (Shot one : circling) world().spawnParticle(Particle.LARGE_SMOKE, one.at, 4, 0.1, 0.1, 0.1, 0.01);
            circling.forEach(one -> {
                one.remove();
                shots.remove(one);
            });
            circling.clear();
        }
        if (shots.isEmpty()) over();
    }

    private void circle(Player target, int ticks) {
        // The nearer they come, the sooner one dives
        double wide = 3.4 - 1.6 * Math.min(1, still / get("still-ticks"));
        for (int i = 0; i < circling.size(); i++) {
            double angle = ticks * 0.13 + 2 * Math.PI * i / circling.size();
            Shot one = circling.get(i);
            one.age++;
            move(one, middle(target).add(new Vector(Math.cos(angle) * wide, 1.3 + 0.4 * Math.sin(ticks * 0.1 + i), Math.sin(angle) * wide)));
        }
    }
}
