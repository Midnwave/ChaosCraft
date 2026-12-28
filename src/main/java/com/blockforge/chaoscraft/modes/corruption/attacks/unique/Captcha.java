package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * "Prove you are not a robot." Jump on every square with the picture it asks for, and on no other. A
 * scanner sweeps the grid at head height while you do: duck it.
 */
public class Captcha extends SysJob {
    private static final int N = 4;
    private static final float CELL = 3f;
    private static final float REACH = 9;

    private int squares, rounds, scan;
    private int round, shownAt;
    private boolean[] virus, clicked, wrong;
    private Bone[] plates, viruses, flowers, right, bad;
    private Bone frameBone, beam;
    private final Map<UUID, Boolean> aloft = new HashMap<>();

    @Override
    protected void make() {
        squares = Math.round(stage.option("squares"));
        rounds = Math.round(stage.option("rounds"));
        scan = Math.max(44, ticks(stage.option("scan-ticks")));
        plates = new Bone[N * N];
        viruses = new Bone[N * N];
        flowers = new Bone[N * N];
        right = new Bone[N * N];
        bad = new Bone[N * N];
        for (int i = 0; i < N * N; i++) {
            plates[i] = bone();
            plates[i].add(Sys.box("white_concrete", 0, 0.02f, 0, 2.6f, 0.06f, 2.6f));
            Sys.outline(plates[i], "light_gray_concrete", 1.3f, 1.3f, 0.12f, 0.08f);
            viruses[i] = bone();
            Sys.virus(viruses[i], 0, 0.55f, 0, 0.3f);
            flowers[i] = bone();
            flowers[i].add(Sys.box("lime_concrete", 0, 0.35f, 0, 0.12f, 0.7f, 0.12f));
            flowers[i].add(Sys.box("yellow_concrete", 0, 0.8f, 0, 0.28f, 0.2f, 0.28f));
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k;
                flowers[i].add(Sys.box("light_blue_concrete", sin(a) * 0.3f, 0.8f, cos(a) * 0.3f, 0.3f, 0.14f, 0.3f));
            }
            right[i] = bone();
            right[i].add(Sys.box("lime_concrete", 0, 0.07f, 0, 2.6f, 0.08f, 2.6f));
            right[i].add(Sys.box("white_concrete", -0.4f, 0.14f, 0, 0.3f, 0.06f, 1f).rotY(0.78));
            right[i].add(Sys.box("white_concrete", 0.3f, 0.14f, 0.1f, 0.3f, 0.06f, 1.7f).rotY(-0.78));
            bad[i] = bone();
            bad[i].add(Sys.box("red_concrete", 0, 0.07f, 0, 2.6f, 0.08f, 2.6f));
        }
        frameBone = bone();
        float half = N * CELL / 2 + 0.2f;
        Sys.outline(frameBone, "blue_concrete", half, half, 0.3f, 0.1f);
        beam = bone();
        beam.add(Sys.box("red_stained_glass", 0, 1.95f, 0, half * 2, 0.5f, 0.3f));
        beam.add(Sys.box("redstone_block", -half, 1.95f, 0, 0.4f, 0.8f, 0.5f));
        beam.add(Sys.box("redstone_block", half, 1.95f, 0, 0.4f, 0.8f, 0.5f));
        deal();
        for (int from = stage.warn() + 20; from < deadline(); from += scan) {
            boolean back = (from / scan) % 2 == 1;
            float speed = 0.3f * stage.speed();
            for (int k = 0; k * speed <= REACH * 2 && from + k < deadline(); k++) {
                float z = (back ? -1 : 1) * (-REACH + k * speed);
                plan(from + k, 1, new Hit.Lane(-half, z, half, z, 0.4f, Sys.HEAD, Sys.ROOF));
            }
        }
    }

    private static float x(int i) {
        return (i % N - 1.5f) * CELL;
    }

    private static float z(int i) {
        return (i / N - 1.5f) * CELL;
    }

    private void deal() {
        virus = new boolean[N * N];
        clicked = new boolean[N * N];
        wrong = new boolean[N * N];
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < N * N; i++) all.add(i);
        Collections.shuffle(all, stage.random);
        // Odd rounds ask for flowers, so what is not asked for is the other kind
        boolean wantsVirus = round % 2 == 0;
        for (int i = 0; i < N * N; i++) virus[all.get(i)] = i < squares ? wantsVirus : !wantsVirus;
    }

    private boolean wanted(int i) {
        return virus[i] == (round % 2 == 0);
    }

    @Override
    protected int window() {
        return 40 + rounds * (squares * 55 + 60);
    }

    @Override
    protected String task() {
        return "Prove you are human: JUMP on every virus. Then do what it asks next.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t == 2) f.sign("JUMP on every VIRUS", 6, Sys.DATA);
        for (Actor actor : stage.actors) {
            boolean up = actor.air > 0.3f;
            boolean was = aloft.getOrDefault(actor.id, false);
            aloft.put(actor.id, up);
            if (!up || was || t < shownAt) continue;
            for (int i = 0; i < N * N; i++) {
                if (actor.distanceXZ(x(i), z(i)) > 1.2f || clicked[i] || wrong[i]) continue;
                if (wanted(i)) {
                    clicked[i] = true;
                    f.sound("ui.button.click", x(i), 1, z(i), 3f, 1.2f);
                    Sys.ding(f, x(i), 1, z(i));
                } else {
                    wrong[i] = true;
                    f.affect("infection", 1, actor.pos.x, actor.pos.z, 0.5f);
                    Sys.buzz(f, x(i), 1, z(i));
                }
            }
        }
        int found = 0;
        for (boolean c : clicked) if (c) found++;
        if (found >= squares && round < rounds) {
            round++;
            // Proven human: a stack comes off everyone for every round passed
            cureAll();
            if (round < rounds) {
                deal();
                shownAt = t + 16;
                f.sign(round % 2 == 0 ? "Now JUMP on every VIRUS" : "Now JUMP on every FLOWER", 6, Sys.DATA);
                f.sound("block.note_block.pling", 0, 2, 0, 3f, 1.4f);
            }
        }
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 14f);
        Sys.pose(f, frameBone).at(0, 0, 0).scale(grow, 1, grow);
        for (int i = 0; i < N * N; i++) {
            Sys.pose(f, plates[i]).at(x(i), 0, z(i)).scale(grow, 1, grow);
            boolean icon = t >= shownAt || round == 0;
            Sys.hide(f, viruses[i], flowers[i], right[i], bad[i]);
            if (icon) {
                Sys.pose(f, virus[i] ? viruses[i] : flowers[i]).at(x(i), 0, z(i)).rotY(t * 0.03 + i).scale(grow);
            }
            if (clicked[i]) Sys.pose(f, right[i]).at(x(i), 0, z(i));
            if (wrong[i]) Sys.pose(f, bad[i]).at(x(i), 0, z(i));
        }
        boolean on = false;
        for (Hit hit : planned(t)) {
            if (hit instanceof Hit.Lane lane && !succeeded() && t < deadline()) {
                Sys.pose(f, beam).at(0, 0, lane.z1());
                on = true;
            }
        }
        if (!on) f.bone(beam).hide();
        if (on && t % 10 == 0) f.sound("block.beacon.ambient", 0, 2, 0, 1.5f, 2f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < shownAt) return Coach.NONE;
        int pick = -1;
        for (int i = 0; i < N * N; i++) {
            if (wanted(i) && !clicked[i] && (pick < 0 || me.distanceXZ(x(i), z(i)) < me.distanceXZ(x(pick), z(pick)))) {
                pick = i;
            }
        }
        if (pick < 0) return Coach.NONE;
        Coach go = Coach.run(x(pick), z(pick), "Jump on it");
        if (me.distanceXZ(x(pick), z(pick)) > 0.6f || me.air > 0.001f) return go;
        // Not under the scanner: a jump there would be a head in the beam
        Actor probe = new Actor(me.id);
        probe.pos.set(me.pos.x, 0, me.pos.z);
        probe.air = 1;
        for (int k = 0; k < 16; k++) if (Sys.touching(planned(t + k), probe)) return go;
        return go.andJump();
    }
}
