package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * A winch across the yard lets out a great chain with a dead weight on the end that grinds after you.
 * Lead it about and punch the rusted link. The more irons you carry, the more keenly it follows.
 */
public class WeakestLink extends CellTask {
    private Bone winch, weight, rust;
    private Bone[] chain;
    private Tasks.WeakPoints link;
    private float wx, wz, x, z, lx, lz, spin;
    private int links, snapped, stunned, nextFall;

    @Override
    protected void make() {
        links = Math.round(stage.option("links"));
        double a = stage.random.nextDouble() * Math.PI * 2;
        wx = sin(a) * 9.5f;
        wz = cos(a) * 9.5f;
        double b = a + Math.PI * (0.55 + stage.random.nextDouble() * 0.9);
        x = sin(b) * 6.5f;
        z = cos(b) * 6.5f;
        nextFall = stage.warn() + pace(70);

        winch = bone();
        Irons.box(winch, "polished_blackstone_bricks", 0, 0.3f, 0, 2.6f, 0.6f, 1.8f);
        for (int side = -1; side <= 1; side += 2) {
            Irons.post(winch, side * 1.1f, 0, 2.4f, 0.35f);
            Irons.ring(winch, "iron_block", 0.6f, 10, 0.2f, 0.2f, 1.4f + side * 0.45f);
        }
        Irons.box(winch, "stripped_spruce_log[axis=x]", 0, 1.4f, 0, 2.0f, 0.9f, 0.9f);
        weight = bone();
        float s = size();
        Irons.box(weight, "netherite_block", 0, 1.0f * s, 0, 2.1f * s, 1.8f * s, 2.1f * s);
        Irons.box(weight, "iron_block", 0, 1.95f * s, 0, 2.3f * s, 0.2f * s, 2.3f * s);
        Irons.box(weight, "iron_block", 0, 0.12f * s, 0, 2.3f * s, 0.24f * s, 2.3f * s);
        Irons.box(weight, "iron_block", 0, 2.35f * s, 0, 0.8f * s, 0.6f * s, 0.25f * s);
        for (int i = 0; i < 4; i++) {
            double c = Math.PI / 4 + Math.PI / 2 * i;
            Irons.box(weight, "iron_block", sin(c) * 1.45f * s, 1.0f * s, cos(c) * 1.45f * s, 0.2f, 1.8f * s, 0.2f);
        }
        rust = bone();
        Irons.box(rust, "weathered_copper", 0, 0, 0, 0.66f, 0.3f, 0.95f).glow(0xFF7A1A);
        Irons.box(rust, "orange_concrete", 0, 0, 0, 0.3f, 0.44f, 0.6f);
        chain = Irons.rope(this::bone, 10, 0.3f);
        newLink();
    }

    private void newLink() {
        link = new Tasks.WeakPoints();
        link.add("link" + snapped, 0, 0.9f, 0, 0.8f, 2);
        place();
    }

    /** The rusted link sits some way back along the chain from the weight. */
    private void place() {
        float dx = wx - x, dz = wz - z;
        float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        float back = Math.min(3.6f, far * 0.8f);
        lx = x + dx / far * back;
        lz = z + dz / far * back;
        link.move("link" + snapped, lx, 0.9f, lz);
    }

    @Override
    protected int window() {
        return real(140 + links * 90);
    }

    @Override
    protected String task() {
        return "Snap the rusted links!";
    }

    @Override
    protected float yardRadius() {
        return 11;
    }

    private float pace() {
        return Math.min(0.13f, (stage.option("drag-speed") + 0.012f * Math.min(2, stage.stacks(stage.target))) * stage.speed());
    }

    /** Where the weight will be some ticks from now if it keeps coming. */
    private float[] weightAt(int ahead) {
        float dx = stage.target.pos.x - x, dz = stage.target.pos.z - z;
        float far = (float) Math.hypot(dx, dz);
        float go = Math.min(far, pace() * Math.max(0, ahead - stunned));
        return far < 0.01f ? new float[]{x, z} : new float[]{x + dx / far * go, z + dz / far * go};
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) {
            place();
            return;
        }
        if (stunned > 0) stunned--;
        else {
            float[] next = weightAt(1);
            spin += (float) Math.hypot(next[0] - x, next[1] - z);
            x = next[0];
            z = next[1];
        }
        place();
        link.declare(f);
        if (t >= nextFall) {
            strike(new Hit.Circle(stage.target.pos.x, stage.target.pos.z, 1.2f * size(), 0, 2.4f), t, lead(), 4);
            nextFall = t + pace(95);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!link.strike(id, now) || !link.allBroken()) return;
        snapped++;
        stunned = 30;
        if (snapped < links) newLink();
    }

    @Override
    protected boolean done() {
        return snapped >= links;
    }

    @Override
    protected void sweeps(int t, List<Hit> out) {
        if (stunned > 0 && t - now < stunned) return;
        float[] at = weightAt(t - now);
        out.add(new Hit.Circle(at[0], at[1], 1.4f * size(), 0, 2.4f));
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        f.bone(winch).at(wx, -4 * (1 - rise), wz).rotY(Math.atan2(-wx, -wz));
        float drop = t < stage.warn() ? 9 * (1 - smooth(t / (float) stage.warn())) : 0;
        float shake = stunned > 0 ? 0.08f * sin(t * 2.5) : 0;
        f.bone(weight).at(x + shake, drop, z).rotY(Math.sin(spin * 0.7) * 0.12);
        Irons.stretch(f, chain, wx, 1.4f * rise, wz, x, 1.3f + drop, z);
        if (succeeded()) f.bone(rust).hide();
        else f.bone(rust).at(lx, 0.9f, lz).rotY(Math.atan2(wx - x, wz - z)).scale(rise * (1 + 0.12f * sin(t * 0.4)));
        if (t % 5 == 0 && !succeeded()) f.dust(0xFF7A1A, lx, 1.3f, lz, 6, 0.3f, 1.2f);
        if (t == stage.warn()) {
            f.sound("block.anvil.land", x, 0, z, 3f, 0.5f);
            f.particle("EXPLOSION", x, 0.3f, z, 6, 1f);
        }
        if (t > stage.warn() && stunned == 0 && t % 9 == 0 && !succeeded()) {
            f.sound("block.stone.break", x, 0.2f, z, 2f, 0.5f);
            f.particle("CAMPFIRE_COSY_SMOKE", x, 0.2f, z, 3, 0.9f);
        }
        if (stunned == 29) {
            f.sound("block.chain.break", lx, 1, lz, 3f, 0.6f);
            f.particle("ELECTRIC_SPARK", lx, 1, lz, 40, 0.5f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        float dx = wx - x, dz = wz - z;
        float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        float side = (me.pos.x - lx) * dz - (me.pos.z - lz) * dx >= 0 ? 1 : -1;
        Coach go = Coach.run(lx + side * dz / far * 1.9f, lz - side * dx / far * 1.9f, "Snap the rusted link")
                .lookingAt(lx, lz);
        return me.distanceXZ(lx, lz) <= 3.6f ? go.striking("link" + snapped) : go;
    }
}
