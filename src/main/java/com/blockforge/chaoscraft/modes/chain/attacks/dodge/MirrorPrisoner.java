package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A mirror stands in the yard and your shackled reflection walks on the far side of it. Iron stakes burst
 * up in marked circles. What strikes the reflection strikes you, so find a place that is safe for both.
 */
public class MirrorPrisoner extends DodgeScript {
    private static final int SPOTS = 7;
    private static final int HOLD = 4, REST = 14;

    private final Bone[] stakes = new Bone[SPOTS];
    private Bone mirror, phantom, nearLink, farLink;
    private float cx, cz, radius, yard;
    private int waves;
    private int[] starts, warnings;
    private float[][][] marks;
    private int struckAt = -100;

    @Override
    protected void build() {
        radius = stage.option("stake-radius") * stage.size();
        yard = 8 * stage.size();
        waves = Math.round(stage.option("waves"));
        starts = new int[waves];
        warnings = new int[waves];
        marks = new float[waves][][];
        int at = 0;
        for (int i = 0; i < waves; i++) {
            warnings[i] = Math.max(30, Math.round(stage.warn() * (i == 0 ? 1.5f : 1.15f)));
            starts[i] = at;
            at += warnings[i] + HOLD + REST;
        }
        for (int i = 0; i < SPOTS; i++) {
            stakes[i] = bone();
            IronWorks.stake(stakes[i], 0, 0, 2.6f);
            for (int k = 0; k < 5; k++) {
                double a = Math.PI * 2 * k / 5;
                IronWorks.stake(stakes[i], sin(a) * radius * 0.65f, cos(a) * radius * 0.65f, 1.8f);
            }
            IronWorks.disc(stakes[i], "polished_blackstone", radius * 0.8f, 0.1f, 0.05f);
        }

        mirror = bone();
        for (int side = -1; side <= 1; side += 2) {
            IronWorks.box(mirror, "polished_blackstone_bricks", side * 1.6f, 2.6f, 0, 0.45f, 5.2f, 0.45f);
            IronWorks.box(mirror, "gold_block", side * 1.6f, 5.4f, 0, 0.6f, 0.4f, 0.6f);
        }
        IronWorks.box(mirror, "polished_blackstone_bricks", 0, 5.0f, 0, 3.6f, 0.45f, 0.45f);
        IronWorks.box(mirror, "light_blue_stained_glass", 0, 3.4f, 0, 2.8f, 2.8f, 0.1f);
        IronWorks.box(mirror, "sea_lantern", 0, 5.55f, 0, 0.6f, 0.6f, 0.6f).rotZ(Math.PI / 4).glow(0x66E0FF);

        phantom = bone();
        for (int side = -1; side <= 1; side += 2) {
            IronWorks.box(phantom, "light_blue_stained_glass", side * 0.17f, 0.4f, 0, 0.24f, 0.8f, 0.24f);
            IronWorks.box(phantom, "light_blue_stained_glass", side * 0.46f, 1.15f, 0, 0.2f, 0.75f, 0.2f);
            IronWorks.box(phantom, "iron_block", side * 0.46f, 0.78f, 0, 0.3f, 0.14f, 0.3f);
        }
        IronWorks.box(phantom, "light_blue_stained_glass", 0, 1.15f, 0, 0.6f, 0.75f, 0.35f);
        IronWorks.box(phantom, "packed_ice", 0, 1.78f, 0, 0.45f, 0.45f, 0.45f).glow(0x66E0FF);
        IronWorks.box(phantom, "soul_lantern", 0, 1.15f, 0, 0.4f, 0.4f, 0.4f);

        nearLink = bone();
        IronWorks.box(nearLink, "iron_chain[axis=z]", 0, 0, 0, 0.5f, 0.5f, 1);
        farLink = bone();
        IronWorks.box(farLink, "iron_chain[axis=z]", 0, 0, 0, 0.5f, 0.5f, 1);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(cx, cz, yard);
    }

    @Override
    public int duration() {
        return starts[waves - 1] + warnings[waves - 1] + HOLD + REST;
    }

    private int waveAt(int t) {
        int wave = 0;
        while (wave + 1 < waves && t >= starts[wave + 1]) wave++;
        return wave;
    }

    /** Whether standing here keeps both you and the reflection out of every circle of this wave. */
    private boolean clear(float x, float z, float[][] circles, float margin) {
        for (float[] c : circles) {
            if (Math.hypot(x - c[0], z - c[1]) <= radius + margin) return false;
            if (Math.hypot(2 * cx - x - c[0], 2 * cz - z - c[1]) <= radius + margin) return false;
        }
        return true;
    }

    /** One circle on you or your reflection, the rest scattered, and always somewhere to go. */
    private float[][] pick(Actor me) {
        float[][] circles = new float[SPOTS][];
        for (int tries = 0; tries < 40; tries++) {
            boolean onReflection = stage.random.nextBoolean();
            circles[0] = onReflection ? new float[]{2 * cx - me.pos.x, 2 * cz - me.pos.z}
                    : new float[]{me.pos.x, me.pos.z};
            for (int i = 1; i < SPOTS; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = 1.5f + stage.random.nextFloat() * (yard - 2);
                circles[i] = new float[]{cx + sin(a) * r, cz + cos(a) * r};
            }
            float[] spot = nearest(me, (x, z) -> Math.hypot(x - cx, z - cz) <= yard - 0.6f && clear(x, z, circles, 0.6f),
                    2.6f + radius);
            if (spot != null) return circles;
        }
        return new float[][]{circles[0]};
    }

    @Override
    protected void frame(int t, Frame f) {
        if (t == 0) {
            cx = stage.target.pos.x;
            cz = stage.target.pos.z + 4 * stage.size();
        }
        int w = waveAt(t);
        int tick = t - starts[w];
        if (marks[w] == null) marks[w] = pick(stage.target);
        float[][] circles = marks[w];
        int warn = warnings[w];
        boolean biting = tick >= warn && tick < warn + HOLD;

        for (int i = 0; i < SPOTS; i++) {
            Frame.State state = f.bone(stakes[i]);
            if (i >= circles.length || tick > warn + HOLD + 6) {
                state.hide();
                continue;
            }
            float up = tick < warn - 3 ? 0 : smooth((tick - warn + 3) / 4f) * (1 - smooth((tick - warn - HOLD) / 6f));
            state.at(circles[i][0], 0.02f, circles[i][1]).scale(1, Math.max(0.05f, up), 1);
            Hit.Circle zone = new Hit.Circle(circles[i][0], circles[i][1], radius, 0, 3);
            if (tick < warn && t % 4 == 0) f.warn(zone, 0xFF4030);
            if (biting) {
                f.hit(zone);
                // Its twin across the mirror: the stake that catches the reflection hurts you
                f.hit(new Hit.Circle(2 * cx - circles[i][0], 2 * cz - circles[i][1], radius, 0, 3));
            }
            if (tick == warn) f.particle("CRIT", circles[i][0], 1.2f, circles[i][1], 10, radius * 0.5f);
        }

        float gx = 2 * cx - stage.target.pos.x;
        float gz = 2 * cz - stage.target.pos.z;
        if (biting) {
            for (float[] c : circles) {
                if (Math.hypot(gx - c[0], gz - c[1]) <= radius + 0.3f && t - struckAt > 10) struckAt = t;
            }
        }
        float rise = smooth(t / (stage.warn() * 0.6f));
        f.bone(mirror).at(cx, -6 * (1 - rise), cz);
        Vector3f toward = new Vector3f(stage.target.pos.x - gx, 0, stage.target.pos.z - gz);
        f.bone(phantom).at(gx, -2.4f * (1 - rise), gz).rotY(Math.atan2(toward.x, toward.z));
        link(f.bone(nearLink), stage.target.pos.x, stage.target.pos.z, rise);
        link(f.bone(farLink), gx, gz, rise);
        if (t - struckAt < 8) f.particle("DAMAGE_INDICATOR", gx, 1.4f, gz, 4, 0.4f);
        if (t % 5 == 0) f.particle("SOUL", gx, 1f, gz, 2, 0.3f);

        if (t == 0) f.sound("block.beacon.ambient", cx, 3, cz, 3f, 1.6f);
        if (t == stage.warn() / 2) f.notice("What strikes your reflection strikes you", 0x66E0FF);
        if (tick == 2) f.sound("block.amethyst_block.resonate", cx, 3, cz, 3f, 0.7f);
        if (tick == warn - 10) f.sound("block.tripwire.click_on", cx, 1, cz, 3f, 0.6f);
        if (tick == warn) {
            f.sound("item.trident.hit_ground", cx, 1, cz, 3f, 0.6f);
            f.sound("block.glass.break", cx, 3, cz, 2f, 0.6f);
        }
    }

    private void link(Frame.State state, float x, float z, float rise) {
        Vector3f from = new Vector3f(cx, 3.4f, cz);
        Vector3f to = new Vector3f(x, 0.9f, z);
        Vector3f middle = new Vector3f(from).add(to).mul(0.5f);
        state.at(middle.x, middle.y, middle.z);
        state.rot.rotationTo(new Vector3f(0, 0, 1), new Vector3f(to).sub(from).normalize());
        state.scale(1, 1, from.distance(to) * rise);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        float[][] circles = marks[waveAt(t)];
        if (circles == null) return Coach.NONE;
        float[] spot = nearest(me, (x, z) -> Math.hypot(x - cx, z - cz) <= yard - 0.4f && clear(x, z, circles, 0.45f), 9);
        return spot == null ? Coach.NONE : Coach.run(spot[0], spot[1], "Stand where both of you are safe");
    }
}
