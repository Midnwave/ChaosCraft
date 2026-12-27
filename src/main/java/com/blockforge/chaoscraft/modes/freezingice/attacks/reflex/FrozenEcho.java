package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Your own shape, cast in ice, walks every step you took a moment ago and freezes whatever it touches.
 * Stop, or turn back along your tracks, and you meet it. Now and then it skips ahead.
 */
final class FrozenEcho extends Reflex {
    private static final int SKIP = 6, TELL = 20;

    private float[][] trail;
    private int recorded = -1;
    private int length, delay;
    private int[] skip;
    private float radius;
    private Bone copy, frame;

    @Override
    protected float yard() {
        return 7.5f;
    }

    @Override
    protected void make() {
        int skips = count("skips");
        length = stage.warn() + Math.round(stage.option("seconds") * 20);
        delay = Math.max(34, Math.round(stage.option("delay") / Math.max(0.6f, stage.speed())));
        radius = clamp(0.85f * stage.size(), 0.65f, 1.3f);
        trail = new float[length + 20][2];
        skip = new int[skips];
        for (int i = 0; i < skips; i++) skip[i] = stage.warn() + (length - stage.warn()) * (i + 1) / (skips + 1);
        copy = bone();
        for (int s = -1; s <= 1; s += 2) {
            box(copy, "blue_ice", s * 0.14f, 0.38f, 0, 0.22f, 0.76f, 0.24f);
            box(copy, "packed_ice", s * 0.38f, 1.12f, 0, 0.2f, 0.72f, 0.22f);
        }
        box(copy, "packed_ice", 0, 1.12f, 0, 0.52f, 0.72f, 0.3f);
        box(copy, "ice", 0, 1.72f, 0, 0.48f, 0.48f, 0.48f);
        for (int s = -1; s <= 1; s += 2) box(copy, "sea_lantern", s * 0.11f, 1.76f, 0.25f, 0.1f, 0.08f, 0.04f).glow(0x66FFFF);
        for (int i = 0; i < 3; i++) spike(copy, (i - 1) * 0.16f, 1.95f, -0.05f, i == 1 ? 0.5f : 0.34f, 0.14f);
        frame = bone();
        for (int s = -1; s <= 1; s += 2) {
            box(frame, "blue_ice", s * 1.1f, 1.6f, 0, 0.4f, 3.2f, 0.4f);
            spike(frame, s * 1.1f, 3.2f, 0, 0.9f, 0.4f);
        }
        box(frame, "packed_ice", 0, 3.3f, 0, 2.6f, 0.4f, 0.45f);
        box(frame, "light_blue_stained_glass", 0, 1.55f, -0.1f, 1.8f, 3.1f, 0.08f);
    }

    @Override
    public int duration() {
        return length + 8;
    }

    /** How many ticks behind it walks at tick t. */
    private int behind(int t) {
        int ticks = delay;
        for (int at : skip) {
            if (t >= at) ticks -= SKIP;
        }
        return Math.max(22, ticks);
    }

    @Override
    protected List<Hit> danger(int t) {
        int then = Math.max(0, t - behind(t));
        if (then > recorded) return List.of();
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Circle(trail[then][0], trail[then][1], radius, 0, 2.2f));
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        double a = Math.atan2(me.pos.x, me.pos.z) + 0.45;
        return Coach.run(sin(a) * 4.8f, cos(a) * 4.8f, "Keep going, and never back!");
    }

    @Override
    protected void pose(int t, Frame f) {
        if (t < trail.length) {
            trail[t][0] = stage.target.pos.x;
            trail[t][1] = stage.target.pos.z;
            recorded = t;
            replan();
        }
        int then = Math.max(0, Math.min(recorded, t - behind(t)));
        float x = trail[then][0], z = trail[then][1];
        int before = Math.max(0, then - 3);
        float dx = x - trail[before][0], dz = z - trail[before][1];
        float yaw = Math.hypot(dx, dz) > 0.05 ? heading(dx, dz) : heading(stage.target.pos.x - x, stage.target.pos.z - z);
        float rise = smooth(t / (float) Math.max(10, stage.warn() - 6));
        float bob = 0.05f * sin(t * 0.6);
        float scale = radius / 0.85f;
        f.bone(copy).at(x, -2.2f * (1 - rise) + bob, z).rotY(yaw).scale(scale);
        f.prop("echo", "mob:armor_stand", x, -2.2f * (1 - rise), z, yaw, scale);
        Frame.State mirror = f.bone(frame);
        if (t < stage.warn() + 16) mirror.at(0, -4.5f * (1 - smooth(t / 14f)) - 4.5f * smooth((t - stage.warn()) / 14f), -1.4f);
        else mirror.hide();
        if (t % 3 == 0) {
            f.particle("SNOWFLAKE", x, 0.8f, z, 5, 0.4f);
            // The tracks it has yet to walk
            for (int k = then + 4; k <= recorded; k += 5) f.dust(0x66BBFF, trail[k][0], 0.08f, trail[k][1], 1, 0.05f, 1.2f);
        }
        if (t == stage.warn() - 16) {
            f.notice("It walks where you walked. Do not stop!", 0x66CCFF);
            f.sound("block.glass.break", 0, 1, 0, 3f, 0.5f);
            f.sound("block.conduit.attack.target", 0, 1, 0, 4f, 0.7f);
        }
        if (t >= stage.warn() && t % 8 == 0) f.sound("block.glass.break", x, 0.2f, z, 0.8f, 1.8f);
        for (int at : skip) {
            if (t >= at - TELL && t < at && t % 4 == 0) {
                f.particle("END_ROD", x, 1.2f, z, 10, 0.5f);
                f.sound("block.note_block.bell", x, 1, z, 3f, 1.0f + (t - at + TELL) * 0.05f);
            }
            if (t == at - TELL) f.notice("It is about to skip closer!", 0xFFCC66);
            if (t == at) {
                f.sound("entity.warden.heartbeat", x, 1, z, 4f, 1.4f);
                shatter(f, x, 1, z);
            }
        }
        if (t % 15 == 0 && t >= stage.warn()) chill(f, 1, x, z, radius);
    }
}
