package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The world is shut down like an old screen: it closes to a line, then to a dot, and deletes everything
 * outside. Be on the standby light. Then jump the ring as it powers back on.
 */
public class HardReboot extends SysZone {
    private static final float FAR = 14;

    private int reboots, collapse;
    private float dot;
    private float[][] light;
    private Bone north, south, east, west, lamp;

    @Override
    protected void build() {
        reboots = Math.round(stage.option("reboots"));
        collapse = Math.max(24, ticks(stage.option("collapse-ticks")));
        dot = stage.option("dot-size") * stage.size();
        light = new float[reboots][];
        north = wall(true);
        south = wall(true);
        east = wall(false);
        west = wall(false);
        lamp = bone();
        lamp.add(Sys.box("sea_lantern", 0, 0.1f, 0, 0.7f, 0.2f, 0.7f));
        lamp.add(Sys.box("lime_stained_glass", 0, 0.14f, 0, 1.4f, 0.14f, 1.4f));
        lamp.add(Sys.box("lime_stained_glass", 0, 4f, 0, 0.2f, 7.6f, 0.2f));
        yard(Fence.circle(0, 0, 10));
    }

    /** A sheet of black screen with a bright edge, its edge at its own middle. */
    private Bone wall(boolean alongX) {
        Bone bone = bone();
        for (int i = -5; i <= 5; i++) {
            float along = i * 2.2f;
            bone.add(Sys.box(i % 2 == 0 ? "black_concrete" : "black_stained_glass", alongX ? along : 0, 1.6f,
                    alongX ? 0 : along, alongX ? 2.2f : 0.3f, 3.2f, alongX ? 0.3f : 2.2f));
        }
        bone.add(Sys.box("white_concrete", 0, 0.14f, 0, alongX ? 24f : 0.4f, 0.14f, alongX ? 0.4f : 24f));
        bone.add(Sys.box("white_concrete", 0, 3.25f, 0, alongX ? 24f : 0.4f, 0.14f, alongX ? 0.4f : 24f));
        return bone;
    }

    private int ringTicks() {
        return Math.round(7 / (0.3f * stage.speed()));
    }

    private int period() {
        return 10 + collapse * 2 + 14 + ringTicks() + 14;
    }

    private int starts(int i) {
        return Math.max(2, stage.warn() - 20) + i * period();
    }

    private int powers(int i) {
        return starts(i) + 10 + collapse * 2 + 8;
    }

    @Override
    public int duration() {
        return starts(reboots) + 10;
    }

    /** How far the edge is from the light, p of the way through closing. */
    private float edge(float p) {
        return lerp(13, dot, clamp01(p));
    }

    private void shut(int i) {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        float x = 0, z = 0;
        for (int tries = 0; tries < 30; tries++) {
            float sx = px > 1 ? -1 : px < -1 ? 1 : stage.random.nextBoolean() ? 1 : -1;
            float sz = pz > 1 ? -1 : pz < -1 ? 1 : stage.random.nextBoolean() ? 1 : -1;
            x = px + sx * (3 + stage.random.nextFloat() * 2);
            z = pz + sz * (3 + stage.random.nextFloat() * 2);
            if (Math.hypot(x, z) <= 8) break;
        }
        light[i] = new float[]{x, z};
        int from = starts(i) + 10;
        for (int k = 0; k < collapse * 2 + 8; k++) {
            int t = from + k;
            if (t < stage.warn()) continue;
            float a = edge(k / (float) collapse);
            float reach = (FAR - a) / 2;
            plan(t, 1, new Hit.Rect(0, z + a + reach, FAR + 3, reach, 0, -1, Sys.ROOF),
                    new Hit.Rect(0, z - a - reach, FAR + 3, reach, 0, -1, Sys.ROOF));
            if (k < collapse) continue;
            float b = edge((k - collapse) / (float) collapse);
            float wide = (FAR - b) / 2;
            plan(t, 1, new Hit.Rect(x + b + wide, z, wide, a, 0, -1, Sys.ROOF),
                    new Hit.Rect(x - b - wide, z, wide, a, 0, -1, Sys.ROOF));
        }
        for (int k = 0; k < ringTicks(); k++) {
            float r = 7 - k * 0.3f * stage.speed();
            if (r > 0.2f) plan(powers(i) + 6 + k, 1, new Hit.Ring(x, z, r, 0.5f, 0, Sys.LOW));
        }
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int i = 0; i < reboots; i++) {
            if (t == starts(i)) {
                shut(i);
                f.notice("REBOOTING: get to the standby light", Sys.CLEAN);
                f.sound("block.beacon.deactivate", light[i][0], 1, light[i][1], 4f, 0.6f);
            }
        }
        int i = -1;
        for (int k = 0; k < reboots; k++) if (t >= starts(k)) i = k;
        if (i < 0 || light[i] == null || t >= powers(i) + 6 + ringTicks()) {
            Sys.hide(f, north, south, east, west, lamp);
            return;
        }
        float x = light[i][0], z = light[i][1];
        int k = t - starts(i) - 10;
        Sys.pose(f, lamp).at(x, 0, z).rotY(t * 0.1).scale(dot / 1.6f, 1, dot / 1.6f);
        if (t < powers(i)) {
            float a = edge(k / (float) collapse);
            Sys.pose(f, north).at(0, 0, z + a);
            Sys.pose(f, south).at(0, 0, z - a);
            if (k >= collapse) {
                float b = edge((k - collapse) / (float) collapse);
                Sys.pose(f, east).at(x + b, 0, z).scale(1, 1, Math.max(0.1f, a / 12f));
                Sys.pose(f, west).at(x - b, 0, z).scale(1, 1, Math.max(0.1f, a / 12f));
            } else {
                Sys.hide(f, east, west);
            }
        } else {
            Sys.hide(f, north, south, east, west);
        }
        if (k == 0 || k == collapse) f.sound("block.piston.contract", x, 1, z, 4f, 0.5f);
        if (t == powers(i)) {
            f.sound("block.beacon.activate", x, 1, z, 4f, 1.4f);
            f.particle("END_ROD", x, 1, z, 40, 1f);
            f.affect("infection", -1, x, z, dot + 0.4f);
        }
        for (Hit hit : planned(t)) {
            if (hit instanceof Hit.Ring ring && t % 2 == 0) {
                int dots = Math.round(ring.radius() * 6) + 8;
                for (int n = 0; n < dots; n++) {
                    double a = Sys.TAU * n / dots;
                    f.dust(Sys.CLEAN, x + sin(a) * ring.radius(), 0.25f, z + cos(a) * ring.radius(), 1, 0, 1.3f);
                }
            }
        }
        if (t % 6 == 0) f.particle("END_ROD", x, 2, z, 2, 0.1f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int i = -1;
        for (int k = 0; k < reboots; k++) if (t >= starts(k)) i = k;
        if (i < 0 || light[i] == null) return Coach.NONE;
        Coach go = Coach.run(light[i][0], light[i][1], "To the standby light");
        float d = me.distanceXZ(light[i][0], light[i][1]);
        for (int k = 0; k < 3; k++) {
            for (Hit hit : at(t + k)) {
                if (hit instanceof Hit.Ring ring && Math.abs(ring.radius() - d) <= 0.7f && me.air <= 0.001f) {
                    return go.andJump();
                }
            }
        }
        return go;
    }
}
