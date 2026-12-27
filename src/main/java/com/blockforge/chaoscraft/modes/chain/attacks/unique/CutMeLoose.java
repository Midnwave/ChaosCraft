package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A ball is chained to your ankle and drags wherever you go. Guillotines round the yard light up one at
 * a time. Be past the lit one when it falls, with your chain trailing under the blade and you not.
 */
public class CutMeLoose extends CellTask {
    private static final float FRAMES = 5.5f, HALF = 1.7f, LENGTH = 3.8f;

    private final float[][] spot = new float[4][];
    private final Bone[] gallows = new Bone[4], blade = new Bone[4];
    private final int[] fallsAt = {-1000, -1000, -1000, -1000};
    private Bone ball, cuff;
    private Bone[] chain;
    private float x, z;
    private int cuts, cut, lit = -1, nextBlade, cutAt = -100;
    private boolean leashed;

    @Override
    protected void make() {
        cuts = Math.round(stage.option("cuts"));
        double turned = stage.random.nextDouble() * Math.PI / 2;
        for (int i = 0; i < 4; i++) {
            double a = turned + Math.PI / 2 * i;
            spot[i] = new float[]{sin(a) * FRAMES, cos(a) * FRAMES, (float) a};
            gallows[i] = bone();
            for (int side = -1; side <= 1; side += 2) Irons.post(gallows[i], side * (HALF + 0.2f), 0, 4.6f, 0.3f);
            Irons.box(gallows[i], "dark_oak_planks", 0, 4.75f, 0, HALF * 2 + 0.8f, 0.3f, 0.5f);
            Irons.box(gallows[i], "polished_blackstone", 0, 0.03f, 0, HALF * 2, 0.05f, 0.5f);
            blade[i] = bone();
            Irons.box(blade[i], "iron_block", 0, 0.45f, 0, HALF * 2, 0.7f, 0.14f);
            Irons.box(blade[i], "netherite_block", 0, 0.92f, 0, HALF * 2, 0.24f, 0.3f);
            for (int k = -3; k <= 3; k++) {
                Irons.box(blade[i], "iron_block", k * 0.48f, 0.12f, 0, 0.34f, 0.34f, 0.1f).rotZ(Math.PI / 4);
            }
        }
        ball = bone();
        Irons.ball(ball, 0.45f);
        cuff = bone();
        Irons.ring(cuff, "iron_block", 0.36f, 10, 0.12f, 0.14f, 0);
        chain = Irons.rope(this::bone, 8, 0.18f);
        nextBlade = stage.warn();
        x = 0;
        z = -LENGTH;
    }

    /** Ticks a blade stays lit before it falls: long enough to get round any of them. */
    private int lit() {
        return Math.max(66, pace(stage.option("blade-ticks")));
    }

    @Override
    protected int window() {
        return real(120 + cuts * (lit() + 12) * 2);
    }

    @Override
    protected String task() {
        return "Get the blades to cut your chain!";
    }

    @Override
    protected float yardRadius() {
        return 10.5f;
    }

    private float[] end(int i, int side) {
        float yaw = spot[i][2];
        return new float[]{spot[i][0] + cos(yaw) * HALF * side, spot[i][1] - sin(yaw) * HALF * side};
    }

    private static float cross(float ax, float az, float bx, float bz, float px, float pz) {
        return (bx - ax) * (pz - az) - (bz - az) * (px - ax);
    }

    private boolean chainUnder(int i, Actor actor) {
        float[] a = end(i, -1), b = end(i, 1);
        float px = actor.pos.x, pz = actor.pos.z;
        return cross(a[0], a[1], b[0], b[1], px, pz) * cross(a[0], a[1], b[0], b[1], x, z) < 0
                && cross(px, pz, x, z, a[0], a[1]) * cross(px, pz, x, z, b[0], b[1]) < 0
                && fromLine(px, pz, a[0], a[1], b[0], b[1]) > 0.65f;
    }

    @Override
    protected void work(int t, Frame f) {
        Actor me = stage.target;
        float dx = me.pos.x - x, dz = me.pos.z - z;
        float far = (float) Math.hypot(dx, dz);
        // Clipped on where you stand, then dragged behind you
        if (!leashed) {
            x = me.pos.x;
            z = me.pos.z - LENGTH;
            leashed = t >= stage.warn();
        } else if (far > LENGTH) {
            x = me.pos.x - dx / far * LENGTH;
            z = me.pos.z - dz / far * LENGTH;
        }
        if (lit >= 0 && t == fallsAt[lit]) {
            if (chainUnder(lit, me)) {
                cut++;
                cutAt = t;
                stage.release(me);
                f.sound("block.chain.break", me.pos.x, 0.3f, me.pos.z, 3f, 0.8f);
                f.particle("ELECTRIC_SPARK", spot[lit][0], 0.3f, spot[lit][1], 40, 0.8f);
            }
        }
        if (t >= nextBlade && t >= stage.warn()) {
            int next = stage.random.nextInt(3);
            if (next >= lit && lit >= 0) next++;
            lit = next;
            fallsAt[lit] = t + lit();
            float[] a = end(lit, -1), b = end(lit, 1);
            strike(new Hit.Lane(a[0], a[1], b[0], b[1], 0.5f, 0, 2.6f), t, lit(), 3);
            nextBlade = fallsAt[lit] + 14;
            f.sound("block.note_block.bell", spot[lit][0], 3, spot[lit][1], 4f, 0.7f);
        }
    }

    @Override
    protected boolean done() {
        return cut >= cuts;
    }

    @Override
    protected void succeed(Frame f) {
        // Each cut has already taken a shackle with it
        f.sound("entity.player.levelup", 0, 2, 0, 2f, 1.3f);
        f.particle("TOTEM_OF_UNDYING", stage.target.pos.x, 1, stage.target.pos.z, 40, 0.8f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -6 * (1 - rise);
        for (int i = 0; i < 4; i++) {
            f.bone(gallows[i]).at(spot[i][0], sink, spot[i][1]).rotY(spot[i][2]);
            int since = t - fallsAt[i];
            float y = since < -3 ? 3.4f : since < 0 ? 3.4f * -since / 3f : since < 16 ? 0 : Math.min(3.4f, (since - 16) * 0.3f);
            boolean chosen = i == lit && since < 0;
            float shiver = chosen && since > -20 ? 0.06f * sin(t * 2.7) : 0;
            f.bone(blade[i]).at(spot[i][0] + shiver, y + sink, spot[i][1]).rotY(spot[i][2]);
            if (chosen && t % 4 == 0 && !succeeded()) {
                f.dust(0xFF3020, spot[i][0], 5.3f, spot[i][1], 10, 0.3f, 2f);
                float[] a = end(i, -1), b = end(i, 1);
                for (int k = 0; k <= 8; k++) {
                    f.dust(0xFF3020, lerp(a[0], b[0], k / 8f), 0.2f, lerp(a[1], b[1], k / 8f), 1, 0, 1.3f);
                }
            }
            if (since == 0) f.sound("item.trident.hit_ground", spot[i][0], 0, spot[i][1], 3f, 0.5f);
        }
        Actor me = stage.target;
        if (succeeded()) {
            f.bone(cuff).hide();
            Irons.hide(f, chain);
            f.bone(ball).at(x, 0.45f, z);
            return;
        }
        f.bone(ball).at(x, 0.45f, z).rotY(Math.atan2(me.pos.x - x, me.pos.z - z)).rotX((x + z) * 1.4f);
        f.bone(cuff).at(me.pos.x, me.pos.y + 0.16f, me.pos.z).scale(rise);
        float snap = t - cutAt < 8 ? 0.6f : 0;
        Irons.stretch(f, chain, x, 0.3f + snap, z, me.pos.x, me.pos.y + 0.16f + snap, me.pos.z);
        if (t % 8 == 0 && t >= stage.warn()) f.sound("block.chain.step", x, 0.2f, z, 1f, 0.6f);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (lit < 0 || t > fallsAt[lit]) return Coach.run(0, 0, "Watch for the lit blade");
        float cx = spot[lit][0], cz = spot[lit][1], yaw = spot[lit][2];
        float nx = sin(yaw), nz = cos(yaw);
        float side = (x - cx) * nx + (z - cz) * nz >= 0 ? 1 : -1;
        float along = (me.pos.x - cx) * cos(yaw) - (me.pos.z - cz) * sin(yaw);
        float mine = ((me.pos.x - cx) * nx + (me.pos.z - cz) * nz) * side;
        // Come at it square from the ball's side, then walk straight through
        if (mine > 0 && Math.abs(along) > 0.9f) {
            return Coach.run(cx + nx * side * 2.6f, cz + nz * side * 2.6f, "Line up with the blade");
        }
        return Coach.run(cx - nx * side * 2.0f, cz - nz * side * 2.0f, "Walk through and wait");
    }
}
