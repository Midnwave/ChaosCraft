package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A heart the size of a hut hangs in a cage of ribs and beats. Burst the clots its veins drink from
 * before it goes. Each beat rolls a low wave over the floor, and it spits where you stand.
 */
public class RotHeart extends BlightJob {
    private static final float HZ = 6, HY = 4.6f;

    private final Tasks.WeakPoints clots = new Tasks.WeakPoints();
    private Bone heart, gantry;
    private Bone[] veins, knots, waves;
    private float[][] spot;
    private int nodes, health, beat, spit;

    @Override
    protected void make() {
        nodes = Math.round(stage.option("clots"));
        health = Math.round(stage.option("clot-health"));
        beat = Math.max(15, ticks(stage.option("beat-ticks")));
        spit = Math.max(notice() + 10, ticks(stage.option("spit-ticks")));

        gantry = bone();
        for (int i = -1; i <= 1; i++) {
            float z = HZ + i * 1.7f;
            for (int side = -1; side <= 1; side += 2) {
                gantry.add(Rot.beam("bone_block", side * 3.4f, 0, z, side * 3.1f, 5.4f, z, 0.55f));
                gantry.add(Rot.beam("bone_block", side * 3.1f, 5.4f, z, side * 1.4f, 7.6f, z, 0.45f));
                gantry.add(Rot.beam("stripped_pale_oak_log", side * 1.4f, 7.6f, z, 0, 8.1f, z, 0.35f));
            }
        }
        gantry.add(Rot.beam("bone_block", 0, 8.1f, HZ - 2.2f, 0, 8.1f, HZ + 2.2f, 0.5f));

        heart = bone();
        Rot.orb(heart, "nether_wart_block", -0.55f, 0.25f, 0, 1.25f);
        Rot.orb(heart, "red_mushroom_block", 0.65f, 0.4f, 0, 1.05f);
        Rot.orb(heart, "crimson_hyphae", 0.1f, -0.75f, 0, 0.95f);
        heart.add(Rot.beam("crimson_stem", -0.6f, 1.2f, 0, -0.9f, 3.3f, 0, 0.45f));
        heart.add(Rot.beam("crimson_stem", 0.6f, 1.2f, 0, 1.1f, 3.3f, 0.2f, 0.35f));
        heart.add(Rot.beam("warped_stem", 0, 1.3f, 0, 0, 3.4f, -0.2f, 0.3f));
        for (int i = 0; i < 5; i++) {
            float x = -0.9f + i * 0.45f;
            heart.add(Rot.box("sculk", x, 0.5f - Math.abs(x) * 0.5f, -1.25f, 0.25f, 0.9f, 0.2f).rotZ(x * 0.5));
        }

        spot = new float[nodes][];
        veins = new Bone[nodes];
        knots = new Bone[nodes];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < nodes; i++) {
            spot[i] = around(i, nodes, 7.2f, turn);
            clots.add("clot" + i, spot[i][0], 1.1f, spot[i][1], 0.7f, health);
            float mx = spot[i][0] * 0.45f, mz = (spot[i][1] + HZ) * 0.5f;
            veins[i] = bone();
            veins[i].add(Rot.beam("crimson_stem", 0, HY - 1, HZ, mx, HY + 0.4f, mz, 0.24f));
            veins[i].add(Rot.beam("crimson_hyphae", mx, HY + 0.4f, mz, spot[i][0], 1.4f, spot[i][1], 0.2f));
            knots[i] = bone();
            Rot.orb(knots[i], "shroomlight", 0, 1.1f, 0, 0.45f);
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k + 0.4;
                knots[i].add(Rot.beam("nether_wart_block", sin(a) * 0.8f, 0, cos(a) * 0.8f,
                        sin(a) * 0.35f, 1.5f, cos(a) * 0.35f, 0.16f));
            }
        }
        waves = new Bone[3];
        for (int w = 0; w < 3; w++) {
            waves[w] = bone();
            Rot.hoop(waves[w], "nether_wart_block", 1, 24, 0.07f, 0.35f, 0.18f);
        }

        float speed = 0.3f * stage.speed();
        for (int start = stage.warn() + 16; start < deadline(); start += beat) {
            for (int t = 0; t < 18 / speed && start + t < deadline(); t++) {
                plan(start + t, 1, new Hit.Ring(0, HZ, 0.6f + t * speed, 0.5f * stage.size(), 0, 0.4f));
            }
        }
    }

    @Override
    protected int window() {
        return 150 + nodes * (health * 10 + 50);
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected String task() {
        return "Burst the clots. Hop each heartbeat.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() && (t - stage.warn()) % spit == 0 && t + notice() < deadline()) {
            float x = stage.target.pos.x, z = stage.target.pos.z;
            plan(t + notice(), 3, new Hit.Circle(x, z, 1.6f * stage.size(), 0, 2.4f));
            f.sound("entity.slime.squish", 0, HY, HZ, 2f, 0.5f);
        }
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        if (!succeeded()) clots.declare(f);
        int since = t - stage.warn() - 16;
        float phase = since < 0 ? 0 : (since % beat) / (float) beat;
        float thump = phase < 0.18f ? sin(phase / 0.18f * Math.PI) : 0;
        float dead = succeeded() ? smooth((t - succeededAt()) / 14f) : 0;
        float grow = smooth(t / 20f) * (1 + 0.2f * thump + 0.25f * urgency()) * (1 - 0.7f * dead);
        Rot.pose(f, heart).at(0, HY - dead * 3.2f, HZ).scale(Math.max(0.05f, grow)).rotY(0.1 * sin(t * 0.07));
        Rot.pose(f, gantry).at(0, -9 * (1 - smooth(t / 18f)), 0);
        for (int i = 0; i < nodes; i++) {
            if (clots.broken("clot" + i)) {
                f.bone(veins[i]).hide();
                f.bone(knots[i]).hide();
                continue;
            }
            Rot.pose(f, veins[i]).at(0, -6 * (1 - smooth(t / 24f)), 0);
            Rot.pose(f, knots[i]).at(spot[i][0], -2 * (1 - smooth(t / 24f)), spot[i][1])
                    .scale(1 + 0.12f * thump + 0.04f * (health - clots.health("clot" + i)));
            if (t % 8 == 0) f.particle("DAMAGE_INDICATOR", spot[i][0], 1.8f, spot[i][1], 1, 0.3f);
        }
        float speed = 0.3f * stage.speed();
        for (int w = 0; w < waves.length; w++) {
            f.bone(waves[w]).hide();
        }
        if (since >= 0 && !succeeded() && t < deadline()) {
            int slot = 0;
            for (int k = since / beat; k >= 0 && slot < waves.length; k--, slot++) {
                float r = 0.6f + (since - k * beat) * speed;
                if (r > 18) break;
                Rot.pose(f, waves[slot]).at(0, 0, HZ).scale(r, 1, r);
            }
            if (since % beat == 0) {
                f.sound("entity.warden.heartbeat", 0, HY, HZ, 3f, 0.8f);
                f.particle("DAMAGE_INDICATOR", 0, HY, HZ, 20, 1.4f);
            }
        }
        if (t % 5 == 0 && !succeeded()) f.particle("FALLING_HONEY", 0, HY - 1.6f, HZ, 4, 0.9f);
        if (succeeded() && t == succeededAt()) {
            Rot.burst(f, 0, HY - 1, HZ, 1.6f);
            f.sound("entity.warden.death", 0, HY, HZ, 3f, 1.3f);
        }
        if (t == 1) f.sound("entity.warden.emerge", 0, 2, HZ, 3f, 1.2f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        clots.strike(id, now);
    }

    @Override
    protected boolean done() {
        return clots.allBroken();
    }

    @Override
    protected Coach job(int t, Actor me) {
        return clots.coach(me, "Burst the clot");
    }
}
