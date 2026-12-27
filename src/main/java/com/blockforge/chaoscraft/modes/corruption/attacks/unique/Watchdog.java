package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The watchdog timer has grown legs. It pounces on whoever is most infected, then sits panting: punch the
 * red reset button on its back while it rests. Miss enough resets and the whole world is rebooted on you.
 */
public class Watchdog extends SysJob {
    private static final int DASH = 8;

    private int resets, done, cool;
    private float x, z = 8, yaw = (float) Math.PI, fromX, fromZ, toX, toZ;
    private int aimAt, dashAt = -1, restsUntil;
    private boolean pressed;
    private Bone body, head, tail, button, bar;
    private Bone[] legs;

    @Override
    protected void make() {
        resets = Math.round(stage.option("resets"));
        cool = Math.max(20, ticks(stage.option("rest-ticks")));
        aimAt = stage.warn();
        body = bone();
        body.add(Sys.box("iron_block", 0, 1.35f, -0.1f, 1.3f, 1.1f, 2.1f));
        body.add(Sys.box("light_gray_concrete", 0, 1.45f, 0.7f, 1.5f, 1.3f, 0.8f));
        body.add(Sys.box("red_wool", 0, 1.55f, 1.12f, 1.2f, 1.1f, 0.18f));
        body.add(Sys.box("gray_concrete", 0, 0.82f, -0.1f, 1.1f, 0.16f, 1.8f));
        head = bone();
        head.add(Sys.box("iron_block", 0, 2.15f, 1.55f, 1f, 0.9f, 0.9f));
        head.add(Sys.box("light_gray_concrete", 0, 1.92f, 2.2f, 0.55f, 0.45f, 0.55f));
        head.add(Sys.box("black_concrete", 0, 2.08f, 2.49f, 0.24f, 0.18f, 0.1f));
        for (int s = -1; s <= 1; s += 2) {
            head.add(Sys.box("gray_concrete", s * 0.38f, 2.82f, 1.35f, 0.24f, 0.5f, 0.2f).rotZ(-s * 0.15));
            head.add(Sys.box("redstone_block", s * 0.24f, 2.34f, 2.02f, 0.2f, 0.16f, 0.08f));
        }
        tail = bone();
        tail.add(Sys.beam("iron_block", 0, 1.7f, -1.1f, 0, 2.5f, -1.9f, 0.24f));
        legs = new Bone[4];
        for (int i = 0; i < 4; i++) {
            legs[i] = bone();
            float lx = (i % 2 == 0 ? -1 : 1) * 0.48f, lz = i < 2 ? 0.6f : -0.8f;
            legs[i].add(Sys.box("gray_concrete", lx, 0.45f, lz, 0.34f, 0.9f, 0.4f));
            legs[i].add(Sys.box("black_concrete", lx, 0.08f, lz + 0.1f, 0.4f, 0.16f, 0.55f));
        }
        button = bone();
        button.add(Sys.box("yellow_concrete", 0, 2.02f, -0.3f, 0.8f, 0.14f, 0.8f));
        button.add(Sys.box("red_concrete", 0, 2.22f, -0.3f, 0.55f, 0.3f, 0.55f));
        bar = bone();
        bar.add(Sys.box("red_concrete", 0.5f, 0, 0, 1, 0.22f, 0.12f));
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return 60 + resets * 125;
    }

    @Override
    protected String task() {
        return "When the watchdog sits to pant, punch its reset button.";
    }

    private boolean resting(int t) {
        return dashAt >= 0 && t >= dashAt + DASH && t < restsUntil;
    }

    private float[] button() {
        return new float[]{x - sin(yaw) * 0.3f, z - cos(yaw) * 0.3f};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t == aimAt) {
            Actor hunted = Sys.heaviest(stage);
            float dx = hunted.pos.x - x, dz = hunted.pos.z - z;
            float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            fromX = x;
            fromZ = z;
            toX = hunted.pos.x + dx / length * 2.5f;
            toZ = hunted.pos.z + dz / length * 2.5f;
            float far = (float) Math.hypot(toX, toZ);
            if (far > 9) {
                toX *= 9 / far;
                toZ *= 9 / far;
            }
            yaw = (float) Math.atan2(dx, dz);
            dashAt = t + notice();
            restsUntil = dashAt + DASH + cool;
            pressed = false;
            plan(dashAt, DASH, new Hit.Lane(fromX, fromZ, toX, toZ, 1.8f * stage.size(), 0, Sys.ROOF));
            f.sound("entity.wolf.growl", x, 2, z, 3f, 0.6f);
        }
        if (dashAt >= 0 && t >= dashAt && t <= dashAt + DASH) {
            float p = (t - dashAt) / (float) DASH;
            x = lerp(fromX, toX, p);
            z = lerp(fromZ, toZ, p);
        }
        if (dashAt >= 0 && t == dashAt) {
            f.sound("entity.wolf.hurt", x, 2, z, 3f, 0.5f);
            f.sound("entity.ravager.attack", x, 1, z, 2f, 1.2f);
        }
        if (resting(t)) {
            float[] b = button();
            if (!pressed) f.target("reset", b[0], 2.1f, b[1], 0.8f);
            if (t % 12 == 0) f.sound("entity.wolf.shake", x, 2, z, 2f, 0.8f);
        }
        if (dashAt >= 0 && (t >= restsUntil || pressed && t >= dashAt + DASH)) {
            aimAt = t + 1;
            dashAt = -1;
        }
    }

    @Override
    protected boolean done() {
        return done >= resets;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 14f);
        boolean sits = resting(t) || succeeded();
        boolean runs = dashAt >= 0 && t >= dashAt && t < dashAt + DASH;
        float drop = sits ? -0.3f : 0;
        float wound = dashAt >= 0 && t < dashAt ? smooth((t - dashAt + 20) / 20f) : 0;
        Sys.pose(f, body).at(x, drop - 0.2f * wound, z).rotY(yaw).scale(grow);
        Sys.pose(f, head).at(x, drop - 0.45f * wound + (sits ? 0.06f * sin(t * 0.8) : 0), z).rotY(yaw).scale(grow);
        Sys.pose(f, tail).at(x, drop, z).rotY(yaw + (succeeded() ? 0.3f * sin(t * 0.8) : 0)).scale(grow);
        for (int i = 0; i < 4; i++) {
            float lift = runs ? Math.max(0, sin(t * 1.6 + i * 1.6)) * 0.3f : 0;
            Sys.pose(f, legs[i]).at(x, lift, z).rotY(yaw).scale(grow, grow * (sits ? 0.7f : 1), grow);
        }
        Sys.pose(f, button).at(x, drop, z).rotY(yaw).scale(grow, grow * (pressed && sits ? 0.4f : 1), grow);
        float left = 1 - urgency();
        if (succeeded()) f.bone(bar).hide();
        else Sys.pose(f, bar).at(x - 1.2f, 3.8f, z).scale(Math.max(0.05f, left * 2.4f), 1, 1);
        for (int i = 0; i < done; i++) f.dust(Sys.CLEAN, x - 0.6f + i * 0.4f, 3.4f, z, 2, 0.02f, 1.6f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (pressed) return;
        pressed = true;
        done++;
        stage.release(by);
    }

    @Override
    protected Coach job(int t, Actor me) {
        float[] b = button();
        if (resting(t) && !pressed) {
            float dx = me.pos.x - b[0], dz = me.pos.z - b[1];
            float length = Math.max(0.1f, (float) Math.hypot(dx, dz));
            Coach go = Coach.run(b[0] + dx / length * 1.6f, b[1] + dz / length * 1.6f, "Reset it!").lookingAt(b[0], b[1]);
            return length <= 3.3f ? go.striking("reset") : go;
        }
        return Coach.NONE;
    }
}
