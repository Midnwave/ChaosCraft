package com.blockforge.chaoscraft.modes.daybreak;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Finds the blocks the sun can see and keeps count of how hot each one is.
 *
 * <p>The sun never moves to the north or south, so every ray stays in one slice of the world (one z).
 * In a slice the rays lie side by side, one block apart, on lines that are the same for every player,
 * so people who stand together share them. The lines shift a little from pass to pass. A wall that
 * faces the sun is hit every time and one it only grazes now and then, so what faces the sun burns
 * fastest: east walls in the morning, the roof at noon, west walls in the evening.
 *
 * <p>It uses no server types, so it can be tested on its own.
 */
final class HeatMap {

    /**
     * What a block is to the sun.
     *
     * @param kind    blocks of the same kind behind each other count less and less
     * @param seconds how long it lasts facing the full sun; endless for what never burns
     * @param glass   some of the sun gets through it
     * @param keeps   it has contents: it never breaks, but lets the sun through once it is hot
     * @param rock    it is what mountains are made of
     */
    record Stuff(String kind, double seconds, boolean glass, boolean keeps, boolean rock) {
        Stuff(String kind, double seconds, boolean glass, boolean keeps) {
            this(kind, seconds, glass, keeps, false);
        }
    }

    /** The world as the sun sees it. */
    interface World {
        /** What is there, or null when the sun shines through. */
        Stuff at(int x, int y, int z);

        /** Did a player put it there in this round? */
        boolean placed(int x, int y, int z);

        /** Is this one of the few blocks of the land that crack by themselves? */
        boolean doomed(int x, int y, int z);

        /** Nothing in this chunk is higher than this. */
        int highest(int chunkX, int chunkZ);

        /** Is there a cloud in front of the sun on this line? */
        boolean cloudy(double p, int z);

        /** Is there nothing but sky over this place? */
        boolean open(int x, int y, int z);

        /** Is there lava? It gives no shade from the sun, but no daylight comes through it either. */
        default boolean lava(int x, int y, int z) {
            return false;
        }
    }

    /** Hears what becomes of the blocks. */
    interface Fate {
        /** Its cracks changed: 0 to 9, or -1 for none. */
        void cracked(Hot block, int stage);

        void burned(int x, int y, int z, Stuff stuff);
    }

    /** Someone the sun is after, by the middle of their body. Blocks in front of them burn {@code speed} times as fast. */
    record Watcher(double x, double y, double z, double speed) {}

    /**
     * @param repeat  what each further block of the same kind behind it still counts, 0 to 1
     * @param fastest no block is gone sooner than this many seconds
     * @param heal    seconds until the cracks of a block in the shade are gone
     * @param around  blocks around each player where blocks burn
     * @param ground  the land burns too when it is in front of someone
     * @param cover   through this many blocks of land it finds them
     * @param rush    seconds a block of land lasts when there are many more behind it, so that a mountain is no way out
     */
    record Rules(double repeat, double fastest, double heal, int around, boolean ground, double cover, double rush) {}

    /** How far towards the sun hills and towers give shade. Who is deeper in the land than this is safe from it. */
    static final int REACH = 96;
    /** Land this near to the line from the sun to a player is their cover. */
    private static final double COVER_WIDTH = 3;
    /** So many layers of land in front of someone last as long as any other block. What is before them does not. */
    static final int THICK = 8;
    /** A ray gets through this many blocks of thick land in one pass at most. */
    private static final int RUSHES = 24;
    /** Lines this near to the middle of someone would hit them. Only there does it matter how many layers there are. */
    private static final double BODY_WIDTH = 1.5;
    /** The tunnel through thick land is wider than that, or the sun would have moved on before it is done. */
    private static final double TUNNEL_WIDTH = 2.5;

    /** A block that is warming up or cooling down. */
    static final class Hot {
        final int x, y, z;
        /** Its own number, for the cracks. */
        final int id;
        private double heat;
        private int pass;
        private int stage = -1;
        private boolean through;

        private Hot(int x, int y, int z, int id) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.id = id;
        }

        int stage() {
            return stage;
        }
    }

    private record Ray(int p, int z, double from, double to) {}

    private final World world;
    private final Fate fate;
    private final Map<Long, Hot> hot = new HashMap<>();
    private int ids;

    // The pass that is under way
    private final Map<Long, Ray> rays = new HashMap<>();
    private final Map<Long, List<Watcher>> covers = new HashMap<>();
    private final Set<Long> lit = new HashSet<>();
    private Iterator<Ray> left = List.<Ray>of().iterator();
    private Rules rules;
    private double sunX, sunY, seconds, strength, shift;
    private int pass;
    private int perTick;

    HeatMap(World world, Fate fate) {
        this.world = world;
        this.fate = fate;
    }

    /**
     * Begins a new pass.
     *
     * @param sunX     the way to the sun, one long, as {@link SunLine#toSun} gives it
     * @param seconds  how much time this pass stands for
     * @param strength how strong the sun is, 1 in the morning
     * @param ticks    over how many calls of {@link #run} it is spread
     */
    void begin(double sunX, double sunY, List<Watcher> watchers, double seconds, double strength, Rules rules, int ticks) {
        this.sunX = sunX;
        this.sunY = sunY;
        this.seconds = seconds;
        this.strength = strength;
        this.rules = rules;
        pass++;
        // Steps of the golden ratio fill the gap between two lines evenly
        shift = pass * 0.6180339887 % 1;
        rays.clear();
        covers.clear();
        lit.clear();
        if (sunY > 0.05) {
            for (Watcher watcher : watchers) aim(watcher);
        }
        left = rays.values().iterator();
        perTick = Math.max(1, (rays.size() + ticks - 1) / Math.max(1, ticks));
    }

    private static double across(double x, double y, double sunX, double sunY) {
        return x * sunY - y * sunX;
    }

    private double along(double x, double y) {
        return x * sunX + y * sunY;
    }

    private void aim(Watcher watcher) {
        double p = across(watcher.x, watcher.y, sunX, sunY), t = along(watcher.x, watcher.y);
        int z0 = (int) Math.floor(watcher.z), p0 = (int) Math.floor(p - shift);
        int around = rules.around;

        int roof = Integer.MIN_VALUE;
        int fromX = (int) Math.floor(Math.min(watcher.x, watcher.x + sunX * REACH)) - around >> 4;
        int toX = (int) Math.floor(Math.max(watcher.x, watcher.x + sunX * REACH)) + around >> 4;
        for (int cx = fromX; cx <= toX; cx++) {
            for (int cz = z0 - around >> 4; cz <= z0 + around >> 4; cz++) roof = Math.max(roof, world.highest(cx, cz));
        }

        for (int z = z0 - around; z <= z0 + around; z++) {
            for (int line = p0 - around; line <= p0 + around; line++) {
                double dp = line + shift - p, dz = z + 0.5 - watcher.z;
                if (dp * dp + dz * dz > (double) around * around) continue;
                long key = key(line, z);
                // Above the highest block there is nothing to hit
                double from = Math.min(t + REACH, (roof + 1 + (line + shift) * sunX) / sunY);
                if (from > t - around) {
                    // The same line may pass people at very different places
                    long place = key * 31 + (long) Math.floor(t / REACH);
                    Ray other = rays.get(place);
                    rays.put(place, other == null ? new Ray(line, z, from, t - around)
                            : new Ray(line, z, Math.max(from, other.from), Math.min(t - around, other.to)));
                }
                if (Math.abs(dp) <= COVER_WIDTH && Math.abs(dz) <= COVER_WIDTH) {
                    covers.computeIfAbsent(key, k -> new ArrayList<>(2)).add(watcher);
                }
            }
        }
    }

    /** Follows this tick's share of the rays. */
    void run() {
        for (int i = 0; i < perTick && left.hasNext(); i++) follow(left.next());
    }

    /** Follows what is left of the rays; then what was not lit in this pass cools down. */
    void finish() {
        while (left.hasNext()) follow(left.next());
        for (Iterator<Hot> all = hot.values().iterator(); all.hasNext(); ) {
            Hot block = all.next();
            if (block.pass != pass) {
                block.heat -= seconds / rules.heal;
                if (block.heat < 0.5) block.through = false;
            }
            int stage = block.heat <= 0 ? -1 : Math.min(9, (int) (block.heat * 10));
            if (stage != block.stage) {
                block.stage = stage;
                fate.cracked(block, stage);
            }
            if (block.heat <= 0) all.remove();
        }
    }

    private void follow(Ray ray) {
        double p = ray.p + shift;
        if (world.cloudy(p, ray.z)) return;
        Line line = new Line(p * sunY + ray.from * sunX, -p * sunX + ray.from * sunY, sunX, sunY);
        // As far as it looks there is only land: the sun does not get in here
        if (!world.open(line.x, line.y, ray.z)) return;
        double length = ray.from - ray.to, time = seconds;
        for (int blocks = 0; line.gone <= length; line.step()) {
            Stuff stuff = world.at(line.x, line.y, ray.z);
            if (stuff == null) continue;
            if (stuff.keeps) {
                Hot block = hot.get(pack(line.x, line.y, ray.z));
                if (block != null && block.through) {
                    // It stays hot for as long as the sun shines through it
                    block.pass = pass;
                    continue;
                }
            }
            time = hit(line, ray, stuff, time);
            if (time <= 0 || ++blocks >= RUSHES) return;
        }
    }

    /** @return how much of the time is left for what is behind it, which is only so in thick land */
    private double hit(Line line, Ray ray, Stuff stuff, double time) {
        int x = line.x, y = line.y, z = ray.z;
        long place = pack(x, y, z);
        if (stuff.seconds == Double.POSITIVE_INFINITY || !lit.add(place)) return 0;
        double t = ray.from - line.gone;
        // Whoever comes first behind it
        Watcher behind = null;
        double depth = 0;
        for (Watcher watcher : covers.getOrDefault(key(ray.p, z), List.of())) {
            double at = along(watcher.x, watcher.y);
            if (at > t + 0.5 || t - at > rules.cover || behind != null && at <= depth) continue;
            behind = watcher;
            depth = at;
        }
        boolean placed = world.placed(x, y, z);
        boolean burns = behind != null && rules.ground || placed || world.doomed(x, y, z);
        if (!burns) return 0;

        // Seen from the side a flat roof is a pile of the same block too, but it is not in anyone's way
        double beside = behind == null ? 99 : Math.abs(ray.p + shift - across(behind.x, behind.y, sunX, sunY));
        boolean near = behind != null && beside <= TUNNEL_WIDTH && Math.abs(z + 0.5 - behind.z) <= BODY_WIDTH;
        boolean inTheWay = near && beside <= BODY_WIDTH;
        if (near) count(line.copy(), ray, stuff, ray.from - depth);
        double lasts = Math.max(rules.fastest, stuff.seconds * Math.pow(rules.repeat, inTheWay ? same : 0));
        boolean rushed = near && !placed && stuff.rock && !stuff.keeps && all > THICK && rules.rush < lasts;
        if (rushed) lasts = rules.rush;
        double speed = strength * (behind == null ? 1 : behind.speed);
        Hot block = hot.computeIfAbsent(place, k -> new Hot(x, y, z, ++ids));
        block.pass = pass;
        double needs = (1 - block.heat) * lasts / speed;
        block.heat += time * speed / lasts;
        if (block.heat < 1) return 0;
        if (stuff.keeps) {
            block.heat = 1;
            block.through = true;
            return 0;
        }
        hot.remove(place);
        fate.burned(x, y, z, stuff);
        return rushed ? time - needs : 0;
    }

    /** What {@link #count} found: how many blocks of the same kind there are, and how many of any kind. */
    private int same, all;

    /**
     * Counts the blocks up to the person behind this one, also with gaps in between.
     *
     * @param until how far along the ray the person is
     */
    private void count(Line line, Ray ray, Stuff stuff, double until) {
        same = all = 0;
        for (line.step(); line.gone <= until; line.step()) {
            Stuff next = world.at(line.x, line.y, ray.z);
            if (next == null) continue;
            all++;
            if (next.kind.equals(stuff.kind)) same++;
        }
    }

    /** The block there is new, so it is cold. */
    void forget(int x, int y, int z) {
        Hot block = hot.remove(pack(x, y, z));
        if (block != null && block.stage >= 0) fate.cracked(block, -1);
    }

    /** Lets everything go cold. */
    void clear() {
        left = List.<Ray>of().iterator();
        for (Hot block : hot.values()) {
            if (block.stage >= 0) fate.cracked(block, -1);
        }
        hot.clear();
    }

    Iterable<Hot> hot() {
        return hot.values();
    }

    /** Has this block, which has contents, become so hot that the sun shines through? */
    boolean through(int x, int y, int z) {
        Hot block = hot.get(pack(x, y, z));
        return block != null && block.through;
    }

    /** How far a block is cracked, 0 to 9, or -1. */
    int stage(int x, int y, int z) {
        Hot block = hot.get(pack(x, y, z));
        return block == null ? -1 : block.stage;
    }

    /** Heats a block from outside the rays, such as by an attack. */
    void heat(int x, int y, int z, double share) {
        Stuff stuff = world.at(x, y, z);
        if (stuff == null || stuff.seconds == Double.POSITIVE_INFINITY) return;
        long place = pack(x, y, z);
        Hot block = hot.computeIfAbsent(place, k -> new Hot(x, y, z, ++ids));
        block.pass = pass;
        block.heat += share;
        if (block.heat < 1) return;
        if (stuff.keeps) {
            block.heat = 1;
            block.through = true;
        } else {
            hot.remove(place);
            fate.burned(x, y, z, stuff);
        }
    }

    // ---- Lines through the blocks of one slice ----

    /** Goes away from the sun, block by block. */
    static final class Line {
        int x, y;
        /** How far it has come when it enters this block. */
        double gone;
        private final double perX, perY;
        private final int stepX;
        private double nextX, nextY;

        Line(double fromX, double fromY, double sunX, double sunY) {
            x = (int) Math.floor(fromX);
            y = (int) Math.floor(fromY);
            stepX = sunX > 0 ? -1 : 1;
            perX = Math.abs(sunX) < 1e-9 ? Double.POSITIVE_INFINITY : 1 / Math.abs(sunX);
            perY = 1 / sunY;
            nextX = Math.abs(sunX) < 1e-9 ? Double.POSITIVE_INFINITY
                    : (stepX < 0 ? fromX - x : x + 1 - fromX) * perX;
            nextY = (fromY - y) * perY;
        }

        private Line(Line other) {
            x = other.x;
            y = other.y;
            gone = other.gone;
            perX = other.perX;
            perY = other.perY;
            stepX = other.stepX;
            nextX = other.nextX;
            nextY = other.nextY;
        }

        Line copy() {
            return new Line(this);
        }

        void step() {
            if (nextX < nextY) {
                gone = nextX;
                nextX += perX;
                x += stepX;
            } else {
                gone = nextY;
                nextY += perY;
                y--;
            }
        }
    }

    private static long key(int p, int z) {
        return (long) p << 32 | z & 0xFFFFFFFFL;
    }

    /** A block's place in one number. */
    static long pack(int x, int y, int z) {
        return (x & 0x3FFFFFFL) << 38 | (z & 0x3FFFFFFL) << 12 | (y & 0xFFFL);
    }

    static int unpackX(long place) {
        return (int) (place >> 38);
    }

    static int unpackY(long place) {
        return (int) (place << 52 >> 52);
    }

    static int unpackZ(long place) {
        return (int) (place << 26 >> 38);
    }
}
