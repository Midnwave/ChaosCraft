package com.blockforge.chaoscraft.modes.fluffy.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyYard;

/**
 * A koala throws you a biscuit, and it comes back. Its loop is aimed through where you stand. When the
 * koala hiccups as it throws, two go at once, looping opposite ways.
 */
final class BiscuitBoomerang extends FluffyYard {
    private static final int COOKIES = 6;

    private Bone koala;
    private final Bone[] cookies = new Bone[COOKIES];
    private final float[][] loops = new float[COOKIES][];
    private int throwsLeft, every, thrown, sent, threwAt = -100;

    @Override
    protected float yard() {
        return 11;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("throws")) * gap() + flight() + 30;
    }

    private int gap() {
        return Math.max(30, beat(stage.option("every")));
    }

    private int flight() {
        return Math.max(40, beat(stage.option("flight-ticks")));
    }

    @Override
    protected void make() {
        throwsLeft = Math.round(stage.option("throws"));
        every = gap();
        koala = bone();
        FluffyShapes.ball(koala, "light_gray_wool", 0, 1.4f, 0, 1.25f);
        FluffyShapes.ball(koala, "white_wool", 0, 1.3f, 0.65f, 0.8f);
        FluffyShapes.ball(koala, "light_gray_wool", 0, 3.3f, 0.1f, 1.05f);
        for (int s = -1; s <= 1; s += 2) {
            FluffyShapes.ball(koala, "light_gray_wool", s * 1.1f, 4.1f, 0, 0.55f);
            FluffyShapes.ball(koala, "white_wool", s * 1.1f, 4.1f, 0.3f, 0.3f);
            FluffyShapes.add(koala, "black_concrete", s * 0.4f, 3.55f, 1.14f, 0.2f, 0.24f, 0.1f);
        }
        FluffyShapes.add(koala, "black_concrete", 0, 3.15f, 1.18f, 0.45f, 0.65f, 0.3f);
        for (int i = 0; i < COOKIES; i++) {
            Bone b = cookies[i] = bone();
            float r = 1.05f * size;
            FluffyShapes.disc(b, "stripped_oak_wood", 0, 0, 0, r, 0.45f);
            for (int n = 0; n < 5; n++) {
                double a = Math.PI * 2 * n / 5;
                FluffyShapes.add(b, "brown_concrete", sin(a) * r * 0.55f, 0.27f, cos(a) * r * 0.55f, 0.32f, 0.12f, 0.32f);
            }
        }
    }

    /** The loop: out on one side, through the aim at the far end, home on the other. */
    private float[] place(float[] loop, float s) {
        float ux = loop[0] - 0, uz = loop[1] - 10.5f;
        float far = (float) Math.hypot(ux, uz);
        ux /= far;
        uz /= far;
        float out = far * sin(Math.PI * s);
        float side = loop[2] * sin(Math.PI * 2 * s) * loop[3];
        return new float[]{ux * out - uz * side, 10.5f + uz * out + ux * side};
    }

    private void throwOne(int t, float[] aim, float way, int length) {
        float[] loop = {aim[0], aim[1], way, 3.2f, t, length};
        loops[sent++ % COOKIES] = loop;
        float r = 1.05f * size;
        plan(t + 8, t + length - 4, tick -> {
            float[] at = place(loop, (tick - loop[4]) / loop[5]);
            return new Hit.Circle(at[0], at[1], r, 0, 2.2f);
        });
    }

    @Override
    protected void play(int t, Frame f) {
        if (thrown < throwsLeft && t >= stage.warn() - 16 && (t - stage.warn() + 16) % every == 0) {
            thrown++;
            threwAt = t;
            Actor who = stage.actors.get(thrown % stage.actors.size());
            float[] aim = aim(who, 0.4f);
            float way = thrown % 2 == 0 ? 1 : -1;
            f.sound("entity.panda.sneeze", 0, 3, 10.5f, 2f, 1.6f);
            throwOne(t, aim, way, flight());
            if (thrown % 3 == 0) {
                Hics.hic(f, 0, 5, 10.5f);
                f.notice("hic! A double!", 0xFF9AD5);
                // The second half of a double goes for whoever is fullest
                throwOne(t, aim(Hics.fullest(stage), 0.4f), -way, flight() + beat(12));
            }
        }
        float rise = smooth(t / 18f);
        float lean = t - threwAt < 10 ? Hics.hop(t - threwAt, 10) * 0.5f : 0;
        f.bone(koala).at(0, -5 * (1 - rise), 12.2f).rotY(Math.PI).rotX(lean);
        for (int i = 0; i < COOKIES; i++) {
            float[] loop = loops[i];
            Frame.State cookie = f.bone(cookies[i]);
            if (loop == null || t > loop[4] + loop[5]) {
                cookie.hide();
                continue;
            }
            float[] at = place(loop, (t - loop[4]) / loop[5]);
            cookie.at(at[0], 1.1f, at[1]).rotY(t * 0.55);
            if (t % 3 == 0) f.particle("CRIT", at[0], 1.1f, at[1], 2, 0.5f);
            if (t % 8 == 0) f.sound("entity.bee.loop", at[0], 1, at[1], 1f, 1.7f);
            // Its path a little way ahead, on the floor
            if (t % 4 == 0) {
                for (int k = 3; k <= 21; k += 3) {
                    float s = (t + k - loop[4]) / loop[5];
                    if (s > 1) break;
                    float[] on = place(loop, s);
                    f.dust(0xD08040, on[0], 0.12f, on[1], 2, 0.1f, 1.3f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        return rehearse(t, me);
    }
}
