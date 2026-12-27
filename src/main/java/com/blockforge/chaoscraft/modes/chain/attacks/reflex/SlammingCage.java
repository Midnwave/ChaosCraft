package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A round cage drops over you with its door standing open. Find the door and get through before it swings
 * shut, because a moment later the floor inside bursts into spikes.
 */
public class SlammingCage extends Reflex {
    private static final int BARS = 28, FALL = 10;
    private static final float WIDE = 0.62f;

    private int door;
    private int[] starts;
    private float[] gap;
    private float[][] at;
    private float radius;
    private final Bone[] bars = new Bone[BARS];
    private Bone top, spikes, frame;

    @Override
    protected void build() {
        int cages = Math.round(stage.option("cages"));
        door = beat(stage.option("door-ticks"), 32);
        radius = 3.0f * clampSize(0.85f, 1.15f);
        starts = new int[cages];
        gap = new float[cages];
        at = new float[cages][];
        int when = stage.warn() - FALL;
        for (int i = 0; i < cages; i++) {
            starts[i] = when;
            gap[i] = (float) (stage.random.nextDouble() * Math.PI * 2);
            when += FALL + door + 22;
        }
        for (int i = 0; i < BARS; i++) {
            bars[i] = bone();
            Gear.box(bars[i], "iron_block", 0, 1.5f, 0, 0.15f, 3.0f, 0.15f);
            Gear.box(bars[i], "netherite_block", 0, 0.12f, 0, 0.32f, 0.24f, 0.32f);
        }
        top = bone();
        Gear.ring(top, "polished_blackstone", radius, BARS, 0.34f, 0.34f, 3.1f);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            Gear.chain(top, cos(a) * radius, 3.2f, sin(a) * radius, 0, 4.8f, 0, 0.16f);
        }
        Gear.chain(top, 0, 4.8f, 0, 0, 9, 0, 0.26f);
        spikes = bone();
        for (int r = 1; r <= 3; r++) {
            for (int i = 0; i < r * 5; i++) {
                double a = Math.PI * 2 * i / (r * 5) + r;
                Gear.stake(spikes, cos(a) * radius * r / 3.6f, sin(a) * radius * r / 3.6f, 1.5f);
            }
        }
        frame = bone();
        Gear.box(frame, "gold_block", 0, 0.06f, 0, 0.35f, 0.1f, 1.1f).glow(0x40FF60);
        Gear.box(frame, "gold_block", 0, 0.06f, 0.55f, 0.8f, 0.1f, 0.35f).rotY(Math.PI / 4);
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + FALL + door + 20;
    }

    private int lands(int i) {
        return starts[i] + FALL;
    }

    private int bursts(int i) {
        return starts[i] + FALL + door;
    }

    private float halfDoor(int i, int t) {
        float u = (t - lands(i)) / (float) door;
        return lerp(WIDE, 0.03f, clamp01((u - 0.65f) / 0.35f));
    }

    private Hit walls(int i, float half) {
        return new Hit.Sector(at[i][0], at[i][1], radius - 0.2f, radius + 0.2f, gap[i] + half,
                gap[i] + (float) (Math.PI * 2) - half, 0, 3);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            if (at[i] == null || t < lands(i) || t >= bursts(i) + 3) continue;
            hits.add(walls(i, halfDoor(i, t)));
            if (t >= bursts(i)) hits.add(new Hit.Circle(at[i][0], at[i][1], radius - 0.25f, 0, 2.5f));
        }
        return hits;
    }

    private int current(int t) {
        for (int i = 0; i < starts.length; i++) {
            if (t >= starts[i] && t < bursts(i) + 10) return i;
        }
        return -1;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int i = current(t);
        if (i < 0) return;
        if (t == starts[i]) {
            at[i] = ahead(FALL);
            // The door is never on the side you were already heading for
            float vx = stage.target.velocity.x, vz = stage.target.velocity.z;
            if (Math.hypot(vx, vz) > 0.1) {
                gap[i] = (float) (Math.atan2(vx, vz) + Math.PI + (stage.random.nextDouble() - 0.5) * 2.4);
            }
            replan();
            f.sound("block.chain.break", at[i][0], 6, at[i][1], 3f, 0.5f);
        }
        if (at[i] == null) return;
        float x = at[i][0], z = at[i][1];
        float u = clamp01((t - starts[i]) / (float) FALL);
        float y = 8 * (1 - u * u) + 6 * smooth((t - bursts(i) - 3) / 7f);
        float half = halfDoor(i, t);
        put(f, top, x, y, z);
        for (int b = 0; b < BARS; b++) {
            double a = Math.PI * 2 * b / BARS;
            float off = Math.abs(wrap(a - gap[i]));
            // The door's bars are slid back against the frame until they swing across
            if (off < half) continue;
            put(f, bars[b], x + sin(a) * radius, y, z + cos(a) * radius).rotY(a);
        }
        put(f, frame, x + sin(gap[i]) * (radius + 0.3f), 0, z + cos(gap[i]) * (radius + 0.3f)).rotY(gap[i]);
        if (t < lands(i)) {
            mark(f, t, new Hit.Ring(x, z, radius, 0.4f, 0, 0.5f), 0xFF3020);
        } else if (t < bursts(i)) {
            mark(f, t, new Hit.Circle(x, z, radius - 0.25f, 0, 2.5f), 0xFF8800);
            if (t % 3 == 0) {
                f.dust(0x40FF60, x + sin(gap[i]) * radius, 1.2f, z + cos(gap[i]) * radius, 8, 0.4f, 1.2f);
            }
            int left = bursts(i) - t;
            if (left % (left > 12 ? 8 : 3) == 0) f.sound("block.note_block.hat", x, 1, z, 2f, 1.2f);
        }
        float up = smooth((t - bursts(i) + 1) / 2f) * (1 - smooth((t - bursts(i) - 6) / 4f));
        if (up > 0.01f) put(f, spikes, x, 0, z).scale(1, up, 1);
        if (t == lands(i)) {
            f.sound("block.anvil.land", x, 1, z, 3f, 0.5f);
            f.particle("POOF", x, 0.2f, z, 30, radius);
            f.notice("Out through the door!", 0x40FF60);
        }
        if (t == lands(i) + (int) (door * 0.65f)) f.sound("block.iron_door.close", x, 1, z, 3f, 0.6f);
        if (t == bursts(i)) {
            f.sound("item.trident.hit_ground", x, 0.5f, z, 3f, 0.5f);
            f.particle("CRIT", x, 0.8f, z, 60, radius * 0.6f);
        }
    }

    @Override
    public int immunityTicks() {
        return 20;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = current(t);
        if (i < 0 || at[i] == null || t >= bursts(i) + 3) return Coach.NONE;
        float dx = me.pos.x - at[i][0], dz = me.pos.z - at[i][1];
        float far = (float) Math.hypot(dx, dz);
        if (far > radius + 0.5f) return Coach.NONE;
        float gx = sin(gap[i]), gz = cos(gap[i]);
        float along = dx * gx + dz * gz, across = Math.abs(dx * gz - dz * gx);
        boolean lined = far < 0.6f || (along > 0 && across < 0.35f);
        float out = lined ? radius + 1.4f : Math.max(0.3f, Math.min(far, radius - 1.3f));
        return Coach.run(at[i][0] + gx * out, at[i][1] + gz * out, "Through the door");
    }
}
