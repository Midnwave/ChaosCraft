package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The sun barely clears the hills, and where its light does not reach the air freezes hard. It swings round
 * between the peaks, dragging long shadows off the standing ice: when it settles, be out in the light.
 */
public class LowSun extends ZoneScript {
    private static final float YARD = 11, SHADOW = 15;
    private static final int HELD = 5, STILL = 34;

    private int snaps, gap, count;
    private float width;
    private float[][] pillars;
    /** Where the sun stands for each snap, as a heading from the middle. */
    private float[] sun;
    private Bone[] stones, shadows;
    private Bone disc;

    @Override
    protected void build() {
        snaps = Math.round(stage.option("snaps"));
        count = Math.round(stage.option("pillars"));
        width = stage.option("shadow-width") * stage.size();
        gap = Math.max(60, Math.round(stage.option("snap-gap") / stage.speed()));
        pillars = new float[count][];
        sun = new float[snaps + 1];
        float turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < count; i++) {
            float a = turn + i * 2.39996f;
            float r = 2.5f + 7 * (float) Math.sqrt((i + 0.5f) / count);
            pillars[i] = new float[]{sin(a) * r, cos(a) * r};
        }
        sun[0] = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 1; i < sun.length; i++) sun[i] = Float.NaN;
        rail(Fence.circle(0, 0, YARD));
        stones = new Bone[count];
        shadows = new Bone[count];
        for (int i = 0; i < count; i++) {
            Bone stone = stones[i] = bone();
            float height = 3.0f + (i % 3) * 0.6f;
            box(stone, "packed_ice", 0, height * 0.35f, 0, 1.1f, height * 0.7f, 0.9f).rotY(i);
            box(stone, "blue_ice", 0.1f, height * 0.75f, 0, 0.8f, height * 0.35f, 0.7f).rotY(i * 1.7);
            spike(stone, -0.15f, height * 0.85f, 0.1f, height * 0.3f, 0.45f);
            box(stone, "snow_block", 0, 0.12f, 0, 1.7f, 0.24f, 1.5f).rotY(i * 0.6);
            shadows[i] = bone();
            bar(shadows[i], "black_stained_glass", 1);
        }
        disc = bone();
        orb(disc, "ochre_froglight", 0, 0, 0, 1.2f);
        ring(disc, "orange_stained_glass", 1.9f, 18, 0.3f, 0.12f, 0);
    }

    private int snapAt(int i) {
        return stage.warn() + 46 + i * gap;
    }

    private int snap(int t) {
        for (int i = 0; i < snaps; i++) if (t < snapAt(i) + HELD) return i;
        return snaps - 1;
    }

    @Override
    public int duration() {
        return snapAt(snaps - 1) + 30;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    /** Swings the sun so that the nearest standing ice throws its shadow across the coldest. */
    private void swing(int i) {
        Actor prey = ColdKit.coldest(stage);
        float x = prey.pos.x + prey.velocity.x * 20, z = prey.pos.z + prey.velocity.z * 20;
        int best = 0;
        for (int k = 1; k < count; k++) {
            float d = length(x - pillars[k][0], z - pillars[k][1]);
            float had = length(x - pillars[best][0], z - pillars[best][1]);
            if (d > 1 && (had <= 1 || d < had)) best = k;
        }
        // The sun is on the far side of the ice from them
        sun[i + 1] = heading(pillars[best][0] - x, pillars[best][1] - z);
        replan();
    }

    /** Which way the shadows point for snap i: away from the sun. */
    private float[] cast(int i) {
        float a = sun[i + 1];
        return new float[]{-sin(a), -cos(a)};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> zones = new ArrayList<>();
        for (int i = 0; i < snaps; i++) {
            if (Float.isNaN(sun[i + 1]) || t < snapAt(i) || t >= snapAt(i) + HELD) continue;
            float[] way = cast(i);
            for (float[] p : pillars) {
                zones.add(new Hit.Lane(p[0], p[1], p[0] + way[0] * SHADOW, p[1] + way[1] * SHADOW, width, 0, 3));
            }
        }
        return zones;
    }

    private int chooseAt(int i) {
        return snapAt(i) - STILL - 20;
    }

    @Override
    protected void show(int t, Frame f) {
        for (int i = 0; i < snaps; i++) if (t == chooseAt(i)) swing(i);
        int i = snap(t);
        float from = sun[i], to = Float.isNaN(sun[i + 1]) ? from : sun[i + 1];
        float u = smooth((t - chooseAt(i)) / 20f);
        float a = from + wrap(to - from) * u;
        float rise = smooth(t / 20f);
        f.bone(disc).at(sin(a) * 15, -2 + 6 * rise, cos(a) * 15).rotY(a).rotX(1.57);
        boolean frozen = t >= snapAt(i) && t < snapAt(i) + HELD;
        for (int k = 0; k < count; k++) {
            float x = pillars[k][0], z = pillars[k][1];
            f.bone(stones[k]).at(x, -5 * (1 - rise), z);
            Frame.State shade = stretch(f, shadows[k], x, 0.05f, z, x - sin(a) * SHADOW, 0.05f, z - cos(a) * SHADOW);
            shade.scale.x = width * rise;
            shade.scale.y = frozen ? 0.5f : 0.05f;
            if (frozen && t == snapAt(i)) {
                for (int n = 2; n <= 12; n += 5) frost(f, x - sin(a) * n, 0.8f, z - cos(a) * n, 6, 0.6f);
            }
        }
        int left = snapAt(i) - t;
        if (left > 0 && left <= 40 && left % 10 == 0) f.sound("block.note_block.hat", 0, 1, 0, 4f, 1.6f - left / 60f);
        if (t == chooseAt(i)) f.sound("block.beacon.ambient", sin(to) * 8, 3, cos(to) * 8, 5f, 1.8f);
        if (left == 0) {
            f.sound("block.glass.break", 0, 1, 0, 5f, 0.5f);
            for (Actor actor : stage.actors) {
                boolean shaded = false;
                for (Hit hit : at(t)) shaded |= HitMath.touches(hit, null, actor, List.of());
                if (shaded) ColdKit.freeze(f, actor, 8);
                else ColdKit.warm(f, actor, 4);
            }
        }
        if (t % 5 == 0) f.particle("END_ROD", sin(a) * 9, 3, cos(a) * 9, 4, 1.5f);
        if (t == 2) f.notice("Be in the sunlight when it settles", 0xFFD84A);
    }
}
