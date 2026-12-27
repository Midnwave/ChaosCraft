package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A spring-armed sparring partner. Slip sideways from its straight punches, duck its big swinging
 * hook, and do not be fooled by the ones it pulls.
 */
class SparringBot extends Drill {
    private static final float RZ = 8, REACH = 14.5f;
    private static final int JAB = 0, HOOK = 1, FEINT = 2, THROW = 4, SWEEP = 8, REST = 14;

    private Bone base, body, head, leftArm, rightArm, leftGlove, rightGlove;
    private int[] kinds;
    private float[] ways;
    private int wind, cycle;
    private float wide;

    @Override
    protected void build() {
        int punches = Math.round(stage.option("punches"));
        wind = beat(stage.option("wind-ticks"), 18);
        float feints = stage.option("feint-chance");
        cycle = wind + SWEEP + REST;
        wide = 1.3f * Math.max(0.85f, Math.min(1.2f, stage.size()));
        kinds = new int[punches];
        ways = new float[punches];
        for (int i = 0; i < punches; i++) {
            ways[i] = Float.NaN;
            if (i > 0 && kinds[i - 1] != FEINT && stage.random.nextFloat() < feints) kinds[i] = FEINT;
            else kinds[i] = i == 0 ? JAB : stage.random.nextInt(2);
        }
        base = bone();
        base.add(Kit.box("gray_concrete", 0, 0.2f, 0, 2.2f, 0.4f, 2.2f));
        base.add(Kit.box("gray_concrete", 0, 0.2f, 0, 2.2f, 0.39f, 2.2f).rotY(Math.PI / 4));
        for (int i = 0; i < 5; i++) {
            base.add(Kit.box("iron_block", 0, 0.5f + i * 0.2f, 0, 0.6f, 0.08f, 0.6f).rotY(i * 0.6));
        }
        body = bone();
        body.add(Kit.box("red_wool", 0, 2.2f, 0, 1.3f, 1.6f, 0.9f));
        body.add(Kit.box("white_wool", 0, 2.2f, 0, 1.34f, 0.24f, 0.94f));
        body.add(Kit.box("black_concrete", 0, 1.4f, 0, 1.36f, 0.2f, 0.96f));
        head = bone();
        head.add(Kit.box("stripped_birch_wood", 0, 3.45f, 0, 0.85f, 0.85f, 0.8f));
        head.add(Kit.box("blue_wool", 0, 3.95f, 0, 0.95f, 0.22f, 0.9f));
        for (int side = -1; side <= 1; side += 2) {
            head.add(Kit.box("blue_wool", side * 0.48f, 3.45f, 0, 0.14f, 0.8f, 0.6f));
            head.add(Kit.box("black_concrete", side * 0.2f, 3.55f, 0.41f, 0.16f, 0.1f, 0.04f));
        }
        head.add(Kit.box("white_concrete", 0, 3.22f, 0.41f, 0.4f, 0.1f, 0.04f));
        leftArm = arm();
        rightArm = arm();
        leftGlove = glove();
        rightGlove = glove();
        yard(Fence.circle(0, 0, 5.5f));
    }

    /** A spring one block long along +z, stretched to reach its glove. */
    private Bone arm() {
        Bone bone = bone();
        for (int i = 0; i < 8; i++) {
            bone.add(Kit.box("light_gray_concrete", 0, 0, (i + 0.5f) / 8f, i % 2 == 0 ? 0.34f : 0.22f,
                    i % 2 == 0 ? 0.22f : 0.34f, 0.07f));
        }
        bone.add(Kit.box("iron_block", 0, 0, 0.5f, 0.1f, 0.1f, 1));
        return bone;
    }

    private Bone glove() {
        Bone bone = bone();
        bone.add(Kit.box("red_concrete", 0, 0, 0, 0.95f, 0.85f, 0.9f));
        bone.add(Kit.box("red_concrete", 0, 0, 0.5f, 0.8f, 0.68f, 0.2f));
        bone.add(Kit.box("red_concrete", -0.55f, -0.1f, 0.05f, 0.24f, 0.38f, 0.55f));
        bone.add(Kit.box("white_wool", 0, 0, -0.55f, 0.62f, 0.56f, 0.25f));
        return bone;
    }

    private int begins(int i) {
        return stage.warn() - 8 + i * cycle;
    }

    private int lands(int i) {
        return begins(i) + wind;
    }

    @Override
    public int duration() {
        return begins(kinds.length) + 24;
    }

    private Hit jab(int i) {
        double a = ways[i];
        return new Hit.Lane(sin(a), RZ + cos(a), sin(a) * REACH, RZ + cos(a) * REACH, wide, 0, 2.6f);
    }

    /** The slice the hook is passing through, part way round its swing. */
    private Hit hook(int i, int u) {
        float a = ways[i] + lerp(-0.9f, 0.9f, u / (float) (SWEEP - 1));
        return new Hit.Sector(0, RZ, 1.5f, REACH, a - 0.16f, a + 0.16f, 1.55f, 2.45f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < kinds.length; i++) {
            if (Float.isNaN(ways[i])) continue;
            int u = t - lands(i);
            if (kinds[i] == JAB && u >= 0 && u < THROW) hits.add(jab(i));
            if (kinds[i] == HOOK && u >= 0 && u < SWEEP) hits.add(hook(i, u));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        countIn(t, f);
        float y = -sunk(t);
        int i = Math.max(0, Math.min(kinds.length - 1, (t - begins(0)) / cycle));
        Vector3f target = stage.target.pos;
        if (t == begins(i)) {
            Vector3f aim = heading(wind);
            ways[i] = (float) Math.atan2(aim.x, aim.z - RZ);
            replan();
            f.sound("block.piston.contract", 0, 3, RZ, 4f, kinds[i] == HOOK ? 1.5f : 0.7f);
        }
        float yaw = Float.isNaN(ways[i]) || t >= lands(i) + SWEEP + 4
                ? (float) Math.atan2(target.x, target.z - RZ) : ways[i];
        float bounce = sin(t * 0.25) * 0.08f;
        f.bone(base).at(0, y, RZ);
        int u = t - lands(i);
        float twist = kinds[i] == HOOK && u >= 0 && u < SWEEP ? lerp(-0.9f, 0.9f, u / (float) (SWEEP - 1)) : 0;
        f.bone(body).at(0, y + bounce, RZ).rotY(yaw + twist * 0.5);
        f.bone(head).at(0, y + bounce, RZ).rotY(yaw + twist * 0.3);
        float wound = !Float.isNaN(ways[i]) && u < 0 ? smooth((t - begins(i)) / 10f) : 0;
        for (int side = -1; side <= 1; side += 2) {
            // The gloves rest in front of the chin; one of them does the work
            double turn = yaw + side * 0.75;
            float sx = sin(yaw + side * Math.PI / 2) * 0.8f, sz = RZ + cos(yaw + side * Math.PI / 2) * 0.8f;
            Vector3f hand = new Vector3f(sin(turn) * 1.5f, 2.6f + bounce, RZ + cos(turn) * 1.5f);
            boolean working = side == (kinds[i] == HOOK ? -1 : 1) && !Float.isNaN(ways[i]);
            if (working && kinds[i] == HOOK) {
                if (u < 0) hand.lerp(new Vector3f(sin(yaw - 1.5) * 2.4f, 2.1f, RZ + cos(yaw - 1.5) * 2.4f), wound);
                else if (u < SWEEP + 3) {
                    double a = yaw + lerp(-0.9f, 0.9f, clamp01(u / (float) (SWEEP - 1)));
                    float out = Math.max(2, (float) Math.hypot(target.x, target.z - RZ));
                    hand.set(sin(a) * out, 2.0f, RZ + cos(a) * out);
                }
            } else if (working) {
                if (u < 0) hand.lerp(new Vector3f(sx * 1.5f - sin(yaw), 2.6f, sz - cos(yaw)), wound);
                else if (u < THROW + 6) {
                    float out = kinds[i] == FEINT ? 2.6f : REACH;
                    float k = u < THROW ? (u + 1f) / THROW : 1 - (u - THROW) / 6f;
                    hand.lerp(new Vector3f(sin(yaw) * out, 1.4f, RZ + cos(yaw) * out), k);
                }
            }
            hand.y += y;
            Bone glove = side < 0 ? leftGlove : rightGlove;
            Bone spring = side < 0 ? leftArm : rightArm;
            Vector3f shoulder = new Vector3f(sx, 2.7f + bounce + y, sz);
            Vector3f reach = new Vector3f(hand).sub(shoulder);
            float length = Math.max(0.05f, reach.length());
            f.bone(glove).at(hand.x, hand.y, hand.z).rotY(Math.atan2(reach.x, reach.z));
            f.bone(spring).at(shoulder.x, shoulder.y, shoulder.z).rotY(Math.atan2(reach.x, reach.z))
                    .rotX(-Math.asin(reach.y / length)).scale(1, 1, length);
        }
        if (!Float.isNaN(ways[i]) && u < 0) {
            if (kinds[i] == JAB) mark(f, t, jab(i));
            if (kinds[i] == HOOK && t % 3 == 0) {
                for (int k = -4; k <= 4; k++) {
                    double a = ways[i] + k * 0.22;
                    float out = Math.max(2, (float) Math.hypot(target.x, target.z - RZ));
                    f.dust(0x40E0FF, sin(a) * out, 2.0f, RZ + cos(a) * out, 1, 0.05f, 1.6f);
                }
            }
            if (t == lands(i) - 6 && kinds[i] != FEINT) f.sound("block.note_block.cow_bell", 0, 3, RZ, 4f, 1.6f);
        }
        if (u == 0 && kinds[i] != FEINT) f.sound("entity.player.attack.knockback", 0, 2, RZ, 4f, 0.8f);
        if (u == 0 && kinds[i] == FEINT) {
            f.sound("entity.villager.yes", 0, 3, RZ, 3f, 0.7f);
            f.particle("NOTE", 0, 4.4f, RZ, 3, 0.4f);
        }
        if (t == stage.warn() - 30) f.notice("Slip the straight punch, duck the hook", 0xFFD040);
        cheer(t, f);
    }
}
