package com.blockforge.chaoscraft.modes.freezingice.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A vast eye circles the clearing. While it is open its stare freezes anyone it can see, so keep a
 * standing stone between you and it as it goes round. When it blinks, ice falls where you were.
 */
public class WinterEye extends DodgeScript {
    private static final float YARD = 11.5f, RING = 5.5f, ORBIT = 15, HEIGHT = 6.5f, BEHIND = 1.9f;
    private static final int STONES = 4, RISE = 46, BLINK = 34, FALL = 26;

    private int open, looks;
    private float orbit, base;
    private float[] angles;
    private Bone[] stones;
    private Bone eye, iris, lidTop, lidBottom, shard;
    private final Map<UUID, Integer> chosen = new HashMap<>();
    private final Map<UUID, Integer> chosenFor = new HashMap<>();
    private final Map<UUID, float[]> fallen = new HashMap<>();
    private float[] drop;

    @Override
    protected void build() {
        looks = Math.round(stage.option("looks"));
        open = Math.round(stage.option("open-ticks"));
        orbit = stage.option("orbit-speed") * clamp(stage.speed(), 0.75f, 1.3f);
        base = (float) (stage.random.nextDouble() * Math.PI * 2);
        angles = new float[looks + 1];
        float a = (float) (stage.random.nextDouble() * Math.PI * 2);
        for (int i = 0; i < angles.length; i++) {
            angles[i] = a;
            a += (stage.random.nextBoolean() ? 1 : -1) * (1.6f + stage.random.nextFloat() * 1.6f);
        }
        stones = new Bone[STONES];
        for (int i = 0; i < STONES; i++) {
            Bone stone = stones[i] = bone();
            box(stone, "cobbled_deepslate", 0, 0.5f, 0, 2.3f, 1.0f, 2.3f);
            box(stone, "stone", 0, 2.0f, 0, 2.0f, 2.2f, 2.0f);
            box(stone, "mossy_cobblestone", 0, 3.4f, 0, 1.7f, 0.7f, 1.7f);
            box(stone, "snow_block", 0, 3.85f, 0, 1.5f, 0.25f, 1.5f);
            spike(stone, 0.4f, 3.9f, -0.2f, 0.9f, 0.3f);
        }
        eye = bone();
        orb(eye, "white_concrete", 0, 0, 0, 1.5f);
        iris = bone();
        box(iris, "light_blue_concrete", 0, 0, 1.45f, 1.4f, 1.4f, 0.2f).glow(0x66DDFF);
        box(iris, "blue_concrete", 0, 0, 1.56f, 0.9f, 0.9f, 0.1f);
        box(iris, "black_concrete", 0, 0, 1.64f, 0.35f, 0.9f, 0.08f);
        lidTop = bone();
        box(lidTop, "gray_wool", 0, 0.8f, 0.4f, 3.3f, 1.6f, 2.9f);
        lidBottom = bone();
        box(lidBottom, "gray_wool", 0, -0.8f, 0.4f, 3.3f, 1.6f, 2.9f);
        shard = bone();
        icicle(shard, 0, 3.2f, 0, 3.2f, 1.0f);
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    public int duration() {
        return stage.warn() + looks * (RISE + open + BLINK) + 30;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone stone : stones) if (stone == bone) return true;
        return false;
    }

    private int cycle() {
        return RISE + open + BLINK;
    }

    private float[] stone(int i) {
        float a = base + i * (float) (Math.PI / 2);
        return new float[]{sin(a) * RING, cos(a) * RING};
    }

    /** Where the eye looks from: it holds still while shut and creeps round while open. */
    private float angle(int t) {
        int since = Math.max(0, t - stage.warn());
        int i = Math.min(looks - 1, since / cycle());
        int in = since - i * cycle();
        if (in < RISE) return angles[i];
        if (in < RISE + open) return angles[i] + (in - RISE) * orbit;
        float u = smooth((in - RISE - open) / (float) BLINK);
        float from = angles[i] + open * orbit;
        return from + wrap(angles[i + 1] - from) * u;
    }

    private Vector3f eyeAt(int t) {
        float a = angle(t);
        return new Vector3f(sin(a) * ORBIT, HEIGHT, cos(a) * ORBIT);
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 26f);
        for (int i = 0; i < STONES; i++) {
            float[] at = stone(i);
            f.bone(stones[i]).at(at[0], -4.5f * (1 - rise), at[1]).rotY(base + i * Math.PI / 2);
        }
        int since = t - stage.warn();
        int i = since < 0 ? -1 : since / cycle();
        int in = since < 0 ? 0 : since - i * cycle();
        boolean watching = i >= 0 && i < looks && in >= RISE && in < RISE + open;

        Vector3f from = eyeAt(t);
        float yaw = heading(-from.x, -from.z);
        float tilt = (float) Math.atan2(HEIGHT - 1, ORBIT);
        // The lids part as it wakes and shut again after each look
        float wide = i < 0 || i >= looks ? 0 : smooth((in - RISE + 16) / 16f) * (1 - smooth((in - RISE - open) / 8f));
        float y = from.y - 12 * (1 - rise);
        f.bone(eye).at(from.x, y, from.z).rotY(yaw);
        f.bone(iris).at(from.x, y, from.z).rotY(yaw).rotX(tilt);
        f.bone(lidTop).at(from.x, y + wide * 1.75f, from.z).rotY(yaw).scale(1, 1 - 0.75f * wide, 1);
        f.bone(lidBottom).at(from.x, y - wide * 1.75f, from.z).rotY(yaw).scale(1, 1 - 0.75f * wide, 1);
        for (int k = 0; k < 4; k++) {
            float a = t * 0.07f + k * 1.571f;
            f.prop("vex" + k, "mob:vex", from.x + sin(a) * 2.8f, y + sin(a * 2) * 0.8f, from.z + cos(a) * 2.8f,
                    yaw, 1.3f);
        }

        if (i >= 0 && i < looks) {
            if (in == 2) {
                f.sound("block.sculk_sensor.clicking", from.x * 0.5f, 3, from.z * 0.5f, 4f, 0.5f);
                f.notice("It is waking. Get a stone between you and the eye", 0x99DDFF);
            }
            if (in < RISE && in % 10 == 0) f.sound("block.note_block.bass", 0, 3, 0, 4f, 0.5f + in / 60f);
            if (in < RISE && t % 3 == 0) f.particle("END_ROD", from.x * 0.93f, y, from.z * 0.93f, 6, 1.2f);
            if (in == RISE) f.sound("entity.elder_guardian.curse", from.x * 0.6f, 4, from.z * 0.6f, 2f, 1.4f);
            if (watching) {
                f.hit(new Hit.Gaze(from, 0, 0, YARD + 1.5f));
                if (t % 3 == 0) {
                    for (float u = 0.15f; u < 0.75f; u += 0.1f) {
                        f.particle("END_ROD", from.x * (1 - u), lerp(HEIGHT, 1, u), from.z * (1 - u), 1, 0.3f + u);
                    }
                    f.dust(0x99DDFF, -from.x * 0.3f, 0.4f, -from.z * 0.3f, 14, 4, 1.8f);
                }
                if (t % 20 == 0) {
                    f.sound("block.beacon.ambient", from.x * 0.6f, 3, from.z * 0.6f, 4f, 1.7f);
                    chill(f, 1, 0, 0, YARD);
                }
            }
            if (in == RISE + open) {
                Actor prey = stage.actors.get(i % stage.actors.size());
                drop = new float[]{prey.pos.x, prey.pos.z};
                f.sound("block.glass.place", drop[0], 6, drop[1], 4f, 0.5f);
            }
        }
        Frame.State ice = f.bone(shard);
        ice.hide();
        int landing = drop == null || i < 0 || i >= looks ? -999 : in - (RISE + open);
        if (landing >= 0 && landing < BLINK) {
            float u = clamp01(landing / (float) FALL);
            ice.visible = true;
            ice.at(drop[0], 13 * (1 - u * u), drop[1]);
            if (landing < FALL) {
                f.warn(new Hit.Circle(drop[0], drop[1], 1.8f, 0, 3), 0x66CCFF);
                if (t % 3 == 0) dustRing(f, drop[0], drop[1], 1.8f, 0x66CCFF, 16);
            }
            if (landing >= FALL && landing < FALL + 3) f.hit(new Hit.Circle(drop[0], drop[1], 1.8f, 0, 3));
            if (landing == FALL) {
                thud(f, drop[0], drop[1]);
                chill(f, 3, drop[0], drop[1], 2);
            }
        }
        if (t % 4 == 0) f.particle("WHITE_ASH", sin(t * 0.06) * 5, 3, cos(t * 0.09) * 5, 22, 4);
        if (t % 6 == 0) frost(f, sin(t * 0.13) * 8, 4, cos(t * 0.11) * 8, 8, 2);
        if (t == stage.warn() + looks * cycle()) f.sound("entity.elder_guardian.death", 0, 5, 0, 3f, 1.2f);
    }

    /** The patch of ground a stone hides from the eye at this moment. */
    private float[] shadow(int stone, int t) {
        float[] at = stone(stone);
        Vector3f eye = eyeAt(t);
        float dx = at[0] - eye.x, dz = at[1] - eye.z;
        float d = length(dx, dz);
        return new float[]{at[0] + dx / d * BEHIND, at[1] + dz / d * BEHIND};
    }

    @Override
    public Coach coach(int t, Actor me) {
        int since = t - stage.warn();
        int i = since < 0 ? 0 : since / cycle();
        int in = since < 0 ? -1 : since - i * cycle();
        // While it blinks, plan for the next look
        boolean blinking = in >= RISE + open;
        int next = blinking ? i + 1 : i;
        if (next >= looks) {
            if (blinking && drop != null && in < RISE + open + FALL + 3 && me.distanceXZ(drop[0], drop[1]) < 2.6f) {
                return Coach.run(drop[0] * 0.4f, drop[1] * 0.4f + (drop[1] > 0 ? -3 : 3), "Out from under it");
            }
            return Coach.NONE;
        }
        int opening = stage.warn() + next * cycle() + RISE;
        if (!Integer.valueOf(next).equals(chosenFor.get(me.id))) {
            int best = 0;
            float nearest = Float.MAX_VALUE;
            for (int k = 0; k < STONES; k++) {
                float[] at = shadow(k, opening);
                float d = me.distanceXZ(at[0], at[1]);
                if (d < nearest) {
                    nearest = d;
                    best = k;
                }
            }
            chosen.put(me.id, best);
            chosenFor.put(me.id, next);
            fallen.put(me.id, new float[]{me.pos.x, me.pos.z});
        }
        float[] spot = shadow(chosen.get(me.id), Math.max(opening, t + 3));
        if (blinking && drop != null && in < RISE + open + FALL + 3) {
            if (me.distanceXZ(drop[0], drop[1]) < 2.6f) {
                float[] mine = fallen.get(me.id);
                float dx = spot[0] - mine[0], dz = spot[1] - mine[1];
                float d = length(dx, dz);
                if (d < 3) {
                    // Hiding place is under the ice too: step out sideways and come back
                    dx = -drop[0];
                    dz = -drop[1];
                    d = Math.max(0.1f, length(dx, dz));
                    if (d < 0.5f) {
                        dx = 1;
                        dz = 0;
                        d = 1;
                    }
                }
                return Coach.run(drop[0] + dx / d * 3.2f, drop[1] + dz / d * 3.2f, "Out from under it");
            }
            if (length(spot[0] - drop[0], spot[1] - drop[1]) < 2.6f) return Coach.NONE;
        }
        return Coach.run(spot[0], spot[1], "Hide behind the stone");
    }
}
