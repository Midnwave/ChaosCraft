package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A low fence of ice cuts the yard in two, and two giant fists of moon rock hang over it, swaying from side
 * to side. When they stop over your half, vault the fence. Go too soon and they simply follow you.
 */
final class FrostVault extends Snap {
    private static final float LINE = 1.2f, WIDE = 3f, DEEP = 3.5f;

    private static final class Slam {
        int at, locks, hits, side;
        boolean locked;
    }

    private Slam[] slams;
    private Bone fence, fist, other, shadow, rime;

    @Override
    protected void build() {
        int lock = beat(stage.option("lock-ticks"), 19);
        int rest = beat(stage.option("rest-ticks"), 10);
        slams = new Slam[Math.round(stage.option("slams"))];
        int t = stage.warn();
        for (int i = 0; i < slams.length; i++) {
            Slam slam = new Slam();
            slam.at = t;
            // Sways a while first, never the same while twice
            slam.locks = t + rest + stage.random.nextInt(12);
            slam.hits = slam.locks + lock;
            t = slam.hits + 8;
            slams[i] = slam;
        }
        sweep(stage.warn(), stage.warn(), duration() - stage.warn(), new Hit.Lane(-WIDE - 0.3f, LINE, WIDE + 0.3f, LINE, 0.3f, 0, 0.55f),
                at -> new Hit.Lane(-WIDE - 0.3f, LINE, WIDE + 0.3f, LINE, 0.3f, 0, 0.55f));
        fence = bone();
        for (int k = 0; k <= 12; k++) {
            float x = -3.3f + k * 0.55f;
            fence.add(box(k % 2 == 0 ? "packed_ice" : "blue_ice", x, 0.24f, LINE, 0.2f, 0.48f, 0.2f));
            fence.add(box("light_blue_stained_glass", x, 0.54f, LINE, 0.1f, 0.14f, 0.1f).rotY(PI / 4));
        }
        fence.add(box("light_blue_stained_glass", 0, 0.34f, LINE, 6.8f, 0.09f, 0.09f));
        fence.add(box("light_blue_stained_glass", 0, 0.14f, LINE, 6.8f, 0.09f, 0.09f));
        float s = stage.size();
        fist = bone();
        fist.add(box("calcite", 0, 0.75f, 0, 2.3f * s, 1.3f * s, 1.9f * s));
        for (int k = 0; k < 4; k++) {
            fist.add(box("smooth_quartz", (-0.84f + k * 0.56f) * s, 0.3f, 1.0f * s, 0.5f * s, 0.85f * s, 0.6f * s));
        }
        fist.add(box("calcite", -1.3f * s, 0.55f, 0.4f * s, 0.55f * s, 0.7f * s, 1.0f * s).rotY(-0.4));
        fist.add(box("light_gray_concrete", 0.5f * s, 1.43f * s, -0.3f * s, 0.6f * s, 0.1f, 0.6f * s).rotY(0.5));
        fist.add(box("light_gray_concrete", -0.55f * s, 1.43f * s, 0.35f * s, 0.4f * s, 0.1f, 0.4f * s).rotY(0.9));
        for (int k = 0; k < 3; k++) {
            float w = (1.5f - k * 0.25f) * s;
            fist.add(box(k == 1 ? "light_blue_stained_glass" : "calcite", 0, 1.75f + k * 0.85f, -0.2f * k, w, 0.9f, w).rotY(k * 0.4));
        }
        other = bone();
        for (Part part : fist.parts) other.add(part);
        shadow = bone();
        for (int k = 0; k < 3; k++) shadow.add(box("black_stained_glass", 0, 0.03f + k * 0.002f, 0, 5.6f, 0.02f, 1.9f * s));
        rime = bone();
        for (int k = -3; k <= 3; k++) {
            spike(rime, "packed_ice", "blue_ice", k * 0.95f, 0, (k & 1) * 0.9f - 0.5f, 0.9f, 0.34f);
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, LINE, WIDE, DEEP);
    }

    @Override
    public int duration() {
        return slams[slams.length - 1].hits + 22;
    }

    private Slam current(int t) {
        Slam found = null;
        for (Slam slam : slams) {
            if (t >= slam.at) found = slam;
        }
        return found;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Slam slam = current(t);
        float off = me.pos.z - LINE;
        float side = off > 0 ? 1 : -1;
        float to = side * Math.max(1.7f, Math.min(2.6f, Math.abs(off)));
        if (slam != null && slam.locked && t < slam.hits + 3 && (side == slam.side || Math.abs(off) < 0.8f)) to = -slam.side * 1.8f;
        float x = clamp(me.pos.x, -2.5f, 2.5f);
        Coach go = Coach.run(x, LINE + to, "Over the fence!");
        boolean crossing = to * side < 0;
        boolean atIt = crossing ? Math.abs(off) < 1.25f && Math.abs(off) > 0.5f : false;
        return atIt && me.air <= 0.001f ? go.andJump() : go;
    }

    @Override
    protected void play(int t, Frame f) {
        float up = smooth(t / 16f);
        on(f, fence).at(0, -0.8f * (1 - up), 0);
        Slam slam = current(t);
        float x = 0, z = LINE + 2, y = 4.5f;
        if (slam != null) {
            if (t >= slam.locks && !slam.locked) {
                slam.locked = true;
                slam.side = tz() > LINE ? 1 : -1;
                float mid = LINE + slam.side * 1.95f;
                blow(t, slam.hits, 3, new Hit.Rect(0, mid, WIDE + 0.6f, 1.55f, 0, 0, 3));
                f.sound("block.bell.use", 0, 3, mid, 3, 0.5f);
                f.notice("Vault!", FROST);
            }
            float sway = LINE + 1.95f * sin((t - slam.at) * 0.19);
            if (!slam.locked) {
                z = sway;
                x = sin(t * 0.07) * 0.5f;
                y = 4.4f + sin(t * 0.2) * 0.2f;
            } else {
                float mid = LINE + slam.side * 1.95f;
                z = mid;
                x = 0;
                int left = slam.hits - t;
                y = left > 4 ? 4.6f + sin(t * 2.2) * 0.08f : left > 0 ? 4.6f * left / 4f : t < slam.hits + 6 ? 0 : (t - slam.hits - 6) * 0.9f;
                if (t == slam.hits) {
                    burst(f, 0, 0.4f, mid, 2.5f);
                    for (int k = -3; k <= 3; k++) f.particle("SNOWFLAKE", k * 0.9f, 0.4f, mid, 14, 0.7f);
                }
                if (t >= slam.hits) on(f, rime).at(0, 0, mid);
                if (t < slam.hits && t % 3 == 0) {
                    for (int k = -3; k <= 3; k++) f.dust(FROST, k, 0.15f, mid + (k % 2 == 0 ? 0.8f : -0.8f), 2, 0.2f, 1.5f);
                }
            }
        }
        on(f, fist).at(x - 1.55f, y + 5 * (1 - up), z);
        on(f, other).at(x + 1.55f, y + 5 * (1 - up), z);
        on(f, shadow).at(x, 0, z).scale(clamp(1.35f - y * 0.14f, 0.55f, 1.3f));
        if (t % 4 == 0 && t >= stage.warn()) dustLine(f, FROST, -3, 0.62f, LINE, 3, 0.62f, LINE, 18);
    }
}
