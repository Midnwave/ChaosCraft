package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A toy steam train lines itself up on you and follows every step while it builds steam. Hold your
 * nerve: only when it whistles is the line fixed, so step off it then.
 */
class ToyExpress extends Drill {
    private static final float START = 10, RUN = 19;
    private static final int PAUSE = 8;

    private Bone engine, wagon;
    private final Bone[] track = new Bone[12];
    private int runs, aim, cycle;
    private float speed, size;
    private double[] sides;
    private Vector3f[] from, way;

    @Override
    protected void build() {
        size = stage.size();
        runs = Math.round(stage.option("runs"));
        aim = beat(stage.option("aim-ticks"), 16);
        speed = stage.option("train-speed") * stage.speed();
        cycle = aim + PAUSE + (int) Math.ceil(RUN / speed) + 8;
        sides = new double[runs];
        from = new Vector3f[runs];
        way = new Vector3f[runs];
        for (int i = 0; i < runs; i++) sides[i] = stage.random.nextDouble() * Math.PI * 2;

        // Built facing +z, with its nose at the origin of the bone
        engine = bone();
        engine.add(Kit.box("black_concrete", 0, 0.55f, -1.2f, 1.3f, 0.35f, 2.5f));
        engine.add(Kit.box("red_concrete", 0, 1.15f, -0.85f, 1.0f, 0.95f, 1.6f));
        engine.add(Kit.box("red_concrete", 0, 1.15f, -0.85f, 0.95f, 0.9f, 1.59f).rotZ(Math.PI / 4));
        engine.add(Kit.box("blue_concrete", 0, 1.55f, -2.05f, 1.35f, 1.75f, 0.9f));
        engine.add(Kit.box("yellow_concrete", 0, 2.55f, -2.05f, 1.6f, 0.22f, 1.15f));
        engine.add(Kit.box("black_concrete", 0, 1.9f, -0.35f, 0.34f, 0.7f, 0.34f));
        engine.add(Kit.box("gold_block", 0, 2.32f, -0.35f, 0.5f, 0.18f, 0.5f));
        engine.add(Kit.box("sea_lantern", 0, 1.2f, -0.02f, 0.4f, 0.4f, 0.1f));
        engine.add(Kit.box("yellow_concrete", 0, 0.32f, 0.02f, 1.1f, 0.34f, 0.4f).rotX(0.5));
        for (int side = -1; side <= 1; side += 2) {
            for (float z : new float[]{-0.45f, -1.3f, -2.1f}) {
                engine.add(Kit.box("gray_concrete", side * 0.72f, 0.38f, z, 0.18f, 0.62f, 0.62f));
                engine.add(Kit.box("gray_concrete", side * 0.72f, 0.38f, z, 0.17f, 0.62f, 0.62f).rotX(Math.PI / 4));
                engine.add(Kit.box("iron_block", side * 0.82f, 0.38f, z, 0.06f, 0.2f, 0.2f));
            }
        }
        wagon = bone();
        wagon.add(Kit.box("lime_concrete", 0, 0.95f, -3.4f, 1.25f, 0.8f, 1.3f));
        wagon.add(Kit.box("black_concrete", 0, 1.38f, -3.4f, 1.0f, 0.12f, 1.05f));
        for (int side = -1; side <= 1; side += 2) {
            wagon.add(Kit.box("gray_concrete", side * 0.7f, 0.35f, -3.0f, 0.18f, 0.55f, 0.55f));
            wagon.add(Kit.box("gray_concrete", side * 0.7f, 0.35f, -3.8f, 0.18f, 0.55f, 0.55f));
        }
        for (int i = 0; i < track.length; i++) {
            track[i] = bone();
            track[i].add(Kit.box("spruce_planks", 0, 0.03f, 0, 1.7f, 0.06f, 0.45f));
            for (int side = -1; side <= 1; side += 2) {
                track[i].add(Kit.box("iron_block", side * 0.62f, 0.09f, 0, 0.14f, 0.08f, 1.75f));
            }
        }
        yard(Fence.circle(0, 0, 6.5f));
    }

    @Override
    public int duration() {
        return stage.warn() + runs * cycle + 16;
    }

    private int start(int i) {
        return stage.warn() + i * cycle;
    }

    private int leaves(int i) {
        return start(i) + aim + PAUSE;
    }

    /** How far the nose has got along run i. */
    private float gone(int i, int t) {
        return (t - leaves(i)) * speed;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < runs; i++) {
            if (way[i] == null) continue;
            float nose = gone(i, t);
            if (nose < 0 || nose > RUN) continue;
            for (float back = 0.3f; back <= 3.2f; back += 1.4f) {
                float at = nose - back;
                if (at < 0) continue;
                hits.add(new Hit.Circle(from[i].x + way[i].x * at, from[i].z + way[i].z * at,
                        0.8f * Math.min(1.3f, size), 0, 2.6f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        int i = Math.max(0, Math.min(runs - 1, (t - stage.warn()) / cycle));
        int into = t - start(i);
        hide(f, engine, wagon);
        for (Bone piece : track) hide(f, piece);
        if (t == stage.warn() - 30) f.notice("Wait for the whistle, then step aside", 0xFFD040);
        if (t >= stage.warn() && into == 0) {
            Vector3f target = stage.target.pos;
            from[i] = new Vector3f(target.x + sin(sides[i]) * START, 0, target.z + cos(sides[i]) * START);
            f.sound("block.note_block.cow_bell", from[i].x, 1, from[i].z, 3f, 0.7f);
        }
        if (from[i] == null) return;
        boolean locked = into >= aim;
        float yaw;
        if (!locked) {
            // It swings round to keep its nose on the player
            float dx = stage.target.pos.x - from[i].x, dz = stage.target.pos.z - from[i].z;
            yaw = (float) Math.atan2(dx, dz);
        } else {
            if (way[i] == null) {
                Vector3f at = new Vector3f(stage.target.pos);
                for (int pass = 0; pass < 3; pass++) {
                    at = heading(PAUSE + Math.round((float) Math.hypot(at.x - from[i].x, at.z - from[i].z) / speed));
                }
                way[i] = new Vector3f(at).sub(from[i]);
                way[i].y = 0;
                way[i].normalize();
                replan();
                f.sound("block.note_block.flute", from[i].x, 2, from[i].z, 4f, 1.6f);
                f.sound("block.note_block.flute", from[i].x, 2, from[i].z, 4f, 1.2f);
            }
            yaw = (float) Math.atan2(way[i].x, way[i].z);
        }
        float dx = sin(yaw), dz = cos(yaw);
        float nose = locked ? Math.max(0, gone(i, t)) : 0;
        float rise = -4 * (1 - smooth(into / 10f)) - 4 * smooth((nose - RUN) / 2f);
        if (nose <= RUN + 3) {
            float shake = locked && nose == 0 ? sin(t * 2.4) * 0.06f : 0;
            reveal(f, engine).at(from[i].x + dx * nose + shake, rise, from[i].z + dz * nose).rotY(yaw);
            reveal(f, wagon).at(from[i].x + dx * nose, rise, from[i].z + dz * nose).rotY(yaw);
            if (t % 3 == 0) {
                f.particle("CAMPFIRE_COSY_SMOKE", from[i].x + dx * (nose - 0.35f), 2.6f,
                        from[i].z + dz * (nose - 0.35f), 2, 0.15f);
            }
            if (nose > 0 && t % 4 == 0) {
                f.sound("entity.minecart.riding", from[i].x + dx * nose, 1, from[i].z + dz * nose, 1f, 1.6f);
                f.particle("CRIT", from[i].x + dx * nose, 0.3f, from[i].z + dz * nose, 6, 0.4f);
            }
        }
        if (!locked) {
            if (t % 3 == 0) Kit.line(f, 0xFFD040, from[i].x, from[i].z, stage.target.pos.x, stage.target.pos.z, 0.2f, 10);
        } else {
            for (int k = 0; k < track.length; k++) {
                float s = k * 1.7f + 0.8f;
                if (s > (into - aim) * 3f) continue;
                reveal(f, track[k]).at(from[i].x + dx * s, rise, from[i].z + dz * s).rotY(yaw);
            }
            if (nose < 3) {
                mark(f, t, new Hit.Lane(from[i].x, from[i].z, from[i].x + dx * RUN, from[i].z + dz * RUN, 1.6f, 0, 2));
            }
        }
        cheer(t, f);
    }
}
