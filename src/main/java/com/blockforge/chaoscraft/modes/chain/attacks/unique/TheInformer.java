package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A chain gang marches round you, every convict in step but one: the warders' informer never learned the
 * march. Punch them and nobody else, then find their replacement, while the overseer's whip lays lines
 * across the yard.
 */
public class TheInformer extends CellTask {
    private static final int SIZE = 6;
    private static final float ROUND = 5.8f;

    private final Convict[] gang = new Convict[SIZE];
    private final Bone[][] links = new Bone[SIZE][];
    private Bone overseer;
    private int informer, rounds, found, dir, struckAt = -100, wrong = -1;
    private float angle;
    private boolean punished, punish;
    private int nextWhip;

    @Override
    protected void make() {
        rounds = Math.round(stage.option("rounds"));
        informer = stage.random.nextInt(SIZE);
        dir = stage.random.nextBoolean() ? 1 : -1;
        angle = stage.random.nextFloat() * 6.283f;
        nextWhip = stage.warn() + pace(60);
        for (int i = 0; i < SIZE; i++) {
            gang[i] = new Convict(this::bone, "black_concrete");
            links[i] = Irons.rope(this::bone, 3, 0.12f);
        }
        overseer = bone();
        Irons.warder(overseer, 1.1f);
    }

    @Override
    protected int window() {
        return real(100 + rounds * 110);
    }

    @Override
    protected String task() {
        return "Punch the one out of step!";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float[] at(int i, float from) {
        double a = from + Math.PI * 2 * i / SIZE;
        return new float[]{sin(a) * ROUND, cos(a) * ROUND};
    }

    private float turnRate() {
        return dir * stage.option("march-speed") * Math.min(1.4f, stage.speed()) / ROUND;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        angle += turnRate();
        for (int i = 0; i < SIZE; i++) {
            float[] p = at(i, angle);
            f.target("convict" + i, p[0], 1.2f, p[1], 0.7f);
        }
        if (punish) {
            load(f);
            f.sound("entity.villager.no", 0, 2, 0, 3f, 0.6f);
            punish = false;
        }
        if (t >= nextWhip) {
            double a = stage.random.nextDouble() * Math.PI;
            float x = stage.target.pos.x, z = stage.target.pos.z;
            strike(new Hit.Lane(x - sin(a) * 9, z - cos(a) * 9, x + sin(a) * 9, z + cos(a) * 9, 1.3f * size(), 0, 2.4f),
                    t, lead(), 4);
            nextWhip = t + pace(stage.option("whip-ticks"));
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (now - struckAt < 12 || !id.startsWith("convict")) return;
        int which = Integer.parseInt(id.substring(7));
        struckAt = now;
        if (which != informer) {
            wrong = which;
            if (!punished) punish = punished = true;
            return;
        }
        found++;
        wrong = -1;
        dir = -dir;
        informer = (informer + 1 + stage.random.nextInt(SIZE - 1)) % SIZE;
    }

    @Override
    protected boolean done() {
        return found >= rounds;
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float beat = t * 0.28f;
        for (int i = 0; i < SIZE; i++) {
            float[] p = at(i, angle);
            float yaw = (float) (angle + Math.PI * 2 * i / SIZE + dir * Math.PI / 2);
            // The informer lifts the other leg from everyone else
            float stride = sin(beat + (i == informer && !succeeded() ? Math.PI : 0));
            float y = -2.4f * (1 - rise) - (succeeded() && i == informer ? (t - succeededAt()) * 0.12f : 0);
            gang[i].pose(f, p[0], y, p[1], yaw, stride);
            float[] q = at((i + 1) % SIZE, angle);
            Irons.stretch(f, links[i], p[0], y + 0.9f, p[1], q[0], y + 0.9f, q[1]);
        }
        double watch = -angle * 0.4;
        f.bone(overseer).at(sin(watch) * 9.2f, -3.4f * (1 - rise), cos(watch) * 9.2f).rotY(watch + Math.PI);
        if (t >= stage.warn() && t % 9 == 0 && !succeeded()) f.sound("block.chain.step", 0, 1, 0, 3f, 0.7f);
        if (t == struckAt + 1) {
            float[] p = at(wrong >= 0 ? wrong : informer, angle);
            if (wrong >= 0) f.particle("ANGRY_VILLAGER", p[0], 2.2f, p[1], 6, 0.3f);
            else f.sound("entity.player.attack.crit", 0, 2, 0, 3f, 0.8f);
        }
        if (wrong >= 0 && t < struckAt + 20 && t % 3 == 0) {
            float[] p = at(wrong, angle);
            f.dust(0xFF2020, p[0], 2.4f, p[1], 5, 0.2f, 1.4f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        float[] soon = at(informer, angle + turnRate() * 8);
        float[] here = at(informer, angle);
        Coach go = Coach.run(soon[0] * 0.62f, soon[1] * 0.62f, "That one is out of step").lookingAt(here[0], here[1]);
        return me.distanceXZ(here[0], here[1]) <= 3.6f && t - struckAt >= 12 ? go.striking("convict" + informer) : go;
    }
}
