package com.blockforge.chaoscraft.modes.bluemoon.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * Two great masks slide round you. When the pale one opens its eyes, meet them. When the red one opens
 * its own, look anywhere else. They change places between stares, faster each time.
 */
final class TwoFaces extends Snap {
    private static final float AWAY = 6.5f;
    private static final int SLIDE = 12;
    /** The eyes are open a moment before they bite. */
    private static final int GRACE = 5;

    private static final class Round {
        int at, opens, shuts;
        boolean red;
        float pale, grim;
    }

    private Round[] rounds;
    private final Bone[] masks = new Bone[2], closed = new Bone[2], open = new Bone[2];

    @Override
    protected void build() {
        int count = Math.round(stage.option("rounds"));
        int stare = beat(stage.option("open-ticks"), 12);
        int gap = beat(stage.option("gap-ticks"), 14);
        rounds = new Round[count];
        int t = stage.warn();
        // The first to open is the pale one, behind you
        float back = heading(-stage.target.facing.x, -stage.target.facing.z);
        float pale = back, grim = back + PI;
        for (int i = 0; i < count; i++) {
            Round round = new Round();
            round.red = i > 0 && (i == 1 || stage.random.nextBoolean());
            if (i > 0) {
                pale += (stage.random.nextBoolean() ? 1 : -1) * (1.3f + stage.random.nextFloat() * 1.2f);
                grim = pale + (stage.random.nextBoolean() ? 1 : -1) * (2.0f + stage.random.nextFloat() * 1.1f);
                // The red one opens where you were just looking
                if (round.red) {
                    float shift = (rounds[i - 1].red ? rounds[i - 1].grim + PI : rounds[i - 1].pale) - grim;
                    grim += shift;
                    pale += shift;
                }
            }
            round.pale = pale;
            round.grim = grim;
            round.at = t;
            round.opens = t + SLIDE;
            round.shuts = round.opens + GRACE + stare;
            t = round.shuts + gap - Math.min(gap - 12, i);
            rounds[i] = round;
            float a = round.red ? grim : pale;
            float x = sin(a) * AWAY, z = cos(a) * AWAY;
            blow(round.opens - SLIDE, round.opens + GRACE, stare, round.red ? new Hit.Stare(x, z, 0, 0, 5) : new Hit.Unseen(x, z, 0, 0, 5));
        }
        for (int k = 0; k < 2; k++) {
            boolean cruel = k == 1;
            String skin = cruel ? "polished_blackstone" : "calcite";
            String rim = cruel ? "crying_obsidian" : "quartz_block";
            Bone mask = bone();
            float s = stage.size();
            mask.add(box(skin, 0, 0, 0, 2.3f * s, 2.3f * s, 0.34f));
            mask.add(box(skin, 0, 1.3f * s, 0, 1.6f * s, 0.45f * s, 0.34f));
            mask.add(box(skin, 0, -1.3f * s, 0, 1.4f * s, 0.45f * s, 0.34f));
            mask.add(box(skin, 0, -1.65f * s, 0, 0.7f * s, 0.35f * s, 0.34f));
            for (int i = -3; i <= 3; i++) {
                mask.add(box(rim, i * 0.36f * s, (1.85f - i * i * 0.07f) * s, 0, 0.14f, (cruel ? 0.8f : 0.45f) * s, 0.14f).rotZ(-i * 0.22));
            }
            mask.add(box(rim, 0, -0.1f * s, 0.22f, 0.24f * s, 0.7f * s, 0.2f));
            for (int i = -2; i <= 2; i++) {
                float curve = (cruel ? 1 : -1) * i * i * 0.07f;
                mask.add(box(cruel ? "redstone_block" : "blue_ice", i * 0.3f * s, (-0.85f + curve) * s, 0.2f, 0.3f * s, 0.14f * s, 0.1f));
            }
            masks[k] = mask;
            closed[k] = bone();
            open[k] = bone();
            for (int side = -1; side <= 1; side += 2) {
                closed[k].add(box(cruel ? "black_concrete" : "light_gray_concrete", side * 0.55f * s, 0.4f * s, 0.2f, 0.6f * s, 0.09f * s, 0.08f));
                open[k].add(box(cruel ? "red_concrete" : "sea_lantern", side * 0.55f * s, 0.4f * s, 0.22f, 0.62f * s, 0.46f * s, 0.1f));
                open[k].add(box("black_concrete", side * 0.55f * s, 0.4f * s, 0.29f, 0.16f * s, (cruel ? 0.44f : 0.2f) * s, 0.06f));
                open[k].add(box(cruel ? "red_stained_glass" : "light_blue_stained_glass", side * 0.6f * s, -0.15f * s, 0.24f, 0.12f * s, 0.55f * s, 0.08f));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 3.5f);
    }

    @Override
    public int duration() {
        return rounds[rounds.length - 1].shuts + 20;
    }

    @Override
    protected void play(int t, Frame f) {
        int i = 0;
        while (i + 1 < rounds.length && t >= rounds[i + 1].at) i++;
        Round now = rounds[i];
        float up = smooth(t / 16f);
        for (int k = 0; k < 2; k++) {
            float want = k == 0 ? now.pale : now.grim;
            float from = i == 0 ? want : k == 0 ? rounds[i - 1].pale : rounds[i - 1].grim;
            float a = from + wrap(want - from) * smooth((t - now.at) / (float) (SLIDE - 3));
            boolean staring = t >= now.opens && t < now.shuts && now.red == (k == 1);
            boolean stirring = t >= now.at + 4 && t < now.opens && now.red == (k == 1);
            float out = AWAY + 0.3f;
            float x = sin(a) * out, z = cos(a) * out;
            float y = 2.6f - 5 * (1 - up) + sin(t * 0.08 + k * 2) * 0.12f;
            float yaw = a + PI;
            float swell = staring ? 1.15f : 1;
            float shake = stirring ? sin(t * 2.6) * 0.08f : 0;
            on(f, masks[k]).at(x, y, z).rotY(yaw).rotZ(shake).scale(swell);
            on(f, staring ? open[k] : closed[k]).at(x, y, z).rotY(yaw).rotZ(shake).scale(swell);
            if (staring && t % 3 == 0) {
                dustLine(f, k == 1 ? BLOOD : FROST, sin(a) * 6, 2.6f, cos(a) * 6, sin(a) * 2.4f, 1.6f, cos(a) * 2.4f, 10);
            }
            if (stirring && t == now.at + 4) {
                f.sound(k == 1 ? "entity.elder_guardian.curse" : "block.amethyst_block.resonate", sin(a) * 3, 2, cos(a) * 3, k == 1 ? 1 : 3, k == 1 ? 1.6f : 1.5f);
            }
            if (staring && t == now.opens) {
                f.sound("block.bell.use", sin(a) * 4, 2, cos(a) * 4, 3, k == 1 ? 0.5f : 1.6f);
                f.notice(k == 1 ? "Look away from the red one!" : "Meet the pale one!", k == 1 ? BLOOD : SILVER);
            }
        }
    }
}
