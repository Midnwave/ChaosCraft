package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.corruption.attacks.display.Nimble;

import java.util.ArrayList;
import java.util.List;

/**
 * A file has been broken into numbered blocks and scattered over the disk. Walk onto them in order, one,
 * two, three, four, without brushing a wrong one, while bad sectors open under you. The rest shuffle
 * after every pickup.
 */
public class Defrag extends SysJob {
    private static final int PARTS = 4;
    private static final float TOUCH = 1.05f;
    private static final String[] LOOKS = {"light_blue_concrete", "lime_concrete", "orange_concrete"};

    private int files, file, next, placedAt;
    private final float[][] at = new float[PARTS][2], was = new float[PARTS][2];
    private final boolean[] touched = new boolean[PARTS];
    private Bone[][] blocks;
    private Bone[] shelf;
    private final Nimble path = new Nimble();

    @Override
    protected void make() {
        files = Math.round(stage.option("files"));
        blocks = new Bone[files][PARTS];
        for (int k = 0; k < files; k++) {
            for (int i = 0; i < PARTS; i++) {
                blocks[k][i] = bone();
                blocks[k][i].add(Sys.box(LOOKS[k], 0, 0.55f, 0, 1f, 1f, 1f));
                blocks[k][i].add(Sys.box("black_concrete", 0, 1.09f, 0, 0.9f, 0.08f, 0.9f));
                Sys.pips(blocks[k][i], "white_concrete", 0, 1.5f, 0, i + 1, 0.24f);
            }
        }
        shelf = new Bone[files];
        for (int k = 0; k < files; k++) {
            shelf[k] = bone();
            shelf[k].add(Sys.box(LOOKS[k], (k - (files - 1) / 2f) * 2.4f, 4.5f, 0, 2f, 0.7f, 0.2f));
        }
        place();
        int every = Math.max(36, ticks(stage.option("sector-ticks")));
        for (int from = stage.warn() + 20; from < deadline(); from += every) sectors.add(from);
    }

    private final List<Integer> sectors = new ArrayList<>();

    /** Puts the blocks still to be read somewhere new: clear of everyone, and of each other. */
    private void place() {
        for (int i = next; i < PARTS; i++) {
            was[i][0] = at[i][0];
            was[i][1] = at[i][1];
            for (int tries = 0; tries < 80; tries++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = 4.2f + stage.random.nextFloat() * 5.3f;
                float x = sin(a) * r, z = cos(a) * r;
                boolean clear = true;
                for (Actor actor : stage.actors) clear &= actor.distanceXZ(x, z) > 4f;
                for (int j = next; j < i; j++) clear &= Sys.dist(x, z, at[j][0], at[j][1]) > 3.4f;
                if (clear || tries == 79) {
                    at[i][0] = x;
                    at[i][1] = z;
                    break;
                }
            }
        }
    }

    @Override
    protected int window() {
        return 80 + files * PARTS * 62;
    }

    @Override
    protected String task() {
        return "Walk onto the blocks in order, 1 to 4. Do not touch a wrong one.";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (sectors.contains(t) && t + notice() + 6 < deadline()) {
            float x = stage.target.pos.x, z = stage.target.pos.z;
            plan(t + notice(), 5, new Hit.Rect(x, z, 1.3f * stage.size(), 1.3f * stage.size(), 0, 0, Sys.ROOF));
        }
        // A moment for the blocks to land before they count
        if (t < placedAt + 10) return;
        for (Actor actor : stage.actors) {
            for (int i = next; i < PARTS && file < files; i++) {
                if (actor.distanceXZ(at[i][0], at[i][1]) > TOUCH || actor.air > 1.2f) continue;
                if (i == next) {
                    next++;
                    f.sound("block.note_block.chime", at[i][0], 1, at[i][1], 3f, 0.9f + next * 0.2f);
                    Sys.ding(f, at[i][0], 1.4f, at[i][1]);
                    if (next >= PARTS) {
                        next = 0;
                        file++;
                        stage.release(actor);
                        f.sound("entity.player.levelup", 0, 3, 0, 2f, 1.7f);
                    }
                    for (int j = 0; j < PARTS; j++) touched[j] = false;
                    placedAt = t;
                    place();
                    return;
                }
                if (!touched[i]) {
                    touched[i] = true;
                    f.affect("infection", 1, actor.pos.x, actor.pos.z, 0.5f);
                    Sys.buzz(f, at[i][0], 1.4f, at[i][1]);
                }
            }
        }
    }

    @Override
    protected boolean done() {
        return file >= files;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 14f);
        for (int k = 0; k < files; k++) {
            if (k < file) Sys.pose(f, shelf[k]).at(0, 0, 0).rotY(t * 0.02);
            else f.bone(shelf[k]).hide();
            for (int i = 0; i < PARTS; i++) {
                if (k != file || i < next || succeeded()) {
                    f.bone(blocks[k][i]).hide();
                    continue;
                }
                float p = placedAt == 0 ? 1 : smooth((t - placedAt) / 9f);
                float x = lerp(was[i][0], at[i][0], p), z = lerp(was[i][1], at[i][1], p);
                Sys.pose(f, blocks[k][i]).at(x, sin(p * Math.PI) * 2.5f, z).scale(grow);
                if (i == next && t % 6 == 0) {
                    com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot.ringDust(f, Sys.CLEAN, x, z, TOUCH, 0.2f, 12);
                }
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (file >= files || t < Math.max(stage.warn(), placedAt + 10)) return Coach.NONE;
        return Coach.run(at[next][0], at[next][1], "Next block: " + (next + 1));
    }

    /** The wrong blocks are as much to be walked round as anything that hurts. */
    @Override
    public Coach coach(int t, Actor me) {
        Coach go = job(t, me);
        if (succeeded()) return go;
        return path.advise(t, me, k -> {
            List<Hit> hits = new ArrayList<>(planned(k));
            for (int i = next + 1; i < PARTS && file < files; i++) {
                hits.add(new Hit.Circle(at[i][0], at[i][1], TOUCH - 0.25f, 0, Sys.ROOF));
            }
            return hits;
        }, leash(t), go);
    }
}
