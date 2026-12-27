package com.blockforge.chaoscraft.modes.fluffy.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import com.blockforge.chaoscraft.modes.fluffy.attacks.kit.FluffyJob;

/** A meadow of giant blooms. Gather every ball of pollen while the hive sends its squadrons through you. */
final class PollenRun extends FluffyJob {
    private static final int SQUADS = 4;

    private Bone[] stems, pollen;
    private final Tasks.Pickups orbs = new Tasks.Pickups();
    private float[][] squad;
    private int every, bees, sent;
    private float swarm, pace;

    @Override
    protected void make() {
        size = stage.size();
        int blooms = Math.round(stage.option("blooms"));
        bees = Math.round(stage.option("bees"));
        swarm = (0.6f + 0.1f * bees) * (0.85f + 0.15f * size);
        pace = Math.min(0.55f, 0.36f * stage.speed());
        // Never more squadrons in the air than there are to show
        every = Math.max(beat(stage.option("dive-every")), (int) ((22 + 28 / pace) / SQUADS) + 1);
        squad = new float[SQUADS][];

        float turn = stage.random.nextFloat() * 6.28f;
        stems = new Bone[blooms];
        pollen = new Bone[blooms];
        String[] petals = {"pink_wool", "red_wool", "purple_wool", "white_wool", "orange_wool", "light_blue_wool"};
        for (int i = 0; i < blooms; i++) {
            float[] spot = around(i, blooms, 5.5f + stage.random.nextFloat() * 5, turn);
            orbs.add(spot[0], spot[1]);
            Bone b = bone();
            stems[i] = b;
            // Huge petals flat on the ground with the stem curling up behind
            for (int p = 0; p < 6; p++) {
                double a = Math.PI * 2 * p / 6;
                b.add(FluffyShapes.box(petals[i % petals.length], sin(a) * 1.0f, 0.1f + 0.01f * p, cos(a) * 1.0f,
                        0.85f, 0.12f, 1.2f).rotY(a));
            }
            FluffyShapes.disc(b, "yellow_wool", 0, 0.2f, 0, 0.6f, 0.2f);
            float far = (float) Math.hypot(spot[0], spot[1]);
            float ox = spot[0] / far * 1.4f, oz = spot[1] / far * 1.4f;
            FluffyShapes.add(b, "lime_concrete", ox, 1.2f, oz, 0.22f, 2.4f, 0.22f);
            FluffyShapes.ball(b, petals[i % petals.length], ox, 2.6f, oz, 0.45f);
            pollen[i] = bone();
            FluffyShapes.ball(pollen[i], "ochre_froglight", 0, 0, 0, 0.34f);
        }
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("blooms") * 64 + 140);
    }

    @Override
    protected String task() {
        return "Gather every ball of pollen";
    }

    @Override
    protected void work(int t, Frame f) {
        int got = orbs.take(stage.actors);
        if (got >= 0) {
            f.sound("entity.experience_orb.pickup", orbs.x(got), 1, orbs.z(got), 3f, 1.2f);
            f.particle("WAX_ON", orbs.x(got), 1, orbs.z(got), 25, 0.7f);
        }
    }

    @Override
    protected boolean done() {
        return orbs.all();
    }

    /** A squadron that will cross the meadow straight through where you are now. */
    private void send(int t, Frame f) {
        Actor who = stage.actors.get(sent % stage.actors.size());
        float[] you = aim(who, 0.5f);
        double a = stage.random.nextDouble() * Math.PI * 2;
        float dx = sin(a), dz = cos(a);
        float x0 = you[0] - dx * 14, z0 = you[1] - dz * 14;
        int start = t + 22;
        int slot = sent++ % SQUADS;
        squad[slot] = new float[]{x0, z0, dx, dz, start};
        float v = pace, r = swarm;
        dangers.add(start, start + (int) (28 / v), k -> new Hit.Circle(x0 + dx * v * (k - start),
                z0 + dz * v * (k - start), r, 0, 2.2f));
        f.sound("block.beehive.exit", x0 * 0.5f, 2, z0 * 0.5f, 3f, 0.8f);
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 18f);
        for (int i = 0; i < stems.length; i++) {
            f.bone(stems[i]).at(orbs.x(i), -2.8f * (1 - rise), orbs.z(i));
            Frame.State orb = f.bone(pollen[i]);
            if (orbs.taken(i)) orb.hide();
            else {
                orb.at(orbs.x(i), 0.9f + sin(t * 0.14 + i) * 0.2f, orbs.z(i)).rotY(t * 0.08).scale(rise);
                if (t % 6 == i % 6) f.particle("WAX_ON", orbs.x(i), 1, orbs.z(i), 2, 0.4f);
            }
        }
        if (succeeded()) return;
        if (t >= stage.warn() - 14 && (t - stage.warn() + 14) % every == 0 && t + 40 < deadline()) send(t, f);

        for (int s = 0; s < SQUADS; s++) {
            float[] run = squad[s];
            if (run == null) continue;
            float gone = (t - run[4]) * pace;
            if (gone > 28) continue;
            float cx = run[0] + run[2] * gone, cz = run[1] + run[3] * gone;
            float yaw = (float) Math.atan2(run[2], run[3]);
            float lift = gone < 0 ? -gone * 0.12f : 0;
            for (int i = 0; i < bees; i++) {
                double a = i * 2.4 + s;
                float wide = i == 0 ? 0 : swarm * (0.35f + 0.55f * (i % 2));
                f.prop("bee" + s + "_" + i, "mob:bee", cx + sin(a) * wide,
                        0.6f + lift + 0.5f * (i % 3) + sin(t * 0.6 + i) * 0.15f, cz + cos(a) * wide, yaw, 1.5f);
            }
            if (gone < 0 && t % 4 == 0) {
                f.warn(new Hit.Lane(run[0], run[1], run[0] + run[2] * 28, run[1] + run[3] * 28, swarm * 2, 0, 2.2f),
                        0xFFB000);
            }
            if (gone >= 0 && t % 2 == 0) f.particle("CRIT", cx, 0.8f, cz, 6, swarm * 0.6f);
            if (t == (int) run[4]) f.sound("entity.bee.loop_aggressive", cx, 1, cz, 3f, 1.2f);
        }
        if (t % 8 == 0) f.particle("SPORE_BLOSSOM_AIR", 0, 3, 0, 14, 6);
    }

    @Override
    protected Coach job(int t, Actor me) {
        return orbs.coach(me, "Grab the pollen");
    }
}
