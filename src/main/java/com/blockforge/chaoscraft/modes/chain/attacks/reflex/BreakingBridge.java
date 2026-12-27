package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A chain bridge gives way plank by plank behind you. Keep ahead of the break and hop the holes. At the far
 * end it is made whole, and then it starts to fall from the other side.
 */
public class BreakingBridge extends Reflex {
    private static final float HALF = 1.6f, END = 9.6f;
    private static final int PLANKS = 16, HEAD = 30, OPENS = 20;

    private int[] starts;
    private float[][] gaps;
    private float pace;
    /** Which way the first crossing is run; settled just before it can hurt. */
    private int length, first;
    private final Bone[] planks = new Bone[PLANKS];
    private Bone[] holes;
    private Bone ropes;

    @Override
    protected void build() {
        int crossings = Math.round(stage.option("crossings"));
        int holesEach = Math.round(stage.option("gaps"));
        pace = Math.min(0.19f, 0.165f * stage.speed());
        length = HEAD + (int) Math.ceil(16 / pace) + 12;
        starts = new int[crossings];
        gaps = new float[crossings][holesEach];
        first = 0;
        for (int c = 0; c < crossings; c++) {
            starts[c] = stage.warn() + c * length;
            for (int g = 0; g < holesEach; g++) {
                // The first crossing sets off from the middle, later ones from an end
                float from = c == 0 ? 2.0f : -4.0f;
                float apart = c == 0 ? 2.6f : 3.6f;
                gaps[c][g] = from + g * apart + stage.random.nextFloat() * 0.3f;
            }
        }
        for (int i = 0; i < PLANKS; i++) {
            planks[i] = bone();
            Gear.box(planks[i], "spruce_planks", 0, 0, 0, HALF * 2 + 0.2f, 0.14f, 1.12f);
            Gear.box(planks[i], "dark_oak_log", -1.2f, 0.09f, 0, 0.14f, 0.06f, 1.14f);
            Gear.box(planks[i], "dark_oak_log", 1.2f, 0.09f, 0, 0.14f, 0.06f, 1.14f);
        }
        holes = new Bone[holesEach];
        for (int g = 0; g < holesEach; g++) {
            holes[g] = bone();
            Gear.box(holes[g], "black_concrete", 0, 0.17f, 0, HALF * 2 + 0.25f, 0.06f, 0.8f);
            for (int s = -1; s <= 1; s += 2) {
                Gear.box(holes[g], "orange_concrete", 0, 0.2f, s * 0.45f, HALF * 2 + 0.25f, 0.07f, 0.1f);
                for (int k = -2; k <= 2; k++) {
                    Gear.box(holes[g], "spruce_planks", k * 0.6f, 0.21f, s * 0.36f, 0.22f, 0.06f, 0.26f)
                            .rotY(k * 0.5f);
                }
            }
        }
        ropes = bone();
        for (int s = -1; s <= 1; s += 2) {
            for (float z = -10; z < 10; z += 4) {
                Gear.chain(ropes, s * 2.0f, 1.4f, z, s * 2.0f, 0.9f, z + 2, 0.18f);
                Gear.chain(ropes, s * 2.0f, 0.9f, z + 2, s * 2.0f, 1.4f, z + 4, 0.18f);
                Gear.box(ropes, "dark_oak_log", s * 2.0f, 0.7f, z, 0.22f, 1.4f, 0.22f);
            }
            Gear.box(ropes, "dark_oak_log", s * 2.0f, 1.0f, 10, 0.35f, 2.0f, 0.35f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF - 0.1f, END);
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + length + 6;
    }

    private int crossing(int t) {
        int c = 0;
        while (c < starts.length - 1 && t >= starts[c + 1]) c++;
        return c;
    }

    /** Which way a crossing is run: +1 toward +z. */
    private int way(int c) {
        return c % 2 == 0 ? first : -first;
    }

    /** How far the break has come, as a place on the bridge; off the end before it starts. */
    private float front(int c, int t) {
        float run = Math.max(0, t - starts[c] - HEAD) * pace;
        return way(c) * Math.min(6, -10.5f + run);
    }

    private float hole(int c, int g) {
        return way(c) * gaps[c][g];
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (first == 0) return hits;
        int c = crossing(t);
        int way = way(c);
        if (t >= starts[c] + HEAD && t < starts[c] + length - 8) {
            float front = front(c, t) * way;
            float back = -11;
            hits.add(new Hit.Rect(0, way * (back + front) / 2, HALF + 0.2f, (front - back) / 2, 0, 0, 3));
        }
        // The holes open a moment after they are shown, never under someone who has not had time to move
        if (t >= starts[c] + OPENS && t < starts[c] + length - 8) {
            for (int g = 0; g < gaps[c].length; g++) {
                hits.add(new Hit.Rect(0, hole(c, g), HALF + 0.2f, 0.4f, 0, 0, 0.3f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        // The break comes from whichever end you have drifted toward, so running early gains nothing
        if (t == stage.warn() - 4) {
            float z = stage.target.pos.z;
            first = z > 0.6f ? -1 : z < -0.6f ? 1 : stage.random.nextBoolean() ? 1 : -1;
            replan();
            f.sound("block.chain.break", 0, 1, -first * 9, 3f, 0.6f);
        }
        float rise = smooth(t / 12f);
        put(f, ropes, 0, -2.4f * (1 - rise), 0);
        if (first == 0) {
            for (int i = 0; i < PLANKS; i++) put(f, planks[i], 0, 0.05f - 1.4f * (1 - rise), -9.6f + i * 1.28f);
            return;
        }
        int c = crossing(t);
        int way = way(c);
        float front = front(c, t) * way;
        boolean falling = t >= starts[c] + HEAD && t < starts[c] + length - 8;
        for (int i = 0; i < PLANKS; i++) {
            float z = -9.6f + i * 1.28f;
            // How far behind the break this plank is
            float behind = falling ? front - z * way : -1;
            if (behind > 1.6f) continue;
            float drop = behind > 0 ? behind / 1.6f : 0;
            float shake = behind > -1.2f && behind <= 0 ? 0.05f * sin(t * 2.5 + i) : 0;
            put(f, planks[i], shake, 0.05f - 1.4f * drop, z).rotX(way * 0.9 * drop);
        }
        for (int g = 0; g < holes.length; g++) {
            float z = hole(c, g);
            boolean open = t < starts[c] + length - 8 && (!falling || front - z * way < 0);
            // They crack wider until they are through
            float since = c == 0 ? t - stage.warn() + 4 : t - starts[c];
            if (open) put(f, holes[g], 0, 0, z).scale(1, 1, 0.3f + 0.7f * smooth(since / (float) OPENS));
        }
        if (t < starts[c] + HEAD && t % 4 == 0) f.particle("DUST_PLUME", 0, 0.2f, -way * 9, 8, 0.8f);
        if (falling && t % 4 == 0) {
            f.sound("block.wooden_door.close", 0, 0.2f, way * front, 2f, 0.5f);
            f.sound("block.chain.break", 0, 0.2f, way * front, 1.2f, 0.7f);
            f.particle("LARGE_SMOKE", 0, 0, way * front, 10, 0.9f);
        }
        if (t == starts[c]) {
            f.sound("block.chain.fall", 0, 1, -way * 9, 3f, 0.5f);
            f.notice(c == 0 ? "The bridge is giving way: run ahead, hop the holes" : "Now back the other way!",
                    0xFF8030);
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (first == 0) return Coach.NONE;
        int c = crossing(t);
        int way = way(c);
        Coach go = Coach.go(0, way * 8.8f, "Keep ahead of the break");
        if (me.air > 0.001f) return go;
        for (int g = 0; g < gaps[c].length; g++) {
            // Distance to the near edge of the next hole
            float edge = (hole(c, g) - me.pos.z) * way - 0.7f;
            if (edge > -0.3f && edge < 0.45f) return go.andJump().saying("Hop it");
        }
        return go;
    }
}
