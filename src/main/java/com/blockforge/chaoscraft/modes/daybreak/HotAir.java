package com.blockforge.chaoscraft.modes.daybreak;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Hot air gathers under the ceiling of a closed room and sinks. Stay low, or let it out: with a door or a
 * hole open for a moment it is gone. In a room that is not closed it cannot gather at all.
 */
final class HotAir extends SunAttack {
    /** A room with more places in it than this counts as open. */
    static final int BIGGEST = 700;
    /** The hot air stops this far above the floor: over the eyes of who sneaks, under those of who stands. */
    private static final double LOWEST = 1.45;
    private static final int LOOK_EVERY = 5;
    private static final Color HAZE = Color.fromRGB(0xFF9440);

    /** What a room is made of. */
    interface Space {
        /** Can air go there? */
        boolean free(int x, int y, int z);

        /** Is there nothing above it but the sky? */
        boolean sky(int x, int y, int z);
    }

    /** @param cells all of its places, by {@link HeatMap#pack} */
    record Room(Set<Long> cells, int top) {}

    private double level = Double.NaN;

    HotAir(DaybreakMode mode) {
        super(mode, "hot_air", "Hot air gathers under the ceiling and sinks. Stay low and sneak, or open a door to let it out.", 45);
        hurts(3, 7);
        config.defineOption("seconds", 20, 5, 110, "How long it stays when nobody lets it out (seconds)");
        config.defineOption("sink-seconds", 7, 1, 60, "It takes this long to come down (seconds)");
        config.defineOption("heat", 28, 0, 200, "Heat for whose head is in it, each second (full at 100)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new HotAir(mode);
    }

    /** The closed room around a place, or null when it is open somewhere or too big. */
    static Room room(Space space, int x, int y, int z) {
        if (!space.free(x, y, z)) return null;
        Set<Long> cells = new HashSet<>();
        ArrayDeque<int[]> next = new ArrayDeque<>();
        next.add(new int[]{x, y, z});
        cells.add(HeatMap.pack(x, y, z));
        int top = y;
        while (!next.isEmpty()) {
            int[] at = next.poll();
            if (space.sky(at[0], at[1], at[2]) || cells.size() > BIGGEST) return null;
            top = Math.max(top, at[1]);
            for (int side = 0; side < 6; side++) {
                int step = side % 2 == 0 ? 1 : -1;
                int nx = at[0] + (side < 2 ? step : 0), ny = at[1] + (side / 2 == 1 ? step : 0), nz = at[2] + (side > 3 ? step : 0);
                if (space.free(nx, ny, nz) && cells.add(HeatMap.pack(nx, ny, nz))) next.add(new int[]{nx, ny, nz});
            }
        }
        return new Room(cells, top);
    }

    private Room room(Player player) {
        Land land = mode.land();
        Location head = player.getEyeLocation();
        return room(new Space() {
            @Override
            public boolean free(int x, int y, int z) {
                return land.at(x, y, z) == null;
            }

            @Override
            public boolean sky(int x, int y, int z) {
                return y > land.top(x, z);
            }
        }, head.getBlockX(), head.getBlockY(), head.getBlockZ());
    }

    @Override
    boolean possible(Player target) {
        return room(target) != null;
    }

    @Override
    protected void onSpawn(Location center) {
        Player target = getTargetPlayer();
        if (target != null) play(target.getLocation(), Sound.BLOCK_FURNACE_FIRE_CRACKLE, 2, 0.5);
    }

    @Override
    protected void onTick(int ticks) {
        Player target = target();
        if (target == null) return;
        if (ticks >= get("seconds") * 20) {
            finish();
            return;
        }
        if (ticks % LOOK_EVERY != 0) return;
        Room room = room(target);
        if (room == null) {
            // It rushes out
            Location head = target.getEyeLocation();
            play(head, Sound.ENTITY_BREEZE_WIND_BURST, 0.9, 0.7);
            for (int i = 0; i < 14; i++) {
                world().spawnParticle(Particle.CLOUD, head.clone().add(Math.random() * 3 - 1.5, Math.random() * 0.8, Math.random() * 3 - 1.5),
                        0, 0, 0.2, 0, 1);
            }
            finish();
            return;
        }
        double ceiling = room.top + 1, low = Math.min(ceiling - 0.05, target.getLocation().getY() + LOWEST);
        if (Double.isNaN(level)) level = ceiling;
        double step = Math.max(0.5, ceiling - low) * LOOK_EVERY / Math.max(5, get("sink-seconds") * 20 / speed(1));
        level = Math.max(low, Math.min(level, ceiling) - step);
        haze(room);
        if (ticks % 20 == 0) play(target.getEyeLocation(), Sound.BLOCK_FIRE_AMBIENT, 0.9, 0.5);
        for (Player player : near(target)) {
            Location eyes = player.getEyeLocation();
            if (eyes.getY() <= level || !room.cells.contains(HeatMap.pack(eyes.getBlockX(), eyes.getBlockY(), eyes.getBlockZ()))) continue;
            heat(player, get("heat") * LOOK_EVERY / 20);
            if (ticks % 20 == 0) hurt(player, "breathed in hot air");
        }
    }

    /** A thin layer of haze where it begins, and a little above it. */
    private void haze(Room room) {
        List<Long> layer = new ArrayList<>();
        int y = (int) Math.floor(level);
        for (long cell : room.cells) if (HeatMap.unpackY(cell) == y) layer.add(cell);
        if (layer.isEmpty()) return;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        var dust = new Particle.DustOptions(HAZE, 1.6f);
        for (int i = 0; i < Math.min(26, layer.size() * 2); i++) {
            long cell = layer.get(random.nextInt(layer.size()));
            double x = HeatMap.unpackX(cell) + random.nextDouble(), z = HeatMap.unpackZ(cell) + random.nextDouble();
            world().spawnParticle(Particle.DUST, x, level + 0.05, z, 1, 0, 0, 0, 0, dust);
            if (i % 5 == 0) world().spawnParticle(Particle.SMOKE, x, level + 0.35, z, 0, 0, 0, 0, 0);
        }
    }
}
