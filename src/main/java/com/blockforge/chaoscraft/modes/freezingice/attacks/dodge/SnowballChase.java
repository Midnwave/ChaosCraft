package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * A snowball rolls after you, swelling and speeding up as it comes, and it cannot turn well. Lead it
 * into one of the standing stones to burst it, then hop the splash. Another one is always on the way.
 */
public class SnowballChase extends DodgeScript {
    private static final float YARD = 9, STONES = 4.5f;
    private static final int BIRTH = 18, LIFE = 130;

    private float size, turned;
    private final Vector3f ball = new Vector3f();
    private float yaw, rolled;
    private int born = -1, nextAt;
    private int burstAt = -100;
    private final Vector3f burst = new Vector3f();
    private Bone snow, rim;
    private final Bone[] stones = new Bone[4];

    @Override
    protected void build() {
        size = 1.15f * clamp(stage.size(), 0.8f, 1.4f);
        turned = (float) (stage.random.nextDouble() * Math.PI / 2);
        nextAt = stage.warn() - Math.min(BIRTH, stage.warn() - 1);
        snow = bone();
        orb(snow, "snow_block", 0, 0, 0, size);
        for (int i = 0; i < 14; i++) {
            double a = i * 2.4, up = (i % 5 - 2) * 0.5;
            box(snow, i % 3 == 0 ? "packed_ice" : "white_concrete_powder", sin(a) * cos(up) * size, sin(up) * size,
                    cos(a) * cos(up) * size, 0.34f, 0.34f, 0.34f).rotY(a).rotX(up);
        }
        box(snow, "spruce_log", 0, size * 0.7f, size * 0.7f, 0.22f, 0.9f, 0.22f).rotX(0.9);
        for (int i = 0; i < 4; i++) {
            Bone stone = stones[i] = bone();
            box(stone, "stone", 0, 1.3f, 0, 1.1f, 2.6f, 1.1f).rotY(i);
            box(stone, "mossy_cobblestone", 0, 0.3f, 0, 1.5f, 0.6f, 1.5f).rotY(i + 0.6);
            box(stone, "blue_ice", 0, 2.75f, 0, 1.25f, 0.3f, 1.25f).rotY(i);
            box(stone, "sea_lantern", 0, 2.0f, 0, 1.14f, 0.18f, 0.3f).rotY(i);
            box(stone, "sea_lantern", 0, 1.6f, 0, 1.14f, 0.18f, 0.3f).rotY(i);
        }
        rim = bone();
        FrostKit.rim(rim, YARD + 0.5f);
    }

    private float sx(int i) {
        return sin(turned + i * Math.PI / 2) * STONES;
    }

    private float sz(int i) {
        return cos(turned + i * Math.PI / 2) * STONES;
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private float splash(int t) {
        return 0.6f + (t - burstAt) * 0.22f;
    }

    /** A new one starts some way off, where no stone is between it and the player. */
    private void spawn(int t, Frame f) {
        Vector3f prey = stage.target.pos;
        float first = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (float far = 7.5f; far >= 4; far -= 0.5f) {
            for (int i = 0; i < 16; i++) {
                float x = prey.x + sin(first + i * Math.PI / 8) * far, z = prey.z + cos(first + i * Math.PI / 8) * far;
                if (length(x, z) > YARD - 0.4f) continue;
                boolean clear = true;
                for (int s = 0; s < 4; s++) clear &= fromLine(sx(s), sz(s), x, z, prey.x, prey.z) > size + 0.9f;
                if (!clear) continue;
                ball.set(x, 0, z);
                born = t;
                yaw = heading(prey.x - x, prey.z - z);
                f.sound("entity.snow_golem.death", x, 1, z, 3f, 0.6f);
                return;
            }
        }
    }

    private void burstAt(int t, Frame f) {
        thud(f, ball.x, ball.z);
        f.particle("ITEM_SNOWBALL", ball.x, 1.2f, ball.z, 60, 1.2f);
        born = -1;
        nextAt = t + 16;
    }

    @Override
    protected void frame(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 14f)), 0);
        for (int i = 0; i < 4; i++) f.bone(stones[i]).at(sx(i), -3 * (1 - smooth(t / 20f)), sz(i));
        Vector3f prey = stage.target.pos;
        int end = duration() - 10;
        if (born < 0 && t >= nextAt && t < end - BIRTH - 30) spawn(t, f);
        boolean rolling = born >= 0 && t >= born + BIRTH && t >= stage.warn();
        int into = born < 0 ? 0 : t - born - BIRTH;
        if (born >= 0 && !rolling) yaw = heading(prey.x - ball.x, prey.z - ball.z);
        if (rolling) {
            float wanted = heading(prey.x - ball.x, prey.z - ball.z);
            yaw = wrap(yaw + clamp(wrap(wanted - yaw), -0.05f, 0.05f));
            float v = (0.17f + 0.11f * clamp01(into / 50f)) * clamp(stage.speed(), 0.75f, 1.3f);
            ball.x += sin(yaw) * v;
            ball.z += cos(yaw) * v;
            rolled += v / size;
            float far = length(ball.x, ball.z);
            if (far > YARD) {
                ball.x *= YARD / far;
                ball.z *= YARD / far;
                yaw = heading(-ball.x, -ball.z);
            }
            for (int i = 0; i < 4; i++) {
                if (length(ball.x - sx(i), ball.z - sz(i)) < size + 0.75f) {
                    burstAt = t;
                    burst.set(sx(i), 0, sz(i));
                    chill(f, 3, sx(i), sz(i), 3);
                    burstAt(t, f);
                    break;
                }
            }
            if (born >= 0 && (into > LIFE || t >= end)) burstAt(t, f);
        }
        float grow = rolling ? 0.75f + 0.25f * clamp01(into / 50f)
                : born < 0 ? 0 : 0.2f + 0.55f * clamp01((t - born) / (float) BIRTH);
        Frame.State state = f.bone(snow).at(ball.x, size * grow, ball.z).rotY(yaw).rotX(rolled).scale(grow);
        if (born < 0) state.hide();
        if (rolling && born >= 0) {
            f.hit(new Hit.Circle(ball.x, ball.z, size * grow * 0.85f, 0, 2.3f));
            if (t % 3 == 0) {
                frost(f, ball.x, 0.2f, ball.z, 8, size * 0.6f);
                f.dust(0xDDF4FF, ball.x + sin(yaw) * 2, 0.15f, ball.z + cos(yaw) * 2, 4, 0.3f, 1.4f);
            }
            if (t % 8 == 0) f.sound("block.snow.break", ball.x, 0.5f, ball.z, 3f, 0.5f);
        }
        if (t >= burstAt && splash(t) < 5) {
            float r = splash(t);
            f.hit(new Hit.Ring(burst.x, burst.z, r, 0.5f, 0, 0.6f));
            for (int i = 0; i < 20; i++) {
                double a = Math.PI * 2 * i / 20;
                f.dust(0xFFFFFF, burst.x + sin(a) * r, 0.25f, burst.z + cos(a) * r, 2, 0.15f, 1.6f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        Coach coach = new Coach(null, null, false, false, false, "Put a stone between you and the snowball");
        if (born >= 0) {
            float[] best = null;
            double score = Double.MAX_VALUE;
            for (int i = 0; i < 4; i++) {
                float dx = sx(i) - ball.x, dz = sz(i) - ball.z;
                float d = Math.max(0.1f, length(dx, dz));
                float x = sx(i) + dx / d * 2.3f, z = sz(i) + dz / d * 2.3f;
                if (length(x, z) > YARD - 0.3f) continue;
                double s = Math.hypot(x - me.pos.x, z - me.pos.z);
                if (fromLine(ball.x, ball.z, me.pos.x, me.pos.z, x, z) < size + 1.2f) s += 20;
                if (s < score) {
                    score = s;
                    best = new float[]{x, z};
                }
            }
            if (best != null) coach = Coach.run(best[0], best[1], coach.tip());
        }
        float ahead = me.distanceXZ(burst.x, burst.z) - splash(t);
        if (t >= burstAt && splash(t) < 5 && ahead > -0.2f && ahead <= 1.1f && me.air <= 0.001f) {
            coach = coach.andJump();
        }
        return coach;
    }
}
