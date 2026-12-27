package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * A sewing machine the size of a house sews you into the floor: the needle stabs where you were, and
 * every few stitches where you are going. The thread it leaves between stitches is pulled tight at ankle height.
 */
final class Seamstress extends NightHunt {
    private record Stitch(float x, float z, int lands) {}

    private final List<Stitch> stitches = new ArrayList<>();
    private Bone base, wheel, spool, needle;
    private Bone[] arm, marks, threads;
    private int count, every, lasts, first;
    private float wide;

    @Override
    protected void build() {
        count = Math.round(stage.option("stitches"));
        every = Math.max(14, ticks(stage.option("stitch-ticks")));
        lasts = ticks(stage.option("thread-ticks"));
        first = Math.max(2, stage.warn() - lead());
        wide = Math.max(0.85f, Math.min(1.35f, stage.size()));

        base = bone();
        box(base, "dark_oak_planks", 0, 0.6f, 0, 8, 1.2f, 3);
        box(base, "gold_block", 0, 1.24f, -1.45f, 8.1f, 0.1f, 0.14f);
        box(base, "black_concrete", -2.6f, 3.6f, 0, 1.8f, 4.8f, 1.8f);
        box(base, "black_concrete", -2.6f, 6.6f, 0, 2.2f, 1.4f, 2.0f);
        for (int i = -2; i <= 2; i++) box(base, "gold_block", -2.6f + i * 0.32f, 3.6f + (i % 2) * 0.3f, -0.93f, 0.2f, 0.2f, 0.05f);
        wheel = bone();
        for (int i = 0; i < 4; i++) wheel.add(part("gold_block", 0, 0, 0, 0.35f, 2.4f, 0.35f).rotX(PI / 4 * i));
        for (int i = 0; i < 12; i++) {
            double a = TAU * i / 12;
            wheel.add(part("iron_block", 0, cos(a) * 1.25f, sin(a) * 1.25f, 0.35f, 0.4f, 0.7f).rotX(a));
        }
        spool = bone();
        disc(spool, "stripped_oak_wood", 0.8f, 0.2f, 0, 4);
        disc(spool, "stripped_oak_wood", 0.8f, 0.2f, 1.4f, 4);
        for (int i = 0; i < 4; i++) spool.add(part("red_wool", 0, 0.8f, 0, 0.95f, 1.2f, 0.95f).rotY(PI / 8 * i));
        arm = bones(2);
        box(arm[0], "black_concrete", 0, 0, 0, 1.2f, 1.2f, 1);
        box(arm[1], "black_concrete", 0, 0, 0, 0.9f, 0.9f, 1);
        needle = bone();
        box(needle, "black_concrete", 0, 4.0f, 0, 1.2f * wide, 1.6f, 1.2f * wide);
        box(needle, "gold_block", 0, 3.1f, 0, 0.7f, 0.2f, 0.7f);
        box(needle, "iron_block", 0, 1.8f, 0, 0.3f, 2.6f, 0.3f);
        box(needle, "iron_block", 0, 0.35f, 0, 0.14f, 0.7f, 0.14f);
        marks = bones(8);
        for (Bone mark : marks) {
            beam(mark, "white_wool", -0.8f, 0, -0.8f, 0.8f, 0, 0.8f, 0.2f);
            beam(mark, "white_wool", -0.8f, 0, 0.8f, 0.8f, 0, -0.8f, 0.2f);
        }
        threads = bones(12);
        for (Bone thread : threads) box(thread, "red_wool", 0, 0, 0, 0.14f, 0.14f, 1);
        hold(Fence.circle(0, 0, 9.5f));
    }

    private int lands(int i) {
        return first + i * every + lead();
    }

    @Override
    public int duration() {
        return lands(count - 1) + lasts + 20;
    }

    @Override
    protected void run(int t, Frame f) {
        int i = stitches.size();
        if (i < count && t == first + i * every) {
            Actor prey = victim(i);
            float x = prey.pos.x, z = prey.pos.z;
            if (i % 4 == 3) {
                // It has learned the way you walk
                x += prey.velocity.x * lead();
                z += prey.velocity.z * lead();
                f.sound("entity.evoker.prepare_attack", x, 2, z, 2, 1.6f);
            }
            float[] at = within(x, z, 9);
            Stitch stitch = new Stitch(at[0], at[1], t + lead());
            threats.add(new Hit.Circle(at[0], at[1], 1.2f * wide, 0, 3), stitch.lands, 4);
            if (i > 0) {
                Stitch from = stitches.get(i - 1);
                threats.add(new Hit.Lane(from.x, from.z, at[0], at[1], 0.25f, -1, 0.7f), stitch.lands + 12, lasts);
            }
            stitches.add(stitch);
        }

        float rise = smooth(t / 24f);
        float sunk = -8 * (1 - rise);
        put(f, base, 0, sunk, 12);
        put(f, wheel, -4.6f, sunk + 6.4f, 12).rotX(t * 0.2);
        put(f, spool, 2.6f, sunk + 1.2f, 12).rotY(t * 0.1);

        // The needle head glides to each stitch, hangs, and drives down
        float headX = 0, headZ = 6, height = 3.5f;
        for (int k = 0; k < stitches.size(); k++) {
            Stitch s = stitches.get(k);
            if (t > s.lands + 4 && k < stitches.size() - 1) continue;
            Stitch from = k > 0 ? stitches.get(k - 1) : null;
            float go = smooth((t - (s.lands - every)) / (every - 6f));
            headX = lerp(from == null ? 0 : from.x, s.x, go);
            headZ = lerp(from == null ? 6 : from.z, s.z, go);
            int until = s.lands - t;
            height = until > 4 ? 3.0f : until >= 0 ? 3.0f * until / 4f : Math.min(3, -until * 0.6f);
            break;
        }
        put(f, needle, headX, height + sunk, headZ);
        stretch(f, arm[0], -2.6f, sunk + 6.8f, 12, headX, height + sunk + 5.6f, headZ);
        stretch(f, arm[1], headX, height + sunk + 5.6f, headZ, headX, height + sunk + 4.6f, headZ);

        int mark = 0;
        for (int k = stitches.size() - 1; k >= 0 && mark < marks.length; k--) {
            Stitch s = stitches.get(k);
            if (t < s.lands || t > s.lands + lasts) continue;
            put(f, marks[mark++], s.x, 0.08f, s.z);
        }
        for (; mark < marks.length; mark++) hide(f, marks[mark]);
        int used = 0;
        for (int k = stitches.size() - 1; k > 0 && used < threads.length; k--) {
            Stitch to = stitches.get(k), from = stitches.get(k - 1);
            int since = t - to.lands - 12;
            if (since < -10 || since > lasts) continue;
            Frame.State line = span(f, threads[used++], from.x, from.z, to.x, to.z, since < 0 ? 0.06f : 0.4f);
            if (since >= 0 && t % 6 == 0) {
                f.dust(0xFF2030, (from.x + to.x) / 2, 0.5f, (from.z + to.z) / 2, 2, 0.4f, 1);
            }
            if (since == 0) f.sound("block.tripwire.click_on", to.x, 0.5f, to.z, 3, 1.6f);
        }
        for (; used < threads.length; used++) hide(f, threads[used]);

        for (Stitch s : stitches) {
            if (t == s.lands) {
                f.sound("block.piston.extend", s.x, 1, s.z, 3, 1.5f);
                f.sound("entity.arrow.hit", s.x, 0.5f, s.z, 3, 0.6f);
                f.particle("CRIT", s.x, 0.5f, s.z, 24, 0.8f);
            }
        }
        if (t % 5 == 0 && t >= first) f.sound("block.wooden_button.click_on", 0, 3, 12, 2, 1.4f);
        if (t == 4) f.notice("Keep walking. Mind the thread", 0xFF6070);
    }

    @Override
    protected List<Hit> zones(int t) {
        return threats.at(t);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (t < first) return Coach.NONE;
        double a = Math.atan2(me.pos.x, me.pos.z) + 0.55;
        float[] at = polar(a, 6);
        return Coach.run(at[0], at[1], "Keep walking, hop the thread");
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
