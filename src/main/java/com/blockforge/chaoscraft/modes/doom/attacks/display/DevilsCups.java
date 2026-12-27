package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A shell game with iron cauldrons. Watch which one the ember goes under, follow it through the
 * shuffle while hopping the heat rings, then punch that cauldron. A wrong one erupts.
 */
public class DevilsCups extends DoomJob {
    private static final float ROUND = 5.5f;
    private static final int SHOW = 36;

    private Bone[] cups;
    private int count, rounds, swaps, won;
    private int[][] shuffle;
    private final int[] slot = new int[5];
    private int begun, choosing, wrongAt = -100;
    private float turn, wrongX, wrongZ;

    @Override
    protected void make() {
        count = Math.round(stage.option("cups"));
        rounds = Math.round(stage.option("rounds"));
        swaps = Math.round(stage.option("swaps"));
        turn = stage.random.nextFloat() * TAU;
        shuffle = new int[64][2];
        for (int[] pair : shuffle) {
            pair[0] = stage.random.nextInt(count);
            pair[1] = (pair[0] + 1 + stage.random.nextInt(count - 1)) % count;
        }
        // The ember starts under a random cup's place
        for (int i = 0; i < count; i++) slot[i] = i;
        int start = stage.random.nextInt(count);
        slot[start] = 0;
        slot[0] = start;
        cups = new Bone[count];
        for (int i = 0; i < count; i++) {
            cups[i] = bone();
            float[][] tiers = {{1.15f, 0.35f}, {1.05f, 0.95f}, {0.85f, 1.55f}};
            for (float[] tier : tiers) band(cups[i], "polished_blackstone", tier[0], 10, 0.35f, 0.62f, tier[1]);
            band(cups[i], "gold_block", 1.3f, 12, 0.3f, 0.2f, 0.1f);
            add(cups[i], Shapes.disc("blackstone", 0.75f, 0.35f, 2.0f, 3));
            cups[i].add(block("gold_block", 0, 2.35f, 0, 0.5f, 0.35f, 0.5f));
        }
        begun = stage.warn();
    }

    @Override
    protected float yardRadius() {
        return 9.5f;
    }

    private int swapTicks() {
        return ticks(stage.option("swap-ticks"));
    }

    @Override
    protected int window() {
        return 90 + rounds * (SHOW + swaps * Math.round(stage.option("swap-ticks")) + 110);
    }

    @Override
    protected String task() {
        return "Follow the ember!";
    }

    private int shown() {
        return begun + ticks(SHOW);
    }

    private int mixed() {
        return shown() + swaps * swapTicks();
    }

    /** Where cup i stands now: the slots it has been swapped into, or on its way between two. */
    private float[] cup(int i, int t) {
        int[] at = slot.clone();
        int done = t < shown() ? 0 : Math.min(swaps, (t - shown()) / swapTicks());
        int first = won * swaps % (shuffle.length - swaps);
        for (int s = 0; s < done; s++) exchange(at, shuffle[first + s]);
        float angle = turn + TAU * at[i] / count;
        float radius = ROUND;
        if (t >= shown() && done < swaps) {
            int[] after = at.clone();
            exchange(after, shuffle[first + done]);
            if (after[i] != at[i]) {
                float u = smooth(((t - shown()) % swapTicks()) / (float) swapTicks());
                float step = wrap(TAU * (after[i] - at[i]) / count);
                angle += step * u;
                radius += (after[i] > at[i] ? 1.8f : -2.2f) * sin(PI * u);
            }
        }
        return new float[]{sin(angle) * radius, cos(angle) * radius};
    }

    /** Swaps whatever stands on two places. */
    private void exchange(int[] at, int[] pair) {
        for (int c = 0; c < count; c++) {
            if (at[c] == pair[0]) at[c] = pair[1];
            else if (at[c] == pair[1]) at[c] = pair[0];
        }
    }

    @Override
    protected void work(int t, Frame f) {
        choosing = t >= mixed() + 4 ? 1 : 0;
    }

    /** Keeps the places the cups ended in and starts the next shuffle. */
    private void again() {
        int[] at = slot.clone();
        int first = won * swaps % (shuffle.length - swaps);
        for (int s = 0; s < swaps; s++) exchange(at, shuffle[first + s]);
        System.arraycopy(at, 0, slot, 0, at.length);
        begun = now + 12;
        choosing = 0;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (choosing == 0) return;
        int i = Integer.parseInt(id.substring(3));
        float[] at = cup(i, now);
        if (i == 0) {
            again();
            won++;
        } else {
            wrongAt = now;
            wrongX = at[0];
            wrongZ = at[1];
            again();
            begun = now + 40;
        }
    }

    @Override
    protected boolean done() {
        return won >= rounds;
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        int every = ticks(48);
        float speed = 0.3f * stage.speed();
        for (int from = stage.warn() + 20; from <= t; from += every) {
            float radius = (t - from) * speed;
            if (radius <= 11) hits.add(new Hit.Ring(0, 0, radius, 0.55f * stage.size(), 0, 0.7f));
        }
        if (t >= wrongAt + 20 && t < wrongAt + 24) hits.add(new Hit.Circle(wrongX, wrongZ, 2.6f, 0, 3));
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 18f);
        float lift = t < begun + 6 ? 0 : t < shown() ? Math.min(1, Math.min(t - begun - 6, shown() - t) / 8f) : 0;
        for (int i = 0; i < count; i++) {
            float[] at = cup(i, t);
            float up = i == 0 ? lift * 2.4f : 0;
            if (succeeded()) up = i == 0 ? smooth((t - succeededAt()) / 12f) * 4 : -smooth((t - succeededAt()) / 12f) * 3;
            f.bone(cups[i]).at(at[0], up - 2.8f * (1 - rise), at[1]);
            if (choosing == 1 && !succeeded() && t < deadline()) {
                f.target("cup" + i, at[0], 1.2f, at[1], 1.1f);
                if (t % 6 == 0) f.particle("ENCHANT", at[0], 2.9f, at[1], 6, 0.4f);
            }
            if (i == 0 && (lift > 0 || succeeded())) {
                f.prop("ember", "item:magma_cream", at[0], 0.8f, at[1], t * 0.2f, 1.4f);
                f.particle("FLAME", at[0], 0.8f, at[1], 3, 0.3f);
            }
        }
        if (t == 2) f.sound("entity.evoker.prepare_summon", 0, 2, 0, 2f, 0.7f);
        if (t >= shown() && t < mixed() && (t - shown()) % swapTicks() == 0) {
            f.sound("block.iron_trapdoor.close", 0, 1, 0, 2.5f, 0.6f + 0.05f * ((t - shown()) / swapTicks()));
        }
        if (t == mixed() + 4 && !succeeded()) {
            f.notice("Which one?", 0xFFD84A);
            f.sound("block.note_block.chime", 0, 2, 0, 3f, 0.8f);
        }
        if (t == wrongAt + 1) f.sound("entity.witch.celebrate", 0, 2, 0, 2.5f, 0.6f);
        if (t >= wrongAt && t < wrongAt + 20 && t % 3 == 0) f.particle("LAVA", wrongX, 0.5f, wrongZ, 8, 1.2f);
        if (t == wrongAt + 20) {
            f.particle("EXPLOSION", wrongX, 1, wrongZ, 6, 1.2f);
            f.sound("entity.generic.explode", wrongX, 1, wrongZ, 3f, 0.8f);
        }
        if (t % 4 == 0 && !succeeded()) {
            float since = t - (stage.warn() + 20);
            if (since >= 0) {
                float radius = (since % ticks(48)) * 0.3f * stage.speed();
                if (radius <= 11) halo(f, 0xFF7722, 0, 0, radius, 0.3f, Math.max(8, Math.round(radius * 4)));
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        float[] ember = cup(0, t);
        if (choosing == 0) return Coach.go(0, 0, "Watch the ember").lookingAt(ember[0], ember[1]);
        float length = (float) Math.hypot(ember[0], ember[1]);
        Coach go = Coach.run(ember[0] * (1 - 2 / length), ember[1] * (1 - 2 / length), "That one!")
                .lookingAt(ember[0], ember[1]);
        return me.distanceXZ(ember[0], ember[1]) <= 3.5f ? go.striking("cup0") : go;
    }
}
