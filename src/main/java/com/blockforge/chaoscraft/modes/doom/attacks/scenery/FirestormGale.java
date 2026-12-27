package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A wind off the lava shoves everyone toward a wall of fire. Lean into it and jump the burning brush
 * it bowls at you; then it swings round and the fire is on another side.
 */
public class FirestormGale extends DoomFree {
    private static final float YARD = 10;
    private static final float EDGE = 6.5f;
    private static final int LULL = 36;

    private Bone wall;
    private Bone[] brush;
    private float[] winds;
    private final List<float[]> rolls = new ArrayList<>();

    @Override
    protected void build() {
        winds = new float[Math.round(stage.option("gales"))];
        float wind = stage.random.nextFloat() * TAU;
        for (int i = 0; i < winds.length; i++) {
            winds[i] = wind;
            wind += PI * (0.55f + stage.random.nextFloat() * 0.9f);
        }
        wall = bone();
        for (int i = -5; i <= 5; i++) {
            float high = 1.4f + (float) Math.abs(Math.sin(i * 1.7));
            wall.add(block("magma_block", i * 1.4f, 0.25f, 0, 1.4f, 0.5f, 0.9f));
            wall.add(block("fire", i * 1.4f, 0.5f + high / 2, 0, 1.4f, high, 1.4f));
            wall.add(block("orange_stained_glass", i * 1.4f, 0.5f + high * 0.3f, 0.5f, 1.2f, high * 0.6f, 0.2f));
        }
        brush = new Bone[8];
        for (int i = 0; i < brush.length; i++) {
            brush[i] = bone();
            for (int k = 0; k < 3; k++) {
                brush[i].add(block("dead_bush", 0, 0, 0, 1.1f, 1.1f, 1.1f).rotX(k * 1.05).rotZ(k * 0.7));
            }
            brush[i].add(block("magma_block", 0, 0, 0, 0.35f, 0.35f, 0.35f).rotY(0.8).rotX(0.6));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int gale() {
        return ticks(stage.option("gale-ticks"));
    }

    private int start(int k) {
        return stage.warn() + 16 + k * (gale() + LULL);
    }

    @Override
    public int duration() {
        return start(winds.length - 1) + gale() + 20;
    }

    private int blowing(int t) {
        for (int k = 0; k < winds.length; k++) if (t >= start(k) && t < start(k) + gale()) return k;
        return -1;
    }

    private float rolled() {
        // Faster than the wind, so its push never slows the brush past you
        return (0.34f + stage.option("wind")) * stage.speed();
    }

    private List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        int k = blowing(t);
        if (k < 0) return hits;
        float a = winds[k];
        hits.add(new Hit.Rect(sin(a) * (EDGE + 3), cos(a) * (EDGE + 3), 12, 3, a, 0, 3));
        for (float[] roll : rolls) {
            float gone = (t - roll[3]) * rolled();
            if (roll[2] != k || gone < 0 || gone > 22) continue;
            float s = sin(a), c = cos(a);
            hits.add(new Hit.Circle(roll[0] + s * gone, roll[1] + c * gone, 0.4f * stage.size(), 0, 0.8f));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        int k = blowing(t);
        int coming = -1;
        for (int i = 0; i < winds.length; i++) {
            if (t >= start(i) - 30 && t < start(i) + gale()) coming = i;
            if (t == start(i) - 30) {
                f.notice("The wind turns!", 0xFFAA33);
                f.sound("item.elytra.flying", 0, 4, 0, 3f, 0.6f);
            }
            if (t == start(i)) f.sound("entity.breeze.wind_burst", 0, 2, 0, 4f, 0.5f);
        }
        Frame.State fire = f.bone(wall).hide();
        if (coming >= 0) {
            float a = winds[coming];
            float up = smooth((t - start(coming) + 30) / 24f);
            fire.visible = true;
            fire.at(sin(a) * (EDGE + 0.4f), -3 * (1 - up), cos(a) * (EDGE + 0.4f)).rotY(a)
                    .scale(1, 1 + 0.12f * sin(t * 0.7f), 1);
            if (t % 3 == 0) {
                for (float d = -7; d <= 7; d += 1.4f) {
                    f.particle(t < start(coming) ? "SMOKE" : "FLAME", sin(a) * EDGE + cos(a) * d, 1,
                            cos(a) * EDGE - sin(a) * d, 3, 0.4f);
                }
            }
            if (t < start(coming) && t % 4 == 0) {
                f.warn(new Hit.Rect(sin(a) * (EDGE + 3), cos(a) * (EDGE + 3), 8, 3, a, 0, 3), 0xFF5522);
            }
        }
        int every = ticks(stage.option("brush-every"));
        if (k >= 0 && (t - start(k)) % every == 0 && t < start(k) + gale() - 20) {
            float a = winds[k];
            float s = sin(a), c = cos(a);
            float aside = stage.target.pos.x * c - stage.target.pos.z * s + (rolls.size() % 3 - 1) * 0.5f;
            rolls.add(new float[]{c * aside - s * 11, -s * aside - c * 11, k, t});
            f.sound("block.dry_grass.ambient", c * aside - s * 8, 1, -s * aside - c * 8, 4f, 0.7f);
        }
        for (Bone ball : brush) f.bone(ball).hide();
        for (int i = 0; i < rolls.size(); i++) {
            float[] roll = rolls.get(i);
            float gone = (t - roll[3]) * rolled();
            if (roll[2] != k || gone < 0 || gone > 22) continue;
            float a = winds[k];
            float x = roll[0] + sin(a) * gone, z = roll[1] + cos(a) * gone;
            Frame.State ball = f.bone(brush[i % brush.length]).at(x, 0.55f + Math.abs(sin(gone * 1.3)) * 0.1f, z)
                    .rotY(a).rotX(gone / 0.5f);
            ball.visible = true;
            if (t % 2 == 0) f.particle("FLAME", x, 0.55f, z, 3, 0.3f);
        }
        List<Hit> now = hazards(t);
        for (Hit hit : now) f.hit(hit);
        if (t % 4 == 0) {
            for (Hit hit : hazards(t + 14)) if (hit instanceof Hit.Circle) f.warn(hit, 0xFF8833);
        }
        if (k >= 0) {
            float a = winds[k];
            float push = stage.option("wind") * stage.speed();
            f.push(0, 0, 40, sin(a) * push, 0, cos(a) * push);
            for (int i = 0; i < 24; i++) {
                float aside = -10 + (i * 37 % 40) * 0.5f;
                float along = -11 + ((t * 0.7f + i * 2.9f) % 22);
                float x = cos(a) * aside + sin(a) * along, z = -sin(a) * aside + cos(a) * along;
                if (t % 2 == 0) f.particle("SMALL_FLAME", x, 0.4f + (i % 5) * 0.6f, z, 2, 0.3f);
                if (i < 18) {
                    f.prop("fleck" + i, i % 3 == 0 ? "item:blaze_powder" : "item:charcoal", x, 1.5f + (i % 4) * 0.8f, z,
                            t * 0.4f, 0.7f);
                }
            }
            if (t % 12 == 0) f.sound("item.elytra.flying", 0, 2, 0, 1.5f, 1.4f);
        }
        if (t % 4 == 0) f.particle("ASH", 0, 3, 0, 40, 8);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int k = -1;
        for (int i = 0; i < winds.length; i++) if (t >= start(i) - 30 && t < start(i) + gale()) k = i;
        if (k < 0) return Coach.NONE;
        Coach go = Coach.run(-sin(winds[k]) * 3, -cos(winds[k]) * 3, "Into the wind");
        float push = blowing(t) < 0 ? 0 : stage.option("wind") * stage.speed();
        return DoomParts.weave(t, me, go, this::hazards, fence(t), sin(winds[k]) * push, cos(winds[k]) * push);
    }
}
