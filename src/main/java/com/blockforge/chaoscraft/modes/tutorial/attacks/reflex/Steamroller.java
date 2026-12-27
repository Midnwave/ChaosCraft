package com.blockforge.chaoscraft.modes.tutorial.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A toy steamroller chases you round a ring track. It is faster than a walk and slower than a sprint,
 * and every so often it toots and comes back the other way.
 */
class Steamroller extends DodgeScript {
    private static final float CZ = 4.5f, INNER = 3.4f, OUTER = 5.6f, MID = 4.5f, RUNNER = 3.75f;
    private static final int PAUSE = 24;

    private Bone drum, engine, paint;
    private int chase;
    private float[] angle;
    private int[] way;

    @Override
    protected void build() {
        chase = Math.round(stage.option("chase-ticks"));
        float turn = Math.max(0.045f, Math.min(0.066f, stage.option("roller-speed") * stage.speed()));
        int reverses = Math.round(stage.option("reverses"));
        int warn = stage.warn(), end = warn + chase + 30;
        int dir = stage.random.nextBoolean() ? 1 : -1;
        float a = (float) (Math.PI - dir * Math.PI * 0.6);
        angle = new float[end + 1];
        way = new int[end + 1];
        // Once all the way round before it first turns back, so nowhere on the ring is left alone
        int next = Math.max(chase / (reverses + 1), (int) Math.ceil(6.6f / turn));
        int every = Math.max(40, (chase - next) / Math.max(1, reverses));
        int pause = 0, turned = 0;
        for (int t = 0; t <= end; t++) {
            int u = t - warn;
            if (turned < reverses && u == next && u < chase - 30) {
                dir = -dir;
                pause = PAUSE;
                next += every;
                turned++;
            }
            angle[t] = a;
            way[t] = dir;
            if (u < 0 || u >= chase) continue;
            if (pause > 0) pause--;
            else a += dir * turn;
        }

        // The drum's axle runs along z; it rolls toward +x
        drum = bone();
        drum.add(Kit.box("yellow_concrete", 0, 0, 0, 1.05f, 1.05f, 2.2f));
        drum.add(Kit.box("yellow_concrete", 0, 0, 0, 1.04f, 1.04f, 2.19f).rotZ(Math.PI / 4));
        drum.add(Kit.box("black_concrete", 0, 0, 0, 0.35f, 0.35f, 2.26f));
        drum.add(Kit.box("orange_concrete", 0, 0, 0, 1.08f, 0.2f, 2.22f));
        engine = bone();
        for (int side = -1; side <= 1; side += 2) {
            engine.add(Kit.beam("iron_block", 0, 0.55f, side * 1.22f, -1.1f, 1.45f, side * 1.22f, 0.18f));
        }
        engine.add(Kit.box("iron_block", -1.1f, 1.45f, 0, 0.2f, 0.2f, 2.55f));
        engine.add(Kit.box("red_concrete", -1.35f, 1.5f, 0, 0.9f, 0.75f, 1.3f));
        engine.add(Kit.box("black_concrete", -1.6f, 2.2f, 0.3f, 0.24f, 0.7f, 0.24f));
        engine.add(Kit.box("blue_concrete", -1.3f, 2.05f, -0.25f, 0.45f, 0.35f, 0.45f));
        engine.add(Kit.box("stripped_birch_wood", -1.3f, 2.45f, -0.25f, 0.42f, 0.42f, 0.42f));
        engine.add(Kit.box("yellow_concrete", -1.3f, 2.72f, -0.25f, 0.5f, 0.14f, 0.5f));
        paint = bone();
        for (int i = 0; i < 20; i++) {
            double r = Math.PI * 2 * i / 20;
            paint.add(Kit.box("white_concrete", sin(r) * MID, 0.02f, CZ + cos(r) * MID, 0.6f, 0.03f, 0.14f).rotY(r));
        }
        for (int i = 0; i < 8; i++) {
            double r = Math.PI * 2 * (i + 0.5) / 8;
            float x = sin(r) * (OUTER + 0.7f), z = CZ + cos(r) * (OUTER + 0.7f);
            paint.add(Kit.box("black_concrete", x, 0.05f, z, 0.5f, 0.1f, 0.5f));
            paint.add(Kit.box("orange_concrete", x, 0.35f, z, 0.28f, 0.5f, 0.28f));
            paint.add(Kit.box("white_concrete", x, 0.68f, z, 0.2f, 0.16f, 0.2f));
            paint.add(Kit.box("orange_concrete", x, 0.86f, z, 0.12f, 0.2f, 0.12f));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, CZ, INNER, OUTER);
    }

    @Override
    public int duration() {
        return stage.warn() + chase + 30;
    }

    @Override
    protected void frame(int t, Frame f) {
        Kit.countIn(stage, t, f);
        int i = Math.min(t, angle.length - 1);
        float a = angle[i];
        int dir = way[i];
        float sink = 6 * (1 - smooth(t / 18f)) + 7 * smooth((t - duration() + 18) / 16f);
        float x = sin(a) * MID, z = CZ + cos(a) * MID;
        float yaw = dir > 0 ? a : (float) (a + Math.PI);
        boolean rolling = i > 0 && angle[i - 1] != a;
        f.bone(drum).at(x, 0.62f - sink, z).rotY(yaw).rotZ(-dir * a * MID / 0.6f);
        f.bone(engine).at(x, 0.05f - sink + (t % 2) * 0.02f, z).rotY(yaw);
        f.bone(paint).at(0, -sink, 0);
        Hit lane = new Hit.Lane(sin(a) * (INNER - 0.1f), CZ + cos(a) * (INNER - 0.1f), sin(a) * (OUTER + 0.1f),
                CZ + cos(a) * (OUTER + 0.1f), 0.9f, 0, 2.2f);
        if (t >= stage.warn() && t < stage.warn() + chase) {
            f.hit(lane);
            if (rolling && t % 4 == 0) {
                f.sound("block.grindstone.use", x, 0.5f, z, 0.6f, 0.7f);
                f.particle("DUST_PLUME", x, 0.2f, z, 6, 0.6f);
            }
        } else if (t < stage.warn() && t % 4 == 0) {
            f.warn(lane, 0xFFB020);
        }
        // Arrows on the floor ahead of the drum show which way it is going
        if (t % 5 == 0 && t < stage.warn() + chase) {
            for (int k = 1; k <= 3; k++) {
                float b = a + dir * (0.28f + k * 0.14f);
                f.dust(0xFF5030, sin(b) * MID, 0.2f, CZ + cos(b) * MID, 2, 0.05f, 1.6f);
            }
        }
        if (t == stage.warn() - 30) f.notice("Sprint! Stay ahead of the roller", 0xFFD040);
        if (i > 0 && way[i - 1] != dir) {
            f.sound("block.note_block.didgeridoo", x, 2, z, 4f, 1.2f);
            f.sound("block.note_block.didgeridoo", x, 2, z, 4f, 0.9f);
            f.notice("It's turning round!", 0xFF8030);
        }
        Kit.cheer(t, duration(), f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = Math.min(t, angle.length - 1);
        double mine = Math.atan2(me.pos.x, me.pos.z - CZ);
        int dir = way[i];
        float lead = Kit.wrapTurn(dir * (mine - angle[i]));
        if (lead < 2.3f) {
            double next = mine + dir * 0.45;
            return Coach.run(sin(next) * RUNNER, CZ + cos(next) * RUNNER, "Sprint on!");
        }
        return Coach.go(sin(mine) * RUNNER, CZ + cos(mine) * RUNNER, "");
    }
}
