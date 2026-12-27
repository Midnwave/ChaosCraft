package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A gibbet cage trails you from a crane, unlocking one latch at a time in its own good time. It falls on the
 * third clank, on wherever you are heading then. Bolt too soon and it simply follows: wait for the third.
 */
public class PatientGibbet extends Reflex {
    private int fall;
    private int[] starts;
    private int[][] clank;
    private int[] dud;
    private float[][] at;
    private float radius, x, z;
    private Bone cage, spikes;
    private Bone[] chain;
    private final Bone[] lamps = new Bone[3], dark = new Bone[3];

    @Override
    protected void build() {
        int drops = Math.round(stage.option("drops"));
        fall = beat(stage.option("fall-ticks"), 17);
        radius = 1.5f * clampSize(0.85f, 1.15f);
        starts = new int[drops];
        clank = new int[drops][3];
        dud = new int[drops];
        at = new float[drops][];
        int when = stage.warn();
        for (int i = 0; i < drops; i++) {
            starts[i] = when;
            clank[i][0] = when + beat(8 + stage.random.nextInt(8), 6);
            clank[i][1] = clank[i][0] + beat(9 + stage.random.nextInt(14), 7);
            clank[i][2] = clank[i][1] + beat(9 + stage.random.nextInt(22), 7);
            int gap = clank[i][2] - clank[i][1];
            dud[i] = gap >= 14 && stage.random.nextBoolean() ? clank[i][1] + gap / 2 : -1;
            when = clank[i][2] + fall + beat(16, 14);
        }
        cage = bone();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            Gear.box(cage, "iron_block", cos(a) * radius, 1.3f, sin(a) * radius, 0.14f, 2.4f, 0.14f);
        }
        Gear.ring(cage, "polished_blackstone", radius, 16, 0.26f, 0.28f, 0.2f);
        Gear.ring(cage, "polished_blackstone", radius, 16, 0.26f, 0.28f, 2.5f);
        Gear.ring(cage, "netherite_block", radius * 0.55f, 10, 0.2f, 0.2f, 3.0f);
        for (int i = 0; i < 6; i++) {
            double a = Math.PI * 2 * i / 6;
            Gear.beam(cage, "iron_block", cos(a) * radius, 2.55f, sin(a) * radius, 0, 3.3f, 0, 0.12f);
        }
        spikes = bone();
        for (int i = 0; i < 9; i++) {
            double a = Math.PI * 2 * i / 8;
            float r = i == 8 ? 0 : radius * 0.62f;
            Gear.box(spikes, "netherite_block", cos(a) * r, 0, sin(a) * r, 0.18f, 0.6f, 0.18f).rotY(Math.PI / 4);
        }
        for (int i = 0; i < 3; i++) {
            double a = -Math.PI / 2 + (i - 1) * 0.55;
            float lx = cos(a) * radius * 1.05f, lz = sin(a) * radius * 1.05f;
            lamps[i] = bone();
            Gear.box(lamps[i], "shroomlight", lx, 2.8f, lz, 0.36f, 0.36f, 0.36f).glow(0xFF4020);
            dark[i] = bone();
            Gear.box(dark[i], "black_concrete", lx, 2.8f, lz, 0.3f, 0.3f, 0.3f);
        }
        chain = rope(8, 0.55f);
    }

    @Override
    public int duration() {
        return clank[clank.length - 1][2] + fall + 20;
    }

    private int lands(int i) {
        return clank[i][2] + fall;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < starts.length; i++) {
            if (at[i] != null && t >= lands(i) && t < lands(i) + 3) {
                hits.add(new Hit.Circle(at[i][0], at[i][1], radius, 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int i = 0;
        while (i < starts.length - 1 && t >= starts[i + 1]) i++;
        if (t == 0) {
            x = stage.target.pos.x;
            z = stage.target.pos.z;
        }
        if (t == clank[i][2]) {
            at[i] = ahead(fall + 1);
            replan();
        }
        boolean loose = at[i] != null && t >= clank[i][2] && t < lands(i) + 8;
        float tx = loose ? at[i][0] : stage.target.pos.x;
        float tz = loose ? at[i][1] : stage.target.pos.z;
        x += (tx - x) * (loose ? 0.5f : 0.3f);
        z += (tz - z) * (loose ? 0.5f : 0.3f);
        float u = loose ? clamp01((t - clank[i][2]) / (float) fall) : 0;
        float back = smooth((t - lands(i) - 6) / 8f);
        float y = 5.5f * (1 - u * u * u * (1 - back)) + 6 * (1 - smooth(t / 20f));
        float sway = loose ? 0 : 0.08f * sin(t * 0.11);
        put(f, cage, x, y, z).rotZ(sway);
        put(f, spikes, x, y + 0.1f, z);
        stretch(f, chain, x, y + 3.3f, z, x, 12, z);
        for (int k = 0; k < 3; k++) {
            boolean lit = t >= clank[i][k] && t < lands(i) + 6;
            put(f, lit ? lamps[k] : dark[k], x, y, z);
            if (t == clank[i][k]) {
                f.sound("block.anvil.land", x, y, z, 2f + k * 0.5f, 1.0f + k * 0.35f);
                f.sound("block.iron_trapdoor.open", x, y, z, 3f, 0.6f + k * 0.2f);
                f.particle("CRIT", x, y + 2.8f, z, 10, 0.5f);
            }
        }
        // A rusty catch that only sounds like the third
        if (t == dud[i]) {
            f.sound("block.chain.hit", x, y, z, 2.5f, 0.5f);
            f.particle("SMOKE", x, y + 2.8f, z, 8, 0.3f);
        }
        if (!loose && t % 6 == 0) f.sound("block.chain.step", x, y + 3, z, 1.2f, 0.6f);
        if (loose && t < lands(i)) mark(f, t, new Hit.Circle(tx, tz, radius, 0, 3), 0xFF3020);
        if (t == lands(i)) {
            f.sound("item.mace.smash_ground_heavy", tx, 0.5f, tz, 3f, 0.8f);
            f.particle("EXPLOSION", tx, 0.4f, tz, 3, 0.8f);
            f.particle("DUST_PLUME", tx, 0.2f, tz, 30, radius);
        }
    }

    @Override
    public int immunityTicks() {
        return 20;
    }
}
