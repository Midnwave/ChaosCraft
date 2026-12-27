package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A data spike is coming and it must be split across exactly enough machines. Count the cubes in the spike
 * and the lamps on each rack: everyone goes to the one rack that is short exactly as many as you are.
 * Share it right and the sickest of you feels better.
 */
public class LoadBalancer extends DodgeScript {
    private static final float RING = 2.3f;

    private int rounds, count, think;
    private int round = -1, load, answer;
    private float[][] rack;
    private int[] lamps;
    private Bone[] racks, rings, spike;
    private Bone[][] shows;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        count = Math.round(stage.option("racks"));
        think = Math.max(Math.max(46, stage.warn() + 16), Math.round(stage.option("think-ticks") / stage.speed()));
        rack = new float[count][];
        lamps = new int[count];
        racks = new Bone[count];
        rings = new Bone[count];
        shows = new Bone[count][8];
        for (int i = 0; i < count; i++) {
            racks[i] = bone();
            Sys.rack(racks[i], 0, 0, "sea_lantern");
            rings[i] = bone();
            com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot.hoop(rings[i], "light_blue_concrete",
                    RING, 22, 0.14f, 0.08f, 0.07f);
            for (int n = 0; n < shows[i].length; n++) {
                shows[i][n] = bone();
                Sys.pips(shows[i][n], "lime_concrete", 0, 0, 0, n + 1, 0.3f);
            }
        }
        spike = new Bone[12];
        for (int i = 0; i < spike.length; i++) {
            spike[i] = bone();
            spike[i].add(Sys.box("magenta_concrete", 0, 0, 0, 0.8f, 0.8f, 0.8f));
            spike[i].add(Sys.box("black_concrete", 0, 0, 0, 0.9f, 0.3f, 0.3f));
        }
        Bone border = bone();
        Sys.border(border, Fence.circle(0, 0, 12));
        boundary(border);
    }

    @Override
    public int duration() {
        return 4 + rounds * (think + 20) + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 12);
    }

    private int here() {
        int n = 0;
        for (Actor actor : stage.actors) if (actor.distanceXZ(0, 0) <= 14) n++;
        return Math.max(1, n);
    }

    private void deal() {
        int people = here();
        load = people + 2 + stage.random.nextInt(3);
        answer = stage.random.nextInt(count);
        float turn = stage.random.nextFloat() * Sys.TAU;
        // Every rack well away from where the one it is aimed at stands now
        for (int tries = 0; tries < 24; tries++) {
            boolean clear = true;
            for (int i = 0; i < count; i++) {
                double a = turn + Sys.TAU * i / count;
                rack[i] = new float[]{sin(a) * 6.8f, cos(a) * 6.8f};
                clear &= stage.target.distanceXZ(rack[i][0], rack[i][1]) > RING + 0.8f;
            }
            if (clear) break;
            turn += 0.27f;
        }
        int short_ = load - people;
        int[] others = {short_ - 1, short_ + 1, short_ + 2, short_ - 2, short_ + 3};
        int next = 0;
        for (int i = 0; i < count; i++) {
            if (i == answer) {
                lamps[i] = short_;
                continue;
            }
            while (others[next] < 1 || others[next] > 8) next++;
            lamps[i] = others[next++];
        }
    }

    @Override
    protected void frame(int t, Frame f) {
        int since = t - 4;
        int now = since < 0 ? -1 : since / (think + 20);
        int into = since < 0 ? 0 : since % (think + 20);
        if (now >= 0 && now < rounds && into == 0 && now != round) {
            round = now;
            deal();
            f.notice("LOAD " + load + ": find the rack one of you short each", Sys.DATA);
            f.sound("block.note_block.bit", 0, 3, 0, 3f, 0.6f);
        }
        boolean on = round >= 0;
        float rise = smooth(into / 12f);
        for (int i = 0; i < spike.length; i++) {
            if (!on || i >= load || into > think + 4) {
                f.bone(spike[i]).hide();
                continue;
            }
            float drop = clamp01((into - think + 10) / 10f);
            float x = (i % 4 - 1.5f) * 1.1f, z = (i / 4 - 1) * 1.1f;
            Sys.pose(f, spike[i]).at(x * rise, 8.5f - 7.5f * drop * drop, z * rise).rotY(t * 0.05);
        }
        for (int i = 0; i < count; i++) {
            for (int n = 0; n < shows[i].length; n++) f.bone(shows[i][n]).hide();
            if (!on) {
                f.bone(racks[i]).hide();
                f.bone(rings[i]).hide();
                continue;
            }
            float x = rack[i][0], z = rack[i][1];
            Sys.pose(f, racks[i]).at(x, -2.6f * (1 - rise), z).rotY(Math.atan2(-x, -z));
            Sys.pose(f, rings[i]).at(x, 0, z);
            Sys.pose(f, shows[i][lamps[i] - 1]).at(x, 3.2f - 2.6f * (1 - rise), z).rotY(Math.atan2(-x, -z));
        }
        if (!on) return;
        if (into > think - 24 && into < think && into % 6 == 0) {
            f.sound("block.note_block.hat", 0, 3, 0, 3f, 1f + (into - think + 24) / 24f);
        }
        if (into != think) return;
        f.sound("block.respawn_anchor.deplete", 0, 2, 0, 4f, 0.6f);
        f.particle("EXPLOSION_EMITTER", 0, 1, 0, 2, 2f);
        float x = rack[answer][0], z = rack[answer][1];
        int in = 0;
        for (Actor actor : stage.actors) if (actor.distanceXZ(x, z) <= RING) in++;
        boolean shared = in >= here();
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(0, 0) > 14) continue;
            if (t >= stage.warn() && (!shared || actor.distanceXZ(x, z) > RING)) {
                f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.05f, -1, 4));
                f.lightning(actor.pos.x, 0, actor.pos.z);
            }
        }
        if (shared) {
            stage.release(Sys.heaviest(stage));
            Sys.ding(f, x, 2.5f, z);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (round < 0) return Coach.NONE;
        int into = (t - 4) % (think + 20);
        if (into < 1 || into > think) return Coach.NONE;
        float x = rack[answer][0], z = rack[answer][1];
        return Coach.run(x * 0.82f, z * 0.82f, "That rack!");
    }
}
