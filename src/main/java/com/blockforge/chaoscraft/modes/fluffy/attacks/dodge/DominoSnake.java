package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Candy dominoes stand in a spiral closing on you, and a paw flicks the first. Step out of its way, cross
 * where it has already fallen. When the spiral is down it springs back up, popping the floor under it, and
 * a second snake is laid right across you.
 */
public class DominoSnake extends ZoneScript {
    private static final float YARD = 9;
    private static final float TALL = 2.4f;
    private static final int FALL = 6;
    private static final int LAID = 34;
    private static final float APART = 1.2f;

    /** One domino: where its foot is, which way it falls and when; up = when it springs back (or -1). */
    private record Tile(float x, float z, float yaw, int fall, int up) {}

    private final List<Tile> tiles = new ArrayList<>();
    private Bone[] bones;
    private int[] laidAt;
    private Bone paw, fence;
    private float size;
    private int step, extra, first, end, placed;

    @Override
    protected void build() {
        size = stage.size();
        step = Math.max(2, Math.round(3 / stage.speed()));
        extra = Math.round(stage.option("snakes"));
        first = stage.warn();
        spiral();
        int spiralEnd = first + placed * step + FALL;
        // The spring back, last domino first
        for (int i = 0; i < placed; i++) {
            Tile tile = tiles.get(i);
            tiles.set(i, new Tile(tile.x(), tile.z(), tile.yaw(), tile.fall(),
                    spiralEnd + 16 + (placed - 1 - i) * step));
        }
        int laterStart = spiralEnd + 16 + placed * step / 2;
        laidAt = new int[extra];
        for (int s = 0; s < extra; s++) laidAt[s] = laterStart + s * (LAID + 16 * step + 14);
        end = Math.max(spiralEnd + 16 + placed * step + 20, extra == 0 ? 0 : laidAt[extra - 1] + LAID + 16 * step + 30);

        bones = new Bone[placed + extra * 16];
        String[] colours = {"red_concrete", "orange_concrete", "yellow_concrete", "lime_concrete",
                "light_blue_concrete", "magenta_concrete"};
        for (int i = 0; i < bones.length; i++) {
            bones[i] = bone();
            bones[i].add(FluffyShapes.box(colours[i % colours.length], 0, TALL / 2 * size, -0.2f, 1.5f * size,
                    TALL * size, 0.4f));
            bones[i].add(FluffyShapes.box("white_concrete", 0, TALL * 0.27f * size, 0.02f, 0.36f, 0.36f, 0.06f));
            bones[i].add(FluffyShapes.box("white_concrete", -0.3f, TALL * 0.72f * size, 0.02f, 0.28f, 0.28f, 0.06f));
            bones[i].add(FluffyShapes.box("white_concrete", 0.3f, TALL * 0.72f * size, 0.02f, 0.28f, 0.28f, 0.06f));
        }
        paw = bone();
        FluffyShapes.paw(paw, 0.9f * size, "gray_wool", "pink_concrete");
        fence = bone();
        FluffyShapes.candyFence(fence, YARD);
    }

    /** Lays the first snake: a spiral that ends on the spot the target stood. */
    private void spiral() {
        float way = stage.random.nextBoolean() ? 1 : -1;
        double turned = stage.random.nextDouble() * Math.PI * 2;
        List<float[]> points = new ArrayList<>();
        double a = 0;
        float radius = 7;
        while (radius > 1 && points.size() < 30) {
            points.add(new float[]{sin(turned + way * a) * radius, cos(turned + way * a) * radius});
            double turn = APART / radius;
            a += turn;
            radius -= (float) (turn * 0.42);
        }
        // The last one reaches into the middle
        float[] tail = points.getLast();
        float far = (float) Math.hypot(tail[0], tail[1]);
        points.add(new float[]{tail[0] / far * 1.3f, tail[1] / far * 1.3f});
        for (int i = 0; i < points.size(); i++) {
            float[] p = points.get(i);
            float[] next = i + 1 < points.size() ? points.get(i + 1) : new float[]{0, 0};
            float yaw = (float) Math.atan2(next[0] - p[0], next[1] - p[1]);
            tiles.add(new Tile(p[0], p[1], yaw, first + i * step, -1));
        }
        placed = tiles.size();
    }

    /** Lays a wavy snake through where the target stands now. */
    private void wave(int s, int t) {
        double a = stage.random.nextDouble() * Math.PI * 2;
        float dx = sin(a), dz = cos(a);
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        float out = (float) Math.hypot(px, pz);
        if (out > YARD - 0.5f) {
            px *= (YARD - 0.5f) / out;
            pz *= (YARD - 0.5f) / out;
        }
        float[][] points = new float[17][];
        for (int i = 0; i < 17; i++) {
            float u = (i - 8) * APART;
            float side = sin(u * 0.55) * 1.8f;
            points[i] = new float[]{px + dx * u + dz * side, pz + dz * u - dx * side};
        }
        for (int i = 0; i < 16; i++) {
            float yaw = (float) Math.atan2(points[i + 1][0] - points[i][0], points[i + 1][1] - points[i][1]);
            tiles.add(new Tile(points[i][0], points[i][1], yaw, t + LAID + i * step, -1));
        }
        replan();
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return end;
    }

    private Hit.Rect flat(Tile tile, float top) {
        float length = TALL * size;
        return new Hit.Rect(tile.x() + sin(tile.yaw()) * length / 2, tile.z() + cos(tile.yaw()) * length / 2,
                0.75f * size, length / 2, tile.yaw(), 0, top);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Tile tile : tiles) {
            if (t > tile.fall() + 1 && t <= tile.fall() + FALL) hits.add(flat(tile, TALL * size));
            if (tile.up() >= 0 && t >= tile.up() && t < tile.up() + 3) hits.add(flat(tile, 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int s = 0; s < extra; s++) {
            if (t == laidAt[s]) {
                wave(s, t);
                f.sound("entity.cat.purreow", stage.target.pos.x, 2, stage.target.pos.z, 3f, 1.4f);
                f.notice("Another snake!", 0xFF77AA);
            }
        }
        float rise = smooth(t / 14f);
        for (int i = 0; i < bones.length; i++) {
            Frame.State state = f.bone(bones[i]);
            if (i >= tiles.size()) {
                state.hide();
                continue;
            }
            Tile tile = tiles.get(i);
            float tip = smooth((t - tile.fall()) / (float) FALL);
            tip *= tip;
            float lay = tip * 1.5f;
            if (tile.up() >= 0) lay *= 1 - smooth((t - tile.up()) / 5f);
            float y;
            if (i < placed) {
                y = -(TALL * size + 0.3f) * (1 - smooth((t - i * 0.5f) / 10f));
            } else {
                int born = tile.fall() - LAID - (i - placed) % 16 * step;
                y = 7 * (1 - smooth((t - born - (i - placed) % 16) / 10f));
            }
            state.at(tile.x(), y + 0.02f, tile.z()).rotY(tile.yaw()).rotX(lay);
            if (tile.up() >= 0 && t > tile.up() + 24) state.hide();
            if (i >= placed && t > tile.fall() + 40) state.hide();
            if (t == tile.fall() + FALL) {
                float x = tile.x() + sin(tile.yaw()) * TALL * size * 0.6f;
                float z = tile.z() + cos(tile.yaw()) * TALL * size * 0.6f;
                f.sound("block.note_block.xylophone", x, 0.5f, z, 1.6f, 0.6f + (i % 12) * 0.1f);
                f.sound("block.bamboo_wood.fall", x, 0.5f, z, 1.2f, 1f);
                f.particle("CRIT", x, 0.2f, z, 8, 0.6f);
            }
            if (t == tile.up()) f.sound("block.note_block.bell", tile.x(), 0.5f, tile.z(), 1.4f, 1.2f);
            if (tile.up() >= 0 && t >= tile.up() - 14 && t < tile.up() && t % 4 == 0) {
                Hit.Rect zone = flat(tile, 0.55f);
                f.dust(0xFFEE55, zone.x(), 0.3f, zone.z(), 3, 0.5f, 1.2f);
            }
        }
        Tile head = tiles.get(0);
        if (t >= first + 6) {
            f.bone(paw).hide();
        } else {
            float flick = smooth((t - first + 8) / 8f);
            f.bone(paw).at(head.x() - sin(head.yaw()) * (3 - flick * 1.8f), 1.2f,
                    head.z() - cos(head.yaw()) * (3 - flick * 1.8f)).rotY(head.yaw()).scale(rise);
        }
        if (t == first - 12) f.sound("entity.cat.hiss", head.x(), 1, head.z(), 2.5f, 1.2f);
        if (t == first) f.notice("Don't be where it falls", 0xFF77AA);
        f.bone(fence).at(0, -1.4f * (1 - rise), 0);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
