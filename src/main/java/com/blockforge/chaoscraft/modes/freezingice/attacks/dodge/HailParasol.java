package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Killing hail falls on everything except what a drifting frozen parasol covers. Walk with it, and
 * when it sinks and spins at head height, stay under it on your knees.
 */
public class HailParasol extends ZoneScript {
    private static final int DIP = 34;

    private float size;
    private float[] px, pz;
    private int[] dips;
    private Bone canopy, pole;
    private final Bone[] hail = new Bone[12];

    @Override
    protected void build() {
        size = clamp(stage.size(), 0.8f, 1.4f);
        int warn = stage.warn();
        int active = Math.round(stage.option("active-ticks"));
        dips = new int[Math.round(stage.option("dips"))];
        for (int i = 0; i < dips.length; i++) dips[i] = warn + (i + 1) * active / (dips.length + 1) - DIP / 2;

        px = new float[warn + active + 1];
        pz = new float[px.length];
        float x = 0, z = 0;
        float yaw = (float) (stage.random.nextDouble() * Math.PI * 2);
        float turn = 0;
        for (int t = 0; t < px.length; t++) {
            px[t] = x;
            pz[t] = z;
            if (t < warn - 8 || dipping(t) || dipping(t + 6)) continue;
            if (t % 20 == 0) turn = (stage.random.nextFloat() - 0.5f) * 0.09f;
            yaw += turn;
            // Steer back before it wanders too far
            if (length(x, z) > 5) yaw = wrap(yaw + clamp(wrap(heading(-x, -z) - yaw), -0.12f, 0.12f));
            float v = 0.1f * Math.min(1.5f, stage.speed());
            x += sin(yaw) * v;
            z += cos(yaw) * v;
        }

        canopy = bone();
        float r = 2.0f * size;
        for (int i = 0; i < 10; i++) {
            double a = Math.PI * 2 * i / 10;
            box(canopy, i % 2 == 0 ? "light_blue_stained_glass" : "cyan_stained_glass", sin(a) * r * 0.55f, 0.2f,
                    cos(a) * r * 0.55f, r * 0.62f, 0.14f, r * 0.95f).rotX(0.25).rotY(a);
            beam(canopy, "iron_block", 0, 0.55f, 0, sin(a) * r, 0.05f, cos(a) * r, 0.1f);
            icicle(canopy, sin(a) * r, 0.05f, cos(a) * r, i % 2 == 0 ? 0.55f : 0.35f, 0.18f);
        }
        orb(canopy, "sea_lantern", 0, 0.75f, 0, 0.22f);
        pole = bone();
        box(pole, "packed_ice", 0, 1.9f, 0, 0.16f, 3.8f, 0.16f);
        box(pole, "iron_block", 0.14f, 0.1f, 0, 0.36f, 0.14f, 0.16f);
        for (int i = 0; i < hail.length; i++) {
            hail[i] = bone();
            box(hail[i], i % 2 == 0 ? "packed_ice" : "ice", 0, 0, 0, 0.4f, 0.55f, 0.4f).rotY(i).rotZ(0.3 * i);
        }
    }

    private boolean dipping(int t) {
        for (int dip : dips) {
            if (dip != 0 && t >= dip && t < dip + DIP) return true;
        }
        return false;
    }

    private float x(int t) {
        return px[Math.max(0, Math.min(px.length - 1, t))];
    }

    private float z(int t) {
        return pz[Math.max(0, Math.min(pz.length - 1, t))];
    }

    @Override
    public int duration() {
        return px.length + 8;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t >= px.length) return hits;
        hits.add(Hit.outside(x(t), z(t), 2.0f * size, 0, 4));
        if (dipping(t) && dipping(t - 10) && dipping(t + 4)) {
            hits.add(new Hit.Circle(x(t), z(t), 2.3f * size, 1.55f, 2.6f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float x = x(t), z = z(t);
        float rise = smooth(t / 20f);
        float low = 0;
        for (int dip : dips) {
            if (t >= dip && t < dip + DIP) low = smooth((t - dip) / 9f) * (1 - smooth((t - dip - DIP + 6) / 6f));
            if (t == dip) {
                f.sound("block.chain.break", x, 3, z, 3f, 0.5f);
                f.notice("It is coming down: SNEAK", 0xFFD060);
            }
        }
        float height = 3.3f - 1.55f * low;
        f.bone(canopy).at(x, height + 6 * (1 - rise), z).rotY(t * (0.05 + 0.4 * low));
        f.bone(pole).at(x, -4 * (1 - rise), z).scale(1, height / 3.8f, 1);
        if (low > 0.5f && t % 4 == 0) {
            f.sound("entity.player.attack.sweep", x, 2, z, 2f, 1.6f);
            f.particle("SWEEP_ATTACK", x, 2.1f, z, 3, size);
        }
        boolean falling = t >= stage.warn() - 14 && t < px.length;
        for (int i = 0; i < hail.length; i++) {
            Frame.State state = f.bone(hail[i]);
            if (!falling) {
                state.hide();
                continue;
            }
            int period = 14 + i % 5;
            int cycle = (t + i * 3) / period;
            float phase = ((t + i * 3) % period) / (float) period;
            // Each chunk falls somewhere outside the parasol
            double a = (cycle * 2.399 + i * 1.7) % (Math.PI * 2);
            float d = 2.6f * size + (i * 37 + cycle * 13) % 50 / 10f;
            float hx = x + sin(a) * d, hz = z + cos(a) * d;
            state.at(hx, 9 * (1 - phase) + 0.2f, hz);
            if (phase > 0.85f && t >= stage.warn()) frost(f, hx, 0.2f, hz, 4, 0.3f);
        }
        if (t >= stage.warn() && falling) {
            if (t % 4 == 0) {
                f.sound("block.glass.step", x + 3, 0.5f, z, 2f, 0.5f);
                f.sound("block.snow.fall", x - 3, 0.5f, z, 2f, 0.7f);
            }
            for (int i = 0; i < 14; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float d = 2.3f * size + stage.random.nextFloat() * 8;
                f.particle("ITEM_SNOWBALL", x + sin(a) * d, stage.random.nextFloat() * 3, z + cos(a) * d, 1, 0.1f);
            }
            if (t % 15 == 0) chill(f, 1, x, z, 20);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        float x = x(t + 5), z = z(t + 5);
        Coach coach = me.distanceXZ(x, z) > 0.35f ? Coach.run(x, z, "Stay under the parasol")
                : new Coach(null, null, false, false, false, "Stay under the parasol");
        if (dipping(t) || dipping(t + 6)) coach = coach.andSneak();
        return coach;
    }
}
