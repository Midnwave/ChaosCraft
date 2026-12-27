package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A wrecking ball swings round its crane straight at you. Punch it as it arrives: it flies back the other
 * way, faster, on a longer or shorter chain, until the chain gives. A prisoner in irons hits harder.
 */
public class WreckingSwing extends CellTask {
    private static final float[] REACHES = {4.4f, 5.5f, 6.6f};

    private Bone crane, ball;
    private Bone[] chain;
    private float cx, cz, theta, omega, radius, wanted;
    private int returns, done, dir, punchedAt = -100;

    @Override
    protected void make() {
        returns = Math.round(stage.option("returns"));
        double a = stage.random.nextDouble() * 0.9 - 0.45;
        cx = sin(a) * 5.5f;
        cz = cos(a) * 5.5f;
        radius = wanted = 5.5f;
        // Starts across the crane from you, half a lap away
        theta = (float) a;
        dir = stage.random.nextBoolean() ? 1 : -1;
        omega = stage.option("swing-speed") * stage.speed();

        crane = bone();
        Irons.post(crane, 0, 0, 6.5f, 0.7f);
        Irons.disc(crane, "polished_blackstone_bricks", 1.2f, 0.3f, 0.15f);
        for (int i = 0; i < 4; i++) {
            double b = Math.PI / 2 * i;
            Irons.beam(crane, "dark_oak_planks", sin(b) * 1.1f, 0.3f, cos(b) * 1.1f, 0, 3.2f, 0, 0.22f);
        }
        Irons.ring(crane, "iron_block", 0.7f, 14, 0.2f, 0.25f, 6.4f);
        ball = bone();
        Irons.ball(ball, 0.75f * size());
        chain = Irons.rope(this::bone, 8, 0.22f);
    }

    @Override
    protected int window() {
        return real(100 + returns * (6.6f / Math.max(0.05f, omega) + 20));
    }

    @Override
    protected String task() {
        return "Punch the wrecking ball back!";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private float[] ballAt(float angle) {
        return new float[]{cx + sin(angle) * radius, cz + cos(angle) * radius};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        theta += dir * omega;
        radius += Math.max(-0.06f, Math.min(0.06f, wanted - radius));
        float[] at = ballAt(theta);
        if (t - punchedAt >= 14) f.target("ball", at[0], 1.1f, at[1], 1.3f);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.equals("ball") || now - punchedAt < 14) return;
        punchedAt = now;
        done += stage.stacks(by) >= 2 ? 2 : 1;
        dir = -dir;
        omega *= 1.05f;
        float next = wanted;
        while (next == wanted) next = REACHES[stage.random.nextInt(REACHES.length)];
        wanted = next;
    }

    @Override
    protected boolean done() {
        return done >= returns;
    }

    @Override
    protected void sweeps(int t, List<Hit> out) {
        float[] at = ballAt(theta + dir * omega * (t - now));
        out.add(new Hit.Circle(at[0], at[1], 0.75f * size(), 0, 2.4f));
    }

    /** The ball is there to be met, not run from. */
    @Override
    protected void shun(int t, List<Hit> out) {}

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        f.bone(crane).at(cx, -7 * (1 - rise), cz);
        float[] at = ballAt(theta);
        float y = t < stage.warn() ? lerp(6, 1.1f, smooth((t - stage.warn() + 20) / 20f)) : 1.1f;
        // Once it gives, the ball sails off over the wall
        int gone = succeeded() ? t - succeededAt() : 0;
        float bx = at[0] + cos(theta) * dir * gone * 0.5f, bz = at[1] - sin(theta) * dir * gone * 0.5f;
        float by = y + gone * 0.3f;
        f.bone(ball).at(bx, by, bz).rotY(t * 0.3).rotX(t * 0.2);
        if (gone > 0) Irons.hide(f, chain);
        else Irons.stretch(f, chain, cx, 6.4f * rise, cz, bx, by + 0.8f, bz);
        if (t >= stage.warn() && t % 2 == 0 && gone == 0) f.particle("SMOKE", bx, 0.4f, bz, 3, 0.4f);
        if (t == punchedAt + 1) {
            f.sound("block.anvil.hit", bx, 1, bz, 3f, 0.6f + done * 0.12f);
            f.sound("block.chain.hit", bx, 1, bz, 3f, 0.6f);
            f.particle("ELECTRIC_SPARK", bx, 1.2f, bz, 30, 0.6f);
        }
        if (t >= stage.warn() && t % 14 == 0) f.sound("block.chain.step", bx, 1, bz, 2f, 0.6f);
        if (t % 6 == 0 && !succeeded()) {
            for (int i = 0; i < 28; i++) {
                double b = Math.PI * 2 * i / 28;
                f.dust(0xFF7030, cx + sin(b) * wanted, 0.15f, cz + cos(b) * wanted, 1, 0, 0.9f);
            }
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        float dx = me.pos.x - cx, dz = me.pos.z - cz;
        float far = Math.max(0.01f, (float) Math.hypot(dx, dz));
        Coach go = Coach.run(cx + dx / far * wanted, cz + dz / far * wanted, "Stand in its path");
        // Swing to meet where it will be, not where it was
        float[] at = ballAt(theta + dir * omega);
        go = go.lookingAt(at[0], at[1]);
        return me.distanceXZ(at[0], at[1]) <= 4.4f ? go.striking("ball") : go;
    }
}
