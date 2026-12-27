package com.blockforge.chaoscraft.modes.freezingice.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The cold plays tricks on the eyes. Several campfires stand round you and only one is real: it has melted
 * the snow round it, it sends up smoke and a rabbit has found it. Strike the real one. A false one bursts
 * into frost, and the colder you already are, the more of them you see.
 */
public class MirageFires extends FrostJob {
    private static final int MOST = 6, PULSE = 56, BURST = 18;
    private static final float RING = 6.2f;

    private int fires, rounds, round, since;
    private float turn;
    private final int[] real = new int[3];
    private final int[] burstAt = new int[MOST];
    private final Bone[] logs = new Bone[MOST], flame = new Bone[MOST], wet = new Bone[MOST], snow = new Bone[MOST];
    private Bone wave;

    @Override
    protected void make() {
        rounds = Math.round(stage.option("rounds"));
        fires = 1 + Math.round(stage.option("mirages"));
        // Half frozen, you see one more
        if (ColdKit.cold(stage, ColdKit.coldest(stage)) >= 50) fires++;
        fires = Math.min(MOST, fires);
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < real.length; i++) real[i] = stage.random.nextInt(fires);
        for (int i = 0; i < fires; i++) {
            ColdKit.firewood(logs[i] = bone(), 0.9f);
            ColdKit.flames(flame[i] = bone(), 1);
            wet[i] = bone();
            disc(wet[i], "coarse_dirt", 1.9f, 0.05f, 0.02f, 4);
            box(wet[i], "podzol", 1.1f, 0.06f, 0.7f, 0.9f, 0.04f, 0.7f).rotY(0.7);
            snow[i] = bone();
            disc(snow[i], "snow_block", 1.9f, 0.05f, 0.02f, 4);
        }
        wave = bone();
        ring(wave, "light_blue_stained_glass", 1, 30, 0.12f, 0.4f, 0.2f);
    }

    @Override
    protected int window() {
        return Math.round((70 + rounds * 120) * Math.max(1, stage.speed()));
    }

    @Override
    protected String task() {
        return "Only one fire is real: find it by the melted snow and the smoke, and strike it";
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    private float x(int i) {
        return sin(turn + round * 1.9f + i * Math.PI * 2 / fires) * RING;
    }

    private float z(int i) {
        return cos(turn + round * 1.9f + i * Math.PI * 2 / fires) * RING;
    }

    private boolean gone(int i) {
        return burstAt[i] > 0 && now >= burstAt[i] + 4;
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(id.indexOf('_') + 1));
        if (round >= rounds) return;
        if (i == real[round]) {
            found = by;
            round++;
            since = now;
            for (int k = 0; k < MOST; k++) burstAt[k] = 0;
            replan();
        } else if (burstAt[i] == 0) {
            burstAt[i] = now + BURST;
            replan();
        }
    }

    private Actor found;

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        int age = t - stage.warn() - 30;
        if (age >= 0 && age % PULSE < 42) zones.add(new Hit.Ring(0, 0, 0.6f + (age % PULSE) * 0.24f, 0.5f, 0, 0.55f));
        for (int i = 0; i < fires; i++) {
            if (burstAt[i] > 0 && t >= burstAt[i] && t < burstAt[i] + 4) {
                zones.add(new Hit.Circle(x(i), z(i), 2.4f, 0, 3));
            }
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        if (found != null) {
            ColdKit.warm(f, found, 12);
            f.sound("item.firecharge.use", found.pos.x, 1, found.pos.z, 3f, 0.9f);
            f.particle("HEART", found.pos.x, 2.2f, found.pos.z, 6, 0.4f);
            found = null;
        }
        if (round >= rounds || t < stage.warn()) return;
        for (int i = 0; i < fires; i++) {
            if (burstAt[i] == 0) f.target("fire_" + i, x(i), 0.8f, z(i), 0.85f);
            else if (t == burstAt[i]) {
                shatter(f, x(i), 0.8f, z(i));
                f.particle("CLOUD", x(i), 0.8f, z(i), 40, 1.4f);
                chill(f, 4, x(i), z(i), 2.4f);
            }
        }
    }

    @Override
    protected boolean done() {
        return round >= rounds;
    }

    @Override
    protected void pose(int t, Frame f) {
        int r = Math.min(round, rounds - 1);
        float rise = smooth((t - since) / 16f);
        for (int i = 0; i < fires; i++) {
            boolean truly = i == real[r];
            boolean away = gone(i);
            Frame.State wood = f.bone(logs[i]).at(x(i), -1.3f * (1 - rise), z(i));
            if (away) wood.hide();
            f.bone(truly ? snow[i] : wet[i]).hide();
            Frame.State ground = f.bone(truly ? wet[i] : snow[i]).at(x(i), 0, z(i)).scale(rise, 1, rise);
            if (away) ground.hide();
            // A mirage gutters out for an instant now and then
            boolean gutter = !truly && (t + i * 13) % 46 < 3;
            ColdKit.burn(f, t, flame[i], x(i), 0, z(i), away || gutter ? 0 : rise * (succeeded() && truly ? 1.8f : 1));
            if (truly && !away && t % 4 == 0 && rise > 0.5f) {
                f.particle("CAMPFIRE_COSY_SMOKE", x(i), 2.0f + (t % 12) * 0.12f, z(i), 3, 0.15f);
            }
        }
        if (round < rounds) {
            float ax = x(real[r]), az = z(real[r]);
            float out = 1 + 1.6f / RING;
            f.prop("rabbit", "mob:rabbit", ax * out, 0, az * out, heading(-ax, -az), 1.3f);
        }
        int age = t - stage.warn() - 30;
        Frame.State circle = f.bone(wave);
        if (age >= 0 && age % PULSE < 42 && !succeeded()) {
            float radius = 0.6f + (age % PULSE) * 0.24f;
            circle.at(0, 0, 0).scale(radius, 1, radius);
            if (age % PULSE == 0) f.sound("block.glass.break", 0, 1, 0, 3f, 0.5f);
        } else circle.hide();
        if (t % 5 == 0) frost(f, sin(t * 0.07) * 6, 3.5f, cos(t * 0.07) * 6, 12, 3);
    }

    @Override
    protected Coach wish(int t, Actor me) {
        if (round >= rounds || t < stage.warn()) return Coach.NONE;
        int i = real[round];
        float sx = x(i) * (1 - 2.0f / RING), sz = z(i) * (1 - 2.0f / RING);
        Coach coach = Coach.run(sx, sz, "That one melts the snow").lookingAt(x(i), z(i));
        // A moment to look before striking
        return t - since > 10 && me.distanceXZ(x(i), z(i)) <= 3.2f ? coach.striking("fire_" + i) : coach;
    }
}
