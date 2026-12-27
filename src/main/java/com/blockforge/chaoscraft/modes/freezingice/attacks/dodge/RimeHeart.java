package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A frozen heart is about to burst. Smash the crystals circling it before it does, and hop the ring of
 * frost that every beat throws out.
 */
public class RimeHeart extends DodgeScript {
    private static final float HX = 0, HZ = 4, ORBIT = 2.3f;
    private static final int BEAT = 26;

    private int fuse;
    private boolean[] broken;
    private int[] brokenAt;
    private Bone heart, cage, rim;
    private Bone[] crystals;

    @Override
    protected void build() {
        fuse = stage.warn() + Math.max(120, Math.round(stage.option("fuse-ticks") / stage.speed()));
        int count = Math.round(stage.option("crystals"));
        broken = new boolean[count];
        brokenAt = new int[count];
        crystals = new Bone[count];
        float s = clamp(stage.size(), 0.8f, 1.4f);
        heart = bone();
        // Two lobes and a point, ice over something red
        orb(heart, "red_concrete", -0.45f * s, 0.35f * s, 0, 0.5f * s);
        orb(heart, "red_concrete", 0.45f * s, 0.35f * s, 0, 0.5f * s);
        box(heart, "red_nether_bricks", 0, -0.15f * s, 0, 1.0f * s, 1.0f * s, 0.7f * s).rotZ(Math.PI / 4);
        orb(heart, "light_blue_stained_glass", -0.45f * s, 0.35f * s, 0, 0.66f * s);
        orb(heart, "light_blue_stained_glass", 0.45f * s, 0.35f * s, 0, 0.66f * s);
        box(heart, "blue_stained_glass", 0, -0.2f * s, 0, 1.3f * s, 1.3f * s, 0.9f * s).rotZ(Math.PI / 4);
        cage = bone();
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            beam(cage, "packed_ice", sin(a) * 1.6f, 0, cos(a) * 1.6f, sin(a) * 0.9f, 2.2f, cos(a) * 0.9f, 0.3f);
            icicle(cage, sin(a) * 0.9f, 2.2f, cos(a) * 0.9f, 0.6f, 0.25f);
        }
        ring(cage, "blue_ice", 1.7f, 18, 0.35f, 0.3f, 0.15f);
        ring(cage, "packed_ice", 0.9f, 12, 0.22f, 0.2f, 2.3f);
        for (int i = 0; i < count; i++) {
            Bone crystal = crystals[i] = bone();
            box(crystal, "amethyst_block", 0, 0, 0, 0.45f, 0.8f, 0.45f).rotY(Math.PI / 4).glow(0xCC88FF);
            box(crystal, "sea_lantern", 0, 0, 0, 0.62f, 0.35f, 0.35f).rotZ(Math.PI / 4);
            spike(crystal, 0, 0.35f, 0, 0.55f, 0.35f);
            icicle(crystal, 0, -0.35f, 0, 0.55f, 0.35f);
        }
        rim = bone();
        FrostKit.rim(rim, 9.6f);
        for (var part : rim.parts) part.center.z += HZ;
    }

    private boolean standing() {
        for (boolean b : broken) if (!b) return true;
        return false;
    }

    @Override
    public int duration() {
        return fuse + 20;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(HX, HZ, 9);
    }

    private float cx(int i, int t) {
        return HX + sin(t * 0.035 * stage.speed() + i * Math.PI * 2 / broken.length) * ORBIT;
    }

    private float cz(int i, int t) {
        return HZ + cos(t * 0.035 * stage.speed() + i * Math.PI * 2 / broken.length) * ORBIT;
    }

    /** How far out the newest ring of frost has got, or -1. */
    private float ringAt(int t) {
        if (t < stage.warn() || t >= fuse - 6) return -1;
        // Skip the first tick of each beat, so the old ring is not swept back to the new one
        int phase = (t - stage.warn()) % BEAT;
        if (phase == 0) return -1;
        float r = 1.5f + phase * 0.34f * stage.speed();
        return r < 10.5f ? r : -1;
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(id.indexOf('_') + 1));
        if (i >= 0 && i < broken.length) broken[i] = true;
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 20f);
        f.bone(rim).at(0, -1.2f * (1 - rise), 0);
        boolean left = standing();
        int warn = stage.warn();
        float full = clamp01((t - warn) / (float) (fuse - warn));
        float beat = Math.max(0, 1 - Math.floorMod(t - warn, BEAT) / 8f);
        Frame.State core = f.bone(heart).at(HX, 3.1f * rise, HZ).rotY(t * 0.02)
                .scale(1 + 0.18f * beat + 0.55f * full);
        if (!left || t >= fuse + 2) core.hide();
        f.bone(cage).at(HX, -2.5f * (1 - rise), HZ);
        for (int i = 0; i < broken.length; i++) {
            Frame.State state = f.bone(crystals[i]);
            float x = cx(i, t), z = cz(i, t);
            if (broken[i]) {
                state.hide();
                if (brokenAt[i] == 0) {
                    brokenAt[i] = t;
                    shatter(f, x, 1.5f, z);
                    f.sound("block.amethyst_cluster.break", x, 1.5f, z, 3f, 0.6f);
                    if (!left) {
                        thud(f, HX, HZ);
                        f.sound("block.beacon.deactivate", HX, 2, HZ, 3f, 0.8f);
                        f.notice("The heart is broken", 0x66FF99);
                    }
                }
                continue;
            }
            state.at(x, 1.4f * rise + 0.12f * sin(t * 0.2 + i), z).rotY(t * 0.1);
            if (t >= warn && t < fuse) f.target("crystal_" + i, x, 1.4f, z, 0.6f);
        }
        if (!left) return;
        if (t == 2) f.notice("Smash the crystals before the heart bursts", 0xCC88FF);
        if (t >= warn && t < fuse) {
            if (Math.floorMod(t - warn, BEAT) == 0) {
                f.sound("entity.warden.heartbeat", HX, 2, HZ, 4f, 0.7f + full * 0.6f);
                f.sound("block.glass.hit", HX, 1, HZ, 2f, 0.5f);
            }
            if (t % 10 == 0 && fuse - t < 60) f.sound("block.note_block.bit", HX, 3, HZ, 3f, 1.8f);
            float r = ringAt(t);
            if (r > 0) {
                f.hit(new Hit.Ring(HX, HZ, r, 0.5f, 0, 0.6f));
                for (int i = 0; i < 36; i++) {
                    double a = Math.PI * 2 * i / 36;
                    f.dust(0x9FE8FF, HX + sin(a) * r, 0.3f, HZ + cos(a) * r, 1, 0.1f, 1.8f);
                }
                if (t % 6 == 0) chill(f, 1, HX, HZ, r);
            }
        }
        if (t >= fuse && t < fuse + 3) f.hit(new Hit.Circle(HX, HZ, 14, 0, 6));
        if (t == fuse) {
            thud(f, HX, HZ);
            f.sound("block.end_portal.spawn", HX, 2, HZ, 2f, 1.6f);
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                shatter(f, HX + sin(a) * 6, 1, HZ + cos(a) * 6);
            }
            chill(f, 20, HX, HZ, 14);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (!standing()) return Coach.NONE;
        float dx = me.pos.x - HX, dz = me.pos.z - HZ;
        float d = length(dx, dz);
        if (d < 0.1f) {
            dz = -1;
            d = 1;
        }
        Coach coach = Coach.run(HX + dx / d * 3.1f, HZ + dz / d * 3.1f, "Smash the crystals");
        for (int i = 0; i < broken.length; i++) {
            if (!broken[i] && me.distanceXZ(cx(i, t), cz(i, t)) < 3.2f) {
                coach = coach.striking("crystal_" + i);
                break;
            }
        }
        float r = ringAt(t + 1);
        float ahead = d - r;
        if (r > 0 && ahead > -0.3f && ahead <= 0.95f && me.air <= 0.001f) coach = coach.andJump();
        return coach;
    }
}
