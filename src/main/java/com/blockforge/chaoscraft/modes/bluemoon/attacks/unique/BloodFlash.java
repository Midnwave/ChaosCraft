package com.blockforge.chaoscraft.modes.bluemoon.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * The moon cannot keep its colour. Flashing blue it sends a wave along the floor; flashing red, one at
 * the height of your head, and it weeps. Now and then it sheds a blue pearl worth going for.
 */
final class BloodFlash extends MoonDodge {
    private static final float YARD = 10;

    private final List<float[]> drops = new ArrayList<>();
    private final Bone[] falling = new Bone[5];
    private Bone blue, red, pearl;
    private final Bone[] waves = new Bone[2];
    private boolean[] high;
    private int count, gap, nextDrop, taken = -1;
    private float speed;

    @Override
    protected void build() {
        count = Math.round(stage.option("flashes"));
        gap = ticks(stage.option("gap-ticks"), 22);
        speed = stage.option("wave-speed") * clamp(stage.speed(), 0.8f, 1.3f);
        high = new boolean[count];
        int same = 0;
        for (int i = 0; i < count; i++) {
            high[i] = stage.random.nextBoolean();
            if (i > 0 && high[i] == high[i - 1]) {
                if (++same >= 2) {
                    high[i] = !high[i];
                    same = 0;
                }
            } else {
                same = 0;
            }
        }
        float radius = 2.4f * stage.size();
        blue = bone();
        UniqueKit.greatMoon(blue, "blue_ice", "packed_ice", radius, 2);
        red = bone();
        UniqueKit.greatMoon(red, "red_concrete", "red_nether_bricks", radius, 2);
        waves[0] = bone();
        ring(waves[0], "light_blue_stained_glass", 1, 32, 0.12f, 0.45f, 0.25f);
        waves[1] = bone();
        ring(waves[1], "red_stained_glass", 1, 32, 0.12f, 0.4f, 1.95f);
        pearl = bone();
        orb(pearl, "lapis_block", 0.35f, 0, 0, 0);
        pearl.add(box("sea_lantern", 0, 0, 0, 0.2f, 0.2f, 0.2f));
        for (int i = 0; i < falling.length; i++) {
            falling[i] = bone();
            orb(falling[i], "redstone_block", 0.4f, 0, 0, 0);
        }
        nextDrop = stage.warn() + 10;
        rail(Fence.circle(0, 0, YARD));
    }

    @Override
    public Fence fence(int t) {
        return t < duration() - 20 ? Fence.circle(0, 0, YARD) : null;
    }

    private int born(int i) {
        return stage.warn() + 18 + i * gap;
    }

    @Override
    public int duration() {
        return born(count) + 30;
    }

    /** Which flash is showing on this tick: it colours the moon from a while before its wave leaves. */
    private int flash(int t) {
        int i = Math.floorDiv(t - born(0) + 16, gap);
        return Math.max(0, Math.min(count - 1, i));
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= nextDrop && t < born(count - 1) && high[flash(t)]) {
            float[] at = UniqueKit.ahead(stage.target, 5, YARD - 0.5f);
            drops.add(new float[]{t + 28, at[0], at[1]});
            nextDrop = t + ticks(24, 16);
            replan();
        }
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            float radius = (t - born(i)) * speed + 0.6f;
            if (t < born(i) || radius > YARD + 1) continue;
            hits.add(high[i] ? new Hit.Ring(0, 0, radius, 0.6f, 1.55f, 2.6f)
                    : new Hit.Ring(0, 0, radius, 0.7f, 0, 0.55f));
        }
        for (float[] drop : drops) {
            if (t >= drop[0] && t < drop[0] + 3) hits.add(new Hit.Circle(drop[1], drop[2], 1.1f, 0, 3));
        }
        return hits;
    }

    /** Each pair of flashes leaves a pearl out near the rail. */
    private float[] spot(int which) {
        float a = which * 2.3f + 1;
        return new float[]{sin(a) * (YARD - 2), cos(a) * (YARD - 2)};
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 20f);
        int i = flash(t);
        boolean angry = high[i] && t >= born(0) - 16;
        float kick = t >= born(i) - 4 && t < born(i) + 6 ? 1.15f : 1;
        f.bone(angry ? red : blue).at(0, 8 * rise, 0).scale(kick).rotY(t * 0.02);
        f.bone(angry ? blue : red).hide();
        if (t >= born(0) - 16 && t < born(count - 1) && (t - born(0) + 16) % gap == 0) {
            f.sound("block.note_block.bell", 0, 6, 0, 6f, angry ? 0.6f : 1.4f);
            dustLine(f, angry ? BLOOD : TIDE, 0, 6, 0, 0, angry ? 2 : 0.3f, 0, 12);
        }
        for (int kind = 0; kind < 2; kind++) {
            // The newest wave of each colour that is still crossing the yard
            float radius = -1;
            for (int k = 0; k < count; k++) {
                float r = (t - born(k)) * speed + 0.6f;
                if (high[k] == (kind == 1) && t >= born(k) && r <= YARD) radius = r;
            }
            if (radius < 0) f.bone(waves[kind]).hide();
            else f.bone(waves[kind]).at(0, 0, 0).scale(radius, 1, radius);
        }
        for (int k = 0; k < count; k++) {
            float radius = (t - born(k)) * speed + 0.6f;
            if (t >= born(k) && radius <= YARD && t % 3 == 0) {
                dustRing(f, high[k] ? BLOOD : TIDE, 0, high[k] ? 1.9f : 0.2f, 0, radius,
                        Math.min(36, Math.round(radius * 5) + 8));
            }
            if (t == born(k)) f.sound(high[k] ? "entity.warden.attack_impact" : "block.conduit.attack.target",
                    0, 1, 0, 4f, 0.8f);
        }
        int pair = i / 2;
        float[] at = spot(pair);
        if (t >= born(0) && pair != taken && t < born(count - 1)) {
            boolean got = false;
            for (Actor actor : stage.actors) {
                if (!got && actor.distanceXZ(at[0], at[1]) <= 1.1f && actor.air < 1.3f) {
                    got = true;
                    taken = pair;
                    stage.release(actor);
                    chime(f, at[0], 1, at[1], 3f, 1.6f);
                }
            }
            f.bone(pearl).at(at[0], 0.8f + 0.15f * sin(t * 0.2f), at[1]).rotY(t * 0.1);
            if (t % 8 == 0) dustRing(f, FROST, at[0], 0.15f, at[1], 0.8f, 8);
        } else {
            f.bone(pearl).hide();
        }
        int slot = 0;
        for (float[] drop : drops) {
            float left = drop[0] - t;
            if (left < -4 || left > 28 || slot >= falling.length) continue;
            f.bone(falling[slot++]).at(drop[1], Math.max(0.2f, left * 0.3f), drop[2]).scale(1, 1.6f, 1);
            if (left > 0 && t % 5 == 0) dustRing(f, BLOOD, drop[1], 0.15f, drop[2], 1.1f, 10);
            if (left == 0) f.sound("block.glass.break", drop[1], 0.5f, drop[2], 2f, 0.6f);
        }
        for (int k = slot; k < falling.length; k++) f.bone(falling[k]).hide();
        if (t % 4 == 0) UniqueKit.motes(f, stage.random, 9, 3);
    }
}
