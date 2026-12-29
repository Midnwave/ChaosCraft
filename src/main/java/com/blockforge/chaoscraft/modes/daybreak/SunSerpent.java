package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;

/**
 * A serpent of magma that leaps out of the ground, dives back in where you stood, and bores on below. What was built it
 * cannot dive into: there it only knocks, and leaps off again.
 */
final class SunSerpent extends FireAttack {
    private static final int APART = 3;

    private final List<Shot> body = new ArrayList<>();
    /** Where its head has been, the newest first. */
    private final List<Location> path = new ArrayList<>();
    private Interaction handle;
    private Location from, to;
    private boolean below = true;
    private int into, leaps, hits;

    SunSerpent(DaybreakMode mode) {
        super(mode, "sun_serpent", "A serpent leaps out of the ground and dives in where you stood. Step aside, and hit its head as it passes.", 60);
        blasts(22, 40, 3, 36);
        config.defineOption("leaps", 5, 1, 24, "How often it leaps");
        config.defineOption("leap-ticks", 40, 12, 160, "How long it is in the air (ticks)");
        config.defineOption("high", 9, 2, 24, "How high it leaps (blocks)");
        config.defineOption("length", 9, 2, 20, "How many pieces it is long");
        config.defineOption("hits", 5, 1, 60, "Hits on its head to kill it; arrows count");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SunSerpent(mode);
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        to = target == null ? null : outside(target, 12, 16);
        if (to == null) {
            finish();
            return;
        }
        from = to.clone().subtract(0, 6, 0);
        for (int i = 0; i < whole("length"); i++) body.add(shot(Kind.MAGMA, i == 0 ? 2 : 1.5 - 0.8 * i / whole("length"), from));
        handle = handle(from, 2.6, 2.6);
        play(to, Sound.ENTITY_ENDER_DRAGON_GROWL, 2, 1.4);
    }

    @Override
    protected void run(int ticks) {
        Player target = target();
        if (target == null || to == null) return;
        int takes = Math.max(12, below ? 26 : warning(get("leap-ticks")));
        double done = Math.min(1, (double) ++into / takes), bow = 4 * done * (1 - done);
        Location head = from.clone().add(to.toVector().subtract(from.toVector()).multiply(done)).add(0, below ? -5 * bow : get("high") * bow, 0);
        if (below) {
            // Under houses it goes deeper, and not through their cellars
            Location under = sunk(head);
            if (under != null) head = under;
        } else if (into > 1 && wallsHold()) {
            Vector on = head.toVector().subtract(path.getFirst().toVector());
            RayTraceResult hit = on.lengthSquared() < 1e-6 ? null : block(path.getFirst(), on, on.length());
            if (hit != null) {
                // Something is in its way, so this is where it comes down
                head = hit.getHitPosition().toLocation(world()).subtract(on.normalize().multiply(0.25));
                to = head.clone();
                done = 1;
            }
        }
        follow(head);
        if (below) {
            // Behind its head, so that there is still something to bore into ahead of it
            if (into % 3 == 0) dig(path.get(Math.min(path.size() - 1, 5)), 1.5, get("power") * 0.6);
            if (into % 3 == 0) world().spawnParticle(Particle.LAVA, to, 3, 0.6, 0.1, 0.6, 0);
            if (into % 5 == 0) ring(to, get("blast") * 0.8, GOLD, 1.2f);
        } else {
            if (into % 4 == 0) ring(to, get("blast"), FIRE, 1.4f);
            bite(head);
            hits += arrows(head, 2.2);
        }
        if (hits >= whole("hits")) {
            for (Shot part : body) burst(part.at, 1.6);
            play(head, Sound.ENTITY_ENDER_DRAGON_HURT, 2, 0.6);
            drop(handle);
            over();
            return;
        }
        if (done < 1) return;
        turn(target);
    }

    private void follow(Location head) {
        path.addFirst(head);
        if (path.size() > body.size() * APART + 1) path.removeLast();
        for (int i = 0; i < body.size(); i++) {
            body.get(i).age++;
            move(body.get(i), path.get(Math.min(path.size() - 1, i * APART)).clone());
        }
        handle.teleport(head.clone().subtract(0, 1.3, 0));
    }

    /** Out of the ground, or into it. */
    private void turn(Player target) {
        blast(to.clone().add(0, 0.5, 0), below ? 0.8 : 1, "was in the way of the serpent");
        into = 0;
        from = to;
        boolean dives = !below && landsOnGround();
        if (below || !dives) {
            if (!below && ++leaps >= whole("leaps")) {
                drop(handle);
                over();
                return;
            }
            below = false;
            Location feet = target.getLocation(), on = ground(feet.getX(), feet.getZ());
            to = on == null ? from.clone() : on;
            play(from, Sound.ENTITY_ENDER_DRAGON_FLAP, 2, 0.6);
        } else {
            if (++leaps >= whole("leaps")) {
                drop(handle);
                over();
                return;
            }
            Location next = outside(target, 9, 14);
            to = next == null ? from.clone() : next;
            below = true;
        }
    }

    /** Is there bare ground where it has come down? */
    private boolean landsOnGround() {
        if (!wallsHold()) return true;
        for (int down = 0; down < 4; down++) {
            int x = to.getBlockX(), y = to.getBlockY() - down, z = to.getBlockZ();
            if (mode.land().passes(x, y, z)) continue;
            return mode.land().natural(x, y, z);
        }
        return false;
    }

    private void bite(Location head) {
        if (into % 5 != 0) return;
        for (Player player : players()) {
            if (middle(player).distance(head) > 2.2 || !reaches(head, middle(player))) continue;
            hurt(player, 0.6, "was bitten by a serpent of the sun");
            heat(player, get("heat"));
        }
    }

    @Override
    boolean touched(Player player, Entity entity) {
        if (handle == null || !entity.equals(handle)) return false;
        hits++;
        play(handle.getLocation(), Sound.ENTITY_BLAZE_HURT, 1.4, 0.6);
        world().spawnParticle(Particle.LAVA, handle.getLocation().add(0, 1.3, 0), 8, 0.4, 0.4, 0.4, 0);
        return true;
    }
}
