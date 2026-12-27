package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The servers are cooking and every fan is at full. Stand on each cooling vent until it restarts, leaning
 * into the wind, which keeps turning, and side-stepping what it throws. Standing on a vent sweats the
 * infection out of you.
 */
public class CoolingFailure extends SysJob {
    private static final float VENT = 2.5f;

    private int vents, needed, turnEvery, debrisEvery, current, cooled;
    private float wind, radius;
    private float[][] vent;
    private Tasks.Charge[] charge;
    private int[] dir;
    private Bone[] fans, blades, grates, gauges, junk;
    private final float[][] thrown = new float[3][4];
    private int throwCount;

    @Override
    protected void make() {
        vents = Math.round(stage.option("vents"));
        needed = Math.max(20, ticks(stage.option("hold-ticks")));
        wind = stage.option("wind") * stage.speed();
        turnEvery = Math.max(36, ticks(70));
        debrisEvery = Math.max(36, ticks(stage.option("debris-ticks")));
        radius = VENT * stage.size();
        vent = new float[vents][];
        charge = new Tasks.Charge[vents];
        double a = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < vents; i++) {
            vent[i] = new float[]{sin(a) * 6, cos(a) * 6};
            a += 2.3;
            charge[i] = new Tasks.Charge(vent[i][0], vent[i][1], radius, needed);
        }
        dir = new int[64];
        dir[0] = stage.random.nextInt(4);
        for (int i = 1; i < dir.length; i++) dir[i] = (dir[i - 1] + 1 + stage.random.nextInt(3)) % 4;
        fans = new Bone[4];
        blades = new Bone[4];
        for (int i = 0; i < 4; i++) {
            fans[i] = bone();
            blades[i] = bone();
            for (int s = -1; s <= 1; s += 2) {
                fans[i].add(Sys.box("iron_block", s * 2.1f, 2.2f, 0, 0.4f, 4.4f, 0.7f));
                fans[i].add(Sys.box("iron_block", 0, 2.2f + s * 2.1f, 0, 4.6f, 0.4f, 0.7f));
            }
            fans[i].add(Sys.box("gray_concrete", 0, 2.2f, -0.1f, 0.7f, 0.7f, 0.5f));
            for (int k = 0; k < 4; k++) {
                double b = Math.PI / 2 * k;
                blades[i].add(Sys.box("light_gray_concrete", sin(b) * 1f, cos(b) * 1f, 0, 0.6f, 1.8f, 0.14f).rotZ(-b));
            }
        }
        grates = new Bone[vents];
        gauges = new Bone[vents];
        for (int i = 0; i < vents; i++) {
            grates[i] = bone();
            Sys.outline(grates[i], "iron_block", 1.7f, 1.7f, 0.22f, 0.08f);
            for (int k = -2; k <= 2; k++) grates[i].add(Sys.box("iron_bars", k * 0.62f, 0.06f, 0, 0.18f, 0.08f, 3.2f));
            gauges[i] = bone();
            gauges[i].add(Sys.box("light_blue_concrete", 0, 0.5f, 0, 0.34f, 1, 0.34f));
        }
        junk = new Bone[thrown.length];
        for (int i = 0; i < junk.length; i++) {
            junk[i] = bone();
            junk[i].add(Sys.box("green_terracotta", 0, 0, 0, 0.9f, 0.16f, 1.1f));
            junk[i].add(Sys.box("black_concrete", 0, 0.16f, 0, 0.45f, 0.18f, 0.45f));
            junk[i].add(Sys.box("waxed_copper_block", 0.28f, 0.14f, 0.3f, 0.2f, 0.14f, 0.2f));
            thrown[i][2] = -1000;
        }
    }

    @Override
    protected int window() {
        return 80 + vents * (Math.round(stage.option("hold-ticks")) + 150);
    }

    @Override
    protected String task() {
        return "Hold each cooling vent until it restarts. The fans will try to blow you off.";
    }

    private int way(int t) {
        return dir[Math.max(0, (t - stage.warn()) / turnEvery) % dir.length];
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn() || current >= vents) return;
        double a = way(t) * Math.PI / 2;
        f.push(0, 0, 16, sin(a) * wind, 0, cos(a) * wind);
        if ((t - stage.warn()) % turnEvery == 0) {
            f.sound("entity.breeze.wind_burst", 0, 3, 0, 4f, 0.6f);
            f.notice("WIND FROM THE " + new String[]{"NEAR SIDE", "RIGHT", "FAR SIDE", "LEFT"}[way(t)], Sys.DATA);
        }
        if (charge[current].update(stage.actors)) {
            cooled++;
            if (cooled % 60 == 0) f.affect("infection", -1, vent[current][0], vent[current][1], radius);
            if (t % 8 == 0) f.sound("block.conduit.ambient.short", vent[current][0], 0, vent[current][1], 2f,
                    0.8f + charge[current].fraction());
        }
        if (charge[current].full()) {
            Sys.ding(f, vent[current][0], 2, vent[current][1]);
            f.sound("block.fire.extinguish", vent[current][0], 1, vent[current][1], 3f, 0.8f);
            current++;
        }
        if ((t - stage.warn()) % debrisEvery == 12 && current < vents && t + notice() + 6 < deadline()) {
            double b = way(t + notice()) * Math.PI / 2;
            float x = stage.target.pos.x, z = stage.target.pos.z;
            float dx = sin(b), dz = cos(b);
            plan(t + notice(), 4, new Hit.Lane(x - dx * 9, z - dz * 9, x + dx * 9, z + dz * 9, 0.9f, 0, Sys.ROOF));
            float[] p = thrown[throwCount++ % thrown.length];
            p[0] = x;
            p[1] = z;
            p[2] = t + notice();
            p[3] = (float) b;
        }
    }

    @Override
    protected boolean done() {
        return current >= vents;
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        float grow = smooth(t / 16f);
        float rim = yardRadius() + 1.4f;
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2;
            boolean on = !succeeded() && t >= stage.warn() && (way(t) + 2) % 4 == i;
            Sys.pose(f, fans[i]).at(sin(a) * rim, -5 * (1 - grow), cos(a) * rim).rotY(a);
            Sys.pose(f, blades[i]).at(sin(a) * rim, 2.2f - 5 * (1 - grow), cos(a) * rim).rotY(a)
                    .rotZ(t * (on ? 0.9 : 0.08));
            if (on && t % 3 == 0) {
                for (int k = -2; k <= 2; k++) {
                    float out = rim - 1 - (t % 15) * 0.6f;
                    f.particle("CLOUD", sin(a) * out + cos(a) * k * 2.2f, 1.2f, cos(a) * out - sin(a) * k * 2.2f, 1, 0.3f);
                }
            }
        }
        for (int i = 0; i < vents; i++) {
            Sys.pose(f, grates[i]).at(vent[i][0], 0, vent[i][1]).scale(radius / 1.8f * grow, 1, radius / 1.8f * grow);
            float full = charge[i].fraction();
            Sys.pose(f, gauges[i]).at(vent[i][0], 3, vent[i][1]).scale(1, 0.1f + full * 2, 1);
            if (i == current && t % 5 == 0) {
                com.blockforge.chaoscraft.modes.corruption.attacks.display.Rot.ringDust(f,
                        Sys.DATA, vent[i][0], vent[i][1], radius, 0.2f, 20);
                f.particle("SNOWFLAKE", vent[i][0], 0.6f, vent[i][1], (int) (full * 8), 0.8f);
            } else if (i >= current && t % 14 == 0) {
                f.particle("LARGE_SMOKE", vent[i][0], 0.5f, vent[i][1], 4, 0.8f);
            }
        }
        for (int i = 0; i < junk.length; i++) {
            float since = t - (thrown[i][2] - 8);
            if (since < 0 || since > 16 || succeeded()) {
                f.bone(junk[i]).hide();
                continue;
            }
            float along = -9 + since * 1.15f;
            float x = thrown[i][0] + sin(thrown[i][3]) * along, z = thrown[i][1] + cos(thrown[i][3]) * along;
            Sys.pose(f, junk[i]).at(x, 0.9f, z).rotY(t * 0.7).rotX(t * 0.5);
            if (t == (int) thrown[i][2]) f.sound("entity.item.break", x, 1, z, 3f, 0.6f);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        return current >= vents ? Coach.NONE : charge[current].coach("Hold the vent");
    }

    /** Debris flies down the wind, so the way out is always straight across it, which the wind cannot spoil. */
    @Override
    public Coach coach(int t, Actor me) {
        if (current >= vents) return Coach.NONE;
        for (float[] p : thrown) {
            if (p[2] < t - 4 || p[2] - t > 30 || p[2] < 0) continue;
            float ax = cos(p[3]), az = -sin(p[3]);
            float off = (me.pos.x - p[0]) * ax + (me.pos.z - p[1]) * az;
            if (Math.abs(off) >= 1.8f) continue;
            float toVent = (vent[current][0] - p[0]) * ax + (vent[current][1] - p[1]) * az;
            float side = Math.abs(off) > 0.4f ? Math.signum(off) : toVent >= 0 ? 1 : -1;
            float step = side * 2.1f - off;
            return Coach.run(me.pos.x + ax * step, me.pos.z + az * step, "Step aside!");
        }
        return job(t, me);
    }
}
