package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * You have gravity of your own now, and moons of your own to prove it: one for every dose of the
 * sickness and then some. They circle you politely and take turns diving straight through where you are.
 */
final class YourOwnMoons extends MoonDodge {
    private static final float YARD = 12;
    private static final float ORBIT = 4.5f;
    private static final int AIM = 22;
    private static final int LOW = 0, HIGH = 1, FULL = 2;

    private static final class Dive {
        int moon, kind, start;
        float fromX, fromZ, dirX, dirZ;
    }

    private final List<Dive> dives = new ArrayList<>();
    private Bone[] moons;
    private int passes, gap, next, done, lastKind = -1;
    private float speed, spin, atX, atZ;

    @Override
    protected void build() {
        int count = Math.round(stage.option("moons")) + Math.min(3, stage.stacks(stage.target));
        passes = Math.round(stage.option("passes"));
        gap = ticks(stage.option("gap-ticks"), 20);
        speed = 0.55f * clamp(stage.speed(), 0.85f, 1.35f);
        spin = stage.random.nextFloat() * TAU;
        next = stage.warn();
        moons = new Bone[count];
        String[] bodies = {"white_concrete", "light_blue_concrete", "end_stone", "calcite", "pearlescent_froglight",
                "iron_block"};
        for (int i = 0; i < count; i++) {
            moons[i] = bone();
            moon(moons[i], bodies[i % bodies.length], "light_gray_concrete", 0.6f * stage.size(), 0, 0, 0);
        }
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.circle(0, 0, YARD) : null;
    }

    @Override
    public int duration() {
        return stage.warn() + passes * gap + AIM + 70;
    }

    private float[] circling(int moon, int t) {
        float a = spin + t * 0.05f + TAU * moon / moons.length;
        return new float[]{atX + sin(a) * ORBIT, atZ + cos(a) * ORBIT};
    }

    @Override
    protected void work(int t, Frame f) {
        atX += (stage.target.pos.x - atX) * 0.2f;
        atZ += (stage.target.pos.z - atZ) * 0.2f;
        if (t < next || done >= passes) return;
        Dive dive = new Dive();
        dive.moon = done % moons.length;
        dive.kind = stage.random.nextInt(3);
        if (dive.kind == lastKind) dive.kind = (dive.kind + 1) % 3;
        lastKind = dive.kind;
        dive.start = t + AIM;
        float[] from = circling(dive.moon, t);
        float dx = stage.target.pos.x - from[0], dz = stage.target.pos.z - from[1];
        float length = (float) Math.max(0.5, Math.hypot(dx, dz));
        dive.fromX = from[0];
        dive.fromZ = from[1];
        dive.dirX = dx / length;
        dive.dirZ = dz / length;
        dives.add(dive);
        done++;
        next = t + gap;
        replan();
        f.sound(dive.kind == LOW ? "block.note_block.basedrum" : dive.kind == HIGH ? "block.note_block.bell"
                : "block.note_block.bass", from[0], 2, from[1], 5f, 0.8f);
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Dive dive : dives) {
            float gone = (t - dive.start) * speed;
            if (t < dive.start || gone > 12) continue;
            float x = dive.fromX + dive.dirX * gone, z = dive.fromZ + dive.dirZ * gone;
            hits.add(dive.kind == LOW ? new Hit.Circle(x, z, 0.75f, 0, 0.55f)
                    : dive.kind == HIGH ? new Hit.Circle(x, z, 0.75f, 1.55f, 2.6f)
                    : new Hit.Circle(x, z, 0.9f, 0, 2.6f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / Math.max(1f, stage.warn()));
        for (int i = 0; i < moons.length; i++) {
            Dive busy = null;
            for (Dive dive : dives) {
                if (dive.moon == i && t >= dive.start - AIM && (t - dive.start) * speed <= 12) busy = dive;
            }
            float[] home = circling(i, t);
            if (busy == null) {
                f.bone(moons[i]).at(home[0], 3f * rise - (t > duration() - 30 ? (duration() - 30 - t) * 0.3f : 0),
                        home[1]).rotY(t * 0.08);
                continue;
            }
            float height = busy.kind == LOW ? 0.45f : busy.kind == HIGH ? 2.1f : 1.2f;
            int colour = busy.kind == LOW ? TIDE : busy.kind == HIGH ? BLOOD : GOLD;
            if (t < busy.start) {
                // Drops to the height it will come at, so the way past it can be read
                float u = smooth((t - busy.start + AIM) / 12f);
                f.bone(moons[i]).at(busy.fromX, lerp(3, height, u), busy.fromZ).rotY(t * 0.4)
                        .scale(busy.kind == FULL ? 1 + 0.5f * u : 1);
                if (t % 4 == 0) {
                    dustLine(f, colour, busy.fromX, height, busy.fromZ, busy.fromX + busy.dirX * 10, height,
                            busy.fromZ + busy.dirZ * 10, 18);
                }
            } else {
                float gone = (t - busy.start) * speed;
                float x = busy.fromX + busy.dirX * gone, z = busy.fromZ + busy.dirZ * gone;
                f.bone(moons[i]).at(x, height, z).rotX(t * 0.6).rotY(heading(busy.dirX, busy.dirZ))
                        .scale(busy.kind == FULL ? 1.5f : 1);
                f.particle("END_ROD", x, height, z, 2, 0.2f);
                if (t == busy.start) f.sound("entity.breeze.shoot", x, height, z, 4f, 0.7f);
            }
        }
        if (t % 4 == 0) {
            UniqueKit.motes(f, stage.random, 10, 3);
            dustRing(f, SILVER, atX, 0.1f, atZ, 1, 10);
        }
    }
}
