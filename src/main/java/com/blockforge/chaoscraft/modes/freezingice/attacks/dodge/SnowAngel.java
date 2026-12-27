package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Something invisible makes a giant snow angel where you stand. Its wings sweep from head to feet and
 * back (hop them), and every stroke its heart bursts in the middle (do not be there).
 */
public class SnowAngel extends ZoneScript {
    /** The wings lift and rest for this long at each end of a stroke. */
    private static final int REST = 14;

    private float reach;
    private int sweep, strokes;
    private Bone body, heart, burst;
    private final Bone[] wings = new Bone[2];

    @Override
    protected void build() {
        reach = 8 * clamp(stage.size(), 0.8f, 1.25f);
        sweep = Math.max(22, Math.round(28 / stage.speed()));
        strokes = Math.round(stage.option("strokes"));

        body = bone();
        disc(body, "white_concrete", 0.95f, 0.12f, 0.06f, 4);
        for (int i = 0; i < 6; i++) {
            box(body, "snow_block", 0, 0.05f, -1.3f - i * 0.6f, 1.0f + i * 0.42f, 0.1f, 0.62f);
        }
        box(body, "white_concrete", 0, 0.06f, 2.3f, 1.2f, 0.12f, 1.2f);
        box(body, "white_concrete", 0, 0.061f, 2.3f, 1.2f, 0.12f, 1.2f).rotY(Math.PI / 4);
        ring(body, "gold_block", 0.75f, 16, 0.14f, 0.1f, 0.2f);
        for (var part : body.parts) {
            if (part.block.equals("gold_block")) part.center.z += 3.4f;
        }
        heart = bone();
        ring(heart, "light_blue_concrete", 1.75f, 20, 0.18f, 0.08f, 0.12f);
        burst = bone();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            cluster(burst, sin(a) * 0.9f, cos(a) * 0.9f, 2.0f, 0.5f);
        }
        cluster(burst, 0, 0, 2.8f, 0.7f);

        for (int w = 0; w < 2; w++) {
            Bone wing = wings[w] = bone();
            int behind = w == 0 ? -1 : 1;
            // The leading feather is the part that hurts
            box(wing, "snow_block", 0, 0.3f, (reach + 1.2f) / 2, 0.4f, 0.5f, reach - 1.2f);
            box(wing, "light_blue_concrete", 0, 0.58f, (reach + 1.2f) / 2, 0.14f, 0.1f, reach - 1.2f);
            for (int i = 1; i <= 5; i++) {
                float a = behind * i * 0.1f;
                float len = reach - 1.2f - i * 0.9f;
                box(wing, i % 2 == 0 ? "white_wool" : "white_concrete", sin(a) * (1.4f + len / 2), 0.14f - i * 0.02f,
                        cos(a) * (1.4f + len / 2), 0.34f, 0.12f, len).rotY(a);
            }
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, reach - 0.6f);
    }

    private int stroke() {
        return sweep + REST;
    }

    /** How far round from the head the wings are: 0 at the head, PI at the feet. */
    private float angle(int t) {
        int since = Math.max(0, t - stage.warn());
        float done = smooth(Math.min(1, since % stroke() / (float) sweep));
        return (float) Math.PI * (since / stroke() % 2 == 0 ? done : 1 - done);
    }

    private int into(int t) {
        return Math.floorMod(t - stage.warn(), stroke());
    }

    private boolean sweeping(int t) {
        return into(t) < sweep;
    }

    @Override
    public int duration() {
        return stage.warn() + strokes * stroke() + 12;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= stage.warn() + strokes * stroke()) return hits;
        if (sweeping(t)) {
            float now = angle(t), before = angle(t - 1);
            if (into(t) == 0) before = now;
            float low = Math.min(now, before) - 0.03f, high = Math.max(now, before) + 0.03f;
            hits.add(new Hit.Sector(0, 0, 1.4f, reach, low, high, 0, 0.65f));
            hits.add(new Hit.Sector(0, 0, 1.4f, reach, -high, -low, 0, 0.65f));
        }
        if (into(t) >= sweep + 4 && into(t) < sweep + 7) hits.add(new Hit.Circle(0, 0, 1.8f, 0, 3));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(body).at(0, -0.4f * (1 - rise), 0);
        float angle = angle(t);
        boolean live = t >= stage.warn() && t < stage.warn() + strokes * stroke();
        int into = into(t);
        // Lifted off the snow while they rest at the head or the feet
        float lifted = live && !sweeping(t) ? sin(clamp01((into - sweep) / (float) REST) * Math.PI) : 0;
        for (int w = 0; w < 2; w++) {
            Frame.State wing = f.bone(wings[w]).at(0, -0.8f * (1 - rise) + 2.2f * lifted, 0)
                    .rotY(w == 0 ? angle : -angle);
            if (t >= stage.warn() + strokes * stroke()) wing.hide();
        }
        float near = live ? clamp01((into - sweep * 0.3f) / (sweep * 0.7f)) : 0;
        if (near > 0 && into < sweep + 4) {
            f.bone(heart).at(0, 0, 0).scale(0.7f + 0.3f * near + 0.06f * sin(t * 1.1));
            if (t % 4 == 0) f.sound("entity.warden.heartbeat", 0, 0.5f, 0, 2f, 0.8f + near);
        } else {
            f.bone(heart).at(0, 0, 0).scale(0.6f);
        }
        if (live && into >= sweep + 4 && into < sweep + 13) {
            f.bone(burst).at(0, -2.8f * (1 - smooth((into - sweep - 3) / 3f)), 0);
        } else {
            f.bone(burst).hide();
        }
        if (!live) return;
        if (into == sweep + 4) {
            thud(f, 0, 0);
            chill(f, 2, 0, 0, 4);
        }
        if (into == 0) f.sound("entity.ender_dragon.flap", 0, 1, 0, 3f, 1.3f);
        if (t % 3 == 0 && sweeping(t)) {
            frost(f, sin(angle) * reach * 0.6f, 0.4f, cos(angle) * reach * 0.6f, 6, 0.8f);
            frost(f, sin(-angle) * reach * 0.6f, 0.4f, cos(angle) * reach * 0.6f, 6, 0.8f);
        }
    }
}
