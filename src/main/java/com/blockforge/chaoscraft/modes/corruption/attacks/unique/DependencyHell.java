package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Uninstall the infection. Each package stands on others, shown by the arrows, and you may only remove one
 * that nothing points at. Get it wrong and the errors are thrown at you.
 */
public class DependencyHell extends SysJob {
    private static final float R = 6f;
    private static final String[] LOOKS = {"red_concrete", "lime_concrete", "blue_concrete", "yellow_concrete",
            "magenta_concrete", "orange_concrete"};

    private int n, errorEvery, struckAt = -100, wrong = -1, freed = -1;
    private Actor by;
    private float[][] spot;
    private int[] order;
    private boolean[] gone;
    private int[] goneAt;
    private final List<int[]> arrows = new ArrayList<>();
    private Bone[] boxes, wires;

    @Override
    protected void make() {
        n = Math.round(stage.option("packages"));
        errorEvery = Math.max(36, ticks(stage.option("error-ticks")));
        spot = new float[n][];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < n; i++) spot[i] = around(i, n, R, turn);
        List<Integer> shuffled = new ArrayList<>();
        for (int i = 0; i < n; i++) shuffled.add(i);
        Collections.shuffle(shuffled, stage.random);
        order = new int[n];
        for (int i = 0; i < n; i++) order[i] = shuffled.get(i);
        // Something earlier in the order stands on everything that comes later, so arrows never go round
        for (int k = 1; k < n; k++) arrows.add(new int[]{order[stage.random.nextInt(k)], order[k]});
        int extra = Math.round(stage.option("extra-arrows"));
        for (int tries = 0; tries < 80 && extra > 0; tries++) {
            int a = stage.random.nextInt(n - 1), b = a + 1 + stage.random.nextInt(n - 1 - a);
            boolean had = false;
            for (int[] arrow : arrows) had |= arrow[0] == order[a] && arrow[1] == order[b];
            if (had) continue;
            arrows.add(new int[]{order[a], order[b]});
            extra--;
        }
        gone = new boolean[n];
        goneAt = new int[n];
        boxes = new Bone[n];
        for (int i = 0; i < n; i++) {
            boxes[i] = bone();
            boxes[i].add(Sys.box(LOOKS[i], 0, 0.7f, 0, 1.3f, 1.3f, 1.3f));
            boxes[i].add(Sys.box("white_concrete", 0, 0.7f, 0, 1.36f, 0.24f, 1.36f));
            boxes[i].add(Sys.box("white_concrete", 0, 0.7f, 0, 0.24f, 1.36f, 1.36f));
        }
        wires = new Bone[arrows.size()];
        for (int k = 0; k < wires.length; k++) {
            wires[k] = bone();
            float[] a = spot[arrows.get(k)[0]], b = spot[arrows.get(k)[1]];
            float dx = b[0] - a[0], dz = b[1] - a[1];
            float length = (float) Math.hypot(dx, dz);
            float ux = dx / length, uz = dz / length;
            float y = 1.7f + 0.12f * k;
            wires[k].add(Sys.beam("black_concrete", a[0], y, a[1], b[0] - ux * 0.9f, y, b[1] - uz * 0.9f, 0.14f));
            float tipX = b[0] - ux * 0.8f, tipZ = b[1] - uz * 0.8f;
            for (int s = -1; s <= 1; s += 2) {
                wires[k].add(Sys.beam("yellow_concrete", tipX, y, tipZ, tipX - ux * 0.9f - s * uz * 0.5f, y,
                        tipZ - uz * 0.9f + s * ux * 0.5f, 0.2f));
            }
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 100 + n * 55;
    }

    @Override
    protected String task() {
        return "Uninstall every package: only ever punch one that no arrow points at.";
    }

    private boolean free(int i) {
        for (int[] arrow : arrows) if (arrow[1] == i && !gone[arrow[0]]) return false;
        return true;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        for (int i = 0; i < n; i++) if (!gone[i]) f.target("pkg" + i, spot[i][0], 0.8f, spot[i][1], 0.8f);
        if ((t - stage.warn()) % errorEvery == 0 && t + notice() + 5 < deadline()) {
            // An error box pops up where you are, and two more beside it
            float x = stage.target.pos.x, z = stage.target.pos.z;
            double a = stage.random.nextDouble() * Math.PI * 2;
            plan(t + notice(), 4, new Hit.Circle(x, z, 1.3f * stage.size(), 0, Sys.ROOF),
                    new Hit.Circle(x + sin(a) * 2.8f, z + cos(a) * 2.8f, 1.1f * stage.size(), 0, Sys.ROOF),
                    new Hit.Circle(x - sin(a) * 2.8f, z - cos(a) * 2.8f, 1.1f * stage.size(), 0, Sys.ROOF));
        }
    }

    @Override
    protected boolean done() {
        for (boolean g : gone) if (!g) return false;
        return true;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        if (wrong >= 0) {
            f.affect("infection", 1, by.pos.x, by.pos.z, 0.5f);
            Sys.buzz(f, spot[wrong][0], 2, spot[wrong][1]);
            if (t + notice() + 5 < deadline()) {
                plan(t + notice(), 4, new Hit.Circle(by.pos.x, by.pos.z, 2f * stage.size(), 0, Sys.ROOF));
            }
            wrong = -1;
        }
        if (freed >= 0) {
            Sys.burst(f, spot[freed][0], 1, spot[freed][1], 0.7f);
            f.sound("block.amethyst_block.break", spot[freed][0], 1, spot[freed][1], 3f, 0.7f);
            float speed = 0.3f * stage.speed();
            for (int k = 0; k * speed < 8 && t + notice() + k < deadline(); k++) {
                plan(t + notice() + k, 1, new Hit.Ring(spot[freed][0], spot[freed][1], 0.9f + k * speed, 0.5f, 0, Sys.LOW));
            }
            freed = -1;
        }
        if (succeeded() && t == succeededAt()) stage.release(stage.target);
        float grow = smooth(t / 14f);
        for (int i = 0; i < n; i++) {
            float shrink = gone[i] ? 1 - smooth((t - goneAt[i]) / 8f) : grow;
            if (shrink <= 0.02f) f.bone(boxes[i]).hide();
            else {
                Sys.pose(f, boxes[i]).at(spot[i][0], 0, spot[i][1]).rotY(Math.atan2(-spot[i][0], -spot[i][1]))
                        .scale(shrink);
            }
        }
        for (int k = 0; k < wires.length; k++) {
            if (gone[arrows.get(k)[0]] || gone[arrows.get(k)[1]] || t < 8) f.bone(wires[k]).hide();
            else Sys.pose(f, wires[k]).at(0, 0, 0);
        }
    }

    @Override
    public void onStrike(String id, Actor who) {
        if (!id.startsWith("pkg") || now - struckAt < 10) return;
        struckAt = now;
        int i = Integer.parseInt(id.substring(3));
        if (gone[i]) return;
        if (free(i)) {
            gone[i] = true;
            goneAt[i] = now;
            freed = i;
        } else {
            wrong = i;
            by = who;
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        for (int i : order) {
            if (gone[i]) continue;
            Coach go = Coach.run(spot[i][0] * 0.68f, spot[i][1] * 0.68f, "That one is free").lookingAt(spot[i][0], spot[i][1]);
            return me.distanceXZ(spot[i][0], spot[i][1]) <= 3 ? go.striking("pkg" + i) : go;
        }
        return Coach.NONE;
    }
}
