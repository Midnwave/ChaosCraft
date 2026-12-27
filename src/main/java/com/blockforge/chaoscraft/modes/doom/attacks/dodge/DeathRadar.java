package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A war tower sweeps the yard with its targeting beam. It only sees what moves, so freeze as the beam
 * passes over you, then get off the spot it noted before the shell arrives.
 */
public class DeathRadar extends DoomZones {
    private static final float TZ = 4;
    private static final int LENGTH = 11;

    private Bone tower, dish;
    private final Bone[] beams = new Bone[2];
    private Bone[] shells, marks;
    private float start;
    private int way, turnsBack, second;
    private float[][] spots;
    private int[] lockedAt;
    private int count;
    private float wasAhead = Float.NaN;

    @Override
    protected void build() {
        start = Kit.PI + (stage.random.nextBoolean() ? 1.9f : -1.9f);
        way = stage.random.nextBoolean() ? 1 : -1;
        turnsBack = stage.warn() + ticks(100 + stage.random.nextInt(30));
        second = stage.warn() + ticks(190);
        int most = 8;
        spots = new float[most][];
        lockedAt = new int[most];

        tower = bone();
        for (int i = 0; i < 4; i++) {
            float w = 2.2f - i * 0.4f;
            tower.add(Kit.block(i % 2 == 0 ? "polished_blackstone_bricks" : "iron_block", 0, 0.7f + i * 1.3f, 0, w, 1.3f, w));
        }
        tower.add(Kit.block("yellow_concrete", 0, 1.35f, 0, 2.0f, 0.2f, 2.0f));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 4 + Math.PI / 2 * i;
            tower.add(Kit.block("netherite_block", sin(a) * 1.6f, 0.5f, cos(a) * 1.6f, 0.4f, 1.0f, 1.2f).rotY(a));
        }
        dish = bone();
        dish.add(Kit.block("iron_block", 0, 6.2f, 0.4f, 3.0f, 1.8f, 0.25f).rotX(-0.25));
        dish.add(Kit.block("white_concrete", 0, 6.2f, 0.55f, 2.2f, 1.2f, 0.1f).rotX(-0.25));
        dish.add(Kit.block("iron_block", 0, 6.2f, 1.2f, 0.14f, 0.14f, 1.4f));
        dish.add(Kit.block("redstone_block", 0, 6.2f, 1.95f, 0.45f, 0.45f, 0.45f).glow(0xFF0000));
        dish.add(Kit.block("netherite_block", 0, 5.4f, 0, 0.6f, 0.6f, 0.6f));
        for (int k = 0; k < 2; k++) {
            beams[k] = bone();
            for (int i = 0; i < LENGTH; i++) {
                float d = 2.4f + i;
                beams[k].add(Kit.block("red_stained_glass", 0, 0.12f, d, 1.6f * stage.size(), 0.08f, 1));
                if (i % 2 == 0) {
                    beams[k].add(Kit.block("red_stained_glass", 0, 1.2f, d, 0.08f, 2.1f, 0.08f));
                    beams[k].add(Kit.block("redstone_block", 0, 2.3f, d, 0.16f, 0.16f, 0.16f));
                }
            }
        }
        shells = new Bone[most];
        marks = new Bone[most];
        for (int i = 0; i < most; i++) {
            shells[i] = bone();
            shells[i].add(Kit.block("netherite_block", 0, 0, 0, 0.8f, 1.7f, 0.8f));
            shells[i].add(Kit.block("netherite_block", 0, 0, 0, 0.79f, 1.69f, 0.79f).rotY(Math.PI / 4));
            shells[i].add(Kit.block("redstone_block", 0, -1.0f, 0, 0.45f, 0.45f, 0.45f));
            shells[i].add(Kit.block("orange_stained_glass", 0, 1.5f, 0, 0.4f, 1.3f, 0.4f));
            marks[i] = bone();
            for (int k = 0; k < 4; k++) {
                double a = Math.PI / 2 * k + Math.PI / 4;
                marks[i].add(Kit.block("red_concrete", sin(a) * 1.9f, 0.07f, cos(a) * 1.9f, 1.3f, 0.1f, 0.22f).rotY(a));
                marks[i].add(Kit.block("yellow_concrete", sin(a) * 0.9f, 0.07f, cos(a) * 0.9f, 0.18f, 0.1f, 1.0f).rotY(a));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, TZ, 11);
    }

    private float shellSize() {
        return stage.option("blast-radius") * stage.size();
    }

    private float rate() {
        return Math.min(0.085f, 0.062f * stage.speed());
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks"));
    }

    private float angle(int k, int t) {
        int from = stage.warn();
        float swept;
        if (t < from) swept = 0;
        else if (t < turnsBack) swept = (t - from) * rate();
        else {
            // It pauses, then comes back the other way
            swept = (turnsBack - from) * rate() - Math.max(0, t - turnsBack - 12) * rate();
        }
        return start + way * swept + k * Kit.PI;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < 2; k++) {
            if (k == 1 && t < second) continue;
            float a = angle(k, t);
            for (int i = 0; i < LENGTH; i += 2) {
                float d = 2.4f + i;
                hits.add(new Hit.Motion(sin(a) * d, TZ + cos(a) * d, 1.1f * stage.size()));
            }
        }
        for (int i = 0; i < count; i++) {
            int lands = lockedAt[i] + ticks(28);
            if (t >= lands && t < lands + 2) {
                hits.add(new Hit.Circle(spots[i][0], spots[i][1], shellSize(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        Actor who = stage.target;
        float rise = smooth(t / 16f);
        float low = -6 * (1 - rise);
        put(f, tower, 0, low, TZ);
        float facing = angle(0, t);
        put(f, dish, 0, low, TZ).rotY(facing);
        for (int k = 0; k < 2; k++) {
            Frame.State beam = put(f, beams[k], 0, 0, TZ).rotY(angle(k, t));
            if (k == 1 && t < second - 24 || t < 10) beam.hide();
            if (k == 1 && t >= second - 24 && t < second && t % 4 < 2) beam.hide();
        }
        // The moment the first beam has passed a few ticks over you, it sends a shell there
        float at = Kit.angle(who.pos.x, who.pos.z - TZ);
        float ahead = wrap(at - facing) * (t < turnsBack + 12 ? way : -way);
        if (t > stage.warn() + 4 && count < spots.length && t + ticks(40) < duration()
                && !Float.isNaN(wasAhead) && wasAhead > -0.35f && ahead <= -0.35f && wasAhead < 1
                && (count == 0 || t - lockedAt[count - 1] > ticks(34))) {
            spots[count] = new float[]{who.pos.x, who.pos.z};
            lockedAt[count] = t;
            count++;
            replan();
            sound(f, "block.note_block.bit", who.pos.x, who.pos.z, 3f, 2f);
            sound(f, "block.dispenser.launch", 0, TZ, 3f, 0.5f);
        }
        wasAhead = ahead;
        for (int i = 0; i < spots.length; i++) {
            Frame.State shell = put(f, shells[i], 0, 0, 0);
            Frame.State mark = put(f, marks[i], 0, 0, 0);
            int lands = i < count ? lockedAt[i] + ticks(28) : -1;
            if (i >= count || t >= lands + 2) {
                shell.hide();
                mark.hide();
                continue;
            }
            float u = clamp01((t - lockedAt[i]) / (float) (lands - lockedAt[i]));
            shell.pos.set(spots[i][0], ground + 1 + 24 * (1 - u * u), spots[i][1]);
            shell.rotY(t * 0.3);
            mark.pos.set(spots[i][0], ground, spots[i][1]);
            mark.rotY(t * 0.1).scale(shellSize() / 2.4f * (1.15f - 0.15f * u));
            if (t == lands) {
                sound(f, "entity.generic.explode", spots[i][0], spots[i][1], 3f, 0.8f);
                burst(f, "EXPLOSION_EMITTER", spots[i][0], 0.5f, spots[i][1], 1, 0);
                burst(f, "FLAME", spots[i][0], 0.4f, spots[i][1], 30, 1.4f);
            }
        }
        if (t == 0) {
            sound(f, "block.beacon.activate", 0, TZ, 3f, 1.4f);
            f.notice("Freeze while the beam is on you", 0xFF4444);
        }
        if (t == turnsBack) {
            f.notice("It turns back!", 0xFFAA33);
            sound(f, "block.grindstone.use", 0, TZ, 3f, 1.4f);
        }
        if (t == second - 24) {
            f.notice("A second beam!", 0xFF4444);
            sound(f, "block.beacon.power_select", 0, TZ, 3f, 1.8f);
        }
        if (t >= stage.warn() && t % 8 == 0) sound(f, "block.note_block.pling", sin(facing) * 6, TZ + cos(facing) * 6, 1.5f, 0.8f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
