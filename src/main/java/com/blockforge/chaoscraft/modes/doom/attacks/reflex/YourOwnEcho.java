package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Your own ghost climbs out of a grave and walks exactly where you walked, a moment behind. Stop, turn
 * back or cross your trail and it has you, while graves burst open just where you are heading.
 */
class YourOwnEcho extends Dart {
    private static final int GRAVES = 3;

    private Bone headstone;
    private Bone[][] ghosts;
    private Bone[] tombs;
    private float[] pathX, pathZ;
    private int recorded = -1;
    private float[][] graves;
    private boolean[] known;

    @Override
    protected void build() {
        int length = duration() + 2;
        pathX = new float[length];
        pathZ = new float[length];
        int n = Math.max(1, (duration() - 30 - first()) / every());
        graves = new float[n][];
        known = new boolean[n];
        headstone = bone();
        headstone.add(block("mossy_cobblestone", 0, 0.8f, 0, 1.3f, 1.6f, 0.35f));
        headstone.add(block("mossy_cobblestone", 0, 1.75f, 0, 0.9f, 0.35f, 0.35f));
        headstone.add(block("coarse_dirt", 0, 0.08f, -0.8f, 1.1f, 0.16f, 1.4f));
        ghosts = new Bone[count("echoes")][5];
        for (Bone[] ghost : ghosts) {
            for (int k = 0; k < ghost.length; k++) ghost[k] = bone();
            ghost[0].add(block("light_blue_stained_glass", -0.14f, -0.35f, 0, 0.24f, 0.7f, 0.24f));
            ghost[1].add(block("light_blue_stained_glass", 0.14f, -0.35f, 0, 0.24f, 0.7f, 0.24f));
            ghost[2].add(block("light_blue_stained_glass", 0, 1.05f, 0, 0.6f, 0.75f, 0.35f));
            ghost[2].add(block("soul_lantern", 0, 1.05f, 0, 0.3f, 0.35f, 0.2f));
            ghost[3].add(block("blue_ice", 0, 1.65f, 0, 0.45f, 0.45f, 0.45f));
            ghost[3].add(block("sea_lantern", -0.1f, 1.68f, 0.23f, 0.1f, 0.08f, 0.03f).glow(0x33CCFF));
            ghost[3].add(block("sea_lantern", 0.1f, 1.68f, 0.23f, 0.1f, 0.08f, 0.03f).glow(0x33CCFF));
            for (float side : new float[]{-1, 1}) {
                ghost[4].add(block("light_blue_stained_glass", side * 0.42f, 1.05f, 0.2f, 0.18f, 0.18f, 0.7f));
            }
        }
        tombs = new Bone[GRAVES];
        for (int k = 0; k < GRAVES; k++) {
            tombs[k] = bone();
            tombs[k].add(block("cracked_stone_bricks", 0, 0.9f, 0, 1.1f, 1.8f, 0.4f));
            tombs[k].add(block("stone_brick_slab", 0, 1.9f, 0, 1.3f, 0.25f, 0.5f));
            for (int s = 0; s < 4; s++) {
                double a = PI / 4 + s * PI / 2;
                tombs[k].add(block("bone_block", sin(a) * 0.8f, 0.5f, cos(a) * 0.8f, 0.2f, 1, 0.2f)
                        .rotX(cos(a) * 0.4).rotZ(-sin(a) * 0.4));
            }
        }
        rail(fence(0));
    }

    /** How far behind you the first ghost walks. */
    private int delay() {
        return ticks(stage.option("lag"), 28);
    }

    private int delay(int k) {
        return Math.round(delay() * (1 + 0.7f * k));
    }

    /** When ghost k climbs out. */
    private int from(int k) {
        return stage.warn() + delay(k) + 6 + k * 40;
    }

    private int first() {
        return stage.warn() + delay() + 6;
    }

    private int every() {
        return ticks(stage.option("graves-every"), 24);
    }

    private int lockAt(int i) {
        return first() + i * every();
    }

    private int bursts(int i) {
        return lockAt(i) + ticks(22, 16);
    }

    @Override
    public int duration() {
        return first() + Math.round(stage.option("active-ticks"));
    }

    @Override
    protected int lead() {
        return 20;
    }

    @Override
    protected int warningColour() {
        return 0x55CCFF;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < ghosts.length; k++) {
            int was = t - delay(k);
            if (t >= from(k) && was >= 0 && was <= recorded) {
                hits.add(new Hit.Circle(pathX[was], pathZ[was], 0.7f * stage.size(), 0, 2.2f));
            }
        }
        for (int i = 0; i < graves.length; i++) {
            if (known[i] && t >= bursts(i) && t < bursts(i) + BITE) {
                hits.add(new Hit.Circle(graves[i][0], graves[i][1], 1.2f * stage.size(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        if (t < pathX.length) {
            pathX[t] = stage.target.pos.x;
            pathZ[t] = stage.target.pos.z;
            recorded = t;
        }
        f.bone(headstone).at(0, -2.2f * (1 - smooth(t / 20f)), 0);
        for (int k = 0; k < ghosts.length; k++) {
            int was = t - delay(k);
            boolean out = t >= from(k) && was >= 1 && was <= recorded;
            if (t == from(k)) {
                f.sound("entity.vex.charge", 0, 1, 0, 3f, 0.5f);
                f.particle("SOUL", 0, 0.5f, 0, 30, 0.6f);
                f.notice(k == 0 ? "Your echo wakes - keep moving!" : "Another one!", 0x55CCFF);
            }
            for (Bone part : ghosts[k]) f.bone(part).hide();
            if (!out) continue;
            float x = pathX[was], z = pathZ[was];
            float dx = x - pathX[was - 1], dz = z - pathZ[was - 1];
            float step = (float) Math.hypot(dx, dz);
            float yaw = step > 0.02f ? angle(dx, dz) : angle(stage.target.pos.x - x, stage.target.pos.z - z);
            double swing = step > 0.02f ? 0.7 * sin(t * 0.6) : 0;
            for (int p = 0; p < ghosts[k].length; p++) {
                Frame.State s = f.bone(ghosts[k][p]);
                s.visible = true;
                s.at(x, p < 2 ? 0.7f : 0, z).rotY(yaw);
                if (p == 0) s.rotX(swing);
                if (p == 1) s.rotX(-swing);
            }
            if (t % 3 == 0) f.particle("SOUL_FIRE_FLAME", x, 0.3f, z, 3, 0.25f);
            if (t % 16 == 0) f.sound("particle.soul_escape", x, 1, z, 3f, 0.8f);
        }
        for (Bone tomb : tombs) f.bone(tomb).hide();
        for (int i = 0; i < graves.length; i++) {
            if (t == lockAt(i)) {
                graves[i] = headed(8, 15);
                known[i] = true;
                replan();
                f.sound("block.gravel.break", graves[i][0], 0, graves[i][1], 3f, 0.5f);
            }
            if (!known[i]) continue;
            int since = t - bursts(i);
            if (since >= 0 && since < 10) {
                Frame.State s = f.bone(tombs[i % GRAVES]);
                s.visible = true;
                s.at(graves[i][0], since < 7 ? 0 : -(since - 6) * 0.6f, graves[i][1]);
                if (since == 0) boom(f, "entity.zombie.break_wooden_door", graves[i][0], graves[i][1], 0.6f);
            } else if (t >= lockAt(i) && since < 0 && t % 4 == 0) {
                f.particle("MYCELIUM", graves[i][0], 0.2f, graves[i][1], 15, 0.6f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        // A wide lap of the yard never doubles back on itself
        float r = (float) Math.hypot(me.pos.x, me.pos.z);
        double a = r < 1 ? 0 : angle(me.pos.x, me.pos.z) + 0.4;
        Coach lap = Coach.run(sin(a) * 5.5f, cos(a) * 5.5f, "Keep going round");
        return DoomParts.weave(t, me, lap, this::at, leash(t));
    }
}
