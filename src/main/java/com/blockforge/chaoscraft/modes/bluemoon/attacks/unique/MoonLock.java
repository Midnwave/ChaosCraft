package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon is locked out. Three stone rings turn with it, each with one keyway, and every so often the
 * light dammed behind them bursts out of each wrong one. Work the levers until all three face the moon.
 */
final class MoonLock extends MoonJob {
    private static final float[] RADIUS = {3, 5, 7};
    private static final float FROM = 3.6f;
    private static final float END = 11.3f;

    private final int[] off = new int[3];
    private final float[] shown = new float[3];
    private final float[][] levers = new float[3][];
    private final int[] struck = {-100, -100, -100};
    private final List<float[]> comets = new ArrayList<>();
    private final Bone[] falling = new Bone[4];
    private final Bone[] rings = new Bone[3];
    private final Bone[] leaks = new Bone[3];
    private final Bone[] stands = new Bone[3];
    private final Bone[] arms = new Bone[3];
    private Bone moon, light, hub;
    private int notches, cometGap, nextComet, flashGap;
    private float start, pace;

    @Override
    protected void make() {
        notches = Math.round(stage.option("notches"));
        pace = (stage.random.nextBoolean() ? 1 : -1) * 0.032f * stage.option("turn-speed")
                * clamp(stage.speed(), 0.9f, 1.3f);
        cometGap = ticks(stage.option("comet-gap-ticks"), 24);
        flashGap = ticks(stage.option("flash-gap-ticks"), 28);
        nextComet = stage.warn() + 20;
        start = stage.random.nextFloat() * TAU;
        float turn = stage.random.nextFloat() * TAU;
        String[] stone = {"chiseled_stone_bricks", "polished_tuff", "deepslate_tiles"};
        String[] mark = {"lapis_block", "gold_block", "amethyst_block"};
        for (int i = 0; i < 3; i++) {
            off[i] = 1 + stage.random.nextInt(notches - 1);
            shown[i] = off[i];
            levers[i] = around(i, 3, 9.6f, turn);
            rings[i] = bone();
            int segments = 14 + i * 8;
            for (int k = 0; k < segments; k++) {
                float a = TAU * (k + 0.5f) / segments;
                // The keyway is left round +z
                if (Math.abs(Math.atan2(Math.sin(a), Math.cos(a))) < 0.5) continue;
                rings[i].add(box(stone[i], sin(a) * RADIUS[i], 0.14f, cos(a) * RADIUS[i],
                        TAU * RADIUS[i] / segments * 1.05f, 0.22f, 0.4f).rotY(a));
            }
            for (int side = -1; side <= 1; side += 2) {
                rings[i].add(box(mark[i], side * sin(0.55f) * RADIUS[i], 0.3f, cos(0.55f) * RADIUS[i],
                        0.35f, 0.45f, 0.45f));
            }
            leaks[i] = bone();
            leaks[i].add(box("white_stained_glass", 0, 0.16f, (FROM + END) / 2, 0.45f, 0.32f, END - FROM));
            leaks[i].add(box("sea_lantern", 0, 0.08f, (FROM + END) / 2, 0.14f, 0.1f, END - FROM));
            stands[i] = bone();
            stands[i].add(box("polished_blackstone", 0, 0.4f, 0, 0.9f, 0.8f, 0.9f));
            stands[i].add(box(mark[i], 0, 0.95f, 0, 0.4f, 0.3f, 0.4f));
            arms[i] = bone();
            arms[i].add(box("iron_chain", 0, 0.55f, 0, 0.2f, 1.1f, 0.2f));
            arms[i].add(box(mark[i], 0, 1.15f, 0, 0.42f, 0.42f, 0.42f).rotY(PI / 4));
        }
        moon = bone();
        UniqueKit.greatMoon(moon, "white_concrete", "light_gray_concrete", 2.2f * stage.size(), 2);
        light = bone();
        light.add(box("light_blue_stained_glass", 0, 0, 7, 1f, 0.1f, 14));
        light.add(box("sea_lantern", 0, 0, 7, 0.25f, 0.12f, 14));
        hub = bone();
        hub.add(box("chiseled_quartz_block", 0, 0.1f, 0, 1.2f, 0.2f, 1.2f).rotY(PI / 4));
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            orb(falling[i], "blackstone", 0.55f, 0, 0, 0);
        }
    }

    @Override
    protected float yardRadius() {
        return 11.5f;
    }

    @Override
    protected int window() {
        return Math.round((notches * 60 + 420) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Punch the levers until every keyway faces the moon. Jump the leaking light";
    }

    /** Where the moon stands; the whole lock turns with it. */
    private float bearing(int t) {
        return start + pace * Math.max(0, t - stage.warn());
    }

    private float keyway(int ring, int t) {
        return bearing(t) + TAU * off[ring] / notches;
    }

    /** The tick of the burst that is on, or coming next. */
    private int flash(int t) {
        int first = stage.warn() + 40;
        return first + Math.max(0, Math.floorDiv(t - first - 3, flashGap) + 1) * flashGap;
    }

    /** A ring only just turned holds its light back, so it never bursts on someone unawares. */
    private boolean dammed(int ring, int when) {
        return off[ring] != 0 && struck[ring] < when - 24;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        int when = flash(t);
        for (int i = 0; i < 3; i++) {
            if (t < when || !dammed(i, when)) continue;
            float a = keyway(i, when);
            hits.add(new Hit.Lane(sin(a) * FROM, cos(a) * FROM, sin(a) * END, cos(a) * END, 0.7f, 0, 3));
        }
        for (float[] comet : comets) {
            if (t >= comet[0] && t < comet[0] + 3) hits.add(new Hit.Circle(comet[1], comet[2], 1.2f, 0, 3));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        for (int i = 0; i < 3; i++) f.target("lever" + i, levers[i][0], 1.3f, levers[i][1], 0.7f);
        if (t >= nextComet) {
            float[] at = UniqueKit.ahead(stage.target, 6, 10.5f);
            comets.add(new float[]{t + 30, at[0], at[1]});
            nextComet = t + cometGap;
            replan();
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = id.charAt(id.length() - 1) - '0';
        if (now - struck[i] < 10) return;
        struck[i] = now;
        off[i] = (off[i] + 1) % notches;
        replan();
    }

    @Override
    protected boolean done() {
        if (off[0] != 0 || off[1] != 0 || off[2] != 0) return false;
        UniqueKit.relieve(stage);
        return true;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float facing = bearing(succeeded() ? succeededAt() : t);
        for (int i = 0; i < 3; i++) {
            float want = off[i];
            // Always turn the same way, round past the top
            if (want + 0.01f < shown[i]) shown[i] -= notches;
            shown[i] += Math.min(want - shown[i], 0.12f);
            f.bone(rings[i]).at(0, -1 + rise, 0).rotY(facing + TAU * shown[i] / notches);
            int when = flash(t);
            if (off[i] == 0 || succeeded() || t >= deadline() || t < stage.warn() - 10) {
                f.bone(leaks[i]).hide();
            } else if (dammed(i, when) && t >= when - 20) {
                // Swings to where it will burst, swells, and lets go
                float wide = t >= when ? 1.6f : 0.25f + 0.5f * smooth((t - when + 20) / 20f);
                f.bone(leaks[i]).at(0, 0, 0).rotY(keyway(i, when)).scale(wide, t >= when ? 6 : 1, 1);
                if (t == when) {
                    float a = keyway(i, when);
                    f.sound("block.beacon.deactivate", sin(a) * 7, 1, cos(a) * 7, 4f, 1.8f);
                    dustLine(f, SILVER, sin(a) * FROM, 1.4f, cos(a) * FROM, sin(a) * END, 1.4f, cos(a) * END, 18);
                }
            } else {
                f.bone(leaks[i]).at(0, 0, 0).rotY(keyway(i, t)).scale(0.25f, 0.5f, 1);
            }
            float x = levers[i][0], z = levers[i][1];
            f.bone(stands[i]).at(x, -2 * (1 - rise), z).rotY(heading(x, z));
            float pulled = clamp((t - struck[i]) / 8f, 0, 1);
            f.bone(arms[i]).at(x, 0.8f - 2 * (1 - rise), z).rotY(heading(x, z)).rotX(0.6f * sin(PI * pulled));
            if (t == struck[i] + 1) {
                f.sound("block.chain.place", x, 1, z, 4f, 0.7f);
                f.sound("block.note_block.pling", x, 1, z, 4f, off[i] == 0 ? 2f : 1f);
            }
            if (off[i] == 0 && t % 8 == 0) f.particle("END_ROD", x, 2.4f, z, 3, 0.3f);
        }
        float mx = sin(facing) * 14, mz = cos(facing) * 14;
        f.bone(moon).at(mx, 5 * rise, mz).rotY(facing);
        f.bone(hub).at(0, 0, 0).rotY(t * 0.02);
        if (succeeded()) {
            f.bone(light).at(0, 0.3f, 0).rotY(facing).scale(1 + smooth((t - succeededAt()) / 10f), 1, 1);
            if (t == succeededAt() + 1) {
                chime(f, 0, 2, 0, 6f, 1.4f);
                dustLine(f, SILVER, mx, 5, mz, 0, 0.3f, 0, 30);
                f.particle("END_ROD", 0, 2, 0, 50, 0.6f);
            }
        } else {
            f.bone(light).hide();
            // Where the keyways have to come to
            if (t % 6 == 0) {
                dustLine(f, GOLD, sin(facing), 0.1f, cos(facing), sin(facing) * 8.5f, 0.1f, cos(facing) * 8.5f, 12);
            }
        }
        int slot = 0;
        for (float[] comet : comets) {
            float left = comet[0] - t;
            if (left < -5 || left > 30 || slot >= falling.length) continue;
            f.bone(falling[slot++]).at(comet[1], Math.max(0.3f, left * 0.4f), comet[2]).rotX(t * 0.3);
            if (left > 0) f.particle("FLAME", comet[1], left * 0.4f + 0.8f, comet[2], 2, 0.15f);
            if (left > 0 && t % 5 == 0) dustRing(f, BLOOD, comet[1], 0.15f, comet[2], 1.2f, 12);
            if (left == 0) burst(f, comet[1], 0.3f, comet[2], 1.2f);
        }
        for (int i = slot; i < falling.length; i++) f.bone(falling[i]).hide();
        if (!succeeded() && t > stage.warn() && t % 20 == 0) f.sound("block.note_block.hat", 0, 1, 0, 3f, 0.6f);
        if (t % 5 == 0) UniqueKit.motes(f, stage.random, 10, 4);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        for (int i = 0; i < 3; i++) {
            if (off[i] == 0) continue;
            float x = levers[i][0], z = levers[i][1];
            Coach go = Coach.run(x * 0.9f, z * 0.9f, "Turn the lever").lookingAt(x, z);
            return me.distanceXZ(x, z) <= 3.4f && t - struck[i] >= 10 ? go.striking("lever" + i) : go;
        }
        return Coach.NONE;
    }
}
