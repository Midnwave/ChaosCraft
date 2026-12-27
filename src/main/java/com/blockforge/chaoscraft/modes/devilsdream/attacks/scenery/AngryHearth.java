package com.blockforge.chaoscraft.modes.devilsdream.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.devilsdream.attacks.display.NightTask;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Four fireplaces, one in each wall, take turns spitting fire at the rug. Punch each charge back up the
 * chimney it came from. Embers rain where you stand and the rug burns outward in low waves.
 */
final class AngryHearth extends NightTask {
    private static final float WALL = 13.4f;

    private Bone rug;
    private Bone[] hearths, mouths, coals;
    private Tasks.Volley volley;
    private float toX, toZ;
    private int needed, flight, every, doused, lit, embers;
    private final float[][] coalAt = new float[8][];
    private final int[] coalTick = {-200, -200, -200, -200, -200, -200, -200, -200};
    private int waveAt = -200, waveFrom;

    @Override
    protected void make() {
        needed = Math.round(stage.option("douses"));
        flight = ticks(stage.option("flight-ticks"));
        every = Math.max(18, ticks(stage.option("ember-ticks")));
        lit = stage.random.nextInt(4);
        hearths = bones(4);
        mouths = bones(4);
        for (int i = 0; i < 4; i++) {
            Bone h = hearths[i];
            box(h, "bricks", -2.3f, 1.8f, 0, 1.4f, 3.6f, 1.4f);
            box(h, "bricks", 2.3f, 1.8f, 0, 1.4f, 3.6f, 1.4f);
            box(h, "bricks", 0, 4.0f, 0, 6, 1.0f, 1.5f);
            box(h, "dark_oak_planks", 0, 4.65f, -0.2f, 6.8f, 0.3f, 1.9f);
            box(h, "bricks", 0, 6.8f, 0.2f, 2.8f, 4.0f, 1.0f);
            box(h, "black_concrete", 0, 1.8f, 0.55f, 3.2f, 3.4f, 0.2f);
            box(h, "polished_blackstone", 0, 0.1f, -0.7f, 6, 0.2f, 1.6f);
            box(h, "dark_oak_log", -0.5f, 0.35f, 0, 1.6f, 0.35f, 0.35f);
            box(h, "dark_oak_log", 0.5f, 0.6f, 0.1f, 1.5f, 0.35f, 0.35f);
            box(h, "gold_block", -2.0f, 5.2f, -0.2f, 0.5f, 0.8f, 0.3f);
            box(h, "quartz_block", 2.0f, 5.2f, -0.2f, 0.7f, 0.9f, 0.3f);
            // The face in the fire
            box(mouths[i], "shroomlight", -0.75f, 2.4f, 0, 0.7f, 0.45f, 0.1f);
            box(mouths[i], "shroomlight", 0.75f, 2.4f, 0, 0.7f, 0.45f, 0.1f);
            box(mouths[i], "magma_block", 0, 1.2f, 0, 2.2f, 0.6f, 0.1f);
            for (int k = -2; k <= 2; k++) box(mouths[i], "black_concrete", k * 0.45f, 1.45f, -0.07f, 0.18f, 0.3f, 0.05f);
        }
        rug = bone();
        disc(rug, "red_wool", 6, 0.04f, 0.01f, 4);
        ring(rug, "yellow_wool", 5.2f, 30, 0.35f, 0.05f, 0.04f);
        disc(rug, "brown_wool", 1.6f, 0.05f, 0.03f, 4);
        coals = bones(coalAt.length);
        for (Bone coal : coals) {
            disc(coal, "magma_block", 1.1f, 0.12f, 0, 4);
            box(coal, "coal_block", 0.3f, 0.12f, -0.2f, 0.4f, 0.24f, 0.4f);
            box(coal, "coal_block", -0.4f, 0.1f, 0.3f, 0.3f, 0.2f, 0.3f);
        }
        light(stage.warn() + 8);
    }

    private float[] hearth(int i) {
        return polar(PI / 2 * i, WALL);
    }

    private void light(int when) {
        float[] from = polar(PI / 2 * lit, WALL - 1.4f);
        float[] to = polar(PI / 2 * lit + roll(-0.6f, 0.6f), roll(4.4f, 6f));
        toX = to[0];
        toZ = to[1];
        volley = new Tasks.Volley(from[0], 1.6f, from[1], toX, toZ, when, flight, ticks(24));
    }

    @Override
    protected int window() {
        float shot = stage.option("flight-ticks") * 1.5f + 40;
        return Math.round(needed * shot) + 260;
    }

    @Override
    protected String task() {
        return "Punch the fire back up the chimney";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected void work(int t, Frame f) {
        if (volley.update(f, t)) {
            f.hit(new Hit.Circle(toX, toZ, 2.4f, 0, 3));
            f.particle("LAVA", toX, 1, toZ, 16, 0.8f);
            f.sound("entity.generic.explode", toX, 1, toZ, 3, 1.0f);
        }
        if (volley.returned() > 0) {
            doused++;
            float[] at = hearth(lit);
            f.particle("CAMPFIRE_COSY_SMOKE", at[0], 3, at[1], 30, 1.2f);
            f.sound("block.candle.extinguish", at[0], 2, at[1], 4, 0.5f);
            lit = (lit + 1 + stage.random.nextInt(3)) % 4;
            if (doused < needed) light(t + ticks(16));
            // The rug flares from the wall it just lost
            waveAt = t + lead();
            waveFrom = lit;
            float[] from = hearth(waveFrom);
            for (int k = 0; k < 44; k++) {
                threats.addUnmarked(new Hit.Ring(from[0], from[1], 2 + k * 0.5f, 0.6f, 0, 0.7f), waveAt + k, 1);
            }
        }
        if (roomFor(t) && (t - (stage.warn() - lead())) % every == 0) {
            Actor prey = victim(embers);
            int slot = embers++ % coalAt.length;
            coalAt[slot] = new float[]{prey.pos.x, prey.pos.z};
            coalTick[slot] = t + lead();
            threats.add(new Hit.Circle(prey.pos.x, prey.pos.z, 1.1f, 0, 1.5f), t + lead(), 26);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (id.equals(Tasks.Volley.ID)) volley.strike(now);
    }

    @Override
    protected boolean done() {
        return doused >= needed;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 22f);
        boolean on = !succeeded() && t < deadline();
        put(f, rug, 0, 0, 0);
        for (int i = 0; i < 4; i++) {
            float[] at = hearth(i);
            double heading = PI / 2 * i;
            put(f, hearths[i], at[0], -10 * (1 - rise), at[1]).rotY(heading);
            float[] face = polar(heading, WALL - 0.55f);
            Frame.State mouth = put(f, mouths[i], face[0], -10 * (1 - rise), face[1]).rotY(heading)
                    .scale(1, 1 + 0.12f * sin(t * 0.6f + i), 1);
            if (i != lit || !on) mouth.hide();
            if (t % 3 == i % 3 && t > 12) {
                if (i == lit && on) {
                    f.particle("FLAME", face[0], 1.2f, face[1], 14, 0.8f);
                    f.particle("LAVA", face[0], 0.8f, face[1], 1, 0.5f);
                    f.particle("CAMPFIRE_COSY_SMOKE", at[0], 9.2f, at[1], 1, 0.3f);
                } else {
                    f.particle("SMALL_FLAME", face[0], 0.6f, face[1], 4, 0.6f);
                    f.particle("SMOKE", face[0], 1.6f, face[1], 4, 0.6f);
                }
            }
            if (on && t % 7 == 0 && i == lit) f.sound("block.campfire.crackle", at[0], 2, at[1], 4, 0.8f);
        }
        if (on && volley.flying(t) && t >= stage.warn()) {
            float[] at = volley.at(t);
            f.prop("charge", "item:fire_charge", at[0], at[1], at[2], t * 30, 1.8f);
            f.particle("FLAME", at[0], at[1], at[2], 8, 0.2f);
            f.particle("SMOKE", at[0], at[1], at[2], 3, 0.15f);
            if (!volley.returning() && t % 4 == 0) {
                for (int k = 0; k < 14; k++) {
                    float[] spot = polar(TAU * k / 14, 1.2f);
                    f.dust(0xFF8020, toX + spot[0], 0.15f, toZ + spot[1], 1, 0, 1.2f);
                }
            }
        }
        for (int i = 0; i < coalAt.length; i++) {
            int since = t - coalTick[i];
            if (!on || since < -lead() || since > 28) {
                hide(f, coals[i]);
                continue;
            }
            float[] at = coalAt[i];
            if (since < 0) {
                hide(f, coals[i]);
                float fall = -since / (float) lead();
                f.prop("ember" + i, "item:fire_charge", at[0], 0.4f + fall * 7, at[1], t * 20 + i * 40, 0.9f);
                if (t % 3 == 0) f.particle("SMALL_FLAME", at[0], 0.6f + fall * 7, at[1], 4, 0.2f);
            } else {
                put(f, coals[i], at[0], 0.05f, at[1]).rotY(i);
                if (since == 0) f.sound("item.firecharge.use", at[0], 0.5f, at[1], 3, 0.7f);
                if (t % 3 == 0) f.particle("FLAME", at[0], 0.4f, at[1], 8, 0.6f);
            }
        }
        int since = t - waveAt;
        if (on && since >= 0 && since < 44 && since % 2 == 0) {
            float[] from = hearth(waveFrom);
            float r = 2 + since * 0.5f;
            for (int k = 0; k < 60; k++) {
                double a = TAU * k / 60;
                float x = from[0] + sin(a) * r, z = from[1] + cos(a) * r;
                if (Math.hypot(x, z) < 12) f.particle("FLAME", x, 0.2f, z, 2, 0.15f);
            }
            if (since % 10 == 0) f.sound("entity.blaze.shoot", 0, 0.5f, 0, 3, 0.6f);
        }
        if (on && since == -20) f.notice("The rug catches: jump it", 0xFF8020);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        return volley.coach(me, t, "Punch it up the chimney!");
    }
}
