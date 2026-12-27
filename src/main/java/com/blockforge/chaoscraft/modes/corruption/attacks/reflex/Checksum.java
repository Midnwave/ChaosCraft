package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

/**
 * An eye in a lighthouse scans for anything it can see. Slabs of obsidian heave up out of the floor:
 * be behind one when the eye opens, and run to the next when that one sinks.
 */
public class Checksum extends Quick {
    private static final float TOWER = 12, HEIGHT = 5.6f;

    private int scans, pillars;
    private int[] rise, flash;
    private float[][][] spot;
    private final Vector3f eyeAt = new Vector3f(0, HEIGHT, TOWER);
    private Bone tower, eye, beam;
    private Bone[][] slabs;

    @Override
    protected void build() {
        scans = Math.round(stage.option("scans"));
        pillars = Math.round(stage.option("pillars"));
        int charge = Math.max(40, ticks(stage.option("charge-ticks")));
        rise = new int[scans];
        flash = new int[scans];
        spot = new float[scans][pillars][];
        int at = Math.max(2, stage.warn() - charge);
        float[] last = {0, 0};
        for (int i = 0; i < scans; i++) {
            rise[i] = at;
            flash[i] = at + charge;
            at = flash[i] + Math.max(12, ticks(18));
            for (int p = 0; p < pillars; p++) {
                spot[i][p] = place(i, p, last);
            }
            // The first of each set is always within a short run of the one before
            last = shadow(spot[i][0]);
            plan(flash[i], 6, new Hit.Gaze(eyeAt, 0, 0, 12));
        }
        tower = bone();
        for (int i = 0; i < 5; i++) {
            float wide = 2.6f - i * 0.28f;
            tower.add(box(i % 2 == 0 ? "polished_blackstone" : "purpur_block", 0, 0.45f + i * 0.9f, TOWER, wide, 0.9f, wide));
            tower.add(box("deepslate_tiles", 0, 0.45f + i * 0.9f, TOWER, wide * 0.99f, 0.89f, wide * 0.99f).rotY(0.78));
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                tower.add(box("iron_bars", sx * 0.8f, HEIGHT, TOWER + sz * 0.8f, 0.2f, 1.8f, 0.2f));
            }
        }
        tower.add(box("crying_obsidian", 0, HEIGHT + 1.1f, TOWER, 2.0f, 0.35f, 2.0f));
        eye = bone();
        eyeball(eye, "red_concrete", 0.75f);
        beam = bone();
        for (int i = 0; i < 7; i++) {
            float x = -4.5f + i * 1.5f;
            beam.add(ray(x));
        }
        slabs = new Bone[2][pillars];
        for (int set = 0; set < 2; set++) {
            for (int p = 0; p < pillars; p++) {
                Bone slab = slabs[set][p] = bone();
                slab.add(box("obsidian", 0, 1.6f, 0, 2.2f, 3.2f, 0.7f));
                slab.add(box("crying_obsidian", 0, 3.3f, 0, 1.6f, 0.3f, 0.75f));
                for (int k = 0; k < 3; k++) {
                    slab.add(box(set == 0 ? "cyan_concrete" : "magenta_concrete", (k - 1) * 0.55f, 0.8f + k * 0.7f, -0.37f,
                            0.14f, 0.6f, 0.06f));
                }
                slab.add(box("blackstone", 0, 0.15f, 0, 2.5f, 0.3f, 1.1f));
            }
        }
        yard(Fence.circle(0, 0, 7));
    }

    private Part ray(float x) {
        return beam("red_stained_glass", 0, HEIGHT, TOWER, x, 0.1f, -2 + Math.abs(x) * 0.5f, 0.12f);
    }

    /** Where to stand to have a slab between you and the eye. */
    private static float[] shadow(float[] slab) {
        float way = towards(0, TOWER, slab[0], slab[1]);
        return off(slab[0], slab[1], way, 1.3f);
    }

    private float[] place(int i, int p, float[] last) {
        float[] best = {p == 0 ? 3 : -3, p == 2 ? -3 : 0};
        for (int tries = 0; tries < 60; tries++) {
            float[] at = off(0, 0, stage.random.nextFloat() * TAU, 2 + stage.random.nextFloat() * 2.6f);
            // Nobody is in cover where they start
            if (i == 0 && Math.abs(at[0]) < 2.4f) continue;
            float[] here = shadow(at);
            if (p == 0 && i > 0) {
                float run = dist(here[0], here[1], last[0], last[1]);
                if (run < 2.5f || run > 6) continue;
            }
            boolean crowded = false;
            for (int q = 0; q < p; q++) crowded |= dist(at[0], at[1], spot[i][q][0], spot[i][q][1]) < 3;
            if (crowded) continue;
            return at;
        }
        return best;
    }

    @Override
    public int duration() {
        return flash[scans - 1] + 22;
    }

    @Override
    public boolean givesCover(Bone bone) {
        if (slabs == null) return false;
        for (Bone[] set : slabs) {
            for (Bone slab : set) if (slab == bone) return true;
        }
        return false;
    }

    private int now(int t) {
        for (int i = 0; i < scans; i++) if (t < flash[i] + 6) return i;
        return -1;
    }

    @Override
    protected void paint(int t, Frame f) {
        float up = smooth(t / 14f);
        float y = -8 * (1 - up);
        pose(f, tower).at(0, y, 0);
        int i = now(t);
        boolean scanning = i >= 0 && t >= flash[i] - 4;
        float turn = scanning ? (float) Math.PI : (float) Math.PI + sin(t * 0.09f) * 2.2f;
        pose(f, eye).at(0, HEIGHT + y, TOWER).rotY(turn).scale(scanning && t >= flash[i] ? 1.4f : 1);
        f.bone(beam).hide();
        if (i >= 0 && t >= flash[i]) pose(f, beam);
        for (int k = 0; k < scans; k++) {
            if (t == rise[k]) {
                for (float[] at : spot[k]) {
                    f.sound("block.piston.extend", at[0], 0.5f, at[1], 2f, 0.5f);
                    f.particle("LARGE_SMOKE", at[0], 0.3f, at[1], 10, 0.8f);
                }
                f.sound("block.respawn_anchor.charge", 0, HEIGHT, TOWER, 3f, 0.6f);
            }
            if (t == flash[k]) {
                f.sound("entity.guardian.attack", 0, HEIGHT, TOWER, 3f, 0.7f);
                f.sound("entity.warden.sonic_boom", 0, 2, 0, 1.2f, 1.6f);
                for (int q = 0; q < 24; q++) {
                    float a = TAU * q / 24;
                    f.dust(0xFF3050, sin(a) * 5.5f, 1.2f, cos(a) * 5.5f, 3, 0.4f, 2f);
                }
            }
            if (t >= flash[k] - 20 && t < flash[k] && t % 5 == 0) {
                f.sound("block.note_block.bell", 0, HEIGHT, TOWER, 3f, 1f + (t - flash[k] + 20) * 0.05f);
                f.particle("END_ROD", 0, HEIGHT, TOWER - 1, 6, 0.3f);
            }
        }
        boolean[] used = new boolean[2];
        for (int k = 0; k < scans; k++) {
            if (t < rise[k] || t >= flash[k] + 14) continue;
            float high = smooth((t - rise[k]) / 8f) * (1 - smooth((t - flash[k] - 6) / 8f));
            used[k % 2] = true;
            for (int p = 0; p < pillars; p++) {
                float[] at = spot[k][p];
                pose(f, slabs[k % 2][p]).at(at[0], -3.6f * (1 - high), at[1]).rotY(towards(0, TOWER, at[0], at[1]));
            }
        }
        for (int set = 0; set < 2; set++) {
            if (!used[set]) hide(f, slabs[set]);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = now(t);
        if (i < 0 || t < rise[i]) return Coach.NONE;
        float[] best = null;
        for (float[] at : spot[i]) {
            float[] here = shadow(at);
            if (best == null || me.distanceXZ(here[0], here[1]) < me.distanceXZ(best[0], best[1])) best = here;
        }
        return Coach.run(best[0], best[1], "Hide behind the slab!");
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
