package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A moon on the loose in a chained-off yard. Before each throw two lines on the floor show where it
 * will roll: straight through you, off the wall, and on. Get clear of both.
 */
public class MoonBowler extends DodgeScript {
    private static final float YARD = 10;
    private static final double SPEED = 0.5;

    private Bone ball, firstLine, secondLine;
    private float cx, cz, radius, track;
    private int shots, travel;
    /** Each throw: start, the point on the wall and the end, as x then z. */
    private float[][] paths;

    @Override
    protected void build() {
        radius = 1.5f * stage.size();
        track = YARD - radius;
        double a = stage.random.nextDouble() * Math.PI * 2;
        cx = sin(a) * 3.5f;
        cz = cos(a) * 3.5f;
        shots = Math.max(1, Math.round(stage.option("shots")));
        travel = Math.max(20, Math.round(3.2f * track / (float) (SPEED * stage.speed())));
        paths = new float[shots][];

        ball = bone();
        for (Part part : Shapes.orb("smooth_stone", radius)) ball.add(part.ghost());
        float dent = radius * 0.5f;
        ball.add(Part.box("andesite", radius * 0.62f, radius * 0.45f, radius * 0.3f, dent, dent, dent).rotY(0.5).ghost());
        ball.add(Part.box("calcite", -radius * 0.55f, -radius * 0.2f, radius * 0.6f, dent, dent, dent).rotX(0.6).ghost());
        ball.add(Part.box("andesite", -radius * 0.2f, radius * 0.7f, -radius * 0.55f, dent * 0.8f, dent * 0.8f, dent * 0.8f)
                .rotZ(0.4).ghost());
        firstLine = line("orange_stained_glass");
        secondLine = line("yellow_stained_glass");
        rail(fence(0));
    }

    /** A lane one block long along +z, stretched to whatever length a throw needs. */
    private Bone line(String block) {
        Bone bone = bone();
        bone.add(Part.box(block, radius, 0.12f, 0.5f, 0.22f, 0.08f, 1).ghost());
        bone.add(Part.box(block, -radius, 0.12f, 0.5f, 0.22f, 0.08f, 1).ghost());
        bone.add(Part.box(block, 0, 0.1f, 0.5f, 0.1f, 0.06f, 1).ghost());
        return bone;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(cx, cz, YARD - 0.3f);
    }

    private int aim(int shot) {
        return shot == 0 ? stage.warn() : Math.max(16, Math.round(stage.warn() * 0.6f));
    }

    private int startOf(int shot) {
        int at = 0;
        for (int i = 0; i < shot; i++) at += aim(i) + travel + 4;
        return at;
    }

    @Override
    public int duration() {
        return startOf(shots) + 8;
    }

    private int shotAt(int t) {
        int shot = 0;
        while (shot + 1 < shots && t >= startOf(shot + 1)) shot++;
        return shot;
    }

    /** How far along the unit direction from a point inside the track until it meets the wall. */
    private float toWall(float x, float z, float dx, float dz) {
        float ox = x - cx;
        float oz = z - cz;
        float b = ox * dx + oz * dz;
        float c = ox * ox + oz * oz - track * track;
        return Math.max(0, -b + (float) Math.sqrt(Math.max(0, b * b - c)));
    }

    /** Aims the next throw through the target, then off the wall. */
    private void plan(int shot) {
        if (paths[shot] != null) return;
        float tx = stage.target.pos.x;
        float tz = stage.target.pos.z;
        float sx, sz;
        if (shot > 0) {
            float[] last = paths[shot - 1];
            sx = last[4];
            sz = last[5];
        } else {
            sx = sz = 0;
            float far = -1;
            for (int i = 0; i < 8 && far < 7; i++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float x = cx + sin(a) * track;
                float z = cz + cos(a) * track;
                float distance = (float) Math.hypot(x - tx, z - tz);
                if (distance > far) {
                    far = distance;
                    sx = x;
                    sz = z;
                }
            }
        }
        float dx = tx - sx;
        float dz = tz - sz;
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.5f) {
            dx = cx - sx;
            dz = cz - sz;
            length = Math.max(0.01f, (float) Math.hypot(dx, dz));
        }
        dx /= length;
        dz /= length;

        float total = (float) (SPEED * stage.speed()) * travel;
        float first = Math.min(total, toWall(sx, sz, dx, dz));
        float ax = sx + dx * first;
        float az = sz + dz * first;
        float nx = (ax - cx) / track;
        float nz = (az - cz) / track;
        float dot = dx * nx + dz * nz;
        float rx = dx - 2 * dot * nx;
        float rz = dz - 2 * dot * nz;
        float second = Math.max(0, Math.min(total - first, toWall(ax, az, rx, rz)));
        paths[shot] = new float[]{sx, sz, ax, az, ax + rx * second, az + rz * second};
    }

    private void lay(Frame.State state, float ax, float az, float bx, float bz, boolean shown) {
        float length = (float) Math.hypot(bx - ax, bz - az);
        state.at(ax, 0, az).rotY(Math.atan2(bx - ax, bz - az)).scale(1, 1, Math.max(0.01f, length));
        if (!shown || length < 0.1f) state.hide();
    }

    @Override
    protected void frame(int t, Frame f) {
        int shot = shotAt(t);
        plan(shot);
        float[] p = paths[shot];
        int tick = t - startOf(shot);
        int aim = aim(shot);
        boolean done = t >= startOf(shots);

        float first = (float) Math.hypot(p[2] - p[0], p[3] - p[1]);
        float second = (float) Math.hypot(p[4] - p[2], p[5] - p[3]);
        float rolled = Math.max(0, tick - aim) * (float) (SPEED * stage.speed());
        boolean rolling = !done && tick >= aim && rolled < first + second + 0.01f;
        rolled = Math.min(rolled, first + second);
        boolean bounced = rolled > first;
        float share = bounced ? (second < 1e-3f ? 1 : (rolled - first) / second) : first < 1e-3f ? 1 : rolled / first;
        float x = bounced ? lerp(p[2], p[4], share) : lerp(p[0], p[2], share);
        float z = bounced ? lerp(p[3], p[5], share) : lerp(p[1], p[3], share);
        double heading = bounced ? Math.atan2(p[4] - p[2], p[5] - p[3]) : Math.atan2(p[2] - p[0], p[3] - p[1]);

        boolean blink = tick > aim - 8 && tick % 4 < 2;
        lay(f.bone(firstLine), p[0], p[1], p[2], p[3], !done && !bounced && !(tick < aim && blink));
        lay(f.bone(secondLine), p[2], p[3], p[4], p[5], !done && tick < aim + travel && !(tick < aim && blink));

        float drop = shot == 0 ? smooth(tick / (aim * 0.6f)) : 1;
        f.bone(ball).at(x, radius + 9 * (1 - drop), z).rotY(heading).rotX(rolled / radius);
        if (done) f.bone(ball).hide();

        if (rolling) {
            f.hit(new Hit.Circle(x, z, radius, 0, radius * 2));
            if (t % 2 == 0) f.particle("CLOUD", x, 0.2f, z, 4, radius * 0.5f);
            if (t % 5 == 0) f.sound("block.stone.break", x, 1, z, 2f, 0.5f);
        }
        if (done) return;
        if (tick == 0) f.sound("block.note_block.chime", p[0], 2, p[1], 3f, 0.6f);
        if (tick == aim) f.sound("entity.iron_golem.damage", p[0], 1, p[1], 3f, 0.5f);
        if (tick >= aim && rolled >= first && rolled - (float) (SPEED * stage.speed()) < first) {
            f.sound("block.anvil.land", p[2], 1, p[3], 2.5f, 0.6f);
            f.particle("CRIT", p[2], radius, p[3], 20, 0.5f);
        }
    }

    @Override
    public int immunityTicks() {
        return 18;
    }

    @Override
    public Coach coach(int t, Actor me) {
        int shot = shotAt(t);
        float[] p = paths[shot];
        if (p == null || t >= startOf(shots)) return Coach.NONE;
        float clear = radius + 0.65f;
        float[] spot = nearest(me, (x, z) -> Math.hypot(x - cx, z - cz) <= YARD - 0.5f
                && fromLine(x, z, p[0], p[1], p[2], p[3]) >= clear
                && fromLine(x, z, p[2], p[3], p[4], p[5]) >= clear, 9);
        return spot == null ? Coach.NONE : Coach.run(spot[0], spot[1], "Get clear of both lines");
    }
}
