package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A hawk of hoarfrost circles overhead. When it screeches it picks the spot you are heading for and
 * stoops on it. Run before the screech and you only tell it where to go.
 */
final class RimeHawk extends Reflex {
    private static final float SKY = 9;

    private float[][] mark;
    private int gap, fall;
    private float radius, ahead, start;
    private float[] shadow = new float[2];
    private Bone hawk, leftWing, rightWing, shade;

    @Override
    protected void make() {
        int n = count("dives");
        mark = new float[n][];
        gap = paced(stage.option("gap"), 30);
        fall = paced(18, 16);
        radius = clamp(2.0f * stage.size(), 1.5f, 2.8f);
        ahead = stage.option("lead");
        start = random(0, (float) (Math.PI * 2));

        hawk = bone();
        orb(hawk, "packed_ice", 0, 0, 0, 0.6f);
        orb(hawk, "snow_block", 0, 0.25f, 0.75f, 0.4f);
        box(hawk, "yellow_concrete", 0, 0.15f, 1.2f, 0.18f, 0.2f, 0.4f).rotX(0.4);
        for (int side = -1; side <= 1; side += 2) {
            box(hawk, "black_concrete", side * 0.24f, 0.36f, 1.05f, 0.12f, 0.12f, 0.08f).glow(0x44DDFF);
            beam(hawk, "yellow_concrete", side * 0.3f, -0.4f, 0, side * 0.35f, -0.9f, 0.25f, 0.14f);
        }
        for (int k = -2; k <= 2; k++) beam(hawk, "light_blue_stained_glass", 0, 0, -0.5f, k * 0.3f, 0, -1.6f, 0.2f);
        leftWing = wing(1);
        rightWing = wing(-1);
        shade = bone();
        disc(shade, "black_stained_glass", 1, 0.04f, 0.05f, 3);
    }

    private Bone wing(int side) {
        Bone wing = bone();
        for (int i = 0; i < 5; i++) {
            box(wing, i % 2 == 0 ? "packed_ice" : "snow_block", side * (0.55f + i * 0.48f), 0, -0.14f * i,
                    0.52f, 0.16f, 1.3f - i * 0.12f);
            box(wing, "light_blue_stained_glass", side * (0.55f + i * 0.48f), 0, -0.85f - 0.16f * i, 0.3f, 0.08f, 0.6f);
        }
        return wing;
    }

    private int screech(int i) {
        return stage.warn() + 10 + i * gap;
    }

    private int hits(int i) {
        return screech(i) + fall;
    }

    @Override
    public int duration() {
        return hits(mark.length - 1) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> list = new ArrayList<>();
        for (int i = 0; i < mark.length; i++) {
            if (mark[i] != null && t >= hits(i) && t < hits(i) + 3) {
                list.add(new Hit.Circle(mark[i][0], mark[i][1], radius, 0, 3));
            }
        }
        return list;
    }

    @Override
    protected void pose(int t, Frame f) {
        Actor prey = stage.target;
        int current = -1;
        for (int i = 0; i < mark.length; i++) {
            if (t == screech(i)) {
                float x = prey.pos.x + prey.velocity.x * ahead, z = prey.pos.z + prey.velocity.z * ahead;
                float far = (float) Math.hypot(x, z);
                if (far > yard() - 0.3f) {
                    x *= (yard() - 0.3f) / far;
                    z *= (yard() - 0.3f) / far;
                }
                mark[i] = new float[]{x, z};
                replan();
                f.sound("entity.phantom.bite", x, 6, z, 4f, 1.7f);
                f.sound("entity.phantom.swoop", x, 6, z, 4f, 1.3f);
            }
            if (mark[i] != null && t >= screech(i) && t < hits(i) + 12) current = i;
        }
        float around = start + t * 0.07f;
        float x = prey.pos.x + sin(around) * 4, z = prey.pos.z + cos(around) * 4, y = SKY;
        float flap = 0.5f * sin(t * 0.35), dive = 0, yaw = around + (float) Math.PI / 2;
        shadow[0] += (prey.pos.x - shadow[0]) * 0.14f;
        shadow[1] += (prey.pos.z - shadow[1]) * 0.14f;
        float sx = shadow[0], sz = shadow[1], grow = 0.8f;
        if (current >= 0) {
            float[] m = mark[current];
            int u = t - screech(current);
            sx = m[0];
            sz = m[1];
            grow = radius * clamp01(0.3f + u / (float) fall);
            if (u < fall) {
                float k = u / (float) fall;
                x = lerp(x, m[0], smooth(k * 1.4f));
                z = lerp(z, m[1], smooth(k * 1.4f));
                y = lerp(SKY, 0.8f, k * k * k);
                flap = -0.9f;
                dive = 0.9f * smooth(k * 2);
                yaw = heading(m[0] - x, m[1] - z);
                f.particle("SNOWFLAKE", x, y + 0.6f, z, 5, 0.3f);
            } else {
                float k = smooth((u - fall) / 12f);
                x = lerp(m[0], x, k);
                z = lerp(m[1], z, k);
                y = lerp(0.8f, SKY, k);
                grow = radius * (1 - k);
                if (u == fall) {
                    thud(f, m[0], m[1]);
                    chill(f, 3, m[0], m[1], radius);
                    for (int s = 0; s < 8; s++) {
                        double a = Math.PI / 4 * s;
                        f.particle("ITEM_SNOWBALL", m[0] + sin(a) * radius * 0.8f, 0.3f, m[1] + cos(a) * radius * 0.8f, 4, 0.2f);
                    }
                }
            }
        }
        float rise = smooth(t / 20f);
        y += 8 * (1 - rise);
        f.bone(hawk).at(x, y, z).rotY(yaw).rotX(dive);
        f.bone(leftWing).at(x, y, z).rotY(yaw).rotX(dive).rotZ(flap);
        f.bone(rightWing).at(x, y, z).rotY(yaw).rotX(dive).rotZ(-flap);
        f.bone(shade).at(sx, 0, sz).scale(grow, 1, grow);
        if (t % 40 == 5 && current < 0) f.sound("entity.phantom.ambient", x, y, z, 3f, 1.6f);
    }
}
