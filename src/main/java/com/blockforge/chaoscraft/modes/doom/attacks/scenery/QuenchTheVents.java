package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Vents have split open round the arena. Carry ice from the cistern to each one while they lob lava
 * bombs at you and cough rings of embers across the floor.
 */
public class QuenchTheVents extends DoomJob {
    private static final float RING = 10;
    private static final int FLIGHT = 32;

    private Bone cistern;
    private Bone[] cones, caps;
    private float[][] vents;
    private Tasks.Carry carry;
    private final List<float[]> bombs = new ArrayList<>();
    private int count, quenched;
    private int[] when;

    @Override
    protected void make() {
        count = Math.round(stage.option("vents"));
        vents = new float[count][];
        cones = new Bone[count];
        caps = new Bone[count];
        when = new int[count];
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < count; i++) {
            vents[i] = around(i, count, RING, turn);
            cones[i] = bone();
            float[][] tiers = {{1.9f, 0.4f}, {1.45f, 1.1f}, {1.05f, 1.8f}, {0.75f, 2.5f}};
            for (float[] tier : tiers) band(cones[i], "blackstone", tier[0], 10, 0.75f, 0.8f, tier[1]);
            add(cones[i], Shapes.disc("magma_block", 0.7f, 0.2f, 2.6f, 3));
            caps[i] = bone();
            add(caps[i], Shapes.disc("obsidian", 0.95f, 0.5f, 2.95f, 3));
            caps[i].add(block("blue_ice", 0, 3.35f, 0, 0.7f, 0.5f, 0.7f));
        }
        cistern = bone();
        band(cistern, "polished_deepslate", 1.3f, 12, 0.4f, 0.9f, 0.45f);
        add(cistern, Shapes.disc("blue_ice", 1.2f, 0.3f, 0.3f, 3));
        for (float x : new float[]{-1.5f, 1.5f}) cistern.add(block("iron_bars", x, 1.6f, 0, 0.3f, 2.4f, 0.3f));
        cistern.add(block("iron_block", 0, 2.85f, 0, 3.3f, 0.2f, 0.2f));
        carry = next(0);
    }

    private Tasks.Carry next(int i) {
        return new Tasks.Carry(0, 5, vents[i][0] * 0.78f, vents[i][1] * 0.78f);
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return 170 + count * 130;
    }

    @Override
    protected String task() {
        return "Carry ice to every vent!";
    }

    private float bombSize() {
        return Math.min(2.8f, stage.option("bomb-size") * stage.size());
    }

    private int coughs() {
        return ticks(70);
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] bomb : bombs) {
            int land = (int) bomb[2] + FLIGHT;
            if (t >= land && t < land + 3) hits.add(new Hit.Circle(bomb[0], bomb[1], bombSize(), 0, 2.5f));
        }
        // Each vent in turn coughs a ring, so long as it still burns
        int since = t - stage.warn() - 30;
        if (since >= 0) {
            int i = (since / coughs()) % count;
            float radius = 2 + (since % coughs()) * 0.34f * stage.speed();
            if ((i >= quenched) && radius <= 22) {
                hits.add(new Hit.Ring(vents[i][0], vents[i][1], radius, 0.55f * stage.size(), 0, 0.7f));
            }
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        int every = ticks(stage.option("bombs-every"));
        if (t >= stage.warn() && (t - stage.warn()) % every == 0 && t < deadline() - FLIGHT && quenched < count) {
            float[] at = within(stage.target.pos.x, stage.target.pos.z, 0, 0, 12);
            int from = quenched + stage.random.nextInt(count - quenched);
            bombs.add(new float[]{at[0], at[1], t, from});
            f.sound("entity.generic.explode", vents[from][0], 3, vents[from][1], 1.5f, 1.6f);
        }
        if (quenched >= count) return;
        boolean had = carry.held();
        carry.update(stage.actors);
        if (!had && carry.held()) f.sound("block.glass.break", carry.x(), 1, carry.z(), 2f, 1.4f);
        if (carry.delivered()) {
            when[quenched] = t;
            float[] v = vents[quenched];
            f.sound("block.fire.extinguish", v[0], 2, v[1], 4f, 0.5f);
            f.particle("CLOUD", v[0], 3, v[1], 60, 1.2f);
            quenched++;
            if (quenched < count) carry = next(quenched);
        }
    }

    @Override
    protected boolean done() {
        return quenched >= count;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 28f);
        f.bone(cistern).at(0, -3 * (1 - rise), 5);
        for (int i = 0; i < count; i++) {
            float x = vents[i][0], z = vents[i][1];
            f.bone(cones[i]).at(x, -3.2f * (1 - rise), z);
            Frame.State cap = f.bone(caps[i]).at(x, 0, z);
            if (i >= quenched) {
                cap.hide();
                if (t % 3 == 0) {
                    f.particle("LAVA", x, 3, z, 3, 0.4f);
                    f.particle("CAMPFIRE_COSY_SMOKE", x, 3.6f, z, 1, 0.3f);
                }
                if (t % 4 == 0) f.particle("FLAME", x, 3.2f + (t % 16) / 8f, z, 4, 0.3f);
                if (i == quenched && !succeeded() && t % 6 == 0) {
                    halo(f, 0x66CCFF, x * 0.78f, z * 0.78f, 1.7f, 0.2f, 16);
                }
            } else if (t % 8 == 0) {
                f.particle("WHITE_SMOKE", x, 3.6f, z, 4, 0.5f);
            }
        }
        if (!succeeded() && t < deadline()) {
            float y = carry.held() ? 2.4f : 1.1f + sin(t * 0.15) * 0.15f;
            f.prop("ice", "item:blue_ice", carry.x(), y - 2 * (1 - rise), carry.z(), t * 0.08f, 1.5f);
            if (t % 5 == 0) f.particle("SNOWFLAKE", carry.x(), y, carry.z(), 4, 0.35f);
        }
        for (int i = 0; i < bombs.size(); i++) {
            float[] bomb = bombs.get(i);
            int since = t - (int) bomb[2];
            if (since < 0 || since > FLIGHT || succeeded()) continue;
            float[] from = vents[(int) bomb[3]];
            float u = since / (float) FLIGHT;
            float x = lerp(from[0], bomb[0], u), z = lerp(from[1], bomb[1], u), y = lerp(3, 0.5f, u) + 9 * u * (1 - u);
            f.prop("bomb" + i % 6, "item:magma_block", x, y, z, t * 0.3f, 2);
            if (since % 2 == 0) f.particle("FLAME", x, y, z, 3, 0.25f);
            if (since == FLIGHT) {
                f.particle("EXPLOSION", bomb[0], 0.5f, bomb[1], 4, 1f);
                f.particle("LAVA", bomb[0], 0.4f, bomb[1], 20, 1.2f);
                f.sound("entity.generic.explode", bomb[0], 1, bomb[1], 2.5f, 0.8f);
            }
        }
        int since = t - stage.warn() - 30;
        if (since >= 0 && !succeeded() && t < deadline()) {
            int i = (since / coughs()) % count;
            float radius = 2 + (since % coughs()) * 0.34f * stage.speed();
            if (i >= quenched && radius <= 22) {
                if (t % 2 == 0) halo(f, 0xFF5511, vents[i][0], vents[i][1], radius, 0.35f, Math.min(80, Math.round(radius * 5)));
                if (since % coughs() == 0) f.sound("block.basalt.break", vents[i][0], 1, vents[i][1], 4f, 0.5f);
            }
        }
        if (t % 20 == 0) f.sound("block.lava.ambient", 0, 1, 0, 3f, 0.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        return carry.coach(me, "Take the ice", "Quench the vent");
    }
}
