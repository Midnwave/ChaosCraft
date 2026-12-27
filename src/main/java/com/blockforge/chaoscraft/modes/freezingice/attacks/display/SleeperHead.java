package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The head of a giant who froze asleep. He breathes in and drags you toward his teeth, snores a ring
 * across the floor, and breathes out in long killing blasts.
 */
public class SleeperHead extends ZoneScript {
    private static final float HZ = 10.4f, MOUTH = 8.6f, BITE = 7.6f;
    private static final int LEAD = 36;

    private int breaths, inhale;
    private float size;
    private float[][] blows;
    private Bone face, jaw, lids, rim;

    @Override
    protected void build() {
        breaths = Math.round(stage.option("breaths"));
        inhale = Math.max(36, Math.round(46 / stage.speed()));
        size = clamp(stage.size(), 0.85f, 1.2f);
        blows = new float[breaths * 2][];

        face = bone();
        box(face, "snow_block", 0, 5.4f, 0.8f, 6.4f * size, 1.2f, 2.6f);
        box(face, "packed_ice", 0, 3.9f, 1.0f, 5.8f * size, 2.0f, 2.4f);
        box(face, "snow_block", 0, 6.4f, 1.2f, 4.8f * size, 0.9f, 2.0f);
        box(face, "powder_snow", 0, 7.0f, 1.2f, 3.0f * size, 0.5f, 1.6f).rotY(0.3);
        box(face, "blue_ice", 0, 4.1f, -0.55f, 1.0f, 1.9f, 0.9f).rotX(-0.25);
        box(face, "packed_ice", 0, 3.3f, -0.75f, 1.6f, 0.7f, 0.8f);
        box(face, "black_concrete", -0.4f, 3.0f, -1.0f, 0.34f, 0.12f, 0.3f);
        box(face, "black_concrete", 0.4f, 3.0f, -1.0f, 0.34f, 0.12f, 0.3f);
        for (int side = -1; side <= 1; side += 2) {
            box(face, "packed_ice", side * 2.2f * size, 3.3f, -0.1f, 1.5f, 1.3f, 1.3f).rotY(side * 0.35);
            box(face, "light_gray_concrete", side * 1.55f * size, 5.05f, -0.55f, 1.8f, 0.45f, 0.5f).rotZ(side * -0.14);
            box(face, "snow_block", side * 3.5f * size, 4.0f, 1.2f, 0.9f, 1.8f, 1.4f);
            for (int i = 0; i < 4; i++) {
                icicle(face, side * (1.3f + i * 0.55f) * size, 2.8f - i * 0.1f, -0.45f, 1.6f + (i % 2) * 0.8f, 0.45f);
            }
            beam(face, "snow_block", side * 0.3f, 2.75f, -0.9f, side * 2.6f * size, 2.1f, -0.5f, 0.5f);
        }
        // Upper teeth
        for (int i = -3; i <= 3; i++) icicle(face, i * 0.55f * size, 2.55f, -0.75f + Math.abs(i) * 0.08f, 0.9f, 0.34f);

        jaw = bone();
        box(jaw, "packed_ice", 0, -0.35f, -0.1f, 4.4f * size, 0.7f, 2.0f);
        box(jaw, "snow_block", 0, -0.9f, 0.3f, 3.4f * size, 0.6f, 1.6f);
        for (int i = -3; i <= 3; i++) spike(jaw, i * 0.55f * size, 0, -0.9f + Math.abs(i) * 0.08f, 0.8f, 0.32f);
        for (int i = -3; i <= 3; i++) icicle(jaw, i * 0.6f * size, -1.1f, -0.4f, 1.0f + Math.floorMod(i, 3) * 0.3f, 0.36f);

        lids = bone();
        for (int side = -1; side <= 1; side += 2) {
            box(lids, "gray_concrete", side * 1.5f * size, 4.6f, -0.42f, 1.3f, 0.22f, 0.12f);
            for (int i = -2; i <= 2; i++) {
                box(lids, "black_concrete", side * 1.5f * size + i * 0.28f, 4.42f, -0.45f, 0.07f, 0.24f, 0.07f);
            }
        }
        rim = bone();
        IceShapes.rim(rim, 9.9f);
    }

    // Moments within one breath
    private int aimFirst() {
        return inhale + 6;
    }

    private int first() {
        return aimFirst() + LEAD;
    }

    private int aimSecond() {
        return first() - 6;
    }

    private int second() {
        return aimSecond() + LEAD;
    }

    private int period() {
        return second() + 22;
    }

    private int start(int i) {
        return stage.warn() + i * period();
    }

    @Override
    public int duration() {
        return start(breaths) + 16;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9.4f);
    }

    @Override
    protected int lead() {
        return LEAD;
    }

    private float snore(int into) {
        int since = into - inhale - 16;
        float r = 2 + since * 0.36f;
        return since >= 0 && r < 19 ? r : -1;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < breaths; i++) {
            int into = t - start(i);
            if (into >= inhale && into < inhale + 4) hits.add(new Hit.Circle(0, BITE, 3.2f * size, 0, 3));
            float r = snore(into);
            if (r > 0) hits.add(new Hit.Ring(0, MOUTH, r, 0.45f, 0, 0.6f));
            for (int k = 0; k < 2; k++) {
                float[] blow = blows[i * 2 + k];
                int at = k == 0 ? first() : second();
                if (blow != null && into >= at && into < at + 6) {
                    hits.add(new Hit.Sector(0, MOUTH, 0, 22, blow[0] - 0.24f, blow[0] + 0.24f, 0, 3));
                }
            }
        }
        return hits;
    }

    /** Leaning against the breath, or the drag would carry a still player to the teeth. */
    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        if (coach.x() != null) return coach;
        float dx = me.pos.x, dz = me.pos.z - BITE;
        float d = length(dx, dz);
        boolean pulling = false;
        for (int i = 0; i < breaths; i++) {
            int into = t - start(i);
            pulling |= into >= 0 && into < inhale + 4;
        }
        if (!pulling || d > 6.5f || d < 0.1f) return coach;
        Coach lean = Coach.run(me.pos.x + dx / d, me.pos.z + dz / d, "Pull away from his mouth");
        if (coach.jump()) lean = lean.andJump();
        return lean;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        float open = 0.25f;
        for (int i = 0; i < breaths; i++) {
            int into = t - start(i);
            for (int k = 0; k < 2; k++) {
                int aim = k == 0 ? aimFirst() : aimSecond(), at = k == 0 ? first() : second();
                if (into == aim) {
                    Actor prey = stage.actors.get((i + k) % stage.actors.size());
                    blows[i * 2 + k] = new float[]{heading(prey.pos.x, prey.pos.z - MOUTH)};
                    replan();
                    f.sound("entity.warden.sniff", 0, 3, MOUTH, 4f, 0.5f);
                }
                float[] blow = blows[i * 2 + k];
                if (blow == null) continue;
                if (into >= at - 14 && into < at + 8) open = 1.5f;
                if (into > at - 20 && into < at && into % 3 == 0) {
                    for (float r = 3; r < 18; r += 2.5f) {
                        f.dust(0xCFF4FF, sin(blow[0]) * r, 0.3f, MOUTH + cos(blow[0]) * r, 2, 0.4f, 1.4f);
                    }
                }
                if (into == at) {
                    f.sound("entity.breeze.wind_burst", 0, 2, MOUTH, 4f, 0.4f);
                    f.sound("entity.ravager.roar", 0, 3, MOUTH, 3f, 0.5f);
                }
                if (into >= at && into < at + 6) {
                    for (float r = 2; r < 20; r += 2) {
                        for (float side = -0.16f; side <= 0.17f; side += 0.16f) {
                            float x = sin(blow[0] + side) * r, z = MOUTH + cos(blow[0] + side) * r;
                            f.particle("CLOUD", x, 1.0f, z, 3, 0.4f);
                            frost(f, x, 1.6f, z, 3, 0.5f);
                        }
                    }
                }
            }
            if (into >= 0 && into < inhale) {
                open = 0.25f + 1.6f * smooth(into / (float) inhale);
                if (into == 0) f.sound("entity.breeze.inhale", 0, 3, MOUTH, 4f, 0.4f);
                if (into % 2 == 0) {
                    for (int k = 0; k < 6; k++) {
                        float u = 1 - ((into * 0.045f + k / 6f) % 1f);
                        float a = (k - 2.5f) * 0.3f;
                        frost(f, sin(a) * 9 * u, 0.4f + 1.6f * (1 - u), MOUTH - cos(a) * 9 * u, 3, 0.2f);
                    }
                }
                if (into % 3 == 0) {
                    for (Actor actor : stage.actors) {
                        float dx = -actor.pos.x, dz = BITE - actor.pos.z;
                        float d = length(dx, dz);
                        if (d > 0.5f && d < 20) f.push(actor.pos.x, actor.pos.z, 0.3f, dx / d * 0.085f, 0, dz / d * 0.085f);
                    }
                }
            }
            if (into >= inhale && into < inhale + 12) open = 0;
            if (into == inhale) {
                thud(f, 0, BITE);
                f.sound("entity.evoker_fangs.attack", 0, 2, BITE, 4f, 0.4f);
                chill(f, 4, 0, BITE, 4);
            }
            float r = snore(into);
            if (r > 0 && t % 2 == 0) dustRing(f, 0, MOUTH, r, 0x9FE8FF, 60);
            if (into == inhale + 16) f.sound("entity.ravager.ambient", 0, 3, MOUTH, 4f, 0.4f);
        }
        float heave = 0.12f * sin(t * 0.09f);
        float y = -7 * (1 - rise) + heave;
        f.bone(face).at(0, y, HZ);
        f.bone(jaw).at(0, y + 1.75f - open, HZ - 0.3f);
        f.bone(lids).at(0, y, HZ);
        if (t % 10 == 0) frost(f, 0, 6, HZ, 10, 2.5f);
        if (t == 4) f.notice("He breathes in. Do not end up in his mouth", 0x9FE8FF);
    }
}
