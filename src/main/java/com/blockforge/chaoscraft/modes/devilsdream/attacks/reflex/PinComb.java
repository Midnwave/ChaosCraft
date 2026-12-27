package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * You stand on the comb of a giant music box. The drum turns, and every beat its pins hammer all the
 * teeth but one: dance to the silent tooth, faster and faster.
 */
final class PinComb extends ReflexHunt {
    private static final float HALF = 5;

    private Bone drum, box;
    private Bone[] teeth, hammers, glows;
    private int[] due;
    private boolean[][] safe;
    private int beats;

    @Override
    protected void build() {
        beats = count("beats");
        due = new int[beats];
        safe = new boolean[beats][5];
        float hurry = stage.option("quicken");
        int at = stage.warn();
        for (int i = 0; i < beats; i++) {
            due[i] = at;
            at += Math.max(18, ticks(lerp(30, lerp(30, 20, hurry), i / (float) Math.max(1, beats - 1))));
        }
        int lane = -1;
        for (int i = 0; i < beats; i++) {
            int next = lane;
            while (next == lane || next < 0 || next > 4 || lane >= 0 && Math.abs(next - lane) > 2) {
                next = stage.random.nextInt(5);
            }
            lane = next;
            safe[i][lane] = true;
            if (count("safe-lanes") > 1) {
                int other = (lane + 1 + stage.random.nextInt(4)) % 5;
                safe[i][other] = true;
            }
        }

        box = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(box, "stripped_oak_wood", side * (HALF + 0.5f), 0.5f, 0, 0.5f, 1.0f, HALF * 2 + 1.6f);
            box(box, "gold_block", side * (HALF + 0.5f), 4.6f, HALF, 0.6f, 0.6f, 0.6f);
            box(box, "stripped_oak_wood", side * (HALF + 0.5f), 2.3f, HALF + 0.3f, 0.45f, 4.6f, 0.45f);
        }
        box(box, "stripped_oak_wood", 0, 0.5f, HALF + 0.8f, HALF * 2 + 1.6f, 1.0f, 0.5f);
        drum = bone();
        for (int i = 0; i < 8; i++) {
            float a = i * TAU / 8;
            drum.add(part("raw_gold_block", 0, sin(a) * 0.8f, cos(a) * 0.8f, HALF * 2 + 0.4f, 0.66f, 0.12f)
                    .rotX(-a));
        }
        for (int i = 0; i < 22; i++) {
            float a = i * 2.4f;
            box(drum, "iron_block", -4.6f + i * 0.44f, sin(a) * 1.0f, cos(a) * 1.0f, 0.14f, 0.14f, 0.14f);
        }
        teeth = bones(5);
        hammers = bones(5);
        glows = bones(5);
        for (int i = 0; i < 5; i++) {
            box(teeth[i], "iron_block", 0, 0.03f, 0, 1.75f, 0.06f, HALF * 2);
            box(teeth[i], "gray_concrete", 0, 0.05f, HALF - 0.4f, 1.75f, 0.1f, 0.8f);
            box(hammers[i], "gold_block", 0, 0, 0, 1.6f, 0.5f, HALF * 2 - 0.4f);
            for (int k = -2; k <= 2; k++) box(hammers[i], "iron_block", 0, -0.5f, k * 2, 0.4f, 0.5f, 0.4f);
            box(glows[i], "verdant_froglight", 0, 0.1f, -HALF - 0.45f, 1.4f, 0.2f, 0.5f);
        }
        hold(Fence.box(0, 0, HALF, HALF));
    }

    private static float laneX(int lane) {
        return (lane - 2) * 2;
    }

    @Override
    public int duration() {
        return due[beats - 1] + 20;
    }

    private int next(int t) {
        for (int i = 0; i < beats; i++) {
            if (t < due[i] + 3) return i;
        }
        return beats;
    }

    private static Hit.Rect tooth(int lane) {
        return new Hit.Rect(laneX(lane), 0, 1.0f, HALF + 0.5f, 0, -1, 3);
    }

    @Override
    protected void step(int t, Frame f) {
        if (t == 1) {
            // The first pin comes down on whatever tooth you are standing on
            int here = Math.max(0, Math.min(4, Math.round(stage.target.pos.x / 2) + 2));
            if (safe[0][here]) {
                safe[0][here] = false;
                safe[0][(here + 2) % 5] = true;
            }
        }
        for (int i = 0; i < beats; i++) {
            if (t != due[i]) continue;
            for (int lane = 0; lane < 5; lane++) {
                if (safe[i][lane]) {
                    float[] notes = {0.7f, 0.84f, 1.05f, 1.26f, 1.58f};
                    f.sound("block.note_block.chime", laneX(lane), 1, 0, 4, notes[lane]);
                } else {
                    f.particle("CRIT", laneX(lane), 0.4f, 0, 12, 0.8f);
                    f.particle("CRIT", laneX(lane), 0.4f, -3, 6, 0.6f);
                    f.particle("CRIT", laneX(lane), 0.4f, 3, 6, 0.6f);
                }
            }
            f.sound("block.anvil.land", 0, 1, 0, 2, 1.7f);
        }
        float rise = smooth(t / 16f) * (1 - smooth((t - due[beats - 1] - 8) / 12f));
        int n = next(t);
        int into = n >= beats ? 0 : t - (n == 0 ? 0 : due[n - 1] + 3);
        put(f, box, 0, -5 * (1 - rise), 0);
        put(f, drum, 0, 4.4f - 9 * (1 - rise), HALF + 0.3f).rotX(t * 0.12f);
        for (int lane = 0; lane < 5; lane++) {
            float x = laneX(lane);
            boolean struck = n < beats && !safe[n][lane] && t >= due[n];
            boolean marked = n < beats && !safe[n][lane];
            put(f, teeth[lane], x, -0.6f * (1 - rise) + (struck ? -0.02f : 0), 0);
            float wait = n >= beats ? 1 : clamp01((due[n] - t) / 6f);
            float y = marked ? 0.6f + wait * 3.2f : 3.8f;
            Frame.State hammer = put(f, hammers[lane], x, y, 0).scale(rise);
            if (rise < 0.9f || !marked || into < 3) hammer.hide();
            Frame.State glow = put(f, glows[lane], x, -0.6f * (1 - rise), 0);
            if (n >= beats || !safe[n][lane]) glow.hide();
            if (marked && t >= stage.warn() - 24 && t < due[n]) outline(t, f, tooth(lane), 0xFF5030);
        }
        if (n < beats && t == due[n] - 8) f.sound("block.note_block.hat", 0, 2, 0, 4, 1.5f);
        if (t % 5 == 0 && t < due[beats - 1]) f.sound("block.dispenser.fail", 0, 4, HALF, 1, 1.8f);
        if (t == 4) f.notice("Dance to the tooth with no pin", 0xFFE080);
    }

    @Override
    protected List<Hit> live(int t) {
        int n = next(t);
        if (n >= beats || t < due[n]) return List.of();
        List<Hit> out = new java.util.ArrayList<>();
        for (int lane = 0; lane < 5; lane++) if (!safe[n][lane]) out.add(tooth(lane));
        return out;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int n = next(t);
        if (t < 2 || n >= beats) return Coach.NONE;
        float best = 99;
        for (int lane = 0; lane < 5; lane++) {
            if (safe[n][lane] && Math.abs(laneX(lane) - me.pos.x) < Math.abs(best - me.pos.x)) best = laneX(lane);
        }
        return runTo(me, best, me.pos.z, "To the silent tooth");
    }

    @Override
    public int immunityTicks() {
        return 10;
    }
}
