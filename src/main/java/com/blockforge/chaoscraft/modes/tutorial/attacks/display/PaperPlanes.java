package com.blockforge.chaoscraft.modes.tutorial.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * Giant paper planes, three folds of them. A white one swoops at your head (sneak), a blue one skims
 * the floor (jump) and a yellow one noses down onto you (step away).
 */
class PaperPlanes extends ToyZone {
    private static final float PEN = 8.5f;
    private static final float RUN = 14f;
    private static final String[] PAPER = {"white_concrete", "light_blue_concrete", "yellow_concrete"};
    private static final String[] TRIM = {"red_concrete", "blue_concrete", "orange_concrete"};

    private Bone sharpener;
    private Bone[] planes;
    private int count, gap, lead;
    private float span, speed, dive;
    private int[] kind, locks;
    private float[][] line;

    @Override
    protected void build() {
        count = Math.round(stage.option("planes"));
        gap = beat(stage.option("gap-ticks"), 22);
        lead = beat(30, 24);
        span = stage.option("wingspan") * stage.size();
        dive = stage.option("dive-size") * stage.size();
        speed = Math.max(0.42f, 0.46f * stage.speed());
        kind = new int[count];
        locks = new int[count];
        line = new float[count][];
        int first = stage.random.nextInt(3);
        planes = new Bone[count];
        for (int i = 0; i < count; i++) {
            kind[i] = i < 3 ? (first + i) % 3 : stage.random.nextInt(3);
            locks[i] = Math.max(8, stage.warn() - lead / 2) + i * gap;
            planes[i] = plane(kind[i]);
        }
        // Where they are folded: a heap of paper and a pencil at the edge
        sharpener = bone();
        for (int i = 0; i < 6; i++) {
            sharpener.add(Toy.box("white_concrete", -10.5f, 0.1f + i * 0.14f, 2, 2.0f, 0.1f, 2.6f).rotY(i * 0.25));
        }
        sharpener.add(Toy.box("yellow_concrete", 10.5f, 0.45f, 2, 0.8f, 0.8f, 4.5f).rotY(0.3));
        sharpener.add(Toy.box("pink_concrete", 9.75f, 0.45f, -0.4f, 0.82f, 0.82f, 0.6f).rotY(0.3));
        sharpener.add(Toy.box("stripped_birch_log[axis=z]", 11.3f, 0.45f, 4.6f, 0.55f, 0.55f, 0.9f).rotY(0.3));
    }

    /** A folded dart facing +z: two stepped wings, a keel and a painted nose. */
    private Bone plane(int sort) {
        Bone bone = bone();
        float w = stage.option("wingspan") * stage.size();
        for (int i = 0; i < 5; i++) {
            float z = 1.4f - i * 0.65f;
            float wide = w * (i + 0.6f) / 5;
            for (int k = -1; k <= 1; k += 2) {
                bone.add(Toy.box(PAPER[sort], k * wide / 2, 0.02f * i + Math.abs(wide) * 0.06f, z, wide, 0.09f, 0.66f)
                        .rotZ(k * 0.14));
            }
        }
        bone.add(Toy.box(PAPER[sort], 0, -0.35f, -0.1f, 0.12f, 0.6f, 2.6f));
        bone.add(Toy.box(TRIM[sort], 0, 0.02f, 1.85f, 0.26f, 0.2f, 0.4f));
        bone.add(Toy.box(TRIM[sort], 0, 0.1f, -0.2f, 0.14f, 0.12f, 3.0f));
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, PEN);
    }

    private int flight() {
        return (int) Math.ceil(RUN * 2 / speed);
    }

    @Override
    public int duration() {
        return locks[count - 1] + lead + flight() + 16;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            if (line[i] == null) continue;
            int u = t - locks[i] - lead;
            if (u < 0) continue;
            if (kind[i] == 2) {
                if (u < 3) hits.add(new Hit.Circle(line[i][0], line[i][1], dive, 0, 3));
                continue;
            }
            float d = u * speed - RUN;
            if (d > RUN) continue;
            float x = line[i][0] + line[i][2] * d;
            float z = line[i][1] + line[i][3] * d;
            if (kind[i] == 0) hits.add(new Hit.Circle(x, z, span * 0.45f, 1.5f, 2.4f));
            else hits.add(new Hit.Circle(x, z, Math.min(0.85f, span * 0.3f), 0, 0.7f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(sharpener).at(0, -sunk(t) * 0.5f, 0);
        for (int i = 0; i < count; i++) {
            if (t == locks[i]) {
                Vector3f p = ahead(stage.target, lead / 2, leash(t));
                float a = stage.random.nextFloat() * 6.28f;
                line[i] = new float[]{p.x, p.z, sin(a), cos(a)};
                replan();
                f.sound("block.wool.step", p.x - sin(a) * RUN, 3, p.z - cos(a) * RUN, 3f, 1.6f);
                f.notice(kind[i] == 0 ? "White: sneak!" : kind[i] == 1 ? "Blue: jump!" : "Yellow: move!",
                        kind[i] == 0 ? 0xFFFFFF : kind[i] == 1 ? 0x60C0FF : 0xFFE040);
            }
            int u = line[i] == null ? -999 : t - locks[i] - lead;
            if (line[i] == null || t < locks[i] || u > (kind[i] == 2 ? 14 : flight())) {
                hide(f, planes[i]);
                continue;
            }
            float cx = line[i][0];
            float cz = line[i][1];
            float dx = line[i][2];
            float dz = line[i][3];
            float yaw = (float) Math.atan2(dx, dz);
            float waiting = clamp01(-u / (float) lead);
            if (kind[i] == 2) {
                float back = 9 * waiting;
                float y = 0.5f + 11 * waiting;
                Frame.State state = f.bone(planes[i]).at(cx - dx * back, y, cz - dz * back).rotY(yaw).rotX(u < 0 ? 0.9 : 1.3);
                if (u > 8) state.scale(1 - (u - 8) / 7f);
                if (u < 0) mark(f, t, new Hit.Circle(cx, cz, dive, 0, 3));
                if (u == 0) {
                    f.sound("block.wood.fall", cx, 0, cz, 3f, 0.8f);
                    f.particle("POOF", cx, 0.4f, cz, 30, dive * 0.6f);
                    f.particle("CRIT", cx, 0.6f, cz, 20, dive * 0.5f);
                }
                continue;
            }
            float d = Math.max(-RUN, u * speed - RUN);
            float low = kind[i] == 0 ? 2.3f : 0.6f;
            // It waits high up at the start of its run, then comes down to its height
            float y = low + waiting * 4;
            f.bone(planes[i]).at(cx + dx * d, y, cz + dz * d).rotY(yaw).rotZ(sin(t * 0.25 + i) * 0.12).rotX(waiting * 0.4);
            if (u < 0 && t % 4 == 0) {
                Hit strip = new Hit.Lane(cx - dx * RUN, cz - dz * RUN, cx + dx * RUN, cz + dz * RUN,
                        kind[i] == 0 ? span * 0.9f : Math.min(1.7f, span * 0.6f), 0, 2);
                f.warn(strip, kind[i] == 0 ? 0xFFFFFF : 0x40A0FF);
            }
            if (u == 0) f.sound("entity.phantom.swoop", cx + dx * d, y, cz + dz * d, 2f, kind[i] == 0 ? 1.4f : 1.9f);
            if (u > 0 && t % 2 == 0) f.particle("CLOUD", cx + dx * (d - 1.6f), y, cz + dz * (d - 1.6f), 1, 0.1f);
        }
        cheer(t, f);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
