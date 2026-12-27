package com.blockforge.chaoscraft.modes.bluemoon.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A star map is drawn on the floor and lights up in an order. Walk it in that order to finish the
 * constellation, while the sky it describes falls on you.
 */
final class SkyMap extends MoonJob {
    private static final float OUT = 8f, STEP = 1.5f;

    private final List<float[]> falls = new ArrayList<>();
    private final Map<UUID, Integer> lastOn = new HashMap<>();
    private Bone[] plates, lights, lines;
    private Bone woods;
    private float[][] spots;
    private int[] order;
    private int count, progress, beat, showFrom, gap, nextFall, sent;

    @Override
    protected void make() {
        count = Math.round(stage.option("stars"));
        beat = ticks(16, 10);
        gap = ticks(stage.option("meteor-gap-ticks"), 14);
        showFrom = stage.warn();
        nextFall = stage.warn() + 20;
        float turn = stage.random.nextFloat() * TAU;
        spots = new float[count][];
        order = new int[count];
        plates = new Bone[count];
        lights = new Bone[count];
        lines = new Bone[count - 1];
        for (int i = 0; i < count; i++) {
            spots[i] = around(i, count, OUT, turn);
            order[i] = i;
            float x = spots[i][0], z = spots[i][1];
            plates[i] = bone();
            ring(plates[i], "gold_block", STEP, 16, 0.2f, 0.12f, 0.08f);
            plates[i].add(box("blue_concrete", 0, 0.03f, 0, 1.8f, 0.06f, 1.8f));
            plates[i].add(box("blue_concrete", 0, 0.02f, 0, 1.8f, 0.06f, 1.8f).rotY(PI / 4));
            plates[i].add(box("sea_lantern", 0, 0.08f, 0, 0.5f, 0.08f, 0.5f).rotY(PI / 4));
            lights[i] = bone();
            star(lights[i], "ochre_froglight", 0, 0, 0, 1.3f);
        }
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1), keep = order[i];
            order[i] = order[j];
            order[j] = keep;
        }
        for (int i = 0; i < lines.length; i++) lines[i] = link(bone(), "sea_lantern", 0.18f);
        woods = bone();
        Frostland.shards(woods, stage.random, 13, 14);
        for (int i = 0; i < 14; i++) {
            float a = TAU * i / 14;
            star(woods, "sea_lantern", sin(a) * (11 + i % 3), 8 + i % 5, cos(a) * (11 + i % 3), 0.35f);
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return count * 110 + 180;
    }

    @Override
    protected String task() {
        return "Watch the stars, then walk them in order";
    }

    private boolean showing(int t) {
        return t < showFrom + count * beat;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] fall : falls) {
            if (t >= fall[0] && t < fall[0] + 3) hits.add(new Hit.Circle(fall[1], fall[2], 1.35f, 0, 3));
        }
        return hits;
    }

    @Override
    protected List<Hit> shun(int t) {
        List<Hit> hits = new ArrayList<>();
        if (progress >= count) return hits;
        for (int i = 0; i < count; i++) {
            if (!showing(t) && i == order[progress]) continue;
            if (progress > 0 && i == order[progress - 1]) continue;
            hits.add(new Hit.Circle(spots[i][0], spots[i][1], STEP, 0, 3));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextFall) {
            Actor at = stage.actors.get(sent % stage.actors.size());
            float[] aim = Frostland.ahead(at, sent % 2 == 0 ? 0 : 14, 11);
            falls.add(new float[]{t + 30, aim[0], aim[1]});
            sent++;
            nextFall = t + gap;
            replan();
        }
        if (progress >= count || t < stage.warn()) return;
        if (showing(t)) {
            int step = (t - showFrom) / beat;
            if (t >= showFrom && (t - showFrom) % beat == 0) {
                float[] at = spots[order[step]];
                f.sound("block.note_block.bell", at[0], 2, at[1], 6f, 0.7f + step * 0.16f);
            }
            return;
        }
        for (Actor actor : stage.actors) {
            int on = -1;
            for (int i = 0; i < count && actor.air < 1.3f; i++) {
                if (actor.distanceXZ(spots[i][0], spots[i][1]) <= STEP) on = i;
            }
            int was = lastOn.getOrDefault(actor.id, -1);
            lastOn.put(actor.id, on);
            if (on < 0 || on == was || progress >= count) continue;
            if (on == order[progress]) {
                progress++;
                f.sound("block.amethyst_block.chime", spots[on][0], 2, spots[on][1], 6f, 0.7f + progress * 0.16f);
                f.particle("END_ROD", spots[on][0], 1, spots[on][1], 30, 0.8f);
            } else if (progress > 0 && on != order[progress - 1]) {
                progress = 0;
                showFrom = t + 16;
                f.notice("Wrong star. Watch again", BLOOD);
                f.sound("block.note_block.bass", spots[on][0], 2, spots[on][1], 6f, 0.5f);
                f.particle("LARGE_SMOKE", spots[on][0], 0.8f, spots[on][1], 20, 0.8f);
            }
        }
    }

    @Override
    protected boolean done() {
        return progress >= count;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 26f);
        f.bone(woods).at(0, -5 * (1 - rise), 0);
        int lighting = showing(t) && t >= showFrom ? order[(t - showFrom) / beat] : -1;
        for (int i = 0; i < count; i++) {
            float x = spots[i][0], z = spots[i][1];
            f.bone(plates[i]).at(x, -0.4f * (1 - rise), z);
            boolean walked = false;
            for (int k = 0; k < progress; k++) walked |= order[k] == i;
            boolean bright = walked || lighting == i || succeeded();
            f.bone(lights[i]).at(x, bright ? 1.6f : 4.5f + 0.3f * sin(t * 0.08 + i), z).rotY(t * 0.05)
                    .scale(rise * (bright ? 1f : 0.4f));
            f.prop("star" + i, "item:nether_star", x, bright ? 2.8f : 3.4f, z, t * 0.12f + i, bright ? 1.8f : 1f);
            if (lighting == i && t % 3 == 0) {
                dustRing(f, GOLD, x, 0.25f, z, STEP, 24);
                f.particle("END_ROD", x, 1.6f, z, 6, 0.7f);
            }
        }
        for (int i = 0; i < lines.length; i++) {
            if (i + 1 < progress) {
                float[] a = spots[order[i]], b = spots[order[i + 1]];
                stretch(f.bone(lines[i]), a[0], 0.3f, a[1], b[0], 0.3f, b[1]);
            } else f.bone(lines[i]).hide();
        }
        int slot = 0;
        for (float[] fall : falls) {
            float left = fall[0] - t;
            if (left < -2 || left > 30) continue;
            float high = Math.max(0.4f, left * 0.45f);
            if (left > 0 && slot < 8) {
                f.prop("meteor" + slot++, "item:fire_charge", fall[1], high, fall[2], t * 0.3f, 2.2f);
                f.particle("FLAME", fall[1], high + 0.4f, fall[2], 2, 0.2f);
                if (t % 5 == 0) dustRing(f, BLOOD, fall[1], 0.15f, fall[2], 1.35f, 12);
            }
            if (left == 0) burst(f, fall[1], 0.3f, fall[2], 1.5f);
        }
        if (t % 5 == 0) Frostland.flurry(f, stage.random, 12, 5);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (progress >= count || showing(t)) return Coach.go(me.pos.x, me.pos.z, "Watch the order");
        float[] at = spots[order[progress]];
        return Coach.run(at[0], at[1], "Walk the stars in order");
    }
}
