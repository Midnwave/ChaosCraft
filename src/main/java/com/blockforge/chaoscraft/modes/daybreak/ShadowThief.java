package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** Your shadow walks off into the sun. As long as it is gone no shade cools you, so go out and catch it. */
final class ShadowThief extends SunAttack {
    private static final int WALKS_OFF = 14, GLIDE = 3;
    private static final double SHY = 6, CAUGHT = 1.4;
    private static final Color DARK = Color.fromRGB(0x141018);

    private final List<BlockDisplay> parts = new ArrayList<>();
    private Interaction handle;
    private Location from, at, goal;
    /** How far it may still run from whoever comes near. */
    private double breath = 9;

    ShadowThief(DaybreakMode mode) {
        super(mode, "shadow_thief", "Your shadow has run off, and without it shade does not cool you. Touch the dark figure outside.", 50);
        hurts(10, 22);
        config.defineOption("seconds", 26, 5, 110, "How long you have to catch it (seconds)");
        config.defineOption("heat", 3, 0, 100, "Heat it costs each second, also in the shade (full at 100)");
        config.defineOption("distance", 9, 3, 24, "How far away it stands (blocks)");
        config.defineOption("speed", 2, 0, 10, "How fast it runs from who comes near (blocks a second; players walk 4.3)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new ShadowThief(mode);
    }

    @Override
    boolean possible(Player target) {
        return find(target) != null;
    }

    /** A place in the sun some way off, about as high as the player. */
    private Location find(Player target) {
        Location near = target.getLocation();
        Vector way = way();
        double first = ThreadLocalRandom.current().nextDouble(2 * Math.PI), away = get("distance");
        for (int i = 0; i < 16; i++) {
            double angle = first + i * 2 * Math.PI / 16;
            Location spot = ground(near.getX() + Math.cos(angle) * away, near.getZ() + Math.sin(angle) * away);
            if (spot == null || Math.abs(spot.getY() - near.getY()) > 7 || !spot.getBlock().isPassable() || spot.getBlock().isLiquid()) continue;
            if (mode.heat().light(spot.getX(), spot.getY() + 1, spot.getZ(), way, 0) > 0) return spot;
        }
        return null;
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        goal = find(target);
        if (goal == null) {
            finish();
            return;
        }
        from = target.getLocation();
        at = from.clone();
        Vector up = new Vector(0, 1, 0);
        parts.add(show(at, Material.BLACK_CONCRETE, rod(up, 0.02, 0.72, 0.3), GLIDE));
        parts.add(show(at, Material.BLACK_CONCRETE, rod(up, 0.72, 0.68, 0.52), GLIDE));
        parts.add(show(at, Material.BLACK_CONCRETE, rod(up, 1.42, 0.44, 0.44), GLIDE));
        // A shadow has no light of its own
        for (BlockDisplay part : parts) part.setBrightness(new Display.Brightness(0, 0));
        handle = handle(at, 1.1, 2);
        play(at, Sound.ENTITY_PHANTOM_SWOOP, 1.4, 0.5);
        play(at, Sound.ENTITY_ILLUSIONER_MIRROR_MOVE, 1, 0.6);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null || goal == null) return;
        if (ticks <= WALKS_OFF) {
            at = from.clone().add(goal.toVector().subtract(from.toVector()).multiply((double) ticks / WALKS_OFF));
        } else {
            run(target);
        }
        if (ticks % 2 == 0) {
            for (BlockDisplay part : parts) part.teleport(at);
            handle.teleport(at);
        }
        if (ticks % 4 == 0) world().spawnParticle(Particle.SMOKE, at.clone().add(0, 0.9, 0), 3, 0.2, 0.5, 0.2, 0);
        if (ticks % 20 == 0) {
            // A thread of dark on the ground shows which way it went
            Location feet = target.getLocation().add(0, 0.15, 0);
            Vector to = at.toVector().subtract(feet.toVector()).setY(0);
            if (to.lengthSquared() > 9) line(feet, feet.clone().add(to.normalize().multiply(3)), DARK, 1.1f, 0.25);
            play(at, Sound.ENTITY_PHANTOM_AMBIENT, 0.9, 0.5);
        }
        if (ticks % 10 == 0) {
            // As much as the shade would take away, and a little more
            double cools = mode.meter().inSun(target) ? 0 : 100 / mode.getSunConfig().number(SunSetting.COOL_SECONDS);
            heat(target, (cools + get("heat")) / 2);
        }
        if (ticks > WALKS_OFF + 10) {
            for (Player player : near(target)) {
                if (player.getLocation().distance(at) < CAUGHT) {
                    caught(target);
                    return;
                }
            }
        }
        if (ticks < get("seconds") * 20) return;
        hurt(target, "was left without a shadow");
        play(target.getLocation(), Sound.ENTITY_PHANTOM_BITE, 1.2, 0.6);
        fade();
        finish();
    }

    /** Away from who comes near, until it is out of breath. */
    private void run(Player target) {
        Player nearest = null;
        double least = SHY;
        for (Player player : near(target)) {
            double far = player.getLocation().distance(at);
            if (far >= least) continue;
            least = far;
            nearest = player;
        }
        double step = speed(get("speed")) / 20;
        if (nearest == null || breath <= 0 || step <= 0) return;
        Vector away = at.toVector().subtract(nearest.getLocation().toVector()).setY(0);
        if (away.lengthSquared() < 0.01) return;
        Vector move = away.normalize().multiply(step);
        Location next = ground(at.getX() + move.getX(), at.getZ() + move.getZ());
        // It does not climb walls
        if (next == null || Math.abs(next.getY() - at.getY()) > 1.3) return;
        breath -= step;
        at.add(move);
        at.setY(at.getY() + Math.clamp(next.getY() - at.getY(), -0.3, 0.3));
    }

    @Override
    boolean touched(Player player, Entity entity) {
        if (handle == null || !entity.equals(handle)) return false;
        Player target = getTargetPlayer();
        if (target != null) caught(target);
        return true;
    }

    private void caught(Player target) {
        fade();
        play(at, Sound.ENTITY_ILLUSIONER_PREPARE_MIRROR, 1.2, 1.3);
        line(at.clone().add(0, 0.8, 0), middle(target), DARK, 1.4f, 0.4);
        heat(target, -30);
        finish();
    }

    private void fade() {
        world().spawnParticle(Particle.LARGE_SMOKE, at.clone().add(0, 0.9, 0), 22, 0.25, 0.6, 0.25, 0.01);
    }
}
