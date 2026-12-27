package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A plough blade taller than you clears the whole square, first from one side, then another. It has one
 * low drift of packed snow between two marker poles. Line up with it, then jump it.
 */
final class SnowPlough extends Reflex {
    private static final float WIDE = 6, END = 6.8f, FAR = 8.5f;

    private float[] from, gap;
    private int every;
    private float speed, width;
    private Bone[] ploughs;

    @Override
    protected float yard() {
        return WIDE;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WIDE, WIDE);
    }

    @Override
    protected void edge(Bone bone) {
        rimBox(bone, WIDE + 0.5f, WIDE + 0.5f);
    }

    @Override
    protected void make() {
        int n = count("passes");
        width = stage.option("ramp-width");
        speed = fast(0.3f, 0.25f, 0.45f);
        every = (int) Math.ceil(FAR * 2 / speed) + paced(stage.option("rest"), 4);
        from = new float[n];
        gap = new float[n];
        ploughs = new Bone[n];
        int side = stage.random.nextInt(4);
        for (int i = 0; i < n; i++) {
            from[i] = (float) (side * Math.PI / 2);
            side = (side + 1 + stage.random.nextInt(3)) % 4;
            gap[i] = sign() * random(width / 2 + 0.6f, WIDE - width / 2);
            Bone plough = ploughs[i] = bone();
            blade(plough, -END, gap[i] - width / 2);
            blade(plough, gap[i] + width / 2, END);
            box(plough, "snow_block", gap[i], 0.25f, 0, width, 0.5f, 0.6f);
            box(plough, "powder_snow", gap[i], 0.55f, 0, width - 0.6f, 0.18f, 0.4f);
            for (int edge = -1; edge <= 1; edge += 2) {
                float x = gap[i] + edge * (width / 2 - 0.1f);
                box(plough, "spruce_fence", x, 1.6f, -0.2f, 0.16f, 3.2f, 0.16f);
                box(plough, "red_wool", x, 3.3f, -0.2f, 0.5f, 0.34f, 0.1f).glow(0xFF3030);
            }
        }
    }

    /** A stretch of the tall blade, with snow heaped before it. */
    private static void blade(Bone plough, float a, float b) {
        float length = b - a;
        if (length < 0.2f) return;
        float middle = (a + b) / 2;
        box(plough, "yellow_concrete", middle, 1.45f, 0.1f, length, 2.6f, 0.3f);
        box(plough, "black_concrete", middle, 2.82f, 0.05f, length, 0.22f, 0.4f);
        box(plough, "iron_block", middle, 0.2f, -0.2f, length, 0.2f, 0.4f);
        box(plough, "snow_block", middle, 0.45f, -0.35f, length, 0.6f, 0.5f);
    }

    private int start(int i) {
        return stage.warn() + i * every;
    }

    /** How far the blade of pass i still is from the middle, along the way it came. */
    private float at(int i, int t) {
        return FAR - (t - start(i)) * speed;
    }

    @Override
    public int duration() {
        return start(from.length - 1) + (int) Math.ceil(FAR * 2 / speed) + 8;
    }

    private Hit.Rect rect(int i, float s, float a, float b, float high) {
        float yaw = from[i], q = (a + b) / 2;
        return new Hit.Rect(sin(yaw) * s + cos(yaw) * q, cos(yaw) * s - sin(yaw) * q, (b - a) / 2, 0.15f, yaw, 0, high);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < from.length; i++) {
            float s = at(i, t);
            if (t < start(i) || Math.abs(s) > 6.8f) continue;
            hits.add(rect(i, s, -END, gap[i] - width / 2, 3));
            hits.add(rect(i, s, gap[i] + width / 2, END, 3));
            hits.add(rect(i, s, gap[i] - width / 2, gap[i] + width / 2, 0.6f));
        }
        return hits;
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < from.length; i++) {
            float along = me.pos.x * sin(from[i]) + me.pos.z * cos(from[i]);
            float ahead = at(i, t) - along;
            // Do not chase after a blade that has only just gone by
            if (ahead < -3) continue;
            float yaw = from[i];
            along = clamp(along, -5.5f, 5.5f);
            Coach coach = steer(me, sin(yaw) * along + cos(yaw) * gap[i], cos(yaw) * along - sin(yaw) * gap[i],
                    "Line up with the low drift!");
            boolean close = t >= start(i) && ahead > -0.4f && ahead - 0.45f <= speed * 3;
            return close && me.air <= 0.001f ? coach.andJump() : coach;
        }
        return Coach.NONE;
    }

    @Override
    protected void pose(int t, Frame f) {
        for (int i = 0; i < from.length; i++) {
            Frame.State plough = f.bone(ploughs[i]);
            float s = at(i, t);
            if (t < start(i) - 16 || s < -FAR) {
                plough.hide();
                continue;
            }
            float up = smooth((t - start(i) + 16) / 14f);
            float yaw = from[i];
            s = Math.min(s, FAR);
            plough.at(sin(yaw) * s, -3.6f * (1 - up), cos(yaw) * s).rotY(yaw);
            if (t == start(i) - 14) f.sound("entity.iron_golem.attack", sin(yaw) * FAR, 1, cos(yaw) * FAR, 4f, 0.5f);
            if (t >= start(i) && t % 7 == 0) f.sound("block.grindstone.use", sin(yaw) * s, 0.5f, cos(yaw) * s, 3f, 0.5f);
            if (t >= start(i) && t % 2 == 0) {
                for (int k = -2; k <= 2; k++) {
                    float q = k * 2.6f;
                    if (Math.abs(q - gap[i]) < width / 2) continue;
                    f.particle("SNOWFLAKE", sin(yaw) * (s - 0.6f) + cos(yaw) * q, 0.6f,
                            cos(yaw) * (s - 0.6f) - sin(yaw) * q, 4, 0.6f);
                }
            }
        }
    }
}
