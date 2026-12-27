package com.blockforge.chaoscraft.modes.freezingice.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A snowman as tall as a house bowls rollers of packed snow. The arm that holds one tells you where it
 * is going: raised, it comes at your head; dropped, along the floor. Sometimes it changes its mind.
 */
final class BluffingSnowman extends Reflex {
    private static final float Z = 8.5f;
    private static final int WINDUP = 24, SWITCH = 14;

    private boolean[] high, bluff;
    private float[][] from, aim;
    private int gap;
    private float speed, radius;
    private Bone body, head, ball;
    private final Bone[] arms = new Bone[2];
    private Bone[] rollers;

    @Override
    protected float yard() {
        return 5;
    }

    @Override
    protected void make() {
        int n = count("throws"), bluffs = Math.min(count("bluffs"), n - 1);
        high = new boolean[n];
        bluff = new boolean[n];
        for (int i = 1; i < n; i++) high[i] = i == 1 || stage.random.nextBoolean();
        List<Integer> places = new ArrayList<>();
        for (int i = 1; i < n; i++) places.add(i);
        Collections.shuffle(places, stage.random);
        for (int i = 0; i < bluffs; i++) bluff[places.get(i)] = true;
        from = new float[n][];
        aim = new float[n][];
        for (int i = 0; i < n; i++) from[i] = new float[]{(i % 2 == 0 ? -1 : 1) * 2.6f, Z - 1.6f};
        gap = paced(stage.option("gap"), 26);
        speed = fast(0.5f, 0.36f, 0.8f);
        radius = clamp(1.1f * stage.size(), 0.8f, 1.6f);

        body = bone();
        orb(body, "snow_block", 0, 1.3f, 0, 1.6f);
        orb(body, "snow_block", 0, 3.5f, 0, 1.15f);
        for (int i = 0; i < 3; i++) box(body, "black_concrete", 0, 2.9f + i * 0.5f, -1.18f, 0.24f, 0.24f, 0.1f);
        ring(body, "red_wool", 0.85f, 10, 0.3f, 0.34f, 4.45f);
        box(body, "red_wool", 0.6f, 3.9f, -0.95f, 0.36f, 1.1f, 0.14f).rotZ(0.25);
        head = bone();
        orb(head, "snow_block", 0, 0, 0, 0.85f);
        box(head, "black_concrete", -0.3f, 0.2f, -0.84f, 0.22f, 0.22f, 0.1f).glow(0x99EEFF);
        box(head, "black_concrete", 0.3f, 0.2f, -0.84f, 0.22f, 0.22f, 0.1f).glow(0x99EEFF);
        box(head, "orange_concrete", 0, -0.05f, -1.15f, 0.2f, 0.2f, 0.8f);
        box(head, "black_concrete", 0, 0.78f, 0, 1.5f, 0.14f, 1.5f);
        box(head, "black_concrete", 0, 1.35f, 0, 0.95f, 1.0f, 0.95f);
        box(head, "blue_wool", 0, 0.98f, 0, 0.99f, 0.2f, 0.99f);
        for (int a = 0; a < 2; a++) {
            arms[a] = bone();
            beam(arms[a], "dark_oak_log", 0, 0, 0, 0, 0, -2.4f, 0.24f);
            for (int k = -1; k <= 1; k++) beam(arms[a], "dark_oak_log", 0, 0, -2.3f, k * 0.35f, k * 0.2f, -2.9f, 0.1f);
        }
        ball = bone();
        orb(ball, "snow_block", 0, 0, 0, 0.45f);
        rollers = new Bone[n];
        for (int i = 0; i < n; i++) {
            Bone roller = rollers[i] = bone();
            float half = radius;
            box(roller, "snow_block", 0, 0, 0, half * 2, 0.6f, 0.6f);
            box(roller, "snow_block", 0, 0, 0, half * 2 - 0.1f, 0.58f, 0.58f).rotX(Math.PI / 4);
            box(roller, "packed_ice", -half * 0.5f, 0, 0, 0.2f, 0.7f, 0.7f);
            box(roller, "packed_ice", half * 0.5f, 0, 0, 0.2f, 0.7f, 0.7f);
        }
    }

    private int release(int i) {
        return stage.warn() + WINDUP + i * gap;
    }

    @Override
    public int duration() {
        return release(high.length - 1) + Math.round(24 / speed) + 8;
    }

    /** How far the roller of throw i has come. */
    private float run(int i, int t) {
        return (t - release(i)) * speed;
    }

    private float reach(int i) {
        return distance(from[i][0], from[i][1], aim[i][0], aim[i][1]) + 7;
    }

    private float[] at(int i, float run) {
        float dx = aim[i][0] - from[i][0], dz = aim[i][1] - from[i][1];
        float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
        return new float[]{from[i][0] + dx / length * run, from[i][1] + dz / length * run};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < high.length; i++) {
            if (aim[i] == null || t < release(i) || run(i, t) > reach(i)) continue;
            float[] p = at(i, run(i, t));
            float yaw = heading(aim[i][0] - from[i][0], aim[i][1] - from[i][1]);
            float low = Math.min(radius, speed * 2.4f);
            hits.add(new Hit.Rect(p[0], p[1], radius - 0.3f, high[i] ? 0.35f : Math.min(0.35f, low), yaw,
                    high[i] ? 1.55f : 0, high[i] ? 2.6f : 0.6f));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float up = smooth(t / 20f);
        f.bone(body).at(0, -5 * (1 - up), Z);
        float bob = 0;
        for (int i = 0; i < high.length; i++) {
            if (t == release(i) - WINDUP) f.sound("entity.snow_golem.ambient", 0, 4, Z, 3f, 0.6f);
            if (bluff[i] && t == release(i) - SWITCH) {
                f.sound("entity.snow_golem.hurt", 0, 4, Z, 3f, 1.4f);
                f.particle("SNOWFLAKE", from[i][0], 3, from[i][1], 15, 0.5f);
            }
            if (t == release(i)) {
                aim[i] = new float[]{stage.target.pos.x, stage.target.pos.z};
                replan();
                f.sound("entity.snow_golem.shoot", from[i][0], 2, from[i][1], 4f, 0.5f);
            }
            if (bluff[i] && t > release(i) - SWITCH && t < release(i)) bob = 0.1f * sin(t * 1.3);
        }
        f.bone(head).at(bob, 5.3f - 5 * (1 - up), Z);

        // The arm of the next throw shows its height; the other rests
        int next = -1;
        for (int i = 0; i < high.length; i++) {
            if (t >= release(i) - WINDUP && t < release(i) + 6) next = i;
        }
        boolean raised = next >= 0 && high[next];
        if (next >= 0 && bluff[next] && t < release(next) - SWITCH) raised = !raised;
        float grow = next < 0 ? 0 : smooth((t - release(next) + WINDUP) / 8f);
        for (int a = 0; a < 2; a++) {
            boolean busy = next >= 0 && next % 2 == a;
            float x = (a == 0 ? -1 : 1) * 1.1f, y = 3.9f - 5 * (1 - up);
            float tilt = busy ? lerp(-0.2f, raised ? 0.65f : -0.95f, grow) : -0.2f;
            f.bone(arms[a]).at(x, y, Z - 0.3f).rotX(tilt).rotY((a == 0 ? 1 : -1) * 0.45f);
        }
        Frame.State held = f.bone(ball);
        if (next >= 0 && t < release(next)) {
            float y = raised ? 5.4f : 1.5f;
            held.at(from[next][0], lerp(3.5f, y, grow), from[next][1]);
            f.dust(raised ? 0x66CCFF : 0xFFFFFF, from[next][0], lerp(3.5f, y, grow), from[next][1], 4, 0.3f, 1.4f);
        } else {
            held.hide();
        }

        for (int i = 0; i < high.length; i++) {
            Frame.State roller = f.bone(rollers[i]);
            if (aim[i] == null || run(i, t) > reach(i)) {
                roller.hide();
                continue;
            }
            float run = run(i, t);
            float[] p = at(i, run);
            float yaw = heading(aim[i][0] - from[i][0], aim[i][1] - from[i][1]);
            roller.at(p[0], high[i] ? 2.0f : 0.4f, p[1]).rotY(yaw).rotX(run / 0.4f);
            if (t % 2 == 0) f.particle("ITEM_SNOWBALL", p[0], high[i] ? 1.9f : 0.2f, p[1], 5, radius * 0.6f);
        }
    }
}
