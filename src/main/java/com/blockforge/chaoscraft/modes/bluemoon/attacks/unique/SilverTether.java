package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon has a line on you, and is reeling in your weight. Walk round behind one of the standing
 * crescent blades so the silver tether drags across its edge, and hold it there until it parts.
 */
final class SilverTether extends MoonJob {
    private static final float WAVE = 0.4f;
    private static final float BLADE = 5.5f;

    private final List<float[]> stars = new ArrayList<>();
    private final List<Float> pulses = new ArrayList<>();
    private final Bone[] falling = new Bone[4];
    private Bone[] blades;
    private Bone tether, core, moon;
    /** {x, z, ticks the tether has lain on it} */
    private float[][] edges;
    private int need, saw, starGap, nextStar, nextPulse;
    private Actor held;
    private float heldX, heldZ;

    @Override
    protected void make() {
        need = Math.round(stage.option("cuts"));
        saw = ticks(stage.option("saw-ticks"), 8);
        starGap = ticks(stage.option("star-gap-ticks"), 22);
        nextStar = stage.warn() + 26;
        nextPulse = stage.warn() + 34;
        held = stage.target;
        float turn = stage.random.nextFloat() * TAU;
        edges = new float[need][];
        blades = new Bone[need];
        for (int i = 0; i < need; i++) {
            float[] spot = around(i, need, BLADE, turn);
            edges[i] = new float[]{spot[0], spot[1], 0};
            blades[i] = bone();
            blades[i].add(box("polished_blackstone", 0, 0.4f, 0, 0.8f, 0.8f, 0.8f));
            // A crescent standing on its back, horns up
            for (int k = 0; k < 7; k++) {
                float a = -1.9f + k * 3.8f / 6;
                float wide = 0.34f - 0.035f * Math.abs(k - 3);
                blades[i].add(box("iron_block", sin(a) * 0.85f * stage.size(), 1.75f - cos(a) * 0.85f * stage.size(), 0,
                        wide + 0.2f, wide, 0.14f).rotZ(a));
            }
        }
        tether = bone();
        link(tether, "white_stained_glass", 0.16f);
        core = bone();
        link(core, "sea_lantern", 0.06f);
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 2f * stage.size(), 2);
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            star(falling[i], "pearlescent_froglight", 0, 0, 0, 0.9f);
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return Math.round((need * 130 + 240) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Drag your tether across the blades: walk round behind one and hold it there";
    }

    /** Whether the line from the middle to (px, pz) runs across this blade. */
    private static boolean crosses(float[] edge, float px, float pz) {
        float length = px * px + pz * pz;
        if (length < 1) return false;
        float along = (edge[0] * px + edge[1] * pz) / length;
        return along > 0.1f && along < 0.95f && far(px * along, pz * along, edge[0], edge[1]) < 0.9f;
    }

    @Override
    protected void work(int t, Frame f) {
        heldX = held.pos.x;
        heldZ = held.pos.z;
        if (t >= stage.warn()) {
            for (float[] edge : edges) {
                if (edge[2] >= saw || !crosses(edge, heldX, heldZ)) continue;
                edge[2]++;
                f.particle("FIREWORK", edge[0], 1.6f, edge[1], 2, 0.1f);
                if (t % 4 == 0) f.sound("block.grindstone.use", edge[0], 1, edge[1], 3f, 1.6f);
                if (edge[2] >= saw) {
                    stage.release(held);
                    f.sound("block.chain.break", edge[0], 1, edge[1], 5f, 0.8f);
                    burst(f, edge[0], 1.6f, edge[1], 1.4f);
                    int cut = cuts();
                    if (cut < need) f.notice("A strand parts: " + cut + " of " + need, SILVER);
                }
            }
        }
        if (t >= nextPulse) {
            pulses.add((float) t + 14);
            nextPulse = t + ticks(62, 44);
            replan();
        }
        if (t >= nextStar) {
            float[] at = UniqueKit.ahead(held, 6, 11);
            stars.add(new float[]{t + 30, at[0], at[1]});
            nextStar = t + starGap;
            replan();
        }
    }

    private int cuts() {
        int cut = 0;
        for (float[] edge : edges) if (edge[2] >= saw) cut++;
        return cut;
    }

    @Override
    protected boolean done() {
        return cuts() >= need;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float born : pulses) {
            float radius = (t - born) * WAVE;
            if (radius >= 0.3f && radius < 13) hits.add(new Hit.Ring(0, 0, radius, 0.75f, 0, 0.55f));
        }
        for (float[] star : stars) {
            if (t >= star[0] && t < star[0] + 3) hits.add(new Hit.Circle(star[1], star[2], 1.25f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        f.bone(moon).at(0, 9 * rise, 0).rotY(t * 0.01);
        for (int i = 0; i < need; i++) {
            float[] edge = edges[i];
            boolean broken = edge[2] >= saw;
            float x = edge[0], z = edge[1];
            f.bone(blades[i]).at(x, -3 * (1 - rise) - (broken ? 0.7f : 0), z).rotY(heading(x, z) + PI / 2)
                    .rotZ(broken ? 0.45f : 0);
            if (!broken && t % 7 == i) {
                dustRing(f, GOLD, x, 0.12f, z, 1.1f, 10);
                f.particle("END_ROD", x, 2.5f, z, 1, 0.2f);
            }
        }
        if (succeeded()) {
            f.bone(tether).hide();
            f.bone(core).hide();
        } else {
            float x = t < 2 ? held.pos.x : heldX, z = t < 2 ? held.pos.z : heldZ;
            stretch(f.bone(tether), 0, 7 * rise, 0, x, 1f, z);
            stretch(f.bone(core), 0, 7 * rise, 0, x, 1f, z);
            // Its shadow along the ground is what has to cross a blade
            if (t % 4 == 0) dustLine(f, SILVER, 0, 0.12f, 0, x, 0.12f, z, 14);
        }
        int slot = 0;
        for (float[] star : stars) {
            float left = star[0] - t;
            if (left < -5 || left > 30 || slot >= falling.length) continue;
            f.bone(falling[slot++]).at(star[1], Math.max(0.3f, left * 0.45f), star[2]).rotY(t * 0.4).rotZ(t * 0.3);
            if (left > 0 && t % 5 == 0) dustRing(f, BLOOD, star[1], 0.15f, star[2], 1.25f, 12);
            if (left == 0) burst(f, star[1], 0.3f, star[2], 1.2f);
        }
        for (int i = slot; i < falling.length; i++) f.bone(falling[i]).hide();
        for (float born : pulses) {
            float radius = (t - born) * WAVE;
            if (radius >= 0.3f && radius < 12 && t % 2 == 0) {
                dustRing(f, VIOLET, 0, 0.2f, 0, radius, Math.min(40, Math.round(radius * 6) + 6));
            }
            if (t == (int) born) f.sound("block.beacon.ambient", 0, 3, 0, 4f, 1.8f);
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 11, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        float[] best = null;
        for (float[] edge : edges) {
            if (edge[2] < saw && (best == null || me.distanceXZ(edge[0] * 1.5f, edge[1] * 1.5f)
                    < me.distanceXZ(best[0] * 1.5f, best[1] * 1.5f))) best = edge;
        }
        if (best == null) return Coach.NONE;
        return Coach.run(best[0] * 1.5f, best[1] * 1.5f, "Behind the blade, and hold");
    }
}
