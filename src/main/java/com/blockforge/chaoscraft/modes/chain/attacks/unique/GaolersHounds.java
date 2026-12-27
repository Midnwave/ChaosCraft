package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The gaoler slips his hounds. They go for whoever clanks the most and run faster the more they hear.
 * Stand beyond an empty kennel so a hound runs through it, and the gate drops behind them.
 */
public class GaolersHounds extends CellTask {
    private static final float KENNELS = 6, START = 10.5f;

    private int hounds, caught, released;
    private float[][] kennel, at;
    private float[] yaw;
    private int[] inKennel, shutAt, loosedAt;
    private Bone[] den, door;
    private Bone gaoler;
    private int nextLoose;

    @Override
    protected void make() {
        hounds = Math.round(stage.option("hounds"));
        double turned = stage.random.nextDouble() * Math.PI * 2;
        kennel = new float[hounds][];
        at = new float[hounds][];
        yaw = new float[hounds];
        inKennel = new int[hounds];
        shutAt = new int[hounds];
        loosedAt = new int[hounds];
        den = new Bone[hounds];
        door = new Bone[hounds];
        for (int i = 0; i < hounds; i++) {
            double a = turned + Math.PI * 2 * i / hounds;
            kennel[i] = new float[]{sin(a) * KENNELS, cos(a) * KENNELS, (float) a};
            double b = a + Math.PI / hounds;
            at[i] = new float[]{sin(b) * START, cos(b) * START, -1};
            inKennel[i] = -1;
            den[i] = bone();
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int sz = -1; sz <= 1; sz += 2) Irons.post(den[i], sx * 1.15f, sz * 1.15f, 1.9f, 0.2f);
                Irons.beam(den[i], "polished_blackstone", sx * 1.15f, 1.9f, -1.15f, sx * 1.15f, 1.9f, 1.15f, 0.2f);
            }
            Irons.box(den[i], "dark_oak_planks", 0, 2.1f, 0, 2.7f, 0.2f, 2.7f);
            Irons.box(den[i], "hay_block", 0, 0.04f, 0, 1.8f, 0.08f, 1.8f);
            door[i] = bone();
            for (int sz = -1; sz <= 1; sz += 2) Irons.bars(door[i], -1.0f, sz * 1.15f, 1.0f, sz * 1.15f, 1.7f, 0.4f);
            Irons.bars(door[i], -1.15f, -1.0f, -1.15f, 1.0f, 1.7f, 0.4f);
            Irons.bars(door[i], 1.15f, -1.0f, 1.15f, 1.0f, 1.7f, 0.4f);
        }
        gaoler = bone();
        Irons.warder(gaoler, 1.15f);
        nextLoose = stage.warn();
    }

    @Override
    protected int window() {
        return real(150 + hounds * 130);
    }

    @Override
    protected String task() {
        return "Lead each hound into a kennel!";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private Actor prey() {
        Actor most = stage.target;
        for (Actor actor : stage.actors) if (stage.stacks(actor) > stage.stacks(most)) most = actor;
        return most;
    }

    private float speed() {
        float base = stage.option("hound-speed") + 0.01f * Math.min(2, stage.stacks(prey()));
        // Slower than this and they would never reach a kennel before time is up
        return Math.max(0.09f, Math.min(0.15f, base * stage.speed()));
    }

    private boolean loose(int i) {
        return i < released && inKennel[i] < 0;
    }

    private boolean taken(int k) {
        for (int i = 0; i < hounds; i++) if (inKennel[i] == k) return true;
        return false;
    }

    private float[] houndAt(int i, int ahead) {
        Actor prey = prey();
        float dx = prey.pos.x - at[i][0], dz = prey.pos.z - at[i][1];
        float far = (float) Math.hypot(dx, dz);
        float go = Math.min(far, speed() * ahead);
        return far < 0.01f ? new float[]{at[i][0], at[i][1]} : new float[]{at[i][0] + dx / far * go, at[i][1] + dz / far * go};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        // The next hound is let go when the last is kennelled, or if you dawdle
        if (released < hounds && (t >= nextLoose || released == caught)) {
            loosedAt[released] = t;
            f.sound("entity.wolf.big_growl", at[released][0], 1, at[released][1], 4f, 0.7f);
            f.sound("block.chain.break", at[released][0], 1, at[released][1], 3f, 0.8f);
            released++;
            nextLoose = t + pace(150);
        }
        for (int i = 0; i < hounds; i++) {
            if (!loose(i) || t - loosedAt[i] < 12) continue;
            float[] next = houndAt(i, 1);
            yaw[i] = (float) Math.atan2(next[0] - at[i][0], next[1] - at[i][1]);
            for (int j = 0; j < hounds; j++) {
                if (j == i || !loose(j)) continue;
                float dx = next[0] - at[j][0], dz = next[1] - at[j][1];
                float near = (float) Math.hypot(dx, dz);
                if (near < 1.1f && near > 0.01f) {
                    next[0] += dx / near * 0.04f;
                    next[1] += dz / near * 0.04f;
                }
            }
            at[i][0] = next[0];
            at[i][1] = next[1];
            for (int k = 0; k < hounds; k++) {
                if (taken(k) || Math.hypot(at[i][0] - kennel[k][0], at[i][1] - kennel[k][1]) > 0.9f) continue;
                boolean occupied = false;
                for (Actor actor : stage.actors) occupied |= actor.distanceXZ(kennel[k][0], kennel[k][1]) < 1.7f;
                if (occupied) continue;
                inKennel[i] = k;
                shutAt[k] = t;
                at[i][0] = kennel[k][0];
                at[i][1] = kennel[k][1];
                caught++;
                f.sound("block.iron_door.close", at[i][0], 1, at[i][1], 3f, 0.6f);
                f.particle("EXPLOSION", at[i][0], 0.6f, at[i][1], 2, 0.6f);
                break;
            }
        }
    }

    @Override
    protected boolean done() {
        return caught >= hounds;
    }

    @Override
    protected void sweeps(int t, List<Hit> out) {
        for (int i = 0; i < hounds; i++) {
            if (!loose(i) || now - loosedAt[i] < 12) continue;
            float[] p = houndAt(i, Math.max(0, t - now));
            out.add(new Hit.Circle(p[0], p[1], 0.55f, 0, 1.6f));
        }
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -4 * (1 - rise);
        for (int k = 0; k < hounds; k++) {
            f.bone(den[k]).at(kennel[k][0], sink, kennel[k][1]).rotY(kennel[k][2]);
            float shut = taken(k) ? smooth((t - shutAt[k]) / 4f) : 0;
            f.bone(door[k]).at(kennel[k][0], 2.0f * (1 - shut) + sink, kennel[k][1]).rotY(kennel[k][2])
                    .scale(1, 0.15f + 0.85f * shut, 1);
        }
        for (int i = 0; i < hounds; i++) {
            boolean trapped = inKennel[i] >= 0;
            float x = at[i][0], z = at[i][1];
            float facing = i >= released ? (float) Math.atan2(-x, -z) : trapped ? kennel[inKennel[i]][2] + 3.14f : yaw[i];
            f.prop("hound" + i, "mob:wolf", x, i >= released ? sink : 0, z, facing, 1.7f);
            if (loose(i) && t % 3 == 0) f.dust(0xFF2020, x, 1.3f, z, 3, 0.15f, 1.2f);
            if (loose(i) && t % 23 == i * 7 % 23) f.sound("entity.wolf.growl", x, 1, z, 2f, 0.6f);
            if (trapped && t % 30 == 0 && !succeeded()) f.sound("entity.wolf.sad_growl", x, 1, z, 1.5f, 0.8f);
        }
        f.bone(gaoler).at(0, sink, 11.4f).rotY(Math.PI);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn() || !me.id.equals(prey().id)) return Coach.NONE;
        int hound = -1;
        for (int i = 0; i < hounds; i++) {
            if (loose(i) && (hound < 0 || me.distanceXZ(at[i][0], at[i][1]) < me.distanceXZ(at[hound][0], at[hound][1]))) {
                hound = i;
            }
        }
        if (hound < 0) return Coach.NONE;
        float bestX = 0, bestZ = 0, best = 1e9f;
        for (int k = 0; k < hounds; k++) {
            if (taken(k)) continue;
            float dx = kennel[k][0] - at[hound][0], dz = kennel[k][1] - at[hound][1];
            float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
            float x = kennel[k][0] + dx / far * 3.2f, z = kennel[k][1] + dz / far * 3.2f;
            float out = (float) Math.hypot(x, z);
            if (out > 11.3f) {
                x *= 11.3f / out;
                z *= 11.3f / out;
            }
            float cost = me.distanceXZ(x, z) + far * 0.5f;
            if (cost < best) {
                best = cost;
                bestX = x;
                bestZ = z;
            }
        }
        return Coach.run(bestX, bestZ, "Put a kennel between you");
    }
}
