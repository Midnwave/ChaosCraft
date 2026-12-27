package com.blockforge.chaoscraft.modes.devilsdream.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The baby mobile from over your cradle, grown enormous. Its two wheels of toys turn against each
 * other and let out string as they please: jump the ones that drag, duck the ones at your face.
 */
final class CradleMobile extends NightScript {
    private static final float CZ = 3;
    private static final float[] RADII = {3, 6.6f};
    private static final int LOW = 0, HIGH = 1, UP = 2;

    private Bone hub, bell;
    private Bone[] arms, toys, strings, dropped;
    private int perRing, length, phase, snaps;
    private int[][] heights;
    private float[] spin, angle;
    private float[][] snapAt;
    private int[] snapTick;
    private float wide;

    @Override
    protected void build() {
        perRing = Math.round(stage.option("toys"));
        snaps = Math.round(stage.option("snaps"));
        length = ticks(stage.option("active-ticks"));
        phase = Math.max(56, ticks(76));
        wide = Math.max(0.85f, Math.min(1.3f, stage.size()));
        spin = new float[]{Math.min(0.1f, 0.075f * stage.speed()), -Math.min(0.06f, 0.042f * stage.speed())};
        angle = new float[]{roll(0, TAU), roll(0, TAU)};
        int phases = length / phase + 3;
        heights = new int[perRing * 2][phases];
        for (int i = 0; i < perRing * 2; i++) {
            for (int p = 0; p < phases; p++) {
                // The inner wheel never rests, so the middle of the floor is no place to stand
                heights[i][p] = i < perRing ? (i + p) % 2 : stage.random.nextInt(3);
            }
        }
        snapAt = new float[snaps][];
        snapTick = new int[snaps];
        for (int i = 0; i < snaps; i++) {
            float[] at = polar(roll(0, TAU), roll(1, 7));
            snapAt[i] = new float[]{at[0], CZ + at[1]};
            snapTick[i] = stage.warn() + lead() + (int) ((i + 0.6f) * (length - lead() - 20) / snaps);
        }

        hub = bone();
        disc(hub, "stripped_oak_wood", 1.0f, 0.5f, 0, 4);
        disc(hub, "gold_block", 0.6f, 0.3f, 0.5f, 4);
        box(hub, "iron_chain[axis=y]", 0, 5, 0, 0.6f, 9, 0.6f);
        arms = bones(perRing * 2);
        for (Bone arm : arms) box(arm, "stripped_oak_wood", 0, 0, 0, 0.3f, 0.3f, 1);
        strings = bones(perRing * 2);
        for (Bone string : strings) box(string, "white_wool", 0, 0, 0, 0.08f, 0.08f, 1);
        toys = bones(perRing * 2);
        for (int i = 0; i < toys.length; i++) toy(toys[i], i % 4);
        bell = bone();
        box(bell, "gold_block", 0, 0.75f, 0, 1.6f * wide, 1.2f, 1.6f * wide);
        box(bell, "gold_block", 0, 1.55f, 0, 1.0f * wide, 0.5f, 1.0f * wide);
        box(bell, "raw_gold_block", 0, 0.15f, 0, 1.9f * wide, 0.25f, 1.9f * wide);
        box(bell, "iron_chain[axis=y]", 0, 2.4f, 0, 0.3f, 1.2f, 0.3f);
        dropped = bones(snaps);
        for (Bone block : dropped) {
            box(block, "oak_planks", 0, 0.9f, 0, 1.8f * wide, 1.8f * wide, 1.8f * wide);
            box(block, "red_concrete", 0, 0.9f, -0.93f * wide, 1.3f * wide, 1.3f * wide, 0.05f);
            box(block, "white_concrete", 0, 0.9f, -0.97f * wide, 0.25f, 0.9f * wide, 0.04f);
            box(block, "white_concrete", 0, 1.25f, -0.98f * wide, 0.8f * wide, 0.22f, 0.04f);
        }
        // Just past the outer toys, so there is no lazy strip to wait in
        hold(Fence.circle(0, CZ, 7.2f));
    }

    private static void toy(Bone bone, int kind) {
        if (kind == 0) {
            // A crescent moon
            for (int i = -4; i <= 4; i++) {
                double a = i * 0.36;
                float thick = 0.45f - Math.abs(i) * 0.07f;
                box(bone, "yellow_concrete", -cos(a) * 0.75f + 0.45f, sin(a) * 0.75f, 0, thick, 0.42f, 0.4f);
            }
        } else if (kind == 1) {
            // A star
            wheel(bone, "gold_block", 0, 0, 0, 0.55f, 0.35f);
            for (int i = 0; i < 5; i++) {
                double a = TAU * i / 5;
                beam(bone, "raw_gold_block", 0, 0, 0, sin(a), cos(a), 0, 0.26f);
            }
        } else if (kind == 2) {
            // A woolly lamb
            box(bone, "white_wool", 0, 0, 0, 1.3f, 0.8f, 0.8f);
            box(bone, "black_wool", 0.8f, 0.3f, 0, 0.5f, 0.5f, 0.5f);
            box(bone, "white_wool", 0.8f, 0.62f, 0, 0.55f, 0.2f, 0.55f);
            for (int i = 0; i < 4; i++) {
                box(bone, "black_wool", i < 2 ? -0.4f : 0.4f, -0.55f, i % 2 == 0 ? -0.25f : 0.25f, 0.16f, 0.4f, 0.16f);
            }
        } else {
            // A rattle
            orb(bone, "light_blue_concrete", 0, 0.2f, 0, 0.5f);
            box(bone, "white_concrete", 0, 0.2f, 0, 1.05f, 0.16f, 1.05f);
            box(bone, "oak_planks", 0, -0.55f, 0, 0.22f, 0.8f, 0.22f);
        }
    }

    @Override
    public int duration() {
        return stage.warn() + length + 24;
    }

    private int height(int toy, int t) {
        int p = Math.max(0, (t - stage.warn()) / phase);
        return heights[toy][Math.min(p, heights[toy].length - 1)];
    }

    private float[] where(int toy, int t) {
        int ring = toy < perRing ? 0 : 1;
        double a = angle[ring] + spin[ring] * t + TAU * (toy % perRing) / perRing;
        float[] at = polar(a, RADII[ring]);
        return new float[]{at[0], CZ + at[1]};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(perRing * 2 + 2);
        if (t < stage.warn() + length) {
            for (int i = 0; i < perRing * 2; i++) {
                float[] at = where(i, t);
                int height = height(i, t);
                if (height == LOW) hits.add(new Hit.Circle(at[0], at[1], 0.6f * wide, 0, 0.7f));
                else if (height == HIGH) hits.add(new Hit.Circle(at[0], at[1], 0.85f * wide, 1.55f, 2.7f));
            }
            // The bell in the middle drops now and then
            int since = t - stage.warn() - phase / 2;
            if (since >= 0 && since % phase < 5) hits.add(new Hit.Circle(0, CZ, 1.5f * wide, 0, 3));
        }
        for (int i = 0; i < snaps; i++) {
            if (t >= snapTick[i] && t < snapTick[i] + 4) {
                hits.add(new Hit.Circle(snapAt[i][0], snapAt[i][1], 1.3f * wide, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 26f);
        float top = 9 + 8 * (1 - rise);
        boolean over = t >= stage.warn() + length;
        if (over) top += 10 * smooth((t - stage.warn() - length) / 20f);
        put(f, hub, 0, top, CZ).rotY(t * 0.03);
        for (int i = 0; i < perRing * 2; i++) {
            float[] at = where(i, t);
            int now = height(i, t), before = height(i, t - 12);
            float[] levels = {0.55f, 2.2f, 5.5f};
            float y = lerp(levels[before], levels[now], smooth((t - stage.warn()) % phase / 12f)) + 8 * (1 - rise);
            if (t < stage.warn()) y = 5.5f + 8 * (1 - rise);
            if (over) y = top - 3.5f;
            put(f, toys[i], at[0], y, at[1]).rotY(t * 0.06 + i);
            stretch(f, arms[i], 0, top + (i < perRing ? 0.2f : 0), CZ, at[0], top - 0.3f, at[1]);
            stretch(f, strings[i], at[0], top - 0.3f, at[1], at[0], y + 0.7f, at[1]);
            if (!over && t >= stage.warn() && t % 4 == i % 4) {
                if (now == LOW) f.dust(0x60C0FF, at[0], 0.15f, at[1], 3, 0.35f, 1.1f);
                else if (now == HIGH) f.dust(0xFF70C0, at[0], 2.2f, at[1], 3, 0.35f, 1.1f);
            }
        }
        int since = t - stage.warn() - phase / 2;
        int beat = since < 0 ? phase - (-since) : since % phase;
        float bellY = 6 + 8 * (1 - rise);
        if (!over && since >= -20) {
            if (beat >= phase - 5) bellY = 6 * (phase - beat) / 5f;
            else if (beat < 10) bellY = beat < 6 ? 0 : (beat - 5) * 1.2f;
            if (beat == phase - 18) f.sound("block.bell.resonate", 0, 5, CZ, 3, 1.3f);
            if (beat == 0 && since >= 0) {
                f.sound("block.bell.use", 0, 1, CZ, 4, 0.7f);
                f.particle("NOTE", 0, 1.5f, CZ, 20, 1.4f);
            }
        }
        put(f, bell, 0, bellY, CZ);
        for (int i = 0; i < snaps; i++) {
            int until = snapTick[i] - t;
            if (until > lead() || until < -30) {
                hide(f, dropped[i]);
                continue;
            }
            float y = until > 8 ? 8 : Math.max(0, until);
            put(f, dropped[i], snapAt[i][0], y, snapAt[i][1]).rotY(i).rotZ(until > 8 ? sin(t) * 0.12f : 0);
            if (until == lead()) f.sound("block.tripwire.detach", snapAt[i][0], 8, snapAt[i][1], 3, 0.5f);
            if (until == 0) {
                f.sound("block.wood.break", snapAt[i][0], 0.5f, snapAt[i][1], 4, 0.6f);
                f.particle("EXPLOSION", snapAt[i][0], 0.6f, snapAt[i][1], 4, 0.7f);
            }
        }
        if (!over && t % 8 == 0) {
            float[] tune = {1.0f, 1.19f, 1.5f, 1.34f, 1.19f, 1.0f, 0.89f, 1.0f};
            f.sound("block.note_block.chime", 0, top, CZ, 2, tune[(t / 8) % tune.length]);
        }
        if (t == 4) f.notice("Jump the low toys, sneak under the high ones", 0x90D0FF);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
