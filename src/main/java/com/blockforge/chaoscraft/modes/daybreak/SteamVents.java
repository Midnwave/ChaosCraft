package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/** The ground water boils and finds its way up through your floor. Plug the vents before they blow. */
final class SteamVents extends SunAttack {
    private static final int SEEK = 4;

    /** The free place on top of a cracked piece of floor. */
    private record Vent(int x, int y, int z) {}

    private final List<Vent> vents = new ArrayList<>();
    private int blown;

    SteamVents(DaybreakMode mode) {
        super(mode, "steam_vents", "Steam hisses out of the floor. Put a block on each vent before it blows, or stand on it and sneak.", 40);
        hurts(8, 18);
        config.defineOption("vents", 3, 1, 12, "How many vents");
        config.defineOption("warning-ticks", 90, 10, 400, "Ticks they hiss before the first time");
        config.defineOption("blows", 3, 1, 20, "How many times they blow");
        config.defineOption("gap-ticks", 45, 5, 200, "Ticks between two times");
        config.defineOption("width", 2.4, 0.5, 8, "How far the steam reaches (blocks from the vent)");
        config.defineOption("heat", 25, 0, 100, "Heat for who is in it (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new SteamVents(mode);
    }

    @Override
    boolean possible(Player target) {
        return !find(target, 1).isEmpty();
    }

    /** Places on the floor of the room someone is in. */
    private List<Vent> find(Player target, int most) {
        Location feet = target.getLocation(), middle = middle(target);
        List<Vent> all = new ArrayList<>(), chosen = new ArrayList<>();
        Land land = mode.land();
        for (int dx = -SEEK; dx <= SEEK; dx++) {
            for (int dz = -SEEK; dz <= SEEK; dz++) {
                if (dx == 0 && dz == 0) continue;
                int x = feet.getBlockX() + dx, z = feet.getBlockZ() + dz;
                for (int y = feet.getBlockY() + 1; y >= feet.getBlockY() - 2; y--) {
                    if (land.at(x, y - 1, z) == null || land.at(x, y, z) != null || land.at(x, y + 1, z) != null) continue;
                    var there = land.state(x, y, z);
                    if (there != null && !there.liquid()) all.add(new Vent(x, y, z));
                    break;
                }
            }
        }
        Collections.shuffle(all, ThreadLocalRandom.current());
        for (Vent vent : all) {
            if (chosen.size() >= most) break;
            boolean close = chosen.stream().anyMatch(other -> Math.hypot(other.x - vent.x, other.z - vent.z) < 1.9);
            if (!close && clear(middle, mouth(vent).add(0, 0.5, 0))) chosen.add(vent);
        }
        return chosen;
    }

    private Location mouth(Vent vent) {
        return new Location(world(), vent.x + 0.5, vent.y + 0.05, vent.z + 0.5);
    }

    @Override
    boolean findsCaves() {
        return true;
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target == null) return;
        vents.addAll(find(target, whole("vents")));
        play(target.getLocation(), Sound.BLOCK_BUBBLE_COLUMN_UPWARDS_AMBIENT, 1.6, 0.5);
    }

    private boolean isBlocked(Vent vent) {
        return mode.land().at(vent.x, vent.y, vent.z) != null;
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        int from = warning(get("warning-ticks")), gap = Math.max(5, whole("gap-ticks"));
        if (ticks % 3 == 0) {
            for (Vent vent : vents) {
                if (isBlocked(vent)) continue;
                Location at = mouth(vent);
                double near = Math.min(1, (double) ticks / Math.max(1, from));
                world().spawnParticle(Particle.CLOUD, at, 0, 0, 0.06 + 0.12 * near, 0, 1);
                world().spawnParticle(Particle.LAVA, at, Math.random() < 0.15 * near ? 1 : 0, 0.2, 0, 0.2, 0);
                if (ticks % 15 == 0) play(at, Sound.BLOCK_LAVA_EXTINGUISH, 0.35 + 0.4 * near, 1.2 + 0.7 * near);
            }
        }
        if (ticks % 10 == 0 && !vents.isEmpty() && vents.stream().allMatch(this::isBlocked)) {
            for (Vent vent : vents) play(mouth(vent), Sound.BLOCK_PISTON_EXTEND, 0.7, 0.6);
            finish();
            return;
        }
        if (ticks < from || (ticks - from) % gap != 0) return;
        for (Vent vent : vents) blow(vent, target);
        if (++blown >= whole("blows") || vents.isEmpty()) finish();
    }

    private void blow(Vent vent, Player target) {
        Location at = mouth(vent);
        List<Player> near = near(target);
        boolean held = near.stream().anyMatch(player -> player.isSneaking() && Math.abs(player.getLocation().getY() - vent.y) < 1.2
                && Math.hypot(player.getLocation().getX() - at.getX(), player.getLocation().getZ() - at.getZ()) < 0.95);
        if (held || isBlocked(vent)) {
            play(at, Sound.BLOCK_PISTON_CONTRACT, 0.8, 0.6);
            return;
        }
        double wide = get("width");
        for (int i = 0; i < 26; i++) {
            // A count of 0 makes the three numbers the way it flies
            world().spawnParticle(Particle.CLOUD, at, 0, (Math.random() - 0.5) * 0.24, 0.25 + Math.random() * 0.3,
                    (Math.random() - 0.5) * 0.24, 1);
        }
        ring(at, wide, WHITE, 1.2f);
        play(at, Sound.ENTITY_BREEZE_WIND_BURST, 0.9, 1.3);
        play(at, Sound.BLOCK_FIRE_EXTINGUISH, 1, 0.7);
        for (Player player : near) {
            Location body = middle(player);
            if (Math.hypot(body.getX() - at.getX(), body.getZ() - at.getZ()) > wide || Math.abs(body.getY() - at.getY()) > 3
                    || !clear(at.clone().add(0, 0.6, 0), body)) continue;
            hurt(player, "was boiled by the ground water");
            heat(player, get("heat"));
        }
    }
}
