package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A moon lamp on a crooked post hops about the yard. White light: everything away from it freezes, so
 * run to it. Red light: it is about to burst, so run from it. Now and then it only stutters red.
 */
final class MoonLamp extends Snap {
    private static final int LEAP = 8, AFTER = 8;

    private static final class Hop {
        int at, lands;
        boolean red, stutters, aimed;
        float x, z;
    }

    private Hop[] hops;
    private float close, yard, burst;
    private Bone post, white, red;

    @Override
    protected void build() {
        close = stage.option("close") * clamp(stage.size(), 0.75f, 1.35f);
        burst = Math.min(3.6f, close + 0.8f);
        yard = Math.max(6, close + 3.5f);
        int lock = beat(stage.option("lock-ticks"), 18);
        hops = new Hop[Math.round(stage.option("hops"))];
        int t = stage.warn();
        for (int i = 0; i < hops.length; i++) {
            Hop hop = new Hop();
            hop.red = i > 0 && (i == 1 || stage.random.nextBoolean());
            hop.stutters = !hop.red && stage.random.nextInt(3) == 0;
            hop.at = t;
            hop.lands = t + Math.max(18, lock - i / 2);
            t = hop.lands + AFTER;
            hops[i] = hop;
        }
        post = bone();
        post.add(box("polished_blackstone", 0, 0.15f, 0, 0.8f, 0.3f, 0.8f));
        post.add(box("polished_blackstone", 0, 1.0f, 0, 0.2f, 1.6f, 0.2f));
        post.add(box("polished_blackstone", 0.14f, 2.15f, 0, 0.18f, 0.9f, 0.18f).rotZ(-0.45));
        post.add(box("polished_blackstone", 0.14f, 2.75f, 0, 0.18f, 0.6f, 0.18f).rotZ(0.7));
        post.add(box("polished_blackstone", -0.18f, 3.0f, 0, 0.55f, 0.14f, 0.14f));
        white = lamp(bone(), "sea_lantern", "light_blue_stained_glass");
        red = lamp(bone(), "redstone_block", "red_stained_glass");
        rail(fence(0));
    }

    private static Bone lamp(Bone bone, String core, String glass) {
        bone.add(box(core, 0, 0, 0, 0.55f, 0.55f, 0.55f).rotY(PI / 4));
        bone.add(box(glass, 0, 0, 0, 0.82f, 0.82f, 0.82f));
        bone.add(box("iron_block", 0, 0.5f, 0, 0.62f, 0.12f, 0.62f));
        bone.add(box("iron_block", 0, -0.5f, 0, 0.62f, 0.12f, 0.62f));
        bone.add(box("iron_chain[axis=y]", 0, 0.8f, 0, 0.4f, 0.5f, 0.4f));
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, yard);
    }

    @Override
    public int duration() {
        return hops[hops.length - 1].lands + 26;
    }

    private void aim(Hop hop) {
        float px = tx(), pz = tz();
        // Toward the middle of the yard, so there is always room for it
        float in = far(px, pz, 0, 0) < 1 ? stage.random.nextFloat() * TAU : heading(-px, -pz);
        float a = in + (stage.random.nextFloat() - 0.5f) * 1.6f;
        float gap = hop.red ? 0.4f + stage.random.nextFloat() * 0.6f : close + 1f + stage.random.nextFloat();
        hop.x = px + sin(a) * gap;
        hop.z = pz + cos(a) * gap;
    }

    @Override
    protected void play(int t, Frame f) {
        int i = 0;
        while (i + 1 < hops.length && t >= hops[i + 1].at) i++;
        Hop hop = hops[i];
        if (t >= hop.at && !hop.aimed) {
            hop.aimed = true;
            aim(hop);
            blow(t, hop.lands, 3, hop.red ? new Hit.Circle(hop.x, hop.z, burst, 0, 4) : Hit.outside(hop.x, hop.z, close, 0, 4));
            f.sound(hop.red ? "block.note_block.bass" : "block.note_block.chime", hop.x, 3, hop.z, 3.5f, hop.red ? 0.5f : 1.5f);
            f.notice(hop.red ? "Get away from it!" : "Run to the light!", hop.red ? BLOOD : SILVER);
        }
        Hop last = i == 0 ? null : hops[i - 1];
        float fromX = last == null ? 0 : last.x, fromZ = last == null ? 3.5f : last.z;
        float x = fromX, z = fromZ, up = 0;
        if (hop.aimed) {
            float u = smooth((t - hop.at) / (float) LEAP);
            x = lerp(fromX, hop.x, u);
            z = lerp(fromZ, hop.z, u);
            up = sin(u * PI) * 1.8f;
        }
        float in = smooth(t / 14f);
        boolean isRed = hop.aimed && hop.red;
        if (hop.aimed && hop.stutters) {
            int since = t - hop.at - LEAP;
            isRed = since >= 2 && since < 4 || since >= 6 && since < 8;
            if (since == 2) f.sound("block.glass.break", x, 3, z, 1.4f, 1.8f);
        }
        on(f, post).at(x, up - 3.5f * (1 - in), z);
        float swing = t >= hop.lands - 6 && hop.red ? sin(t * 2.4) * 0.2f : sin(t * 0.15) * 0.08f;
        on(f, isRed ? red : white).at(x - 0.4f, 2.3f + up - 3.5f * (1 - in), z).rotZ(swing);
        if (!hop.aimed) return;
        if (t < hop.lands && t % 3 == 0) {
            if (hop.red) dustRing(f, BLOOD, hop.x, 0.2f, hop.z, burst, 30);
            else dustRing(f, SILVER, hop.x, 0.2f, hop.z, close, 26);
            f.particle("END_ROD", x - 0.4f, 2.3f + up, z, 3, 0.4f);
        }
        if (t == hop.lands) {
            if (hop.red) burst(f, hop.x, 0.6f, hop.z, 2);
            else {
                f.sound("block.glass.break", hop.x, 1, hop.z, 3, 0.5f);
                for (int k = 0; k < 16; k++) {
                    float a = TAU * k / 16;
                    f.particle("SNOWFLAKE", hop.x + sin(a) * (close + 1), 0.6f, hop.z + cos(a) * (close + 1), 8, 0.5f);
                }
            }
        }
    }
}
