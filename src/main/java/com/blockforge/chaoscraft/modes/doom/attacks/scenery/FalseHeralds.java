package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The sky fills with identical heralds of the end. Only the real one casts a shadow. Strike it; they
 * scatter and trade places. A false one you strike bursts. All of them spit fire along the floor.
 */
public class FalseHeralds extends DoomJob {
    private static final float RING = 7;
    private static final int MARK = 26;

    private Bone shadow;
    private Bone[] sigils;
    private int count, need, found, shuffled = -100;
    private float turn;
    private int[] slot, before;
    private final List<float[]> spits = new ArrayList<>();
    private final List<float[]> bursts = new ArrayList<>();

    @Override
    protected void make() {
        count = Math.round(stage.option("heralds"));
        need = Math.round(stage.option("times"));
        turn = stage.random.nextFloat() * TAU;
        slot = new int[count];
        for (int i = 0; i < count; i++) slot[i] = i;
        mix();
        before = slot.clone();
        shadow = bone();
        add(shadow, Shapes.disc("black_concrete", 0.9f, 0.05f, 0.06f, 4));
        sigils = new Bone[count];
        for (int i = 0; i < count; i++) {
            sigils[i] = bone();
            band(sigils[i], "gilded_blackstone", 0.75f, 8, 0.14f, 0.14f, 0);
            for (float x : new float[]{-0.9f, 0.9f}) {
                sigils[i].add(block("black_stained_glass", x, 0.5f, 0, 0.9f, 0.6f, 0.08f).rotZ(x * 0.5));
            }
        }
    }

    private void mix() {
        for (int i = count - 1; i > 0; i--) {
            int j = stage.random.nextInt(i + 1);
            int swap = slot[i];
            slot[i] = slot[j];
            slot[j] = swap;
        }
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    @Override
    protected int window() {
        return 160 + need * 170;
    }

    @Override
    protected String task() {
        return "Strike the herald with a shadow!";
    }

    private int scatter() {
        return ticks(30);
    }

    /** Herald i on a tick: {x, z}. */
    private float[] herald(int i, int t) {
        float spin = turn + Math.max(0, t - stage.warn()) * stage.option("drift") * stage.speed();
        float u = smooth((t - shuffled) / (float) scatter());
        float from = spin + TAU * before[i] / count, to = spin + TAU * slot[i] / count;
        float a = from + wrap(to - from) * u;
        float r = RING * (1 - 0.6f * sin(PI * clamp01(u)));
        return new float[]{sin(a) * r, cos(a) * r};
    }

    private boolean steady(int t) {
        return t >= shuffled + scatter();
    }

    @Override
    protected List<Hit> hazard(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] s : spits) {
            int since = t - (int) s[4] - MARK;
            if (since >= 0 && since < 3) {
                hits.add(new Hit.Lane(s[0], s[1], s[2], s[3], 1.1f * stage.size(), 0, 0.7f));
            }
        }
        for (float[] burst : bursts) {
            int since = t - (int) burst[2] - 20;
            if (since >= 0 && since < 3) hits.add(new Hit.Circle(burst[0], burst[1], 2.6f * stage.size(), 0, 3));
        }
        return hits;
    }

    @Override
    protected void work(int t, Frame f) {
        int every = ticks(stage.option("volley-every"));
        if (t >= stage.warn() && (t - stage.warn()) % every == 0 && t < deadline() - MARK) {
            for (int k = 0; k < 2; k++) {
                int i = stage.random.nextInt(count);
                float[] from = herald(i, t);
                float tx = stage.target.pos.x + (k == 0 ? 0 : stage.random.nextFloat() * 6 - 3);
                float tz = stage.target.pos.z + (k == 0 ? 0 : stage.random.nextFloat() * 6 - 3);
                float length = Math.max(0.5f, (float) Math.hypot(tx - from[0], tz - from[1]));
                float dx = (tx - from[0]) / length, dz = (tz - from[1]) / length;
                spits.add(new float[]{from[0], from[1], from[0] + dx * (length + 6), from[1] + dz * (length + 6), t});
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!steady(now)) return;
        int i = Integer.parseInt(id.substring(6));
        float[] at = herald(i, now);
        before = slot.clone();
        if (i == 0) found++;
        else bursts.add(new float[]{at[0], at[1], now});
        mix();
        shuffled = now;
    }

    @Override
    protected boolean done() {
        return found >= need;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 30f);
        for (int i = 0; i < count; i++) {
            float[] at = herald(i, t);
            float y = 1.3f + sin(t * 0.11 + i * 1.7) * 0.15f + 9 * (1 - rise);
            boolean gone = succeeded() && i == 0 && t > succeededAt() + 10;
            f.bone(sigils[i]).at(at[0], y + 1.9f, at[1]).rotY(angle(-at[0], -at[1]));
            if (!gone) f.prop("herald" + i, "mob:blaze", at[0], y - 0.3f, at[1], angle(-at[0], -at[1]), 1.5f);
            else f.bone(sigils[i]).hide();
            if (!succeeded() && t < deadline() && steady(t)) f.target("herald" + i, at[0], 1.4f, at[1], 0.9f);
            if (t % 6 == 0) f.particle("SMOKE", at[0], y, at[1], 3, 0.35f);
        }
        float[] real = herald(0, t);
        Frame.State dark = f.bone(shadow).at(real[0], 0, real[1]).scale(rise, 1, rise);
        if (succeeded()) dark.hide();
        for (float[] s : spits) {
            int since = t - (int) s[4];
            if (since < 0 || since > MARK + 2 || succeeded()) continue;
            boolean fire = since >= MARK;
            if (fire || since % 4 == 0) {
                for (float u = 0; u <= 1; u += 0.07f) {
                    float x = s[0] + (s[2] - s[0]) * u, z = s[1] + (s[3] - s[1]) * u;
                    if (fire) f.particle("FLAME", x, 0.3f, z, 3, 0.25f);
                    else f.dust(0xFF7722, x, 0.15f, z, 1, 0, 1.1f);
                }
            }
            if (since == MARK) f.sound("entity.blaze.shoot", s[0], 1, s[1], 2.5f, 1.2f);
        }
        for (float[] burst : bursts) {
            int since = t - (int) burst[2];
            if (since >= 0 && since < 20 && since % 4 == 0) {
                halo(f, 0xFF2222, burst[0], burst[1], 2.6f * stage.size(), 0.3f, 24);
                f.particle("ANGRY_VILLAGER", burst[0], 2, burst[1], 4, 0.8f);
            }
            if (since == 1) f.sound("entity.evoker.cast_spell", burst[0], 2, burst[1], 3f, 0.6f);
            if (since == 20) {
                f.particle("EXPLOSION", burst[0], 1, burst[1], 8, 1.2f);
                f.sound("entity.generic.explode", burst[0], 1, burst[1], 3f, 0.9f);
            }
        }
        if (t == shuffled + 1) f.sound("entity.enderman.teleport", 0, 3, 0, 3f, 0.6f);
        if (t == 0) f.sound("entity.wither.ambient", 0, 3, 8, 3f, 0.7f);
        if (t % 3 == 0) f.particle("WHITE_ASH", 0, 5, 0, 40, 9);
    }

    @Override
    protected Coach job(int t, Actor me) {
        float[] at = herald(0, t + 6);
        float[] now = herald(0, t);
        Coach go = Coach.run(at[0] * 0.8f, at[1] * 0.8f, "The one with a shadow").lookingAt(now[0], now[1]);
        return steady(t) && me.distanceXZ(now[0], now[1]) <= 3.5f ? go.striking("herald0") : go;
    }
}
