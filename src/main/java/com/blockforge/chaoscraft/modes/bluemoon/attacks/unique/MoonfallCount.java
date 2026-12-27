package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon is coming down, leaning first on one brace and then another. Get under whichever it leans to
 * and hold there until the brace shoves it back. A brace left alone takes the whole weight.
 */
final class MoonfallCount extends MoonJob {
    private static final float OUT = 7;
    private static final float WAVE = 0.3f;
    private static final float HOLD = 1.9f;

    private final float[][] braces = new float[3][];
    /** {tick it starts, brace, ticks held, 1 once pushed back} */
    private final List<int[]> leans = new ArrayList<>();
    private final List<Float> pulses = new ArrayList<>();
    private final List<float[]> chunks = new ArrayList<>();
    private final Bone[] falling = new Bone[5];
    private final Bone[] pylons = new Bone[3];
    private final Bone[] pads = new Bone[3];
    private final Bone[] beams = new Bone[3];
    private Bone moon;
    private int need, lean, hold, chunkGap, pushed, nextChunk, nextPulse;

    @Override
    protected void make() {
        need = Math.round(stage.option("pushes"));
        hold = ticks(stage.option("hold-ticks"), 14);
        lean = Math.max(hold + 64, ticks(stage.option("lean-ticks"), 60));
        chunkGap = ticks(stage.option("chunk-gap-ticks"), 24);
        nextChunk = stage.warn() + 30;
        nextPulse = stage.warn() + 50;
        float turn = stage.random.nextFloat() * TAU;
        for (int i = 0; i < 3; i++) {
            braces[i] = around(i, 3, OUT, turn);
            pylons[i] = bone();
            pylons[i].add(box("polished_tuff", 0, 0.5f, 0, 0.8f, 1f, 0.8f));
            pylons[i].add(box("lightning_rod", 0, 1.6f, 0, 0.5f, 1.3f, 0.5f));
            pylons[i].add(box("amethyst_block", 0, 2.4f, 0, 0.45f, 0.45f, 0.45f).rotY(PI / 4));
            pads[i] = bone();
            ring(pads[i], "amethyst_block", HOLD, 18, 0.18f, 0.1f, 0.06f);
            beams[i] = bone();
            link(beams[i], "purple_stained_glass", 0.6f);
        }
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 3.2f * stage.size(), 3);
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            orb(falling[i], "end_stone", 0.65f, 0, 0, 0);
        }
    }

    @Override
    protected float yardRadius() {
        return 11.5f;
    }

    @Override
    protected int window() {
        return Math.round(((need + 2) * lean + 60) * stage.speed());
    }

    @Override
    protected String task() {
        return "Stand by whichever brace the moon leans to, until it is shoved back";
    }

    private int[] current(int t) {
        for (int i = leans.size() - 1; i >= 0; i--) {
            int[] one = leans.get(i);
            if (t >= one[0] && t < one[0] + lean) return one;
        }
        return null;
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        int[] now = current(t);
        if (now == null) {
            int last = leans.isEmpty() ? -1 : leans.get(leans.size() - 1)[1];
            int next = last < 0 ? stage.random.nextInt(3) : (last + 1 + stage.random.nextInt(2)) % 3;
            now = new int[]{t, next, 0, 0};
            leans.add(now);
            replan();
            f.sound("entity.warden.nearby_close", braces[next][0], 3, braces[next][1], 5f, 0.6f);
        }
        float x = braces[now[1]][0], z = braces[now[1]][1];
        if (now[3] == 0) {
            boolean held = false;
            for (Actor actor : stage.actors) held |= actor.air < 1.3f && actor.distanceXZ(x, z) <= HOLD;
            if (held) {
                now[2]++;
                if (t % 5 == 0) f.sound("block.beacon.power_select", x, 1, z, 3f, 0.6f + now[2] / (float) hold);
                if (now[2] >= hold) {
                    now[3] = 1;
                    pushed++;
                    for (Actor actor : stage.actors) {
                        if (actor.distanceXZ(x, z) <= HOLD) stage.release(actor);
                    }
                    replan();
                    f.sound("block.bell.resonate", 0, 8, 0, 6f, 1.3f);
                    burst(f, x, 2.4f, z, 1.6f);
                    f.notice("Shoved back: " + pushed + " of " + need, GOLD);
                }
            }
        }
        if (t >= nextPulse) {
            pulses.add((float) t + 14);
            nextPulse = t + ticks(80, 56);
            replan();
        }
        if (t >= nextChunk) {
            float[] at = UniqueKit.ahead(UniqueKit.heaviest(stage), 6, 10.5f);
            chunks.add(new float[]{t + 30, at[0], at[1]});
            nextChunk = t + chunkGap;
            replan();
        }
    }

    @Override
    protected boolean done() {
        return pushed >= need;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int[] one : leans) {
            // A brace nobody shored up gives way under the weight
            int gives = one[0] + lean - 1;
            if (one[3] == 0 && t >= gives && t < gives + 4) {
                hits.add(new Hit.Circle(braces[one[1]][0], braces[one[1]][1], 3.3f, 0, 4));
            }
        }
        for (float born : pulses) {
            float radius = (t - born) * WAVE;
            if (radius >= 0.3f && radius < 12.5f) hits.add(new Hit.Ring(0, 0, radius, 0.75f, 0, 0.55f));
        }
        for (float[] chunk : chunks) {
            if (t >= chunk[0] && t < chunk[0] + 3) hits.add(new Hit.Circle(chunk[1], chunk[2], 1.25f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        for (Actor actor : stage.actors) f.affect(UniqueKit.STATUS, 1, actor.pos.x, actor.pos.z, 0.4f);
        f.sound("block.anvil.land", 0, 2, 0, 6f, 0.5f);
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        int[] one = current(t);
        float x = 0, z = 0, tilt = 0;
        if (one != null) {
            float since = t - one[0];
            tilt = one[3] == 1 ? Math.max(0, 1 - since / lean * 2) * 0.3f : smooth(since / (lean * 0.8f));
            x = braces[one[1]][0];
            z = braces[one[1]][1];
        }
        float sink = 13 - 4 * urgency();
        if (succeeded()) {
            float away = smooth((t - succeededAt()) / 25f);
            f.bone(moon).at(0, sink + 14 * away, 0).scale(1 - 0.6f * away);
        } else if (t >= deadline()) {
            f.bone(moon).at(0, Math.max(1.5f, sink - (t - deadline()) * 2f), 0).rotY(t * 0.05);
        } else {
            f.bone(moon).at(x * tilt * 0.55f, sink * rise + 14 * (1 - rise) - tilt * 2.5f, z * tilt * 0.55f)
                    .rotY(t * 0.01);
        }
        for (int i = 0; i < 3; i++) {
            float bx = braces[i][0], bz = braces[i][1];
            boolean leaning = one != null && one[1] == i && one[3] == 0 && !succeeded();
            f.bone(pylons[i]).at(bx, -3 * (1 - rise), bz).rotZ(leaning ? 0.04f * sin(t * 1.7) : 0);
            f.bone(pads[i]).at(bx, 0, bz).rotY(t * (leaning ? 0.12 : 0.01)).scale(leaning ? 1 : 0.7f, 1, leaning ? 1 : 0.7f);
            if (one != null && one[1] == i && (one[2] > 0 || succeeded())) {
                stretch(f.bone(beams[i]), bx, 2.5f, bz, x * tilt * 0.55f, sink - tilt * 2.5f - 2.5f, z * tilt * 0.55f);
            } else {
                f.bone(beams[i]).hide();
            }
            if (leaning && t % 4 == 0) {
                dustLine(f, BLOOD, bx, 3, bz, x * tilt * 0.55f, sink - 5, z * tilt * 0.55f, 8);
                dustRing(f, GOLD, bx, 0.2f, bz, HOLD * (1 - one[2] / (float) hold) + 0.2f, 14);
            }
        }
        if (one != null && one[3] == 0 && !succeeded() && t >= one[0] + lean - 30 && t % 3 == 0) {
            dustRing(f, BLOOD, braces[one[1]][0], 0.3f, braces[one[1]][1], 3.3f, 30);
        }
        for (int[] each : leans) {
            if (each[3] == 0 && t == each[0] + lean - 1) burst(f, braces[each[1]][0], 1, braces[each[1]][1], 3.4f);
        }
        int slot = 0;
        for (float[] chunk : chunks) {
            float left = chunk[0] - t;
            if (left < -5 || left > 30 || slot >= falling.length) continue;
            f.bone(falling[slot++]).at(chunk[1], Math.max(0.3f, left * 0.4f), chunk[2]).rotX(t * 0.3);
            if (left > 0 && t % 5 == 0) dustRing(f, FROST, chunk[1], 0.15f, chunk[2], 1.25f, 12);
            if (left == 0) burst(f, chunk[1], 0.3f, chunk[2], 1.2f);
        }
        for (int i = slot; i < falling.length; i++) f.bone(falling[i]).hide();
        for (float born : pulses) {
            float radius = (t - born) * WAVE;
            if (radius >= 0.3f && radius < 11.5f && t % 2 == 0) {
                dustRing(f, VIOLET, 0, 0.2f, 0, radius, Math.min(40, Math.round(radius * 6) + 6));
            }
            if (t == (int) born) f.sound("entity.warden.heartbeat", 0, 2, 0, 6f, 0.5f);
        }
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 10, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        int[] one = current(t);
        if (one == null || one[3] == 1) return Coach.run(me.pos.x * 0.7f, me.pos.z * 0.7f, "Watch which way it leans");
        return Coach.run(braces[one[1]][0], braces[one[1]][1], "Shore up the brace");
    }
}
