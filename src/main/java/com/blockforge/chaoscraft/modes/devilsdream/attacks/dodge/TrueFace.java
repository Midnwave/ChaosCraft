package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Three porcelain faces circle you. One of them weeps gold: that one is true. They trade places, and you
 * must never let the true one out of your sight, while bone scythes skim the floor to be jumped.
 */
final class TrueFace extends DreamScript {
    private static final int FACES = 3;
    private static final float ORBIT = 9.5f;

    private final Bone[] faces = new Bone[FACES];
    private Bone tear, halo, blade;
    private int swaps, first, step, move;
    private int[] a, b;
    private int[] trueSlot;
    private float spin, turned, pace;
    private int truth;
    private int sweeps;

    @Override
    protected void build() {
        swaps = Math.round(stage.option("swaps"));
        first = stage.warn();
        move = Math.max(26, ticks(34));
        step = move + Math.max(6, ticks(14)) + rest();
        pace = Math.min(1.6f, stage.speed());
        turned = roll(0, TAU);
        spin = (stage.random.nextBoolean() ? 1 : -1) * 0.011f * pace;
        truth = stage.random.nextInt(FACES);
        a = new int[swaps];
        b = new int[swaps];
        trueSlot = new int[swaps + 1];
        trueSlot[0] = truth;
        for (int i = 0; i < swaps; i++) {
            // The true face is in most of the trades
            a[i] = stage.random.nextFloat() < 0.75f ? trueSlot[i] : stage.random.nextInt(FACES);
            b[i] = (a[i] + 1 + stage.random.nextInt(FACES - 1)) % FACES;
            trueSlot[i + 1] = trueSlot[i] == a[i] ? b[i] : trueSlot[i] == b[i] ? a[i] : trueSlot[i];
        }
        for (int i = 0; i < FACES; i++) {
            faces[i] = bone();
            Dream.mask(faces[i], "smooth_quartz", "black_concrete", 1.35f * stage.size());
        }
        tear = bone();
        Dream.box(tear, "gold_block", 0, 0, 0, 0.22f, 0.5f, 0.12f);
        halo = bone();
        Dream.ring(halo, "gold_block", 0.6f, 12, 0.14f, 0.1f, 0);
        blade = bone();
        for (int i = 0; i < 11; i++) {
            float z = -7.5f + 1.5f * i;
            Dream.box(blade, "bone_block", 0, 0.28f, z, 0.45f, 0.18f, 1.45f);
            Dream.box(blade, "iron_block", 0.32f, 0.22f, z + 0.3f, 0.3f, 0.06f, 0.4f);
        }
        sweeps = Math.max(1, (swaps * step + 30) / ticks(48));
        hold(Fence.circle(0, 0, 6));
    }

    @Override
    public int duration() {
        return first + swaps * step + 36;
    }

    private int lastTick() {
        return first + swaps * step + 14;
    }

    /** Where the face that started in a place is, as {x, z}. */
    private float[] where(int face, int t) {
        int place = face;
        int since = t - first;
        int done = since < 0 ? 0 : Math.min(swaps, since / step);
        for (int i = 0; i < done; i++) {
            if (place == a[i]) place = b[i];
            else if (place == b[i]) place = a[i];
        }
        float angle = turned + TAU * place / FACES + spin * Math.max(0, t);
        float radius = ORBIT;
        if (since >= 0 && done < swaps) {
            float go = smooth((since - done * step) / (float) move);
            int to = place == a[done] ? b[done] : place == b[done] ? a[done] : -1;
            if (to >= 0) {
                angle += wrap(TAU * (to - place) / FACES) * go;
                radius += (place == a[done] ? 1.4f : -1.4f) * sin(go * PI);
            }
        }
        return polar(angle, radius);
    }

    private int sweepAt(int i) {
        return first + 24 + i * ticks(48);
    }

    private float sweepX(int i, int t) {
        float speed = 0.42f * stage.speed();
        float x = -7.5f + (t - sweepAt(i)) * speed;
        return i % 2 == 0 ? x : -x;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= first + 4 && t < lastTick()) {
            float[] at = where(truth, t);
            hits.add(new Hit.Unseen(at[0], at[1], 0, 0, 9));
        }
        for (int i = 0; i < sweeps; i++) {
            float x = sweepX(i, t);
            if (t >= sweepAt(i) && Math.abs(x) <= 7.5f) hits.add(new Hit.Lane(x, -8, x, 8, 0.6f, 0, 0.55f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 12f);
        boolean telling = t < first - 2;
        for (int i = 0; i < FACES; i++) {
            float[] at = where(i, t);
            float y = 2.4f * rise + 0.15f * sin(t * 0.12 + i * 2) - 2 * (1 - rise);
            float yaw = (float) Math.atan2(at[0], at[1]);
            Frame.State face = put(f, faces[i], at[0], y, at[1]).rotY(yaw);
            if (t >= lastTick()) face.scale(Math.max(0, 1 - (t - lastTick()) / 14f));
            if (i == truth) {
                if (telling) {
                    float in = 0.42f * stage.size();
                    put(f, tear, at[0] - sin(yaw) * in + cos(yaw) * 0.45f, y - 0.1f - (t % 10) * 0.04f,
                            at[1] - cos(yaw) * in - sin(yaw) * 0.45f).rotY(yaw);
                    put(f, halo, at[0], y + 1.9f * stage.size(), at[1]).rotY(t * 0.2);
                    if (t % 3 == 0) f.dust(0xFFD700, at[0], y + 1.5f, at[1], 5, 0.5f, 1.4f);
                } else {
                    hide(f, tear, halo);
                    if (t % 20 == 0) f.sound("block.amethyst_block.chime", at[0], y, at[1], 2, 0.6f);
                }
            }
        }
        hide(f, blade);
        for (int i = 0; i < sweeps; i++) {
            float x = sweepX(i, t);
            if (t < sweepAt(i) || Math.abs(x) > 7.5f) continue;
            Frame.State state = put(f, blade, x, 0, 0);
            state.visible = true;
            if (i % 2 == 1) state.rotY(PI);
            if (t == sweepAt(i)) f.sound("item.trident.return", x, 0.5f, 0, 3, 0.5f);
            if (t % 3 == 0) f.particle("CRIT", x, 0.3f, stage.random.nextFloat() * 12 - 6, 4, 0.3f);
        }
        if (t == 2) f.notice("Remember the face that weeps gold", 0xFFD700);
        if (t == first - 2) f.notice("Keep your eyes on it", 0xFFD700);
        if (t >= first && (t - first) % step == 0 && (t - first) / step < swaps) {
            f.sound("entity.vex.ambient", 0, 3, 0, 2, 0.5f);
        }
        if (t == lastTick()) {
            f.sound("block.glass.break", 0, 2, 0, 3, 0.5f);
            for (int i = 0; i < FACES; i++) {
                float[] at = where(i, t);
                f.particle("END_ROD", at[0], 2.4f, at[1], 20, 0.6f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        float[] at = where(truth, t + 1);
        return coach.lookingAt(at[0], at[1]).saying(coach.jump() ? "Jump!" : "Watch the true face");
    }
}
