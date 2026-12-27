package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The killing wind comes in gusts that only huddled bodies live through. A fire springs up somewhere new
 * before each one: everybody has to be round it together when the wind arrives.
 */
public class LastFire extends FrostJob {
    private static final float WARM = 2.8f;
    private static final int HAIL = 30;

    private int need, gap, survived, played = -1;
    private float[][] fires;
    private final List<float[]> icicles = new ArrayList<>();
    private Bone flames, logs, halo;
    private Bone[] drops, drifts;

    @Override
    protected void make() {
        need = Math.round(stage.option("gusts"));
        gap = Math.max(72, Math.round(stage.option("gust-gap") / stage.speed()));
        fires = new float[need + 2][];
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < fires.length; i++) {
            float r = 5.5f + stage.random.nextFloat() * 1.5f;
            fires[i] = new float[]{sin(a) * r, cos(a) * r};
            a += (stage.random.nextBoolean() ? 1 : -1) * (1.6f + stage.random.nextFloat() * 0.8f);
        }
        logs = bone();
        for (int i = 0; i < 6; i++) {
            double turn = i * Math.PI / 3;
            beam(logs, "spruce_log", sin(turn) * 1.0f, 0.15f, cos(turn) * 1.0f, sin(turn) * 0.1f, 0.9f, cos(turn) * 0.1f,
                    0.28f);
            box(logs, "cobblestone", sin(turn + 0.5) * 1.25f, 0.15f, cos(turn + 0.5) * 1.25f, 0.42f, 0.3f, 0.42f).rotY(turn);
        }
        flames = bone();
        box(flames, "shroomlight", 0, 0.5f, 0, 0.55f, 0.5f, 0.55f).rotY(0.4).glow(0xFF8800);
        box(flames, "orange_stained_glass", 0, 0.9f, 0, 0.8f, 1.1f, 0.8f).rotY(1.0).glow(0xFF8800);
        box(flames, "yellow_stained_glass", 0, 1.4f, 0, 0.45f, 0.9f, 0.45f).rotY(0.2);
        box(flames, "red_stained_glass", 0, 0.7f, 0, 1.1f, 0.7f, 1.1f).rotY(0.7);
        halo = bone();
        ring(halo, "orange_stained_glass", WARM, 26, 0.24f, 0.1f, 0.07f);
        drops = new Bone[4];
        for (int i = 0; i < drops.length; i++) icicle(drops[i] = bone(), 0, 2.6f, 0, 2.6f, 0.8f);
        // Snow banks round the edge, shaved away as each gust passes
        drifts = new Bone[10];
        for (int i = 0; i < drifts.length; i++) {
            float[] at = around(i, drifts.length, 13.2f, 0.3f);
            Bone drift = drifts[i] = bone();
            box(drift, "snow_block", at[0], 0.3f, at[1], 2.4f, 0.6f, 1.4f).rotY(i * 0.63);
            box(drift, "powder_snow", at[0], 0.75f, at[1], 1.5f, 0.4f, 1.0f).rotY(i * 0.63 + 0.4);
            spike(drift, at[0] * 1.03f, 0.3f, at[1] * 1.03f, 1.8f + (i % 3) * 0.5f, 0.45f);
        }
    }

    @Override
    protected int window() {
        // The gaps are already timed for the speed, so undo the job clock's own scaling
        return Math.round(((need + 1) * gap + 40) * stage.speed());
    }

    @Override
    protected String task() {
        return "Huddle round the fire before each gust hits";
    }

    @Override
    protected float yardRadius() {
        return 14;
    }

    private int gustAt(int i) {
        return stage.warn() + (i + 1) * gap;
    }

    private int next(int t) {
        for (int i = 0; i < fires.length; i++) if (t <= gustAt(i)) return i;
        return fires.length - 1;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] drop : icicles) {
            if (t >= drop[2] && t < drop[2] + 3) zones.add(new Hit.Circle(drop[0], drop[1], 1.2f, 0, 3));
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int i = next(t);
        // Hail keeps you moving between gusts, and lets up just before one
        int left = gustAt(i) - t;
        if (t >= stage.warn() && (t - stage.warn()) % 16 == 0 && left > HAIL + 20) {
            Actor prey = stage.actors.get((icicles.size()) % stage.actors.size());
            icicles.add(new float[]{prey.pos.x, prey.pos.z, t + HAIL});
            replan();
        }
        if (t != gustAt(i)) return;
        float[] fire = fires[i];
        boolean together = true;
        for (Actor actor : stage.actors) together &= actor.distanceXZ(fire[0], fire[1]) <= WARM;
        if (together) {
            survived++;
            f.sound("block.fire.ambient", fire[0], 1, fire[1], 4f, 0.8f);
            f.particle("LAVA", fire[0], 1, fire[1], 20, 0.8f);
        }
    }

    @Override
    protected boolean done() {
        return survived >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        int i = next(t);
        float[] fire = fires[i];
        int since = t - (i == 0 ? 0 : gustAt(i - 1));
        float up = smooth(since / 14f);
        f.bone(logs).at(fire[0], -1.4f * (1 - up), fire[1]);
        int left = gustAt(i) - t;
        float roar = succeeded() ? 1.8f : 0.8f + 0.5f * clamp01(left / (float) gap);
        f.bone(flames).at(fire[0], 0, fire[1]).rotY(t * 0.2).scale(up * roar, up * roar * (1 + 0.12f * sin(t * 0.9)), up * roar);
        Frame.State circle = f.bone(halo).at(fire[0], 0, fire[1]).scale(up * (1 + 0.03f * sin(t * 0.4)), 1, up * (1 + 0.03f * sin(t * 0.4)));
        if (succeeded()) circle.hide();
        if (t % 3 == 0) {
            f.particle("FLAME", fire[0], 1.4f, fire[1], 5, 0.35f);
            f.particle("CAMPFIRE_COSY_SMOKE", fire[0], 2.4f, fire[1], 2, 0.2f);
        }
        // The wild things know where to be too
        if (up > 0.5f) {
            f.prop("fox", "mob:fox", fire[0] + 1.9f, 0, fire[1] + 0.3f, heading(-1.9f, -0.3f), 1);
            f.prop("wolf", "mob:wolf", fire[0] - 1.6f, 0, fire[1] + 1.2f, heading(1.6f, -1.2f), 1);
            f.prop("rabbit", "mob:rabbit", fire[0] - 0.4f, 0, fire[1] - 2.0f, heading(0.4f, 2), 1.2f);
        }
        for (int k = 0; k < drifts.length; k++) f.bone(drifts[k]).at(0, -2 * (1 - smooth(t / 24f)), 0);

        int used = 0;
        for (Bone drop : drops) f.bone(drop).hide();
        for (float[] drop : icicles) {
            int fall = (int) drop[2] - t;
            if (succeeded() || fall > HAIL || fall < -6 || used >= drops.length) continue;
            Frame.State ice = f.bone(drops[used++]);
            ice.visible = true;
            float u = clamp01(fall / (float) HAIL);
            ice.at(drop[0], 10 * u * u, drop[1]);
            if (fall > 0 && t % 4 == 0) dustRing(f, drop[0], drop[1], 1.2f, 0x99CCFF, 12);
            if (fall == 0) {
                shatter(f, drop[0], 0.4f, drop[1]);
                chill(f, 2, drop[0], drop[1], 1.8f);
            }
        }

        float wind = (float) Math.atan2(-fire[0], -fire[1]);
        if (!succeeded() && left >= 0 && left < 40) {
            // The wall of wind comes in from across the arena
            float d = 13 * left / 40f + 1;
            for (int k = -5; k <= 5; k++) {
                float x = sin(wind) * d * 1.2f + cos(wind) * k * 2.2f, z = cos(wind) * d * 1.2f - sin(wind) * k * 2.2f;
                if (length(x - fire[0], z - fire[1]) < WARM + 0.5f) continue;
                f.particle("CLOUD", x, 0.8f, z, 4, 0.6f);
                frost(f, x, 1.6f, z, 6, 0.9f);
            }
            if (left % 10 == 0) f.sound("block.note_block.bass", fire[0], 2, fire[1], 4f, 0.6f + (40 - left) / 60f);
        }
        if (left == 0 && i != played && !succeeded()) {
            played = i;
            f.sound("entity.breeze.wind_burst", 0, 2, 0, 5f, 0.4f);
            f.sound("item.elytra.flying", 0, 2, 0, 3f, 1.4f);
            for (int k = 0; k < 20; k++) {
                float[] at = around(k, 20, 6 + (k % 3) * 3, k);
                if (length(at[0] - fire[0], at[1] - fire[1]) > WARM) frost(f, at[0], 1, at[1], 16, 1.6f);
            }
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(fire[0], fire[1]) <= WARM) continue;
                f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.02f, 0, 3));
                chill(f, 8, actor.pos.x, actor.pos.z, 0.5f);
            }
            // Someone left out in it spoils the gust for everyone, though only they are hurt
        }
        if (since == 1 && i > 0 || t == 2) {
            f.sound("item.firecharge.use", fire[0], 1, fire[1], 4f, 0.7f);
            f.particle("FLAME", fire[0], 0.8f, fire[1], 30, 0.7f);
        }
        if (t % 6 == 0) frost(f, sin(t * 0.07) * 8, 5, cos(t * 0.07) * 8, 14, 3);
        if (t % 40 == 20 && !succeeded()) chill(f, 1, 0, 0, 14);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        float[] fire = fires[next(t)];
        int k = 0;
        for (int i = 0; i < stage.actors.size(); i++) if (stage.actors.get(i).id.equals(me.id)) k = i;
        float a = k * 2.2f;
        return Coach.run(fire[0] + sin(a) * 1.3f, fire[1] + cos(a) * 1.3f, "Huddle round the fire");
    }
}
