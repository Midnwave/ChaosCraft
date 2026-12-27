package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Each hammer blow has an echo. Get out from under the blow, then jump straight back into its crater, the one
 * spot the ring of the anvil passes by. Out, in, out, in.
 */
public class HammerEcho extends Reflex {
    private static final int SEGMENTS = 24;

    private int windup, echo, cycle;
    private int[] starts;
    private float[][] at;
    private float[] facing;
    private float radius;
    private Bone haft, head, crater, safe;
    private final Bone[] ring = new Bone[SEGMENTS];

    @Override
    protected void build() {
        int blows = Math.round(stage.option("blows"));
        windup = beat(17, 16);
        echo = beat(stage.option("echo-ticks"), 17);
        cycle = windup + echo + beat(15, 12);
        radius = 1.8f * clampSize(0.85f, 1.15f);
        starts = new int[blows];
        at = new float[blows][];
        facing = new float[blows];
        for (int i = 0; i < blows; i++) {
            starts[i] = stage.warn() + i * cycle;
            facing[i] = (float) (stage.random.nextDouble() * Math.PI * 2);
        }
        haft = bone();
        Gear.box(haft, "dark_oak_log", 0, 0, -3.2f, 0.55f, 0.55f, 6.4f);
        Gear.box(haft, "iron_block", 0, 0, -0.9f, 0.75f, 0.75f, 0.35f);
        Gear.box(haft, "iron_block", 0, 0, -6.4f, 0.8f, 0.8f, 0.5f);
        head = bone();
        Gear.box(head, "netherite_block", 0, 0, 0, radius * 1.3f, radius * 1.7f, radius * 1.3f);
        Gear.box(head, "iron_block", 0, -radius * 0.9f, 0, radius * 1.45f, 0.3f, radius * 1.45f);
        Gear.box(head, "iron_block", 0, radius * 0.9f, 0, radius * 1.45f, 0.3f, radius * 1.45f);
        Gear.box(head, "gold_block", 0, 0, radius * 0.68f, 0.5f, 0.5f, 0.1f).rotZ(Math.PI / 4);
        crater = bone();
        for (int i = 0; i < 14; i++) {
            double a = Math.PI * 2 * i / 14;
            Gear.box(crater, "cobblestone", cos(a) * radius, 0.1f, sin(a) * radius, 0.5f, 0.24f, 0.45f).rotY(-a * 1.7);
        }
        Gear.disc(crater, "blackstone", radius * 0.9f, 0.05f, 0.02f);
        safe = bone();
        Gear.ring(safe, "lime_concrete", radius * 0.68f, 18, 0.16f, 0.08f, 0.12f);
        for (int i = 0; i < SEGMENTS; i++) {
            ring[i] = bone();
            Gear.box(ring[i], "iron_block", 0, 0.3f, 0, 0.3f, 0.5f, 1);
            Gear.box(ring[i], "purple_concrete", 0, 1.5f, 0, 0.16f, 0.2f, 1);
        }
    }

    @Override
    public int duration() {
        return starts[starts.length - 1] + windup + echo + 22;
    }

    private int blow(int i) {
        return starts[i] + windup;
    }

    private float wave(int i, int t) {
        return radius + 0.15f + (t - blow(i) - echo) * 0.9f;
    }

    private boolean ringing(int i, int t) {
        return at[i] != null && t >= blow(i) + echo && t < blow(i) + echo + 10;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            if (at[i] != null && t >= blow(i) && t < blow(i) + 3) {
                hits.add(new Hit.Circle(at[i][0], at[i][1], radius, 0, 3));
            }
            if (ringing(i, t)) hits.add(new Hit.Ring(at[i][0], at[i][1], wave(i, t), 0.5f, 0, 2.6f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int i = 0;
        while (i < starts.length - 1 && t >= starts[i + 1]) i++;
        if (t == starts[i]) {
            at[i] = ahead(windup + 1);
            replan();
            f.sound("block.chain.break", at[i][0], 5, at[i][1], 2.5f, 0.5f);
        }
        if (at[i] == null) return;
        float x = at[i][0], z = at[i][1];
        int since = t - blow(i);
        if (t >= starts[i]) {
            // The hammer swings up and back, hangs, then drops; its pivot is behind the spot
            float raise = smooth((t - starts[i]) / (windup * 0.6f));
            float fall = clamp01((since + 3) / 3f);
            float lift = smooth((since - 6) / 8f);
            double tilt = 1.25 * raise * (1 - fall * fall) + 0.8 * lift;
            float px = x - sin(facing[i]) * 6.4f, pz = z - cos(facing[i]) * 6.4f;
            float py = radius * 1.05f;
            float out = cos(tilt) * 6.4f;
            float hx = px + sin(facing[i]) * out, hz = pz + cos(facing[i]) * out;
            float hy = py + sin(tilt) * 6.4f;
            if (since < 16) {
                put(f, head, hx, hy, hz).rotY(facing[i]).rotX(-tilt);
                put(f, haft, hx, hy, hz).rotY(facing[i]).rotX(-tilt);
            }
        }
        if (since < 0) mark(f, t, new Hit.Circle(x, z, radius, 0, 3), 0xFF3020);
        if (since == 0) {
            f.sound("item.mace.smash_ground_heavy", x, 0.3f, z, 3f, 0.6f);
            f.sound("block.anvil.land", x, 0.3f, z, 2f, 0.5f);
            f.particle("EXPLOSION", x, 0.3f, z, 4, 1f);
            f.notice("Back into the crater!", 0x40FF60);
        }
        if (since >= 0 && since < echo + 10) put(f, crater, x, 0, z);
        if (since >= 2 && since < echo) {
            put(f, safe, x, 0, z).scale(1 + 0.08f * sin(t * 0.7));
            if (t % 4 == 0) mark(f, t, new Hit.Ring(x, z, radius - 0.45f, 0.2f, 0, 0.5f), 0x40FF60);
            int left = echo - since;
            if (left % 6 == 0) f.sound("block.note_block.bell", x, 1, z, 2.5f, 0.7f + 0.9f * (1 - left / (float) echo));
        }
        if (ringing(i, t)) {
            float r = wave(i, t);
            float length = (float) (Math.PI * 2 * r / SEGMENTS) * 1.05f;
            for (int k = 0; k < SEGMENTS; k++) {
                double a = Math.PI * 2 * k / SEGMENTS;
                put(f, ring[k], x + cos(a) * r, 0, z + sin(a) * r).rotY(-a).scale(1, 1, length);
            }
            if (t == blow(i) + echo) {
                f.sound("block.bell.resonate", x, 1, z, 3f, 1.2f);
                f.sound("block.anvil.use", x, 1, z, 3f, 0.7f);
                f.particle("CRIT", x, 1.2f, z, 30, radius);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
