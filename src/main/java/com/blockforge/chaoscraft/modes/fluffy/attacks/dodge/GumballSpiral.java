package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A broken gumball machine sprays rock-hard gumballs in turning spirals. Walk round with the gap
 * between two arms, and turn with it when the machine changes its mind.
 */
public class GumballSpiral extends DodgeScript {
    private static final float MX = 0, MZ = 6;
    private static final float MUZZLE = 1.8f;
    private static final float REACH = 11;
    // Small enough that the gumballs of one arm leave no slot to stand in, even at the fence
    private static final float STEP = 0.15f;

    private Bone machine, globe, fence, inner;
    private Bone[] balls;
    private int arms, active, every, count, turnA, turnB;
    private float speed, base;

    @Override
    protected void build() {
        arms = Math.round(stage.option("arms"));
        active = Math.round(stage.option("active-ticks"));
        every = Math.max(5, Math.round(7 / stage.speed()));
        speed = Math.min(0.24f, 0.17f * stage.speed());
        base = (float) (stage.random.nextDouble() * Math.PI * 2);
        count = active / every;
        // Unequal swings, so even a short spray with three arms sweeps the whole floor
        turnA = count * 9 / 20;
        turnB = count * 13 / 20;
        machine = bone();
        FluffyShapes.add(machine, "red_concrete", 0, 1.0f, 0, 2.4f, 2.0f, 2.4f);
        FluffyShapes.add(machine, "gold_block", 0, 2.15f, 0, 2.8f, 0.3f, 2.8f);
        FluffyShapes.add(machine, "gold_block", 0, 0.15f, 0, 2.9f, 0.3f, 2.9f);
        for (int side = -1; side <= 1; side += 2) {
            FluffyShapes.add(machine, "black_concrete", side * 1.23f, 0.8f, 0, 0.1f, 0.8f, 1.0f);
            FluffyShapes.add(machine, "black_concrete", 0, 0.8f, side * 1.23f, 1.0f, 0.8f, 0.1f);
            FluffyShapes.add(machine, "iron_block", side * 1.3f, 0.35f, 0, 0.3f, 0.2f, 0.9f);
            FluffyShapes.add(machine, "iron_block", 0, 0.35f, side * 1.3f, 0.9f, 0.2f, 0.3f);
        }
        FluffyShapes.add(machine, "red_concrete", 0, 5.55f, 0, 1.6f, 0.5f, 1.6f);
        FluffyShapes.add(machine, "gold_block", 0, 5.95f, 0, 0.5f, 0.35f, 0.5f);
        globe = bone();
        FluffyShapes.ball(globe, "white_stained_glass", 0, 0, 0, 1.75f);
        String[] candy = {"red_concrete", "yellow_concrete", "lime_concrete", "light_blue_concrete", "magenta_concrete",
                "orange_concrete"};
        for (int i = 0; i < 26; i++) {
            double a = i * 2.39996, r = 0.35 + (i % 4) * 0.27;
            globe.add(FluffyShapes.box(candy[i % 6], (float) (Math.sin(a) * r), -1.0f + (i / 26f) * 1.3f,
                    (float) (Math.cos(a) * r), 0.45f, 0.45f, 0.45f).rotY(i).rotZ(i * 0.6));
        }
        int alive = (int) Math.ceil((REACH - MUZZLE) / speed / every) + 1;
        balls = new Bone[Math.min(64, alive * arms)];
        float r = 0.42f * stage.size();
        for (int i = 0; i < balls.length; i++) {
            balls[i] = bone();
            balls[i].add(FluffyShapes.box(candy[i % 6], 0, 0, 0, r * 2, r * 1.5f, r * 1.5f));
            balls[i].add(FluffyShapes.box(candy[i % 6], 0, 0, 0, r * 1.5f, r * 2, r * 1.5f));
            balls[i].add(FluffyShapes.box(candy[i % 6], 0, 0, 0, r * 1.5f, r * 1.5f, r * 2));
            balls[i].add(FluffyShapes.box("white_concrete", r * 0.5f, r * 0.7f, r * 0.5f, r * 0.35f, r * 0.35f, r * 0.35f));
        }
        fence = bone();
        FluffyShapes.candyFence(fence, 9.5f);
        inner = bone();
        FluffyShapes.candyFence(inner, 2.2f);
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(MX, MZ, 2.3f, 9.5f);
    }

    @Override
    public int duration() {
        return stage.warn() + count * every + Math.round((REACH - MUZZLE) / speed) + 10;
    }

    /** The way the first arm points for the n-th puff; it swings back and forth twice. */
    private float angle(float n) {
        float a = base;
        a += Math.min(n, turnA) * STEP;
        a -= Math.max(0, Math.min(n, turnB) - turnA) * STEP;
        a += Math.max(0, n - turnB) * STEP;
        return a;
    }

    private interface Ball {
        void see(int n, int arm, float x, float z);
    }

    private void each(int t, Ball see) {
        int since = t - stage.warn();
        if (since < 0) return;
        int newest = Math.min(count - 1, since / every);
        for (int n = newest; n >= 0; n--) {
            float r = MUZZLE + (since - n * every) * speed;
            if (r > REACH) break;
            float a = angle(n);
            for (int arm = 0; arm < arms; arm++) {
                float b = a + arm * (float) (Math.PI * 2) / arms;
                see.see(n, arm, MX + sin(b) * r, MZ + cos(b) * r);
            }
        }
    }

    @Override
    protected void frame(int t, Frame f) {
        float rise = smooth(t / 16f);
        float drop = -6 * (1 - rise);
        f.bone(machine).at(MX, drop, MZ);
        int since = t - stage.warn();
        float facing = since >= 0 && since / every < count ? angle(since / (float) every) : base + t * 0.02f;
        float cough = since >= 0 && since % every < 2 ? 1.08f : 1;
        f.bone(globe).at(MX, 3.6f + drop, MZ).rotY(facing).scale(cough);

        int[] used = {0};
        each(t, (n, arm, x, z) -> {
            f.hit(new Hit.Circle(x, z, 0.42f * stage.size(), 0, 1.1f));
            if (used[0] < balls.length) {
                float bounce = Math.abs(sin((t - n * every) * 0.35)) * 0.18f;
                f.bone(balls[(n * arms + arm) % balls.length]).at(x, 0.42f * stage.size() + bounce, z)
                        .rotY(n).rotX(t * 0.3);
                used[0]++;
            }
        });
        boolean[] taken = new boolean[balls.length];
        each(t, (n, arm, x, z) -> taken[(n * arms + arm) % balls.length] = true);
        for (int i = 0; i < balls.length; i++) if (!taken[i]) f.bone(balls[i]).hide();

        if (since >= 0 && since / every < count && since % every == 0) {
            f.sound("block.note_block.cow_bell", MX, 3, MZ, 1.5f, 0.8f + (since / every % 6) * 0.1f);
        }
        if (t == 4) f.notice("Walk round between the spirals", 0xFF77CC);
        if (since == turnA * every - 16 || since == turnB * every - 16) {
            f.sound("block.bell.use", MX, 4, MZ, 3f, 1.6f);
            f.notice("It's turning the other way!", 0xFFDD33);
            f.particle("LARGE_SMOKE", MX, 5.5f, MZ, 20, 0.6f);
        }
        f.bone(fence).at(MX, -1.4f * (1 - rise), MZ);
        f.bone(inner).at(MX, -1.4f * (1 - rise), MZ);
    }

    @Override
    public Coach coach(int t, Actor me) {
        float dx = me.pos.x - MX, dz = me.pos.z - MZ;
        float mine = (float) Math.atan2(dx, dz);
        float radius = Math.max(3.8f, Math.min(5.6f, (float) Math.hypot(dx, dz)));
        float emitted = (t + 4 - stage.warn() - (radius - MUZZLE) / speed) / every;
        float gap = angle(Math.max(0, Math.min(count - 1, emitted))) + (float) Math.PI / arms;
        float spacing = (float) (Math.PI * 2) / arms;
        float diff = (float) Math.IEEEremainder(gap - mine, spacing);
        float next = mine + Math.max(-0.3f, Math.min(0.3f, diff));
        float x = MX + sin(next) * radius, z = MZ + cos(next) * radius;
        return Math.abs(diff) > 0.25f ? Coach.run(x, z, "Into the gap!") : Coach.go(x, z, "Walk with the gap");
    }
}
