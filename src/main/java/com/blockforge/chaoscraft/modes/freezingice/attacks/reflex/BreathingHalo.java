package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A winter halo breathes around you: two crowns of ice with a band of still air between them. It swells,
 * shrinks and wanders, and only inside the band is safe.
 */
final class BreathingHalo extends Reflex {
    private static final int SHARDS = 24;

    private float[] size;
    private int every;
    private float width, drift, turn;
    private final Bone[][] crowns = new Bone[2][SHARDS];
    private Bone eye;

    @Override
    protected float yard() {
        return 9.5f;
    }

    @Override
    protected void make() {
        int n = count("breaths");
        every = paced(34, 30);
        width = clamp(stage.option("width") * clamp(stage.size(), 0.9f, 1.3f), 2.0f, 4.2f);
        drift = stage.option("drift");
        turn = sign() * fast(0.022f, 0.012f, 0.03f);
        size = new float[n + 1];
        size[0] = 4.2f;
        int way = -1;
        for (int i = 1; i <= n; i++) {
            float next = size[i - 1] + way * random(1.6f, 3.0f);
            size[i] = clamp(next, 2.3f, 6.0f);
            // Now and then it takes a second breath the same way
            way = next >= 5.0f ? -1 : next <= 3.2f ? 1 : stage.random.nextFloat() < 0.3f ? way : -way;
        }
        for (int c = 0; c < 2; c++) {
            for (int i = 0; i < SHARDS; i++) {
                Bone shard = crowns[c][i] = bone();
                float high = i % 2 == 0 ? 1.3f : 0.8f;
                beam(shard, c == 0 ? "blue_ice" : "packed_ice", 0, 0, 0, 0, high, c == 0 ? -0.25f : 0.25f, 0.26f);
                box(shard, "light_blue_stained_glass", 0, high + 0.15f, c == 0 ? -0.3f : 0.3f, 0.16f, 0.4f, 0.16f);
            }
        }
        eye = bone();
        orb(eye, "sea_lantern", 0, 0, 0, 0.3f);
        ring(eye, "packed_ice", 0.7f, 10, 0.14f, 0.14f, 0);
    }

    @Override
    public int duration() {
        return stage.warn() + (size.length - 1) * every + 16;
    }

    private float middle(int t) {
        float u = clamp((t - stage.warn()) / (float) every, 0, size.length - 1.001f);
        int i = (int) u;
        return lerp(size[i], size[i + 1], smooth(u - i));
    }

    private float[] centre(int t) {
        float u = Math.max(0, t - stage.warn()) * Math.abs(turn);
        float way = Math.signum(turn);
        return new float[]{way * drift * sin(u), drift * 0.6f * (cos(u) - 1)};
    }

    @Override
    protected List<Hit> danger(int t) {
        float[] c = centre(t);
        float mid = middle(t);
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Circle(c[0], c[1], Math.max(0.1f, mid - width / 2 - 0.3f), 0, 3));
        hits.add(Hit.outside(c[0], c[1], mid + width / 2 + 0.3f, 0, 3));
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float[] c = centre(t + 5);
        float dx = me.pos.x - c[0], dz = me.pos.z - c[1];
        float far = (float) Math.hypot(dx, dz);
        if (far < 0.2f) {
            dx = 0;
            dz = -1;
            far = 1;
        }
        float mid = middle(t + 5);
        return steer(me, c[0] + dx / far * mid, c[1] + dz / far * mid, "Stay between the crowns!");
    }

    @Override
    protected void pose(int t, Frame f) {
        float[] c = centre(t);
        float mid = middle(t), rise = smooth(t / 20f);
        for (int k = 0; k < 2; k++) {
            float radius = k == 0 ? mid - width / 2 : mid + width / 2;
            for (int i = 0; i < SHARDS; i++) {
                double a = Math.PI * 2 * i / SHARDS + t * (k == 0 ? 0.012 : -0.008);
                f.bone(crowns[k][i]).at(c[0] + sin(a) * radius, -2 * (1 - rise), c[1] + cos(a) * radius).rotY(a);
                if (t % 4 == 0 && i % 3 == 0) {
                    f.particle("SNOWFLAKE", c[0] + sin(a) * radius, 1.3f, c[1] + cos(a) * radius, 2, 0.25f);
                }
            }
        }
        f.bone(eye).at(c[0], 3.2f - 5 * (1 - rise), c[1]).rotY(t * 0.08f);
        if (t % 4 == 2) {
            for (int i = 0; i < 24; i++) {
                double a = Math.PI * 2 * i / 24;
                f.dust(0x66FFCC, c[0] + sin(a) * mid, 0.1f, c[1] + cos(a) * mid, 1, 0.1f, 1.2f);
            }
        }
        if (t == stage.warn() - 14) f.notice("Get between the two crowns!", 0x66FFCC);
        for (int i = 0; i + 1 < size.length; i++) {
            if (t == stage.warn() + i * every) {
                boolean grows = size[i + 1] > size[i];
                f.sound("block.conduit.activate", c[0], 2, c[1], 3f, grows ? 1.3f : 0.7f);
                f.sound("block.amethyst_block.resonate", c[0], 2, c[1], 3f, grows ? 1.4f : 0.6f);
            }
        }
        if (t > stage.warn() && t % 20 == 0) chill(f, 1, c[0], c[1], Math.max(0.1f, mid - width / 2 - 0.3f));
    }
}
