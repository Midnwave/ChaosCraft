package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.attack.AbstractAttack;
import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.terrain.Place;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.minecraft.core.Direction;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Tears the foot out from under a tower it cannot climb. All of it comes down after that, and whoever stands on it as well. */
final class FallingTower extends GiantAttack {
    private static final String UP = "high-up-from-blocks", CLOSE = "foot-within-blocks", SIDES = "belongs-to-it-within-blocks", MOST = "no-more-than-blocks", LAYERS = "layers-in-a-second";
    /** Its foot is no higher above the giant than this, in blocks at its usual size. When that has run right through the foot the rest begins above its head. */
    private static final double HIGH = 15;
    /** How far below somebody's feet it looks for what they stand on. */
    private static final int BELOW = 4;
    private static final int NONE = Integer.MIN_VALUE;

    /** What is still there of it, one layer after the other from the bottom to the top. */
    private Deque<List<Long>> layers = new ArrayDeque<>();
    private int act;
    /** How many layers of it fall in this tick. What is less than a whole one counts for the next. */
    private double falls;

    FallingTower(BloodNightMode mode) {
        super(mode, "falling_tower", "It tears down thin towers. Get down from there before it does.", 0, 4, 3);
        config.defineOption(LAYERS, 40, 1, 400, "How fast a tower comes down (layers a second)");
        config.defineOption(UP, 15, 3, 200, "Does it when they are so high above it (blocks, when it has size 1)");
        config.defineOption(CLOSE, 9, 2, 40, "And the foot of the tower is no further away than (blocks, when it has size 1)");
        config.defineOption(SIDES, 9, 1, 32, "Everything belongs to the tower that is no further to their side than (blocks)");
        config.defineOption(MOST, 6000, 100, 30_000, "Does not do it when that is more than (blocks)");
    }

    @Override
    public AbstractAttack newInstance() {
        return new FallingTower(mode);
    }

    @Override
    boolean isOnlyForTheChase() {
        return true;
    }

    @Override
    int looksAgain() {
        return 20;
    }

    @Override
    boolean fits(Aim aim, Player who) {
        return aim.stuck() && aim.upright() && aim.grounded() && aim.up() > get(UP) && mode.config().on(BloodSetting.BREAKS) && !tower(who).isEmpty();
    }

    /** What somebody stands on, one layer after the other from the bottom to the top. Nothing when that is no tower, when its foot is somewhere else, or when all of it never breaks. */
    private Deque<List<Long>> tower(Player who) {
        Location at = who.getLocation(), stands = giant().at();
        int x = at.getBlockX(), z = at.getBlockZ(), floor = stands.getBlockY(), top = NONE;
        for (int down = 1; down <= BELOW && top == NONE; down++) {
            for (int side = 0; side < 9 && top == NONE; side++) {
                // The block under them first, then those around it
                int dx = (side + 1) % 3 - 1, dz = (side / 3 + 1) % 3 - 1;
                if (!isSolid(x + dx, at.getBlockY() - down, z + dz)) continue;
                top = at.getBlockY() - down;
                x += dx;
                z += dz;
            }
        }
        if (top == NONE) return new ArrayDeque<>();
        double sides = get(SIDES), most = get(MOST);
        LongArrayFIFOQueue next = new LongArrayFIFOQueue();
        LongOpenHashSet seen = new LongOpenHashSet();
        Map<Integer, List<Long>> layers = new TreeMap<>();
        next.enqueue(Place.pack(x, top, z));
        seen.add(Place.pack(x, top, z));
        while (!next.isEmpty()) {
            long one = next.dequeueLong();
            int ox = Place.x(one), oy = Place.y(one), oz = Place.z(one);
            layers.computeIfAbsent(oy, y -> new ArrayList<>()).add(one);
            for (Direction side : Direction.values()) {
                int sx = ox + side.getStepX(), sy = oy + side.getStepY(), sz = oz + side.getStepZ();
                if (sy < floor || Math.abs(sx - x) > sides || Math.abs(sz - z) > sides || !isSolid(sx, sy, sz) || !seen.add(Place.pack(sx, sy, sz))) continue;
                next.enqueue(Place.pack(sx, sy, sz));
            }
            if (seen.size() > most) return new ArrayDeque<>();
        }
        Deque<List<Long>> tower = new ArrayDeque<>(layers.values());
        boolean close = layers.keySet().iterator().next() <= floor + HIGH * giant().size()
                && tower.getFirst().stream().anyMatch(one -> Math.hypot(Place.x(one) + 0.5 - stands.getX(), Place.z(one) + 0.5 - stands.getZ()) <= get(CLOSE) * giant().size());
        boolean breaks = close && layers.values().stream().flatMap(List::stream).anyMatch(one -> Giant.isThere(giant().cell(Place.x(one), Place.y(one), Place.z(one))));
        return breaks ? tower : new ArrayDeque<>();
    }

    /** Trees hold somebody as well, however easy it is to tear them down. */
    private boolean isSolid(int x, int y, int z) {
        return Toughness.solid(giant().cell(x, y, z));
    }

    @Override
    boolean holds() {
        return isActive() && giant().moment(act) >= 0;
    }

    @Override
    protected void onSpawn(Location center) {
        layers = tower(getTargetPlayer());
        act = giant().act(Pose.SWIPE, null);
    }

    @Override
    protected void onTick(int age) {
        double now = giant().moment(act);
        Player prey = prey();
        double strikes = giant().move(Pose.SWIPE).blows().getFirst().from();
        if (now >= 0 && now < strikes) {
            if (prey != null) giant().face(prey.getEyeLocation());
            return;
        }
        int left = mode.config().whole(BloodSetting.MOST_BLOCKS);
        falls = falls % 1 + get(LAYERS) / 20;
        for (int i = 1; i <= falls && !layers.isEmpty() && left > 0; i++) {
            List<Long> layer = layers.getFirst();
            for (; !layer.isEmpty() && left > 0; left--) {
                long one = layer.removeLast();
                giant().tear(Place.x(one), Place.y(one), Place.z(one));
            }
            if (layer.isEmpty()) layers.removeFirst();
        }
        if (now < 0 && layers.isEmpty()) finish();
    }
}
