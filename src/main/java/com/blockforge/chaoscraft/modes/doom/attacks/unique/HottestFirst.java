package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A row of furnaces, each climbing toward bursting at its own pace. Douse them hottest first, reading
 * the gauges again every time, for the order keeps changing under you.
 */
class HottestFirst extends DoomJob {
    private static final float TIE = 0.02f;

    private final Brands.Debt debt = new Brands.Debt();
    private final List<float[]> spits = new ArrayList<>();
    private Bone[] stacks, gauges, caps;
    private float[][] spot;
    private float[] base, climb;
    private boolean[] doused;
    private int count, out, struck = -100;
    private Actor wrong;
    private int drenched = -1;

    @Override
    protected void make() {
        count = Math.round(stage.option("furnaces"));
        stacks = new Bone[count];
        gauges = new Bone[count];
        caps = new Bone[count];
        spot = new float[count][];
        base = new float[count];
        climb = new float[count];
        doused = new boolean[count];
        List<Float> starts = new ArrayList<>();
        for (int i = 0; i < count; i++) starts.add(0.12f + 0.3f * i / Math.max(1, count - 1));
        java.util.Collections.shuffle(starts, stage.random);
        for (int i = 0; i < count; i++) {
            float a = (i - (count - 1) / 2f) * 0.62f;
            spot[i] = new float[]{sin(a) * 8, cos(a) * 8};
            base[i] = starts.get(i);
            climb[i] = 0.05f + stage.random.nextFloat() * 0.45f;
            stacks[i] = bone();
            stacks[i].add(block("polished_blackstone", 0, 0.9f, 0.2f, 1.4f, 1.8f, 1.2f));
            stacks[i].add(block("blackstone", 0, 2.2f, 0.2f, 1.6f, 0.8f, 1.4f));
            stacks[i].add(block("blackstone", -0.3f, 3.4f, 0.4f, 0.7f, 1.6f, 0.7f));
            stacks[i].add(block("iron_bars", 0, 0.7f, -0.45f, 0.8f, 0.7f, 0.15f));
            stacks[i].add(block("glass", 0.95f, 2.0f, -0.35f, 0.3f, 3.6f, 0.3f));
            stacks[i].add(block("iron_block", 0.95f, 0.15f, -0.35f, 0.5f, 0.3f, 0.5f));
            stacks[i].add(block("iron_block", 0.95f, 3.9f, -0.35f, 0.45f, 0.2f, 0.45f));
            gauges[i] = bone();
            gauges[i].add(block("red_concrete", 0.95f, 0.5f, -0.35f, 0.24f, 1, 0.24f));
            caps[i] = bone();
            caps[i].add(block("blue_ice", 0, 2.85f, 0.2f, 1.5f, 0.5f, 1.3f));
            caps[i].add(block("packed_ice", -0.3f, 4.35f, 0.4f, 0.85f, 0.35f, 0.85f));
        }
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private int hits() {
        return Math.round(stage.option("punches"));
    }

    private final int[] taken = new int[5];

    @Override
    protected int window() {
        return count * (70 + hits() * 12) + 180;
    }

    @Override
    protected String task() {
        return "Douse the hottest first!";
    }

    /** How full a furnace's gauge is, 0 to 1. */
    private float heat(int i, int t) {
        return base[i] + climb[i] * clamp01((t - stage.warn()) / (float) Math.max(1, deadline() - stage.warn()));
    }

    private int hottest(int t) {
        int best = -1;
        for (int i = 0; i < count; i++) {
            if (!doused[i] && (best < 0 || heat(i, t) > heat(best, t))) best = i;
        }
        return best;
    }

    private int every() {
        return Math.max(40, ticks(stage.option("puff-every")));
    }

    private float wide() {
        return Brands.limit(1.3f * stage.size(), 1.0f, 2.0f);
    }

    /** A tongue of flame from one furnace toward the middle. */
    private Hit.Lane tongue(int i) {
        return new Hit.Lane(spot[i][0] * 0.88f, spot[i][1] * 0.88f, spot[i][0] * 0.3f, spot[i][1] * 0.3f, wide(), 0, 2.4f);
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        int since = t - stage.warn() - 24;
        if (since >= 0 && since % every() < 4) {
            int k = since / every();
            // Two tongues, taking turns along the row
            for (int j = 0; j < 2; j++) {
                int i = (k + j * (count / 2)) % count;
                if (!doused[i]) hits.add(tongue(i));
            }
        }
        for (float[] b : spits) {
            if (t >= b[2] && t < b[2] + 3) hits.add(new Hit.Circle(b[0], b[1], 2.2f, 0, 3));
        }
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        for (int i = 0; i < count; i++) {
            if (!id.equals("furnace" + i) || doused[i] || now - struck < 8) continue;
            struck = now;
            if (heat(i, now) >= heat(hottest(now), now) - TIE) {
                if (++taken[i] >= hits()) {
                    doused[i] = true;
                    out++;
                    drenched = i;
                    if (out % 2 == 0) stage.release(by);
                }
            } else {
                float[] p = {spot[i][0] * 0.72f, spot[i][1] * 0.72f};
                spits.add(new float[]{p[0], p[1], now + 24});
                wrong = by;
            }
        }
    }

    @Override
    protected boolean done() {
        return out >= count;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        if (wrong != null) {
            f.sound("block.note_block.didgeridoo", wrong.pos.x, 1, wrong.pos.z, 4f, 0.5f);
            debt.brand(f, wrong);
            wrong = null;
        }
        if (drenched >= 0) {
            Brands.hiss(f, spot[drenched][0] * 0.9f, 2.5f, spot[drenched][1] * 0.9f);
            drenched = -1;
        }
        for (int i = 0; i < count; i++) {
            float x = spot[i][0], z = spot[i][1];
            float yaw = angle(x, z);
            float h = heat(i, t);
            float shake = !doused[i] && h > 0.75f ? sin(t * 2.2 + i) * 0.04f : 0;
            f.bone(stacks[i]).at(x + shake, -6 * (1 - rise), z).rotY(yaw);
            f.bone(gauges[i]).at(x + shake, 0.3f - 6 * (1 - rise), z).rotY(yaw)
                    .scale(1, doused[i] ? 0.15f : 3.4f * clamp01(h), 1);
            Frame.State ice = f.bone(caps[i]).at(x, 0, z).rotY(yaw);
            if (!doused[i]) ice.hide();
            if (!doused[i] && !succeeded() && t < deadline()) {
                f.target("furnace" + i, x * 0.85f, 1.3f, z * 0.85f, 0.8f);
                if (t % Math.max(2, Math.round(10 - h * 8)) == 0) {
                    f.particle("FLAME", x * 1.03f, 4.4f, z * 1.03f, 1 + Math.round(h * 4), 0.3f);
                }
            }
        }
        if (!succeeded() && t < deadline() && t >= stage.warn()) {
            for (Hit hit : hazard(t)) {
                if (!(hit instanceof Hit.Lane lane)) continue;
                for (int d = 0; d <= 6; d++) {
                    float u = d / 6f;
                    f.particle("FLAME", lerp(lane.x1(), lane.x2(), u), 0.8f, lerp(lane.z1(), lane.z2(), u), 5, 0.4f);
                }
                f.sound("entity.blaze.shoot", lane.x1(), 1, lane.z1(), 2f, 0.6f);
            }
            for (float[] b : spits) {
                if (t == (int) b[2]) f.particle("FLAME", b[0], 1, b[1], 60, 1.3f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        int i = hottest(t);
        if (i < 0) return Coach.NONE;
        float x = spot[i][0] * 0.68f, z = spot[i][1] * 0.68f;
        Coach go = Coach.run(x, z, "Douse the tallest gauge").lookingAt(spot[i][0], spot[i][1]);
        return me.distanceXZ(x, z) < 1.8f ? go.striking("furnace" + i) : go;
    }
}
