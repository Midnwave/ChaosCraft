package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * You are standing on a birthday cake on a turntable. Two circles of lit candles spin in opposite
 * directions, waves of frosting slide across, the middle candle flares and the whole thing turns
 * you with it, and then turns the other way.
 */
public class BirthdayTurntable extends ZoneScript {
    private static final float CAKE = 9;
    private static final float WAVE_SPEED = 0.34f;

    private Bone cake, plate, centre, flare, fence;
    private Bone[] outer, inner, waves;
    private final List<Integer> waveFrom = new ArrayList<>();
    private final List<Float> waveAngle = new ArrayList<>();
    private int active, turn, every;
    private float start;

    @Override
    protected void build() {
        active = Math.round(stage.option("active-ticks"));
        turn = stage.warn() + active / 2;
        every = Math.max(52, Math.round(66 / stage.speed()));
        start = (float) (stage.random.nextDouble() * Math.PI * 2);
        cake = bone();
        FluffyShapes.disc(cake, "white_concrete", 0, 0.02f, 0, CAKE, 0.06f);
        FluffyShapes.ring(cake, "pink_wool", 0, 0.1f, 0, CAKE - 0.2f, 64, 0.6f, 0.2f);
        FluffyShapes.ring(cake, "pink_concrete", 0, -0.35f, 0, CAKE + 0.1f, 64, 0.3f, 0.8f);
        String[] sprinkles = {"red_concrete", "yellow_concrete", "light_blue_concrete", "lime_concrete"};
        for (int i = 0; i < 60; i++) {
            double a = i * 2.39996, r = 1.6 + Math.sqrt(i / 60.0) * 7;
            cake.add(FluffyShapes.box(sprinkles[i % 4], (float) (Math.sin(a) * r), 0.09f, (float) (Math.cos(a) * r),
                    0.12f, 0.06f, 0.5f).rotY(i * 1.3));
        }
        plate = bone();
        FluffyShapes.ring(plate, "gold_block", 0, -0.6f, 0, CAKE + 0.6f, 48, 0.8f, 0.2f);
        outer = new Bone[6];
        for (int i = 0; i < outer.length; i++) outer[i] = candle(i % 2 == 0 ? "light_blue_concrete" : "magenta_concrete");
        inner = new Bone[4];
        for (int i = 0; i < inner.length; i++) inner[i] = candle(i % 2 == 0 ? "yellow_concrete" : "lime_concrete");
        centre = candle("red_concrete");
        flare = bone();
        FluffyShapes.ring(flare, "orange_stained_glass", 0, 0.25f, 0, 2.5f, 28, 0.45f, 0.35f);
        FluffyShapes.ring(flare, "yellow_stained_glass", 0, 0.45f, 0, 1.7f, 20, 0.45f, 0.6f);
        waves = new Bone[3];
        for (int i = 0; i < waves.length; i++) {
            waves[i] = bone();
            for (int k = -9; k <= 9; k++) {
                float half = (float) Math.sqrt(Math.max(0, 81 - k * k)) / 9;
                FluffyShapes.add(waves[i], k % 2 == 0 ? "pink_concrete" : "pink_wool", k * 0.95f,
                        0.2f + Math.abs(k % 3) * 0.05f, 0, 1.0f, 0.3f + half * 0.15f, 0.75f);
            }
        }
        fence = bone();
        FluffyShapes.candyFence(fence, 8.8f);
    }

    private Bone candle(String colour) {
        Bone b = bone();
        FluffyShapes.add(b, colour, 0, 1.2f, 0, 0.75f, 2.4f, 0.75f);
        for (int i = 0; i < 4; i++) {
            b.add(FluffyShapes.box("white_concrete", 0, 0.35f + i * 0.6f, 0, 0.8f, 0.14f, 0.8f).rotZ(0.25));
        }
        FluffyShapes.add(b, "black_concrete", 0, 2.55f, 0, 0.1f, 0.35f, 0.1f);
        FluffyShapes.add(b, "shroomlight", 0, 2.9f, 0, 0.4f, 0.5f, 0.4f);
        FluffyShapes.add(b, "orange_concrete", 0, 3.25f, 0, 0.2f, 0.35f, 0.2f);
        return b;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8.8f);
    }

    @Override
    public int duration() {
        return stage.warn() + active + 30;
    }

    /** How far the turntable has turned: forwards, then back again. */
    private float turned(int t) {
        int k = Math.max(0, t - stage.warn());
        int half = turn - stage.warn();
        return (k <= half ? k : half - (k - half)) * stage.speed();
    }

    private float outerAngle(int t, int i) {
        return start + i * (float) Math.PI / 3 + turned(t) * 0.02f;
    }

    private float innerAngle(int t, int i) {
        return start + i * (float) Math.PI / 2 - turned(t) * 0.032f;
    }

    private float waveSpeed() {
        return Math.max(0.3f, Math.min(0.45f, WAVE_SPEED * stage.speed()));
    }

    private boolean live(int t) {
        return t >= stage.warn() && t < stage.warn() + active;
    }

    private int flareIn(int t) {
        int k = t - stage.warn() - 30;
        return live(t) && k >= 0 ? k % 64 : -1;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (live(t)) {
            for (int i = 0; i < outer.length; i++) {
                float a = outerAngle(t, i);
                hits.add(new Hit.Circle(sin(a) * 7.2f, cos(a) * 7.2f, 0.55f * stage.size(), 0, 3));
            }
            for (int i = 0; i < inner.length; i++) {
                float a = innerAngle(t, i);
                hits.add(new Hit.Circle(sin(a) * 3.9f, cos(a) * 3.9f, 0.55f * stage.size(), 0, 3));
            }
            int k = flareIn(t);
            if (k >= 20 && k <= 26) hits.add(new Hit.Circle(0, 0, 2.5f, 0, 3));
        }
        float speed = waveSpeed();
        for (int i = 0; i < waveFrom.size(); i++) {
            int age = t - waveFrom.get(i);
            float along = -CAKE + age * speed;
            if (age < 0 || along > CAKE) continue;
            float a = waveAngle.get(i), dx = sin(a), dz = cos(a);
            float half = (float) Math.sqrt(Math.max(1, CAKE * CAKE - along * along));
            hits.add(new Hit.Lane(dx * along - dz * half, dz * along + dx * half, dx * along + dz * half,
                    dz * along - dx * half, 0.6f, 0, 0.5f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int warn = stage.warn();
        if (live(t) && t < warn + active - 60 && (t - warn) % every == 14) {
            waveFrom.add(t + 20);
            float a = (float) Math.atan2(stage.target.pos.x, stage.target.pos.z)
                    + (float) (stage.random.nextBoolean() ? Math.PI : 0)
                    + (stage.random.nextFloat() - 0.5f) * 1.2f;
            waveAngle.add(a);
            replan();
        }
        float rise = smooth(t / 20f);
        float spin = turned(t) * 0.012f;
        f.bone(cake).at(0, -0.3f * (1 - rise), 0).rotY(spin);
        f.bone(plate).at(0, 0, 0).rotY(spin);
        for (int i = 0; i < outer.length; i++) {
            float a = outerAngle(t, i);
            Frame.State b = f.bone(outer[i]).at(sin(a) * 7.2f, -3.6f * (1 - rise), cos(a) * 7.2f).rotY(a);
            if (live(t)) b.danger();
            if (t % 5 == 0 && live(t)) f.particle("SMALL_FLAME", sin(a) * 7.2f, 3.4f, cos(a) * 7.2f, 1, 0.05f);
        }
        for (int i = 0; i < inner.length; i++) {
            float a = innerAngle(t, i);
            Frame.State b = f.bone(inner[i]).at(sin(a) * 3.9f, -3.6f * (1 - rise), cos(a) * 3.9f).rotY(a);
            if (live(t)) b.danger();
        }
        int k = flareIn(t);
        float swell = k >= 0 && k < 26 ? 1 + 0.35f * smooth(k / 20f) : 1;
        f.bone(centre).at(0, -3.6f * (1 - rise), 0).scale(swell, swell, swell);
        if (k >= 20 && k <= 28) {
            Frame.State ring = f.bone(flare).at(0, 0, 0).rotY(t * 0.2);
            ring.danger();
        } else {
            f.bone(flare).hide();
        }
        if (k >= 0 && k < 20 && k % 3 == 0) f.warn(new Hit.Circle(0, 0, 2.5f, 0, 3), 0xFF8822);
        if (k == 2) f.sound("item.flintandsteel.use", 0, 3, 0, 3f, 0.7f);
        if (k == 20) {
            f.sound("item.firecharge.use", 0, 2, 0, 3f, 0.7f);
            f.particle("FLAME", 0, 1.5f, 0, 60, 1.4f);
        }

        int used = 0;
        float speed = waveSpeed();
        for (int i = waveFrom.size() - 1; i >= 0 && used < waves.length; i--) {
            int age = t - waveFrom.get(i);
            float along = -CAKE + Math.max(0, age) * speed;
            if (age < -20 || along > CAKE) continue;
            float a = waveAngle.get(i);
            float half = (float) Math.sqrt(Math.max(1, CAKE * CAKE - along * along)) / CAKE;
            Frame.State wave = f.bone(waves[used++]).at(sin(a) * along, age < 0 ? -0.2f : 0, cos(a) * along).rotY(a)
                    .scale(half, 1, 1);
            if (age >= 0) wave.danger();
            if (age == -20) f.sound("block.bubble_column.upwards_ambient", sin(a) * along, 1, cos(a) * along, 3f, 0.7f);
            if (age == 0) f.sound("block.honey_block.slide", sin(a) * along, 1, cos(a) * along, 3f, 0.6f);
        }
        for (int i = used; i < waves.length; i++) f.bone(waves[i]).hide();

        // The turntable carries you with it
        if (live(t) && t % 10 == 0 && Math.abs(t - turn) > 12) {
            float way = t < turn ? 1 : -1;
            for (Actor actor : stage.actors) {
                float x = actor.pos.x, z = actor.pos.z;
                float r = (float) Math.hypot(x, z);
                if (r < 0.5f || r > 9) continue;
                float push = 0.11f * Math.min(1, r / 6) * way;
                f.push(x, z, 0.3f, z / r * push, 0, -x / r * push);
            }
        }
        if (t == turn - 24) {
            f.sound("block.bell.use", 0, 2, 0, 3f, 1.2f);
            f.notice("It's changing direction!", 0xFF77CC);
        }
        if (t == 4) f.notice("Happy birthday! Watch the candles", 0xFF77CC);
        if (live(t) && t % 16 == 0) f.sound("block.note_block.chime", 0, 2, 0, 1.5f, (t / 16) % 2 == 0 ? 1f : 1.2f);
        if (t == warn + active) {
            f.sound("entity.player.levelup", 0, 2, 0, 1.5f, 1.3f);
            FluffyShapes.confetti(f, 0, 3, 0, 4, 25);
        }
        f.bone(fence).at(0, -1.4f * (1 - smooth(t / 10f)), 0);
    }
}
