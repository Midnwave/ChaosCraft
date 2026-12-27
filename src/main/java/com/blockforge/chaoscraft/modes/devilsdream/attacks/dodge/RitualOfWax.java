package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Five black-mass candles. With every chant, fire runs along the lines between lit candles and the
 * middle of the sigil swells. Punch candles out to thin it: with three or more burning at the last
 * chant, the whole circle goes up.
 */
final class RitualOfWax extends DreamScript {
    private static final int CANDLES = 5;
    private static final float RING = 6.5f;
    private static final float YARD = 9;

    private final Bone[] bodies = new Bone[CANDLES];
    private final Bone[] flames = new Bone[CANDLES];
    private final Bone[] lines = new Bone[CANDLES];
    private final Bone[] fires = new Bone[CANDLES];
    private Bone heart;
    private Bone[] rim;
    private final int[] snuffed = {-1, -1, -1, -1, -1};
    private int chants, first, period, relight, now;
    private float turned;

    @Override
    protected void build() {
        chants = Math.round(stage.option("chants"));
        first = stage.warn();
        period = Math.max(40, ticks(46));
        relight = Math.max(150, ticks(stage.option("relight-ticks")));
        turned = roll(0, TAU);
        for (int i = 0; i < CANDLES; i++) {
            bodies[i] = bone();
            Dream.candle(bodies[i], 2.6f, 0.9f * Math.min(1.2f, stage.size()));
            flames[i] = bone();
            Dream.flame(flames[i], 1.2f, "orange_stained_glass", "shroomlight");
            lines[i] = bar("redstone_block", 0.22f, 0.07f);
            fires[i] = bar("orange_stained_glass", 1.1f, 1.6f);
        }
        heart = bone();
        Dream.skull(heart, 0, 0.9f, 0, 1.3f);
        Dream.disc(heart, "crying_obsidian", 0.9f, 0.16f, 0.1f, 4);
        rim = wave(30, "nether_wart_block", "magma_block", 0.4f, 0.3f);
        hold(Fence.circle(0, 0, YARD));
    }

    private float[] candle(int i) {
        return polar(turned + TAU * i / CANDLES, RING);
    }

    private int chantAt(int i) {
        return first + lead() + i * period;
    }

    private boolean lit(int i, int t) {
        return snuffed[i] < 0 || t < snuffed[i] || t >= snuffed[i] + relight;
    }

    private int burning(int t) {
        int count = 0;
        for (int i = 0; i < CANDLES; i++) if (lit(i, t)) count++;
        return count;
    }

    private int chantNear(int t) {
        for (int i = 0; i < chants; i++) {
            int into = t - chantAt(i);
            if (into >= 0 && into < 4) return i;
        }
        return -1;
    }

    /** A line of the sigil, run on well past both candles. */
    private float[] line(int i) {
        float[] a = candle(i), b = candle((i + 2) % CANDLES);
        float dx = b[0] - a[0], dz = b[1] - a[1];
        float length = (float) Math.hypot(dx, dz);
        float past = 4.5f / length;
        return new float[]{a[0] - dx * past, a[1] - dz * past, b[0] + dx * past, b[1] + dz * past};
    }

    @Override
    public int duration() {
        return chantAt(chants - 1) + 30;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(7);
        int chant = chantNear(t);
        if (chant < 0) return hits;
        // What burns is settled as the chant begins
        int start = chantAt(chant);
        for (int i = 0; i < CANDLES; i++) {
            if (!lit(i, start) || !lit((i + 2) % CANDLES, start)) continue;
            float[] l = line(i);
            hits.add(new Hit.Lane(l[0], l[1], l[2], l[3], 1.2f, 0, 2.6f));
        }
        hits.add(new Hit.Circle(0, 0, 0.7f + 0.45f * burning(start), 0, 2.6f));
        if (chant == chants - 1 && burning(start) >= 3) hits.add(new Hit.Circle(0, 0, 12, 0, 3));
        return hits;
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("candle")) return;
        int i = id.charAt(6) - '0';
        if (now >= first && lit(i, now)) {
            snuffed[i] = now;
            replan();
        }
    }

    @Override
    protected void show(int t, Frame f) {
        now = t;
        float rise = smooth(t / 20f);
        int chant = chantNear(t);
        boolean burning = chant >= 0;
        for (int i = 0; i < CANDLES; i++) {
            float[] at = candle(i);
            put(f, bodies[i], at[0], -3 * (1 - rise), at[1]).rotY(i);
            boolean on = lit(i, t);
            Frame.State flame = put(f, flames[i], at[0], 3.3f - 3 * (1 - rise), at[1]).rotY(t * 0.2 + i)
                    .scale(1, 1 + 0.2f * sin(t * 0.9 + i), 1);
            if (!on) flame.hide();
            if (on && t >= first) f.target("candle" + i, at[0], 1.6f, at[1], 0.7f);
            if (snuffed[i] == t - 1) {
                f.sound("block.candle.extinguish", at[0], 2, at[1], 3, 0.6f);
                f.particle("CAMPFIRE_COSY_SMOKE", at[0], 3, at[1], 16, 0.3f);
            }
            if (snuffed[i] >= 0 && t == snuffed[i] + relight) {
                f.sound("item.flintandsteel.use", at[0], 2, at[1], 3, 0.6f);
                f.particle("FLAME", at[0], 3.3f, at[1], 30, 0.3f);
            }
            float[] l = line(i);
            boolean linked = on && lit((i + 2) % CANDLES, t);
            Frame.State mark = span(f, lines[i], l[0], l[1], l[2], l[3], 0.08f - 0.3f * (1 - rise));
            if (!linked) mark.hide();
            Frame.State fire = span(f, fires[i], l[0], l[1], l[2], l[3], 0.85f);
            boolean ran = burning && lit(i, chantAt(chant)) && lit((i + 2) % CANDLES, chantAt(chant));
            if (!ran) fire.hide();
        }
        int count = burning ? burning(chantAt(chant)) : burning(t);
        boolean finale = burning && chant == chants - 1 && count >= 3;
        put(f, heart, 0, -2 * (1 - rise), 0).rotY(t * 0.04).scale(burning ? 1.6f : 1 + 0.08f * count * sin(t * 0.3));
        if (burning) arc(f, rim, 0, 0, 0.7f + 0.45f * count, 0, TAU, 0.9f);
        else arc(f, rim, 0, 0, 0.7f + 0.45f * count, 0, TAU, 0.12f);

        for (int i = 0; i < chants; i++) {
            if (t == chantAt(i) - 24) {
                f.sound("entity.evoker.prepare_wololo", 0, 2, 0, 3, 0.5f);
                if (i == chants - 1) f.notice("THE LAST CHANT: two candles or fewer", 0xFF4020);
            }
            if (t == chantAt(i) - 12) f.sound("block.note_block.bass", 0, 2, 0, 3, 0.5f);
            if (t == chantAt(i)) {
                f.sound("entity.evoker.cast_spell", 0, 2, 0, 3, 0.5f);
                f.sound("item.firecharge.use", 0, 1, 0, 3, 0.5f);
                f.particle("SOUL_FIRE_FLAME", 0, 0.6f, 0, 50, 1.2f);
            }
        }
        if (finale && t == chantAt(chants - 1)) {
            f.particle("EXPLOSION", 0, 1, 0, 20, 6);
            f.sound("entity.generic.explode", 0, 1, 0, 3, 0.5f);
        }
        if (t == 4) f.notice("Punch out the candles", 0xFFB347);
    }

    @Override
    public int immunityTicks() {
        return 14;
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = super.coach(t, me);
        int finale = chantAt(chants - 1);
        int next = 0;
        while (next < chants - 1 && t > chantAt(next) + 3) next++;
        int nearest = -1;
        double away = Double.MAX_VALUE;
        for (int i = 0; i < CANDLES; i++) {
            float[] at = candle(i);
            double d = me.distanceXZ(at[0], at[1]);
            if (lit(i, t) && d < away) {
                away = d;
                nearest = i;
            }
        }
        if (nearest < 0 || t < first) return coach;
        boolean needed = t > finale - 135 && t < finale && burning(finale) >= 3;
        // Go and stand by a candle between chants, then get back out of its lines
        if (needed && chantAt(next) - t > 14) {
            float[] spot = polar(turned + TAU * nearest / CANDLES, RING - 2.2f);
            coach = Coach.run(spot[0], spot[1], "Snuff the candles!");
        }
        return away <= 3.8 ? coach.striking("candle" + nearest) : coach;
    }
}
