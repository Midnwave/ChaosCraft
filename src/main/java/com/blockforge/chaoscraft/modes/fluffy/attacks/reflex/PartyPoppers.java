package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;

/**
 * Party poppers pop up and take aim. The blast is a great wide cone, but there is nothing at its root:
 * run right up to the popper, or get out past the edge of the cone before it goes.
 */
final class PartyPoppers extends Reflex {
    private static final float ROOT = 2.2f;

    private Bone narrow, wide;
    private int pops, aimTicks, late, slot;
    private float half;
    private boolean[] big;
    private float[][] stands;

    @Override
    protected float yard() {
        return sized(8);
    }

    @Override
    protected void make() {
        pops = Math.round(stage.option("pops"));
        late = Math.max(18, beat(20));
        aimTicks = Math.max(late + 6, beat(stage.option("aim-ticks")));
        half = (float) Math.toRadians(stage.option("width"));
        slot = aimTicks + 16;
        end = stage.warn() + pops * slot + 6;
        big = new boolean[pops];
        stands = new float[pops][];
        for (int k = 0; k < pops; k++) big[k] = k > 0 && stage.random.nextFloat() < 0.45f;
        narrow = popper("yellow_concrete", "light_blue_concrete");
        wide = popper("purple_concrete", "pink_concrete");
    }

    /** A cone lying along +z with its mouth forward. */
    private Bone popper(String first, String second) {
        Bone popper = bone();
        for (int i = 0; i < 6; i++) {
            float thick = 0.45f + i * 0.28f;
            FluffyShapes.add(popper, i % 2 == 0 ? first : second, 0, 0, -1.4f + i * 0.45f, thick, thick, 0.46f);
        }
        FluffyShapes.add(popper, "gold_block", 0, 0, 1.3f, 2.1f, 2.1f, 0.16f);
        FluffyShapes.add(popper, "black_concrete", 0, 0, 1.4f, 1.4f, 1.4f, 0.06f);
        FluffyShapes.add(popper, "white_wool", 0, 0, -1.95f, 0.1f, 0.1f, 0.75f);
        FluffyShapes.add(popper, "red_concrete", 0, 0, -2.45f, 0.35f, 0.35f, 0.35f);
        return popper;
    }

    private int bang(int k) {
        return stage.warn() + k * slot + aimTicks;
    }

    private void stand(int k) {
        float[] you = aim(stage.actors.get(k % stage.actors.size()), 0.3f);
        float a = Math.hypot(you[0], you[1]) > 2 ? heading(-you[0], -you[1]) + stage.random.nextFloat() * 1.4f - 0.7f
                : stage.random.nextFloat() * (float) Math.PI * 2;
        float[] at = inside(you[0] + sin(a) * 5, you[1] + cos(a) * 5, 0.2f);
        stands[k] = new float[]{at[0], at[1], heading(you[0] - at[0], you[1] - at[1])};
    }

    @Override
    protected void play(int t, Frame f) {
        if (t == 4) f.notice("Poppers! Get right up close, or right out of the way", 0xFFE66D);
        Frame.State small = f.bone(narrow).hide(), large = f.bone(wide).hide();
        if (t < stage.warn()) return;
        int k = Math.min(pops - 1, (t - stage.warn()) / slot);
        int d = t - stage.warn() - k * slot;
        if (stands[k] == null) stand(k);
        float[] s = stands[k];
        float spread = big[k] ? (float) Math.PI / 3 : half;
        int lock = aimTicks - late;
        if (d < lock) {
            float[] you = aim(stage.actors.get(k % stage.actors.size()), 0.3f);
            float want = heading(you[0] - s[0], you[1] - s[1]);
            s[2] += wrap(want - s[2]) * 0.4f;
        }
        Hit cone = new Hit.Sector(s[0], s[1], ROOT, 30, s[2] - spread, s[2] + spread, 0, 3);
        if (d == lock) {
            plan(bang(k), bang(k) + 3, cone);
            f.sound("block.tripwire.click_on", s[0], 1, s[1], 4f, 0.7f);
        }
        int since = d - aimTicks;
        float up = since < 8 ? smooth(d / 6f) : 1 - smooth((since - 8) / 7f);
        float kick = since >= 0 && since < 6 ? (6 - since) * 0.12f : 0;
        float shake = d >= lock && since < 0 ? sin(t * 2.5) * 0.08f : 0;
        float[] body = turned(s[0], s[1], s[2], shake, -kick);
        Frame.State popper = big[k] ? large : small;
        popper.visible = up > 0.02f;
        popper.at(body[0], lerp(-2, 1.3f, up), body[1]).rotY(s[2]).scale(size);

        int colour = big[k] ? 0xC040FF : 0xFFC400;
        if (d == 0) {
            f.sound("block.note_block.flute", s[0], 2, s[1], 4f, big[k] ? 0.7f : 1.5f);
            f.notice(big[k] ? "BIG popper!" : "Popper!", colour);
        }
        if (since < 0) {
            if (t % 3 == 0) {
                ring(f, 0x50FF70, s[0], 0.2f, s[1], ROOT - 0.35f, 16);
                for (int side = -1; side <= 1; side += 2) {
                    float a = s[2] + side * spread;
                    for (float r = ROOT; r < 9; r += 0.8f) {
                        float x = s[0] + sin(a) * r, z = s[1] + cos(a) * r;
                        if (Math.hypot(x, z) <= yard()) f.dust(colour, x, 0.2f, z, 1, 0, d >= lock ? 2.0f : 1.1f);
                    }
                }
            }
            if (d >= lock && d % 4 == 0) f.sound("block.note_block.hat", s[0], 1, s[1], 4f, 1.8f);
        }
        if (since == 0) {
            f.sound("entity.firework_rocket.large_blast", s[0], 1, s[1], 4f, 1.2f);
            f.sound("entity.firework_rocket.twinkle", s[0], 1, s[1], 3f, 1.4f);
            f.particle("EXPLOSION", s[0] + sin(s[2]) * 2, 1.3f, s[1] + cos(s[2]) * 2, 3, 0.5f);
            for (int i = -2; i <= 2; i++) {
                float a = s[2] + spread * i / 2.3f;
                for (float r = ROOT + 0.8f; r < 10; r += 2.2f) {
                    FluffyShapes.confetti(f, s[0] + sin(a) * r, 0.9f, s[1] + cos(a) * r, 0.7f, 2);
                }
            }
        }
    }
}
