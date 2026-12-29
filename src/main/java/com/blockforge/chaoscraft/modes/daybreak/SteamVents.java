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

/**
 * The ground water boils and finds its way up. It comes out of bare ground at once, but a floor that somebody has built
 * it has to crack first. Plug the vents before they blow.
 */
final class SteamVents extends SunAttack {
    private static final int SEEK = 4;
    /** Ticks between two times it is looked how far a floor has cracked. */
    private static final int CRACK_EVERY = 5;
    /** Through so many blocks of floor it can get. */
    private static final int THICKEST = 4;

    private static final class Vent {
        /** The free place on top of the floor. */
        private final int x, y, z;
        /** The free place it comes out at now: deeper when it has cracked something. */
        private int mouth;

        private Vent(int x, int y, int z) {
            this.x = x;
            this.y = this.mouth = y;
            this.z = z;
        }
    }

    private final List<Vent> vents = new ArrayList<>();
    private int blown;

    SteamVents(DaybreakMode mode) {
        super(mode, "steam_vents", "Steam cracks your floor and hisses out of it. Repair the cracks, put a block on each vent before it blows, or stand on it and sneak.", 40);
        hurts(8, 18);
        config.defineOption("vents", 3, 1, 12, "How many vents");
        config.defineOption("warning-ticks", 90, 10, 400, "Ticks they hiss before the first time");
        config.defineOption("blows", 3, 1, 20, "How many times they blow");
        config.defineOption("gap-ticks", 45, 5, 200, "Ticks between two times");
        config.defineOption("width", 2.4, 0.5, 8, "How far the steam reaches (blocks from the vent)");
        config.defineOption("floor-power", 4, 0, 500, "How fast it gets through a floor that was built, in seconds of full sun each second (stone lasts 15, obsidian 75)");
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
            if (!close && clear(middle, top(vent).add(0, 0.5, 0))) chosen.add(vent);
        }
        return chosen;
    }

    /** On top of the floor, where the steam comes out. */
    private Location top(Vent vent) {
        return new Location(world(), vent.x + 0.5, vent.y + 0.05, vent.z + 0.5);
    }

    /** Is there nothing left between the ground and the room? */
    private boolean isOut(Vent vent) {
        return !wallsHold() || !mode.land().built(vent.x, vent.mouth - 1, vent.z);
    }

    /** Works on the piece of floor that keeps it down. */
    private void crack(Vent vent) {
        if (isBlocked(vent) || isOut(vent) || vent.y - vent.mouth >= THICKEST) return;
        Land land = mode.land();
        int y = vent.mouth - 1;
        var floor = land.at(vent.x, y, vent.z);
        if (floor != null) mode.heat().map().heat(vent.x, y, vent.z, get("floor-power") * CRACK_EVERY / 20 / Math.max(0.1, floor.seconds()));
        if (land.at(vent.x, y, vent.z) != null) return;
        vent.mouth = y;
        play(top(vent), Sound.BLOCK_DEEPSLATE_BREAK, 1.2, 0.6);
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

    /** Has somebody put a block on it, or into the hole it has made? */
    private boolean isBlocked(Vent vent) {
        for (int y = vent.mouth; y <= vent.y; y++) if (mode.land().at(vent.x, y, vent.z) != null) return true;
        return false;
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        int from = warning(get("warning-ticks")), gap = Math.max(5, whole("gap-ticks"));
        if (ticks % CRACK_EVERY == 0) vents.forEach(this::crack);
        if (ticks % 3 == 0) {
            for (Vent vent : vents) {
                if (isBlocked(vent)) continue;
                Location at = top(vent);
                double near = Math.min(1, (double) ticks / Math.max(1, from));
                if (!isOut(vent)) {
                    // Only a little comes through the cracks
                    if (ticks % 6 == 0) world().spawnParticle(Particle.WHITE_SMOKE, at, 2, 0.3, 0, 0.3, 0.01);
                    if (ticks % 30 == 0) play(at, Sound.BLOCK_LAVA_EXTINGUISH, 0.25, 0.6);
                    continue;
                }
                world().spawnParticle(Particle.CLOUD, at, 0, 0, 0.06 + 0.12 * near, 0, 1);
                world().spawnParticle(Particle.LAVA, at, Math.random() < 0.15 * near ? 1 : 0, 0.2, 0, 0.2, 0);
                if (ticks % 15 == 0) play(at, Sound.BLOCK_LAVA_EXTINGUISH, 0.35 + 0.4 * near, 1.2 + 0.7 * near);
            }
        }
        if (ticks % 10 == 0 && !vents.isEmpty() && vents.stream().allMatch(this::isBlocked)) {
            for (Vent vent : vents) play(top(vent), Sound.BLOCK_PISTON_EXTEND, 0.7, 0.6);
            finish();
            return;
        }
        if (ticks < from || (ticks - from) % gap != 0) return;
        for (Vent vent : vents) blow(vent, target);
        if (++blown >= whole("blows") || vents.isEmpty()) finish();
    }

    private void blow(Vent vent, Player target) {
        Location at = top(vent);
        if (!isBlocked(vent) && !isOut(vent)) {
            // The floor holds. It jumps, and that is all
            var floor = world().getBlockData(vent.x, vent.mouth - 1, vent.z);
            world().spawnParticle(Particle.BLOCK, at, 12, 0.3, 0.05, 0.3, 0, floor);
            play(at, floor.getSoundGroup().getHitSound(), 1.4, 0.5);
            return;
        }
        List<Player> near = near(target);
        boolean held = near.stream().anyMatch(player -> player.isSneaking() && player.getLocation().getY() > vent.mouth - 1.2 && player.getLocation().getY() < vent.y + 1.2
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
