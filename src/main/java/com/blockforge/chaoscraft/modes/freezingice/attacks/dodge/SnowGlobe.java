package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A snow globe closes over you and something shakes it. It tips, the floor slides you toward a rim of
 * spikes, and a ridge of loose snow rolls downhill: walk uphill and hop the ridge.
 */
public class SnowGlobe extends ZoneScript {
    private float radius;
    private float[] dirs;
    private int tipTicks;
    private Bone base, dome, spikes, drift;

    @Override
    protected void build() {
        radius = 6 * clamp(stage.size(), 0.85f, 1.25f);
        tipTicks = Math.max(44, Math.round(60 / stage.speed()));
        dirs = new float[Math.round(stage.option("tips"))];
        float dir = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < dirs.length; i++) {
            dirs[i] = dir;
            dir = wrap(dir + (stage.random.nextBoolean() ? 1 : -1) * (1.8f + stage.random.nextFloat() * 1.2f));
        }

        base = bone();
        ring(base, "spruce_planks", radius + 0.5f, 44, 0.8f, 0.5f, 0.2f);
        ring(base, "gold_block", radius + 0.95f, 44, 0.14f, 0.18f, 0.35f);
        disc(base, "snow_block", radius, 0.06f, 0.02f, 4);
        // A little village inside
        pine(base, -radius * 0.55f, radius * 0.5f, 2.6f);
        pine(base, radius * 0.62f, radius * 0.35f, 1.9f);
        pine(base, radius * 0.3f, -radius * 0.65f, 2.2f);
        float hx = -radius * 0.45f, hz = -radius * 0.45f;
        box(base, "spruce_planks", hx, 0.55f, hz, 1.4f, 1.1f, 1.2f);
        box(base, "snow_block", hx - 0.35f, 1.35f, hz, 0.95f, 0.18f, 1.4f).rotZ(0);
        box(base, "snow_block", hx + 0.35f, 1.35f, hz, 0.95f, 0.18f, 1.4f);
        box(base, "snow_block", hx, 1.55f, hz, 0.6f, 0.22f, 1.4f);
        box(base, "glowstone", hx, 0.6f, hz + 0.62f, 0.35f, 0.35f, 0.04f);

        dome = bone();
        for (int tier = 1; tier <= 3; tier++) {
            double up = tier * Math.PI / 8;
            float r = (radius + 0.3f) * cos(up);
            ring(dome, "white_stained_glass", r, Math.round(r * 4), 0.1f, 0.1f, (radius + 0.3f) * sin(up));
        }
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            for (int s = 0; s < 6; s++) {
                double u0 = s * Math.PI / 12, u1 = (s + 1) * Math.PI / 12;
                float r0 = (radius + 0.3f) * cos(u0), r1 = (radius + 0.3f) * cos(u1);
                beam(dome, "glass", sin(a) * r0, (radius + 0.3f) * sin(u0), cos(a) * r0,
                        sin(a) * r1, (radius + 0.3f) * sin(u1), cos(a) * r1, 0.12f);
            }
        }

        spikes = bone();
        for (int i = -6; i <= 6; i++) {
            float a = i * 0.2f;
            float r = radius - 0.45f;
            beam(spikes, i % 2 == 0 ? "packed_ice" : "blue_ice", sin(a) * (r + 0.6f), 0, cos(a) * (r + 0.6f),
                    sin(a) * (r - 0.6f), 1.5f, cos(a) * (r - 0.6f), 0.3f);
            spike(spikes, sin(a) * (r - 0.3f), 0, cos(a) * (r - 0.3f), i % 2 == 0 ? 1.3f : 0.8f, 0.35f);
        }

        drift = bone();
        for (int i = -6; i <= 6; i++) {
            orb(drift, i % 2 == 0 ? "snow_block" : "white_concrete_powder", i / 6f, 0.3f, 0, 0.3f);
        }
    }

    private int startOf(int tip) {
        return stage.warn() + tip * (tipTicks + 14);
    }

    @Override
    public int duration() {
        return startOf(dirs.length) + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, radius - 0.2f);
    }

    private int tipAt(int t) {
        for (int i = 0; i < dirs.length; i++) {
            if (t >= startOf(i) && t < startOf(i) + tipTicks) return i;
        }
        return -1;
    }

    /** How far along the slope the ridge is, or NaN. */
    private float ridge(int into) {
        // Never slower than a jump can clear
        float at = -radius + (into - 16) * 0.22f * Math.max(1, stage.speed());
        return into >= 16 && at < radius - 1.8f ? at : Float.NaN;
    }

    private Hit ridgeZone(float dir, float at) {
        float half = (float) Math.sqrt(Math.max(1, radius * radius - at * at));
        float cx = sin(dir) * at, cz = cos(dir) * at;
        return new Hit.Lane(cx - cos(dir) * half, cz + sin(dir) * half, cx + cos(dir) * half,
                cz - sin(dir) * half, 0.7f, 0, 0.65f);
    }

    @Override
    protected List<Hit> danger(int t) {
        int tip = tipAt(t);
        List<Hit> hits = new ArrayList<>();
        if (tip < 0) return hits;
        int into = t - startOf(tip);
        float dir = dirs[tip];
        if (into >= 14) {
            hits.add(new Hit.Sector(0, 0, radius - 1.3f, radius + 1.5f, dir - 1.2f, dir + 1.2f, 0, 2.5f));
        }
        float at = ridge(into);
        if (!Float.isNaN(at)) hits.add(ridgeZone(dir, at));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 18f);
        int tip = tipAt(t);
        float lean = 0;
        float dir = 0;
        if (tip >= 0) {
            int into = t - startOf(tip);
            dir = dirs[tip];
            lean = 0.1f * smooth(into / 12f) * (1 - smooth((into - tipTicks + 10) / 10f));
            if (into == 0) {
                f.sound("block.beacon.power_select", 0, 2, 0, 3f, 0.6f);
                f.sound("block.glass.hit", sin(dir) * radius, 1, cos(dir) * radius, 3f, 0.5f);
                f.notice("The globe tips: walk uphill", 0x9FE8FF);
            }
            if (into == 14) {
                shatter(f, sin(dir) * (radius - 1), 0.8f, cos(dir) * (radius - 1));
            }
            if (into % 8 == 4) {
                f.push(0, 0, radius + 0.5f, sin(dir) * 0.22f, 0, cos(dir) * 0.22f);
                f.sound("block.snow.step", 0, 0.2f, 0, 2f, 0.6f);
            }
            for (int i = 0; i < 6; i++) {
                float back = stage.random.nextFloat() * radius * 1.6f - radius * 0.8f;
                float side = stage.random.nextFloat() * radius * 1.6f - radius * 0.8f;
                frost(f, sin(dir) * back + cos(dir) * side, 0.5f + stage.random.nextFloat() * 2,
                        cos(dir) * back - sin(dir) * side, 1, 0.1f);
            }
        }
        // The whole model tips about the axis across the slope
        Vector3f axis = new Vector3f(cos(dir), 0, -sin(dir));
        Frame.State floor = f.bone(base).at(0, -0.6f * (1 - rise), 0);
        floor.rot.rotationAxis(lean * 0.5f, axis);
        Frame.State glass = f.bone(dome).at(0, 0, 0).scale(Math.max(0.05f, rise));
        glass.rot.rotationAxis(lean, axis);

        if (tip >= 0 && t - startOf(tip) >= 8) {
            float grow = smooth((t - startOf(tip) - 8) / 6f);
            f.bone(spikes).at(0, -1.6f * (1 - grow), 0).rotY(dir);
        } else {
            f.bone(spikes).hide();
        }
        float at = tip < 0 ? Float.NaN : ridge(t - startOf(tip));
        if (Float.isNaN(at)) {
            f.bone(drift).hide();
        } else {
            float half = (float) Math.sqrt(Math.max(1, radius * radius - at * at));
            f.bone(drift).at(sin(dir) * at, 0, cos(dir) * at).rotY(dir).scale(half, 1, 1);
            if (t % 3 == 0) frost(f, sin(dir) * at, 0.5f, cos(dir) * at, 10, half * 0.6f);
        }
        if (t % 20 == 0) chill(f, 1, 0, 0, radius);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int tip = tipAt(t);
        if (tip < 0) return Coach.go(0, 0, "It is about to tip");
        float dir = dirs[tip];
        Coach coach = Coach.run(-sin(dir) * radius * 0.35f, -cos(dir) * radius * 0.35f, "Walk uphill, hop the snow");
        for (int ahead = 1; ahead <= 2; ahead++) {
            float at = ridge(t + ahead - startOf(tip));
            if (!Float.isNaN(at) && me.air <= 0.001f && touches(ridgeZone(dir, at), me, me.pos.x, me.pos.z)) {
                return coach.andJump();
            }
        }
        return coach;
    }
}
