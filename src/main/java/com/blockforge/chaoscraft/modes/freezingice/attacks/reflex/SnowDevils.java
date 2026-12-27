package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * Whirlwinds of snow that want you. They are slower than you and turn badly, so lead them round each
 * other; but every so often one winds itself up and lunges in a straight line.
 */
final class SnowDevils extends Reflex {
    private static final float TURN = 0.065f, LUNGE = 0.42f;
    private static final int WIND = 16, DART = 18;

    private float[][] pos;
    private float[] yaw;
    private float speed, radius;
    private int length, every;
    private int lunger = -1, lungeAt;
    private Bone[] devils;

    @Override
    protected void make() {
        int n = count("devils");
        speed = clamp(stage.option("chase-speed") * stage.speed(), 0.08f, 0.18f);
        radius = clamp(0.8f * stage.size(), 0.65f, 1.05f);
        length = stage.warn() + Math.round(stage.option("seconds") * 20);
        every = paced(stage.option("lunge-gap"), 44);
        pos = new float[n][2];
        yaw = new float[n];
        float from = random(0, (float) (Math.PI * 2));
        for (int i = 0; i < n; i++) {
            float a = from + (float) (Math.PI * 2) * i / n;
            pos[i][0] = sin(a) * 6.5f;
            pos[i][1] = cos(a) * 6.5f;
            yaw[i] = a + (float) Math.PI;
        }
        devils = new Bone[n];
        for (int i = 0; i < n; i++) {
            Bone devil = devils[i] = bone();
            for (int k = 0; k < 6; k++) {
                float wide = 0.3f + k * 0.14f;
                ring(devil, k % 2 == 0 ? "snow_block" : "white_stained_glass", wide, 7, 0.18f, 0.2f, 0.2f + k * 0.42f);
            }
            box(devil, "packed_ice", 0.5f, 1.3f, 0, 0.24f, 0.24f, 0.24f).rotY(0.5).rotZ(0.6);
            box(devil, "packed_ice", -0.3f, 2.1f, 0.4f, 0.2f, 0.2f, 0.2f).rotY(1.1).rotX(0.4);
            for (int s = -1; s <= 1; s += 2) box(devil, "blue_ice", s * 0.25f, 1.9f, 0.85f, 0.2f, 0.14f, 0.08f).glow(0x66CCFF);
        }
    }

    @Override
    public int duration() {
        return length + 12;
    }

    /** Where devil i will be k ticks on, while it is charging. */
    private float[] charged(int i, int ticks) {
        float x = pos[i][0] + sin(yaw[i]) * LUNGE * ticks, z = pos[i][1] + cos(yaw[i]) * LUNGE * ticks;
        float far = (float) Math.hypot(x, z);
        if (far > yard()) {
            x *= yard() / far;
            z *= yard() / far;
        }
        return new float[]{x, z};
    }

    private int now;

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (t > length) return hits;
        for (int i = 0; i < devils.length; i++) {
            if (t == now) {
                hits.add(new Hit.Circle(pos[i][0], pos[i][1], radius, 0, 2.6f));
            } else if (i == lunger && t > now && t >= lungeAt + WIND && t < lungeAt + WIND + DART) {
                float[] p = charged(i, t - Math.max(now, lungeAt + WIND - 1));
                hits.add(new Hit.Circle(p[0], p[1], radius, 0, 2.6f));
            }
        }
        return hits;
    }

    private void move(int t) {
        for (int i = 0; i < devils.length; i++) {
            if (i == lunger && t < lungeAt + WIND + DART) {
                if (t >= lungeAt + WIND) pos[i] = charged(i, 1);
                continue;
            }
            Actor prey = stage.actors.get(i % stage.actors.size());
            chase(pos, yaw, i, prey.pos.x, prey.pos.z);
        }
    }

    /** One tick of devil i going after a spot. */
    private void chase(float[][] at, float[] way, int i, float px, float pz) {
        float dx = px - at[i][0], dz = pz - at[i][1];
        // They shoulder each other apart instead of piling into one
        for (int k = 0; k < at.length; k++) {
            if (k == i) continue;
            float ax = at[i][0] - at[k][0], az = at[i][1] - at[k][1];
            float near = length(ax, az);
            if (near < 2.6f && near > 0.01f) {
                dx += ax / near * (2.6f - near) * 2;
                dz += az / near * (2.6f - near) * 2;
            }
        }
        way[i] = wrap(way[i] + clamp(wrap(heading(dx, dz) - way[i]), -TURN, TURN));
        at[i][0] += sin(way[i]) * speed;
        at[i][1] += cos(way[i]) * speed;
        float far = length(at[i][0], at[i][1]);
        if (far > yard()) {
            at[i][0] *= yard() / far;
            at[i][1] *= yard() / far;
        }
    }

    private double going;

    @Override
    public Coach coach(int t, Actor me) {
        if (t > length) return Coach.NONE;
        float best = -999;
        double chosen = going;
        for (int c = 0; c < 12; c++) {
            // The way already being run is tried first and kept unless another is clearly better
            double a = going + Math.PI * 2 * c / 12;
            float keep = c == 0 ? 0.3f : 0;
            for (int d : new int[]{0, 1, -1}) {
                float score = room(t, me, a, a + d * Math.PI * 0.45, best - keep) + keep;
                if (score > best) {
                    best = score;
                    chosen = a;
                }
            }
        }
        going = chosen;
        return Coach.run(me.pos.x + sin(chosen) * 4, me.pos.z + cos(chosen) * 4, "Keep ahead of the sleet devils!");
    }

    /**
     * How close the devils would come if you ran one way, then turned another. Gives up as soon as it
     * cannot beat the best found.
     */
    private float room(int t, Actor me, double first, double then, float beat) {
        float px = me.pos.x, pz = me.pos.z, least = 1.6f, widest = 0;
        float[][] at = new float[devils.length][];
        for (int i = 0; i < devils.length; i++) at[i] = pos[i].clone();
        float[] turned = yaw.clone();
        for (int k = 0; k < 26; k++) {
            double way = k < 9 ? first : then;
            px += sin(way) * 0.28f;
            pz += cos(way) * 0.28f;
            float out = length(px, pz);
            widest = Math.max(widest, out);
            if (out > yard()) {
                px *= yard() / out;
                pz *= yard() / out;
            }
            for (int i = 0; i < devils.length; i++) {
                if (t + k < stage.warn()) continue;
                if (i == lunger && t + k < lungeAt + WIND + DART) {
                    if (t + k >= lungeAt + WIND) {
                        at[i][0] += sin(turned[i]) * LUNGE;
                        at[i][1] += cos(turned[i]) * LUNGE;
                    }
                } else {
                    chase(at, turned, i, px, pz);
                }
            }
            for (float[] devil : at) {
                // Near misses soon matter more than near misses later
                least = Math.min(least, length(px - devil[0], pz - devil[1]) - radius - 0.3f + k * 0.05f);
            }
            if (least <= beat) return least - 9;
        }
        // Against the rim there is nowhere left to turn, so keep off it
        return least - 0.7f * Math.max(0, widest - 6) - 0.05f * Math.max(0, length(px, pz) - 4);
    }

    @Override
    protected void pose(int t, Frame f) {
        now = t;
        int since = t - stage.warn();
        if (since > 30 && since % every == 0 && t + WIND + DART < length) {
            lunger = (since / every) % devils.length;
            lungeAt = t;
            Actor prey = stage.actors.get(lunger % stage.actors.size());
            yaw[lunger] = heading(prey.pos.x - pos[lunger][0], prey.pos.z - pos[lunger][1]);
            f.sound("entity.breeze.charge", pos[lunger][0], 1, pos[lunger][1], 4f, 1.2f);
        }
        if (t >= stage.warn() && t <= length) move(t);
        replan();
        float rise = smooth(t / Math.max(10f, stage.warn() - 4f));
        float fade = smooth((t - length) / 10f);
        for (int i = 0; i < devils.length; i++) {
            float x = pos[i][0], z = pos[i][1];
            boolean winding = i == lunger && t < lungeAt + WIND;
            float shake = winding ? 0.15f * sin(t * 2.4) : 0;
            float scale = radius / 0.8f;
            f.bone(devils[i]).at(x + shake, -3 * (1 - rise) - 3 * fade, z).rotY(yaw[i] + 0.3f * sin(t * 0.3 + i))
                    .scale(scale);
            f.prop("devil" + i, "mob:breeze", x, 0.3f - 3 * (1 - rise) - 3 * fade, z, yaw[i], scale);
            if (t % 3 == i % 3) f.particle("SNOWFLAKE", x, 1.2f, z, 8, radius);
            if (winding) {
                float[] end = {x + sin(yaw[i]) * LUNGE * DART, z + cos(yaw[i]) * LUNGE * DART};
                f.warn(new Hit.Lane(x, z, end[0], end[1], radius * 2, 0, 2.6f), 0x66CCFF);
                if (t % 4 == 0) f.particle("CLOUD", x, 0.3f, z, 8, 0.6f);
            }
            if (i == lunger && t == lungeAt + WIND) f.sound("entity.breeze.wind_burst", x, 1, z, 4f, 1.3f);
            if (t % 24 == i * 5 % 24 && t <= length) f.sound("entity.breeze.idle_ground", x, 1, z, 3f, 0.7f);
        }
        if (t == length) {
            for (float[] p : pos) shatter(f, p[0], 1.2f, p[1]);
        }
    }
}
