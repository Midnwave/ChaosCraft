package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * Fire charges that come to you one after another, circle around you and wait for you to stand still. Then one of them
 * dives. A wall in their way they blow up, and those that are left come in through the hole.
 */
final class RestlessEmbers extends FireAttack {
    private static final double FAR = 30, NEAR = 4.2;

    private final List<Shot> coming = new ArrayList<>(), circling = new ArrayList<>();
    private Location last;
    private double still;
    private int sent;

    RestlessEmbers(DaybreakMode mode) {
        super(mode, "restless_embers", "Fire charges come and circle around you, and dive when you stand still. Keep moving until they burn out, or keep them out with walls that hold.", 45);
        blasts(13, 24, 2, 18);
        config.defineOption("embers", 8, 1, 24, "How many circle around you");
        config.defineOption("still-ticks", 14, 2, 100, "Stand still for so many ticks and one dives");
        config.defineOption("speed", 1.1, 0.2, 4, "How fast they come (blocks a tick)");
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
        if (target != null) last = target.getLocation();
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || last == null) return;
        boolean out = ticks > get("seconds") * 20;
        if (sent < whole("embers") && ticks % 4 == 0 && !out) {
            sent++;
            Shot one = shot(Kind.CHARGE, 0.8, entrance(target, FAR));
            one.ghost = !wallsHold();
            coming.add(one);
            play(one.at, Sound.ENTITY_BLAZE_AMBIENT, 2, 1.3);
        }
        Location now = target.getLocation();
        // Turning on the spot or jumping does not count as moving
        still = flat(now, last) > 0.07 ? Math.max(0, still - 2) : still + 1;
        last = now;
        come(target);
        circle(target, ticks);
        if (ticks > 20 && still >= get("still-ticks") && !circling.isEmpty()) {
            still = 0;
            Shot one = circling.removeLast();
            one.age = 0;
            one.ghost = false;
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
            coming.remove(one);
            blast(hit.at(), "stood still for too long");
        }
        if (out) {
            burnOut(circling);
            burnOut(coming);
        }
        if (shots.isEmpty() && (out || sent >= whole("embers"))) over();
    }

    private void burnOut(List<Shot> embers) {
        for (Shot one : embers) {
            world().spawnParticle(Particle.LARGE_SMOKE, one.at, 4, 0.1, 0.1, 0.1, 0.01);
            one.remove();
            shots.remove(one);
        }
        embers.clear();
    }

    /** Those on their way fly to the player, or to the hole they can get in by. */
    private void come(Player target) {
        for (Shot one : List.copyOf(coming)) {
            if (one.at.distance(middle(target)) < NEAR && reaches(one.at, middle(target))) {
                coming.remove(one);
                circling.add(one);
            } else if (one.age % 3 == 0) {
                Vector way = towards(one.at, target);
                if (way.lengthSquared() > 0.01) one.way = way.normalize().multiply(speed(get("speed")));
            }
        }
    }

    private void circle(Player target, int ticks) {
        // The nearer they come, the sooner one dives
        double wide = 3.4 - 1.6 * Math.min(1, still / get("still-ticks"));
        Location middle = middle(target);
        // Whoever has got behind a wall is followed again
        for (Shot one : List.copyOf(circling)) {
            if (reaches(one.at, middle)) continue;
            circling.remove(one);
            coming.add(one);
            one.age = 0;
        }
        for (int i = 0; i < circling.size(); i++) {
            double angle = ticks * 0.13 + 2 * Math.PI * i / circling.size();
            Shot one = circling.get(i);
            one.age++;
            Vector out = new Vector(Math.cos(angle) * wide, 1.3 + 0.4 * Math.sin(ticks * 0.1 + i), Math.sin(angle) * wide);
            // In a small room they stay on this side of the walls
            RayTraceResult wall = wallsHold() ? block(middle, out, out.length()) : null;
            if (wall != null) out.multiply(Math.max(0.2, wall.getHitPosition().distance(middle.toVector()) - 0.5) / out.length());
            move(one, middle.clone().add(out));
        }
    }
}
