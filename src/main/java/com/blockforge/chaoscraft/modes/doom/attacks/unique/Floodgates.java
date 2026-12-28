package com.blockforge.chaoscraft.modes.doom.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomFree;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * The flood comes at one sluice after another. Crank that gate down: all the way and nothing gets
 * through, past halfway and only a low surge does, which can be jumped. Any less and it is a wall.
 */
class Floodgates extends DoomFree {
    private static final float GATE = 11;
    private static final float WINCH = 6.5f;
    private static final float YARD = 10.5f;

    private Bone[] frames, doors, winches, wheels;
    private Bone low, high;
    private int[] sides;
    private float[] lift;
    private int crank, rounds;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        crank = Math.round(stage.option("crank-ticks"));
        sides = new int[rounds];
        lift = new float[rounds];
        for (int k = 0; k < rounds; k++) {
            do {
                sides[k] = stage.random.nextInt(4);
            } while (k > 0 && sides[k] == sides[k - 1]);
            lift[k] = -1;
        }
        frames = new Bone[4];
        doors = new Bone[4];
        winches = new Bone[4];
        wheels = new Bone[4];
        for (int s = 0; s < 4; s++) {
            frames[s] = bone();
            for (float x : new float[]{-4.4f, 4.4f}) {
                frames[s].add(block("blackstone", x, 2.2f, 0, 1.2f, 4.4f, 1.2f));
                frames[s].add(block("sea_lantern", x, 4.65f, 0, 0.6f, 0.4f, 0.6f));
            }
            frames[s].add(block("polished_blackstone", 0, 4.3f, 0, 9.8f, 0.45f, 0.7f));
            doors[s] = bone();
            for (int i = 0; i < 4; i++) doors[s].add(block("waxed_weathered_cut_copper", -3 + i * 2, 1.4f, 0, 1.95f, 2.8f, 0.3f));
            for (float y : new float[]{0.6f, 2.2f}) doors[s].add(block("iron_block", 0, y, -0.2f, 7.8f, 0.2f, 0.12f));
            winches[s] = bone();
            winches[s].add(block("polished_andesite", 0, 0.5f, 0.9f, 0.6f, 1.0f, 0.6f));
            band(winches[s], "iron_block", 1.6f, 14, 0.18f, 0.1f, 0.06f);
            wheels[s] = bone();
            for (int i = 0; i < 4; i++) wheels[s].add(block("iron_block", 0, 0, 0, 1.3f, 0.14f, 0.14f).rotZ(PI * i / 4));
            wheels[s].add(block("redstone_block", 0, 0, -0.1f, 0.3f, 0.3f, 0.2f));
        }
        low = surge(0.35f, 0.6f);
        high = surge(1.2f, 2.3f);
        rail(fence(0));
    }

    private Bone surge(float y, float height) {
        Bone bone = bone();
        for (int i = 0; i < 14; i++) {
            float x = -9.75f + i * 1.5f;
            bone.add(block("gray_stained_glass", x, y, 0, 1.5f, height, 0.6f));
            bone.add(block(i % 2 == 0 ? "tuff" : "light_gray_stained_glass", x + 0.4f, y + height / 2, 0, 0.6f, 0.3f, 0.4f)
                    .rotZ(i));
        }
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, YARD, YARD);
    }

    private float pace() {
        return Brands.limit(stage.option("wave-speed") * stage.speed(), 0.25f, 0.6f);
    }

    /** Ticks from a gate being called to its surge breaking through. */
    private int notice() {
        return Math.max(crank + 75, ticks(150));
    }

    private int travel() {
        return (int) Math.ceil((GATE + 12) / pace());
    }

    private int starts(int k) {
        return stage.warn() + k * (notice() + travel() + 10);
    }

    private int launch(int k) {
        return starts(k) + notice();
    }

    @Override
    public int duration() {
        return launch(rounds - 1) + travel() + 20;
    }

    private float angle(int k) {
        return sides[k] * PI / 2;
    }

    /** How far down the gate of a round is: locked once its surge is through. */
    private float lift(int k) {
        return lift[k] >= 0 ? lift[k] : 0;
    }

    private float[] winch(int k) {
        return new float[]{sin(angle(k)) * WINCH, cos(angle(k)) * WINCH};
    }

    private Tasks.Charge[] charges;

    private Tasks.Charge charge(int k) {
        if (charges == null) charges = new Tasks.Charge[rounds];
        if (charges[k] == null) {
            float[] at = winch(k);
            charges[k] = new Tasks.Charge(at[0], at[1], 1.6f, crank);
        }
        return charges[k];
    }

    private List<Hit> surges(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int k = 0; k < rounds; k++) {
            int since = t - launch(k);
            if (since < 0 || since > travel()) continue;
            float down = t >= launch(k) && lift[k] >= 0 ? lift[k] : charge(k).fraction();
            if (down >= 1) continue;
            float a = angle(k);
            float along = GATE - since * pace();
            hits.add(new Hit.Rect(sin(a) * along, cos(a) * along, 11, 0.4f, a, 0, down >= 0.5f ? 0.7f : 2.6f));
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 24f);
        int now = -1;
        for (int k = 0; k < rounds; k++) if (t >= starts(k)) now = k;
        for (int k = 0; k < rounds; k++) {
            float a = angle(k);
            if (t == starts(k)) {
                f.sound("block.bell.use", sin(a) * GATE, 2, cos(a) * GATE, 4f, 0.5f);
                f.notice("Crank the ringing gate!", 0x55CCFF);
            }
            if (t >= starts(k) && t < launch(k)) {
                Tasks.Charge c = charge(k);
                boolean was = c.full();
                if (c.update(stage.actors) && !was && t % 5 == 0) {
                    f.sound("block.chain.place", c.x, 1, c.z, 2f, 0.6f + c.fraction());
                }
                if (!was && c.full()) {
                    f.sound("block.anvil.land", sin(a) * GATE, 1, cos(a) * GATE, 3f, 0.6f);
                    // Every second gate washes a brand off whoever cranked it
                    for (Actor actor : stage.actors) if (k % 2 == 1 && Brands.on(actor, c.x, c.z, 1.6f)) stage.release(actor);
                }
            }
            if (t == launch(k)) {
                lift[k] = charge(k).fraction();
                if (lift[k] < 1) f.sound("entity.generic.explode", sin(a) * GATE, 1, cos(a) * GATE, 3f, 0.6f);
                else Brands.hiss(f, sin(a) * GATE, 1, cos(a) * GATE);
            }
        }
        float[] down = {0, 0, 0, 0};
        if (now >= 0 && t < launch(now) + travel()) down[sides[now]] = t >= launch(now) ? lift(now) : charge(now).fraction();
        for (int s = 0; s < 4; s++) {
            float a = s * PI / 2;
            boolean called = now >= 0 && sides[now] == s && t < launch(now);
            f.bone(frames[s]).at(sin(a) * GATE, -5 * (1 - rise), cos(a) * GATE).rotY(a);
            // An open gate hangs high in its frame and is wound down into the floor's path
            float hang = 2.7f * (1 - down[s]);
            float shake = called ? sin(t * 1.9f) * 0.04f : 0;
            f.bone(doors[s]).at(sin(a) * GATE + shake, hang - 5 * (1 - rise), cos(a) * GATE).rotY(a);
            f.bone(winches[s]).at(sin(a) * WINCH, -1.2f * (1 - rise), cos(a) * WINCH).rotY(a);
            f.bone(wheels[s]).at(sin(a) * (WINCH + 0.55f), 1.2f - 2 * (1 - rise), cos(a) * (WINCH + 0.55f)).rotY(a)
                    .rotZ(down[s] * 9);
            if (called) {
                if (t % 4 == 0) {
                    float full = down[s];
                    halo(f, full >= 1 ? 0x55FF66 : full >= 0.5f ? 0xFFDD33 : 0xFF4422, sin(a) * WINCH, cos(a) * WINCH,
                            1.7f, 0.2f, 18);
                }
                if (t % 3 == 0) {
                    f.particle("FLAME", sin(a) * (GATE + 1), 1.5f, cos(a) * (GATE + 1), 5, 1.6f);
                    f.particle("LAVA", sin(a) * (GATE + 1.2f), 0.5f, cos(a) * (GATE + 1.2f), 2, 2f);
                }
                if (launch(now) - t <= 40 && (launch(now) - t) % 10 == 0) {
                    f.sound("block.note_block.bass", sin(a) * GATE, 2, cos(a) * GATE, 4f, 0.6f);
                }
            }
        }
        Frame.State small = f.bone(low).hide();
        Frame.State tall = f.bone(high).hide();
        for (Hit hit : surges(t)) {
            if (!(hit instanceof Hit.Rect rect)) continue;
            f.hit(rect);
            Frame.State wave = rect.yMax() < 1 ? small : tall;
            wave.visible = true;
            wave.at(rect.x(), 0, rect.z()).rotY(rect.yaw());
            if (t % 2 == 0) f.particle("FLAME", rect.x(), rect.yMax() * 0.6f, rect.z(), 8, 2.5f);
        }
        if (t % 4 == 0 && now >= 0) {
            for (Hit hit : surges(t + 16)) if (hit instanceof Hit.Rect rect) f.warn(rect, Brands.HOT);
        }
        if (t % 30 == 0) f.sound("block.lava.ambient", 0, 1, 0, 3f, 0.6f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int k = 0; k < rounds; k++) {
            if (t < starts(k) || t > launch(k) + travel()) continue;
            Coach go = t < launch(k) ? charge(k).coach("Crank this gate") : Coach.NONE;
            return DoomParts.weave(t, me, go, this::surges, leash(t));
        }
        return Coach.NONE;
    }
}
