package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.freezingice.attacks.display.FrostJob;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * The sun is sealed in a block of ice. Three maddened blazes spit fire: punch each fire charge back into
 * whoever threw it, and the shock cracks the seal, while the ceiling of cold breaks in long strips.
 */
public class BlazeThaw extends FrostJob {
    private static final float ORBIT = 11.5f, HEIGHT = 4.2f;
    private static final int STRIP = 30;

    private int need, flight, cycle, returns, thrown, landedAt = -100;
    private float turn;
    private float[] landed = new float[2];
    private int thrower;
    private Tasks.Volley shot;
    private final List<float[]> strips = new ArrayList<>();
    private Bone[] seal, sun, perches, cracks;
    private Bone rays;

    @Override
    protected void make() {
        need = Math.round(stage.option("returns"));
        flight = Math.max(26, Math.round(stage.option("flight-ticks") / stage.speed()));
        cycle = flight + STRIP + 24;
        turn = (float) (stage.random.nextDouble() * Math.PI * 2);

        sun = new Bone[]{bone()};
        orb(sun[0], "orange_stained_glass", 0, 0, 0, 1.0f);
        box(sun[0], "shroomlight", 0, 0, 0, 1.1f, 1.1f, 1.1f).glow(0xFFBB33);
        rays = bone();
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            box(rays, "yellow_stained_glass", sin(a) * 2.0f, 0, cos(a) * 2.0f, 0.3f, 0.3f, 1.4f).rotY(a);
        }
        // The seal comes off a slab at a time
        seal = new Bone[6];
        float[][] faces = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, 0, 1}, {0, 0, -1}, {0, -1, 0}};
        for (int i = 0; i < 6; i++) {
            Bone side = seal[i] = bone();
            float[] n = faces[i];
            box(side, "ice", n[0] * 1.45f, n[1] * 1.45f, n[2] * 1.45f, n[0] != 0 ? 0.35f : 2.9f, n[1] != 0 ? 0.35f : 2.9f,
                    n[2] != 0 ? 0.35f : 2.9f);
            box(side, "packed_ice", n[0] * 1.6f, n[1] * 1.6f, n[2] * 1.6f, n[0] != 0 ? 0.2f : 1.4f, n[1] != 0 ? 0.2f : 1.4f,
                    n[2] != 0 ? 0.2f : 1.4f);
        }
        perches = new Bone[3];
        for (int i = 0; i < 3; i++) {
            Bone perch = perches[i] = bone();
            box(perch, "nether_bricks", 0, 0.2f, 0, 1.6f, 0.4f, 1.6f);
            box(perch, "nether_brick_wall", 0, 1.4f, 0, 0.5f, 2.2f, 0.5f);
            box(perch, "magma_block", 0, 2.6f, 0, 1.0f, 0.25f, 1.0f).glow(0xFF5500);
            box(perch, "snow_block", 0, 0.45f, 0, 2.2f, 0.1f, 2.2f).rotY(0.5);
        }
        cracks = new Bone[2];
        for (int k = 0; k < cracks.length; k++) {
            Bone row = cracks[k] = bone();
            for (float x = -13; x <= 13; x += 1.6f) {
                icicle(row, x, 3.0f, ((int) (x * 3) % 3) * 0.3f, 1.8f + ((int) (x + 20) % 3) * 0.5f, 0.6f);
            }
        }
    }

    @Override
    protected int window() {
        return (need + 3) * cycle;
    }

    @Override
    protected String task() {
        return "Punch the fire charges back to thaw the sun";
    }

    @Override
    protected float yardRadius() {
        return 13;
    }

    private float[] blaze(int i) {
        return around(i, 3, ORBIT, turn);
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> zones = new ArrayList<>();
        for (float[] strip : strips) {
            if (t >= strip[3] && t < strip[3] + 3) {
                zones.add(new Hit.Rect(strip[0], strip[1], 14, 1.2f, strip[2], 0, 3));
            }
        }
        return zones;
    }

    @Override
    protected void work(int t, Frame f) {
        int since = t - stage.warn();
        if (since < 0) return;
        if (since % cycle == 0) {
            thrower = thrown % 3;
            Actor prey = stage.actors.get(thrown % stage.actors.size());
            thrown++;
            double a = stage.random.nextDouble() * Math.PI * 2;
            float x = prey.pos.x + sin(a) * 4, z = prey.pos.z + cos(a) * 4;
            float far = length(x, z);
            if (far > 8) {
                x *= 8 / far;
                z *= 8 / far;
            }
            float[] from = blaze(thrower);
            shot = new Tasks.Volley(from[0], HEIGHT, from[1], x, z, t, flight, 100000);
            landed = new float[]{x, z};
            f.sound("entity.blaze.shoot", from[0], HEIGHT, from[1], 4f, 0.8f);
        }
        if (since % cycle == flight + 6) {
            // Once the charge is dealt with, a strip of the sky comes down through where you are
            Actor prey = stage.actors.get(thrown % stage.actors.size());
            strips.add(new float[]{prey.pos.x, prey.pos.z, (float) (stage.random.nextDouble() * Math.PI), t + STRIP});
            replan();
        }
        if (shot != null) {
            if (shot.update(f, t)) {
                landedAt = t;
                shot = null;
            } else if (shot.returned() > 0) {
                returns++;
                float[] from = blaze(thrower);
                f.sound("entity.blaze.hurt", from[0], HEIGHT, from[1], 4f, 0.7f);
                f.sound("block.glass.break", 0, 6, 0, 4f, 0.5f);
                f.particle("EXPLOSION", from[0], HEIGHT, from[1], 3, 0.5f);
                shatter(f, 0, 7, 0);
                shot = null;
            }
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (shot != null && id.equals(Tasks.Volley.ID)) shot.strike(now);
    }

    @Override
    protected boolean done() {
        return returns >= need;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 26f);
        float sunY = 7.5f + (succeeded() ? smooth((t - succeededAt()) / 25f) * 4 : 0) + 8 * (1 - rise);
        float thaw = returns / (float) need;
        f.bone(sun[0]).at(0, sunY, 0).rotY(t * 0.03).scale(0.7f + 0.5f * thaw + (succeeded() ? 0.6f : 0));
        Frame.State shine = f.bone(rays).at(0, sunY, 0).rotY(-t * 0.05).scale(0.3f + thaw);
        if (thaw <= 0) shine.hide();
        int off = Math.round(thaw * 6);
        for (int i = 0; i < 6; i++) {
            Frame.State side = f.bone(seal[i]).at(0, sunY, 0).rotY(t * 0.01);
            if (i < off) side.hide();
        }
        if (t % 4 == 0) f.particle(thaw > 0 ? "FLAME" : "SNOWFLAKE", 0, sunY, 0, 6 + returns * 6, 1.2f + thaw);
        if (t == succeededAt()) {
            f.particle("END_ROD", 0, sunY, 0, 150, 4);
            f.sound("block.end_portal.spawn", 0, sunY, 0, 3f, 1.8f);
        }

        for (int i = 0; i < 3; i++) {
            float[] at = blaze(i);
            f.bone(perches[i]).at(at[0], -4 * (1 - rise), at[1]);
            boolean hurt = succeeded() || shot != null && shot.returning() && i == thrower;
            float y = HEIGHT - 0.9f + 0.25f * sin(t * 0.2 + i * 2) + 6 * (1 - rise);
            if (succeeded()) y -= smooth((t - succeededAt()) / 20f) * 3;
            f.prop("blaze" + i, "mob:blaze", at[0], y, at[1], heading(-at[0], -at[1]), hurt ? 1.2f : 1.8f);
            if (t % 5 == 0) f.particle(hurt ? "SMOKE" : "SMALL_FLAME", at[0], HEIGHT, at[1], 4, 0.5f);
        }

        if (shot != null && shot.flying(t) && !succeeded()) {
            float[] at = shot.at(t);
            f.prop("charge", "item:fire_charge", at[0], at[1], at[2], t * 0.5f, 2.6f);
            f.particle("FLAME", at[0], at[1], at[2], 8, 0.25f);
            f.particle("LARGE_SMOKE", at[0], at[1], at[2], 2, 0.1f);
            if (!shot.returning() && t % 3 == 0) dustRing(f, landed[0], landed[1], 1.7f, 0xFF8822, 20);
        }
        if (t >= landedAt && t < landedAt + 3 && !succeeded()) f.hit(new Hit.Circle(landed[0], landed[1], 1.8f, 0, 3));
        if (t == landedAt) {
            thud(f, landed[0], landed[1]);
            f.particle("FLAME", landed[0], 0.5f, landed[1], 50, 1.4f);
            f.sound("item.firecharge.use", landed[0], 0.5f, landed[1], 4f, 0.6f);
        }

        for (Bone row : cracks) f.bone(row).hide();
        int used = 0;
        for (float[] strip : strips) {
            int left = (int) strip[3] - t;
            if (succeeded() || left > STRIP || left < -6 || used >= cracks.length) continue;
            Frame.State row = f.bone(cracks[used++]);
            row.visible = true;
            float u = clamp01(left / 9f);
            row.at(strip[0], left > 9 ? 7.5f : 7.5f * u * u, strip[1]).rotY(strip[2]);
            float sx = cos(strip[2]), sz = -sin(strip[2]);
            if (left > 0 && t % 4 == 0) {
                for (float x = -12; x <= 12; x += 2) frost(f, strip[0] + sx * x, 0.2f, strip[1] + sz * x, 2, 0.6f);
            }
            if (left == STRIP) f.sound("block.glass.hit", strip[0], 5, strip[1], 4f, 0.5f);
            if (left == 0) {
                for (float x = -12; x <= 12; x += 3) shatter(f, strip[0] + sx * x, 0.4f, strip[1] + sz * x);
                chill(f, 3, strip[0], strip[1], 3);
            }
        }
        if (t % 6 == 0) frost(f, sin(t * 0.04) * 8, 5, cos(t * 0.06) * 8, 20, 4);
        if (t % 50 == 0 && !succeeded()) {
            f.sound("entity.blaze.ambient", 0, 4, 0, 4f, 0.7f);
            chill(f, 1, 0, 0, 13);
        }
    }

    @Override
    protected Coach wish(int t, Actor me) {
        return shot == null || !shot.flying(t) ? Coach.NONE : shot.coach(me, t, "Punch it back");
    }
}
