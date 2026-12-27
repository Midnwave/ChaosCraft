package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Frost phantoms hunt from the sky. They dive on a marked spot, skim past at head height or ankle
 * height, and now and then they stop to listen: whoever moves then is found.
 */
public class PhantomSky extends ZoneScript {
    private static final int DIVE = 0, HIGH = 1, LOW = 2, LISTEN = 3;
    private static final float YARD = 12, SPAN = 14, DIVE_RADIUS = 2.2f;

    private static final class Swoop {
        int kind, start, strike;
        float x, z, angle;
        boolean chosen;
    }

    private Swoop[] swoops;
    private int fuse, listen;
    private Bone eyrie, marker;
    private final Bone[] streaks = new Bone[2];

    @Override
    protected void build() {
        fuse = Math.max(30, Math.round(34 / stage.speed()));
        listen = Math.round(stage.option("listen-ticks"));
        int gap = Math.max(fuse + 8, Math.round(stage.option("swoop-gap") / stage.speed()));
        swoops = new Swoop[Math.round(stage.option("swoops"))];
        int t = stage.warn() + 4, last = -1;
        for (int i = 0; i < swoops.length; i++) {
            Swoop swoop = swoops[i] = new Swoop();
            int kind;
            if (i == 0) kind = DIVE;
            else if (i % 4 == 2) kind = LISTEN;
            else {
                do kind = stage.random.nextInt(3);
                while (kind == last);
            }
            last = kind;
            swoop.kind = kind;
            swoop.start = t;
            swoop.strike = t + (kind == LISTEN ? fuse + 6 : fuse);
            swoop.angle = (float) (stage.random.nextDouble() * Math.PI * 2);
            t = kind == LISTEN ? swoop.strike + listen + 6 : t + gap;
        }

        eyrie = bone();
        for (int i = 0; i < 5; i++) {
            double a = i * Math.PI * 2 / 5 + 0.3;
            float x = sin(a) * 13.6f, z = cos(a) * 13.6f;
            beam(eyrie, "stripped_dark_oak_log", x, 0, z, x * 0.96f, 5.2f, z * 0.96f, 0.6f);
            beam(eyrie, "stripped_dark_oak_log", x * 0.98f, 3.4f, z * 0.98f, x * 0.86f, 4.8f, z * 0.86f, 0.3f);
            beam(eyrie, "stripped_dark_oak_log", x * 0.97f, 4.4f, z * 0.97f, x * 1.06f, 6.4f, z * 1.06f, 0.25f);
            box(eyrie, "bone_block", x * 0.96f, 5.4f, z * 0.96f, 1.3f, 0.35f, 1.3f).rotY(a);
            icicle(eyrie, x * 0.86f, 4.7f, z * 0.86f, 1.0f, 0.22f);
        }
        for (int i = 0; i < 6; i++) {
            float[] at = {sin(i * 1.05) * 8, cos(i * 1.05) * 8};
            box(eyrie, "black_stained_glass", at[0], 12 + (i % 2), at[1], 5.5f, 0.7f, 4.0f).rotY(i);
        }
        marker = bone();
        ring(marker, "purple_stained_glass", DIVE_RADIUS, 20, 0.22f, 0.08f, 0.06f);
        for (int i = 0; i < streaks.length; i++) bar(streaks[i] = bone(), "light_blue_stained_glass", 0.14f);
    }

    @Override
    public int duration() {
        Swoop last = swoops[swoops.length - 1];
        return last.strike + (last.kind == LISTEN ? listen : 3) + 24;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    protected int lead() {
        return Math.min(36, fuse);
    }

    @Override
    protected int warningColour() {
        return 0x9966FF;
    }

    private void choose(int i) {
        Swoop swoop = swoops[i];
        Actor prey = stage.actors.get(i % stage.actors.size());
        swoop.x = prey.pos.x;
        swoop.z = prey.pos.z;
        swoop.chosen = true;
        replan();
    }

    private float[][] line(Swoop s) {
        float dx = sin(s.angle) * SPAN, dz = cos(s.angle) * SPAN;
        return new float[][]{{s.x - dx, s.z - dz}, {s.x + dx, s.z + dz}};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Swoop s : swoops) {
            if (!s.chosen) continue;
            if (s.kind == LISTEN) {
                if (t >= s.strike && t < s.strike + listen) hits.add(new Hit.Motion(0, 0, YARD + 2));
                continue;
            }
            if (t < s.strike || t >= s.strike + 3) continue;
            if (s.kind == DIVE) hits.add(new Hit.Circle(s.x, s.z, DIVE_RADIUS, 0, 3));
            else {
                float[][] l = line(s);
                hits.add(new Hit.Lane(l[0][0], l[0][1], l[1][0], l[1][1], s.kind == HIGH ? 1.4f : 0.8f,
                        s.kind == HIGH ? 1.55f : 0, s.kind == HIGH ? 3 : 0.75f));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 26f);
        f.bone(eyrie).at(0, -7 * (1 - rise), 0);
        f.bone(marker).hide();
        for (Bone streak : streaks) f.bone(streak).hide();

        Swoop active = null;
        for (int i = 0; i < swoops.length; i++) {
            if (t == swoops[i].start) choose(i);
            if (swoops[i].chosen && t >= swoops[i].start && t < swoops[i].strike + 14) active = swoops[i];
        }
        boolean listening = active != null && active.kind == LISTEN && t >= active.strike
                && t < active.strike + listen;
        // The flock wheels overhead, and hangs dead still while it listens
        float wheel = listening ? active.strike * 0.04f : t * 0.04f;
        for (int k = 0; k < 6; k++) {
            float a = wheel + k * 1.047f;
            float x = sin(a) * 9, z = cos(a) * 9;
            float y = 8 + sin(a * 2 + k) * 0.8f + 8 * (1 - rise);
            float yaw = listening ? heading(-x, -z) : a + (float) Math.PI / 2;
            f.prop("flock" + k, "mob:phantom", x, y, z, yaw, listening ? 2.2f : 1.6f);
            if (listening && t % 6 == 0) f.particle("SOUL", x, y, z, 3, 0.4f);
        }

        int used = 0;
        for (Swoop s : swoops) {
            if (!s.chosen || t < s.start || t > s.strike + 16) continue;
            int left = s.strike - t;
            if (s.kind == DIVE) {
                float u = clamp01(1 - left / (float) (s.strike - s.start));
                float fall = u * u;
                if (left > 0) {
                    f.bone(marker).at(s.x, 0, s.z).rotY(t * 0.12);
                    f.prop("diver", "mob:phantom", s.x + sin(s.angle) * 9 * (1 - fall), 0.4f + 10 * (1 - fall),
                            s.z + cos(s.angle) * 9 * (1 - fall), s.angle + (float) Math.PI, 2.6f);
                    if (t % 3 == 0) f.particle("SOUL_FIRE_FLAME", s.x + sin(s.angle) * 9 * (1 - fall), 10.4f - 10 * fall,
                            s.z + cos(s.angle) * 9 * (1 - fall), 4, 0.3f);
                }
                if (left == 30 || left == fuse - 1) f.sound("entity.phantom.swoop", s.x, 4, s.z, 4f, 0.7f);
                if (left == 0) {
                    thud(f, s.x, s.z);
                    f.sound("entity.phantom.bite", s.x, 1, s.z, 4f, 0.6f);
                    chill(f, 3, s.x, s.z, DIVE_RADIUS);
                }
            } else if (s.kind == HIGH || s.kind == LOW) {
                float[][] l = line(s);
                float y = s.kind == HIGH ? 2.1f : 0.3f;
                int colour = s.kind == HIGH ? 0xBB66FF : 0x66CCFF;
                if (left > 0 && t % 3 == 0) {
                    for (float u = 0.08f; u < 0.95f; u += 0.05f) {
                        f.dust(colour, lerp(l[0][0], l[1][0], u), y, lerp(l[0][1], l[1][1], u), 1, 0.06f, 1.4f);
                    }
                }
                if (left > 0 && left <= 24 && used < streaks.length) {
                    stretch(f, streaks[used++], l[0][0], y, l[0][1], l[1][0], y, l[1][1]).visible = true;
                }
                if (left <= 6 && left > -10) {
                    // One skims the whole line
                    float u = clamp01((6 - left) / 12f);
                    f.prop("skim", "mob:phantom", lerp(l[0][0], l[1][0], u), y - 0.3f, lerp(l[0][1], l[1][1], u),
                            s.angle, 2.4f);
                }
                if (left == fuse - 1) {
                    f.sound("entity.phantom.ambient", s.x, 3, s.z, 4f, s.kind == HIGH ? 1.4f : 0.6f);
                    f.notice(s.kind == HIGH ? "High! Duck" : "Low! Jump", colour);
                }
                if (left == 0) {
                    f.sound("entity.phantom.swoop", s.x, 2, s.z, 5f, s.kind == HIGH ? 1.3f : 0.8f);
                    for (float u = 0.1f; u < 0.95f; u += 0.07f) {
                        f.particle("SWEEP_ATTACK", lerp(l[0][0], l[1][0], u), y, lerp(l[0][1], l[1][1], u), 1, 0.1f);
                        frost(f, lerp(l[0][0], l[1][0], u), y, lerp(l[0][1], l[1][1], u), 3, 0.3f);
                    }
                }
            } else {
                if (left == s.strike - s.start - 1) {
                    f.notice("They are listening. Be still!", 0xFF66FF);
                    f.sound("block.sculk_shrieker.shriek", 0, 6, 0, 3f, 1.4f);
                }
                if (left > 0 && left % 8 == 0) f.sound("entity.warden.heartbeat", 0, 3, 0, 4f, 1.4f - left / 100f);
                if (left > 0 && t % 4 == 0) dustRing(f, 0, 0, YARD * clamp01(left / (float) fuse) + 0.5f, 0xBB66FF, 60);
                if (t >= s.strike && t < s.strike + listen && t % 4 == 0) f.particle("SCULK_SOUL", 0, 3, 0, 10, 6);
                if (t == s.strike + listen) f.sound("entity.phantom.ambient", 0, 6, 0, 4f, 0.8f);
            }
        }
        if (t % 5 == 0) f.particle("WHITE_ASH", sin(t * 0.08) * 6, 4, cos(t * 0.05) * 6, 24, 4);
        if (t % 40 == 0) chill(f, 1, 0, 0, 13);
        if (t == 4) f.notice("Frost phantoms. Leave their marks, duck and hop, and freeze when they listen", 0xBB99FF);
    }
}
