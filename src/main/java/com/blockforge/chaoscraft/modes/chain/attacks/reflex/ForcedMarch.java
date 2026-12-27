package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The warder's drum beats and nobody may halt: stop walking and the irons close. Spiked bars swing across the
 * yard at head height, so duck them without ever coming to a stop.
 */
public class ForcedMarch extends Reflex {
    private static final float YARD = 6, FAR = 7;

    private int[] starts;
    private float[] angle;
    private int end, drumBeat;
    private Bone drum, shackle;
    private final Bone[] sticks = new Bone[2];
    private final Bone[] beams = new Bone[3];

    @Override
    protected void build() {
        int bars = Math.round(stage.option("bars"));
        int interval = beat(36, 27);
        starts = new int[bars];
        angle = new float[bars];
        for (int i = 0; i < bars; i++) {
            starts[i] = stage.warn() + 20 + i * interval;
            angle[i] = (float) (stage.random.nextDouble() * Math.PI * 2);
        }
        end = starts[bars - 1] + (int) Math.ceil(2 * FAR / pace()) + 8;
        drumBeat = beat(14, 8);

        drum = bone();
        Gear.box(drum, "barrel", -8, 0.9f, 0, 1.8f, 1.8f, 1.8f).rotY(Math.PI / 4);
        Gear.box(drum, "barrel", -8, 0.9f, 0, 1.8f, 1.8f, 1.8f);
        Gear.disc(drum, "white_wool", 0.95f, 0.1f, 1.85f);
        drum.parts.subList(drum.parts.size() - 4, drum.parts.size()).forEach(p -> p.center.x -= 8);
        Gear.box(drum, "iron_block", -8, 0.35f, 0, 2.3f, 0.16f, 2.3f);
        Gear.box(drum, "iron_block", -8, 1.5f, 0, 2.3f, 0.16f, 2.3f);
        for (int i = 0; i < 2; i++) {
            sticks[i] = bone();
            Gear.box(sticks[i], "dark_oak_log", 0, 0, 0.7f, 0.2f, 0.2f, 1.4f);
            Gear.box(sticks[i], "white_wool", 0, 0, 1.45f, 0.45f, 0.45f, 0.45f);
        }
        for (int i = 0; i < beams.length; i++) {
            Bone beam = bone();
            Gear.box(beam, "iron_block", 0, 1.95f, 0, 12.5f, 0.35f, 0.35f);
            for (int k = -6; k <= 6; k++) {
                Gear.box(beam, "netherite_block", k, 1.72f, 0, 0.22f, 0.3f, 0.22f).rotY(Math.PI / 4);
            }
            Gear.box(beam, "purple_concrete", 0, 2.18f, 0, 12.5f, 0.1f, 0.3f);
            for (int s = -1; s <= 1; s += 2) Gear.chain(beam, s * 5.5f, 2.1f, 0, s * 5.5f, 6, 0, 0.18f);
            beams[i] = beam;
        }
        shackle = bone();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            Gear.box(shackle, "iron_block", cos(a), 0.1f, sin(a), 0.16f, 0.18f, 0.55f).rotY(-a);
        }
        rail(fence(0));
    }

    private float pace() {
        return Math.min(0.55f, stage.option("bar-speed") * stage.speed());
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public int duration() {
        return end + 10;
    }

    private float along(int i, int t) {
        return -FAR + (t - starts[i]) * pace();
    }

    private Hit bar(int i, float d) {
        float nx = sin(angle[i]), nz = cos(angle[i]);
        float px = nz * 6.3f, pz = -nx * 6.3f;
        return new Hit.Lane(nx * d - px, nz * d - pz, nx * d + px, nz * d + pz, 0.4f, 1.55f, 2.3f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t < end) hits.add(new Hit.Idle(0, 0, 9));
        for (int i = 0; i < starts.length; i++) {
            float d = along(i, t);
            if (d >= -FAR && d <= FAR) hits.add(bar(i, d));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        float rise = smooth(t / 14f);
        put(f, drum, 0, -2.5f * (1 - rise), 0);
        int since = t % drumBeat;
        int hand = (t / drumBeat) % 2;
        for (int i = 0; i < 2; i++) {
            float lift = i == hand ? smooth(since / (drumBeat * 0.6f)) : 1;
            put(f, sticks[i], -9.3f, 2.3f - 2.5f * (1 - rise), i == 0 ? -0.45f : 0.45f).rotY(Math.PI / 2)
                    .rotX(0.1 - 0.9 * lift);
        }
        if (since == drumBeat - 1 && t < end) {
            f.sound("block.note_block.basedrum", -8, 2, 0, 3f, hand == 0 ? 0.6f : 0.75f);
            f.particle("POOF", -8, 2, 0, 3, 0.3f);
        }
        if (t == stage.warn() - 16) f.notice("MARCH! Do not stop walking", 0xFFB030);
        for (int i = 0; i < starts.length; i++) {
            float d = along(i, t);
            if (t >= starts[i] - 16 && d <= FAR) {
                float shown = Math.max(-FAR, d);
                float drop = smooth((t - starts[i] + 16) / 14f);
                put(f, beams[i % beams.length], sin(angle[i]) * shown, 4 * (1 - drop), cos(angle[i]) * shown)
                        .rotY(angle[i]);
                if (t < starts[i]) mark(f, t, bar(i, -FAR), 0xAA44FF);
                if (t % 3 == 0) f.dust(0xAA44FF, sin(angle[i]) * shown, 1.9f, cos(angle[i]) * shown, 8, 2.5f, 1.1f);
            }
            if (t == starts[i] - 16) f.sound("block.bell.use", sin(angle[i]) * -FAR, 2, cos(angle[i]) * -FAR, 3f, 1.3f);
            if (t == starts[i] + (int) (FAR / pace())) f.sound("entity.player.attack.sweep", 0, 2, 0, 3f, 0.6f);
        }
        // The irons round your ankles close the longer you stand
        float still = clamp01(stage.target.still / (float) HitMath.IDLE_TICKS);
        if (t >= stage.warn() && t < end) {
            put(f, shackle, stage.target.pos.x, 0, stage.target.pos.z).scale(1.3f - still * 0.95f, 1, 1.3f - still * 0.95f)
                    .rotY(t * 0.05);
            if (still > 0.3f && t % 2 == 0) {
                f.sound("block.chain.place", stage.target.pos.x, 0.2f, stage.target.pos.z, 1.5f, 0.6f + still);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= end) return Coach.NONE;
        // Round and round a small circle, stooping as a bar comes near
        double at = Math.atan2(me.pos.x, me.pos.z) + 0.7;
        Coach go = Coach.go(sin(at) * 2, cos(at) * 2, "Keep marching");
        for (int k = 0; k <= 2; k++) {
            for (int i = 0; i < starts.length; i++) {
                float d = along(i, t + k);
                if (d < -FAR || d > FAR) continue;
                float off = me.pos.x * sin(angle[i]) + me.pos.z * cos(angle[i]) - d;
                if (Math.abs(off) < 0.95f) return go.andSneak().saying("Duck, and keep moving");
            }
        }
        return go;
    }
}
