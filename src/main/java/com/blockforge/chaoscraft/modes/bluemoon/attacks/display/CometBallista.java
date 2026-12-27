package com.blockforge.chaoscraft.modes.bluemoon.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.bluemoon.attacks.display.MoonKit.*;

/**
 * A siege bow on the rim of the yard shoots comets at you. Punch the white ones back into it. The red
 * ones are cursed: they burst whatever you do, so get away from where they are going.
 */
final class CometBallista extends MoonJob {
    private static final float RIM = 11, NOCK = 2.3f;

    private static final class Shot {
        int load, launch, land;
        boolean red, turned, over;
        float fx, fz, tx, tz;
        int turnedAt;
        float[] turnedFrom;
    }

    private Bone stock, stringLeft, stringRight, comet, cursed;
    private Shot shot;
    private final List<float[]> bursts = new ArrayList<>();
    private int need, flight, sent, fired;
    private float angle = 0;

    @Override
    protected void make() {
        need = Math.round(stage.option("returns"));
        flight = ticks(stage.option("flight-ticks"), 22);
        float s = stage.size();
        stock = bone();
        beam(stock, "stripped_dark_oak_log", 0, NOCK - 0.3f, -2.2f, 0, NOCK - 0.3f, 2f, 0.6f);
        beam(stock, "dark_oak_log", -0.9f, 0.6f, -0.8f, 0, NOCK - 0.4f, 0, 0.3f);
        beam(stock, "dark_oak_log", 0.9f, 0.6f, -0.8f, 0, NOCK - 0.4f, 0, 0.3f);
        for (int side = -1; side <= 1; side += 2) {
            // The bow arm sweeps out and forward
            beam(stock, "packed_ice", 0, NOCK - 0.1f, 1.7f, side * 1.5f * s, NOCK - 0.1f, 1.4f, 0.4f);
            beam(stock, "blue_ice", side * 1.5f * s, NOCK - 0.1f, 1.4f, side * 2.7f * s, NOCK - 0.1f, 0.6f, 0.3f);
            beam(stock, "sea_lantern", side * 2.7f * s, NOCK - 0.1f, 0.6f, side * 3.2f * s, NOCK - 0.1f, -0.1f, 0.2f);
            for (int k = 0; k < 8; k++) {
                float a = TAU * k / 8;
                stock.add(box("dark_oak_planks", side * 1.15f, 0.65f + sin(a) * 0.55f, -0.8f + cos(a) * 0.55f,
                        0.2f, 0.2f, 0.5f).rotX(0));
            }
            stock.add(box("iron_block", side * 1.15f, 0.65f, -0.8f, 0.3f, 0.3f, 0.3f));
        }
        stringLeft = link(bone(), "white_concrete", 0.09f);
        stringRight = link(bone(), "white_concrete", 0.09f);
        comet = bolt("sea_lantern", "blue_ice", "light_blue_stained_glass");
        cursed = bolt("magma_block", "red_concrete", "red_stained_glass");
    }

    private Bone bolt(String core, String body, String tail) {
        Bone bone = bone();
        orb(bone, core, 0.42f * stage.size(), 0, 0, 0);
        bone.add(box(body, 0, 0, -0.55f, 0.45f, 0.45f, 0.7f).rotZ(0.78));
        bone.add(box(tail, 0, 0, -1.2f, 0.32f, 0.32f, 0.8f).rotZ(0.3));
        bone.add(box(tail, 0, 0, -1.85f, 0.18f, 0.18f, 0.7f));
        bone.add(box(body, 0.45f, 0, -0.3f, 0.5f, 0.08f, 0.35f).rotY(0.5));
        bone.add(box(body, -0.45f, 0, -0.3f, 0.5f, 0.08f, 0.35f).rotY(-0.5));
        return bone;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return (need + need / 2 + 2) * (Math.round(stage.option("flight-ticks")) + 62);
    }

    @Override
    protected String task() {
        return "Punch the white comets back. Run from the red!";
    }

    private float[] comet(Shot s, int t) {
        if (s.turned) {
            float k = Math.min(1, (t - s.turnedAt) / (flight * 0.45f));
            return new float[]{lerp(s.turnedFrom[0], s.fx, k), lerp(s.turnedFrom[1], NOCK, k), lerp(s.turnedFrom[2], s.fz, k)};
        }
        float k = clamp((t - s.launch) / (float) flight, 0, 1);
        return new float[]{lerp(s.fx, s.tx, k), lerp(NOCK, 1.1f, k), lerp(s.fz, s.tz, k)};
    }

    @Override
    protected void work(int t, Frame f) {
        if (shot == null || shot.over && t >= shot.land + 8) {
            if (t < stage.warn()) return;
            shot = new Shot();
            shot.red = ++fired % 3 == 0;
            shot.load = t;
            shot.launch = t + ticks(22, 14);
            shot.land = shot.launch + flight;
            angle = (stage.random.nextFloat() - 0.5f) * 2.4f;
            shot.fx = sin(angle) * RIM;
            shot.fz = cos(angle) * RIM;
            f.sound("item.crossbow.loading_middle", shot.fx, 2, shot.fz, 4f, 0.6f);
        }
        if (t == shot.launch) {
            shot.tx = stage.target.pos.x;
            shot.tz = stage.target.pos.z;
            f.sound("item.crossbow.shoot", shot.fx, 2, shot.fz, 4f, 0.5f);
            f.sound(shot.red ? "entity.wither.shoot" : "entity.breeze.shoot", shot.fx, 2, shot.fz, 2f, 0.8f);
            // The cursed one and a shard from the sky are things to stay away from
            if (shot.red) bursts.add(new float[]{shot.land, shot.tx, shot.tz, 2.6f});
            float a = stage.random.nextFloat() * TAU;
            bursts.add(new float[]{t + 30, shot.tx + sin(a) * 2.2f, shot.tz + cos(a) * 2.2f, 1.2f});
            replan();
        }
        if (shot.over || t < shot.launch) return;
        if (shot.turned) {
            if (t - shot.turnedAt >= flight * 0.45f) {
                shot.over = true;
                shot.land = t;
                sent++;
                burst(f, shot.fx, NOCK, shot.fz, 3f);
                f.sound("block.anvil.land", shot.fx, 2, shot.fz, 2f, 1.4f);
                if (sent < need) f.notice(sent + " of " + need + " sent back", GOLD);
            }
        } else if (t >= shot.land) {
            shot.over = true;
            burst(f, shot.tx, 0.6f, shot.tz, 3f);
            if (!shot.red) f.hit(new Hit.Circle(shot.tx, shot.tz, 2.2f, 0, 3));
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (shot == null || shot.over || shot.turned || now < shot.launch) return;
        float[] p = comet(shot, now);
        if (shot.red) {
            // Touching a cursed one sets it off in your face
            shot.over = true;
            shot.land = now;
            bursts.add(new float[]{now + 1, p[0], p[2], 3f});
            replan();
            return;
        }
        shot.turned = true;
        shot.turnedAt = now;
        shot.turnedFrom = p;
    }

    @Override
    protected boolean done() {
        return sent >= need;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>();
        for (float[] b : bursts) {
            if (t >= b[0] && t < b[0] + 3) hits.add(new Hit.Circle(b[1], b[2], b[3], 0, 3));
        }
        return hits;
    }

    @Override
    protected void pose(int t, Frame f) {
        float rise = smooth(t / 24f);
        float x = shot == null ? 0 : shot.fx, z = shot == null ? RIM : shot.fz;
        float face = heading(stage.target.pos.x - x, stage.target.pos.z - z);
        if (shot != null && t > shot.launch) face = heading(shot.tx - x, shot.tz - z);
        float kick = shot != null && shot.over && shot.turned && t - shot.land < 6 ? 0.3f * sin(t * 2.5) : 0;
        f.bone(stock).at(x, -3 * (1 - rise) + kick, z).rotY(face);
        // The string is drawn back while it loads and snaps forward when it looses
        float draw = shot == null || t >= shot.launch ? 0 : smooth((t - shot.load) / (float) Math.max(1, shot.launch - shot.load));
        float s = stage.size(), nx = x - sin(face) * 1.8f * draw, nz = z - cos(face) * 1.8f * draw;
        for (int side = -1; side <= 1; side += 2) {
            float ax = x + cos(face) * side * 3.2f * s - sin(face) * 0.1f, az = z - sin(face) * side * 3.2f * s - cos(face) * 0.1f;
            stretch(f.bone(side < 0 ? stringLeft : stringRight), ax, NOCK - 0.1f, az, nx, NOCK - 0.1f, nz);
        }
        f.bone(comet).hide();
        f.bone(cursed).hide();
        if (shot == null || succeeded()) return;
        Bone flying = shot.red ? cursed : comet;
        if (t < shot.launch) {
            on(f, flying).at(nx, NOCK, nz).rotY(face).scale(0.3f + 0.7f * draw);
            if (t % 4 == 0) f.particle(shot.red ? "FLAME" : "END_ROD", nx, NOCK + 0.3f, nz, 6, 0.5f);
            return;
        }
        if (shot.over) return;
        float[] p = comet(shot, t);
        float way = shot.turned ? heading(shot.fx - p[0], shot.fz - p[2]) : heading(shot.tx - shot.fx, shot.tz - shot.fz);
        on(f, flying).at(p[0], p[1], p[2]).rotY(way).rotZ(t * 0.4);
        f.particle(shot.red ? "FLAME" : "SNOWFLAKE", p[0], p[1], p[2], 6, 0.3f);
        if (!shot.turned) {
            f.target("bolt", p[0], p[1], p[2], 0.9f);
            if (t % 4 == 0) dustRing(f, shot.red ? BLOOD : FROST, shot.tx, 0.15f, shot.tz, shot.red ? 2.6f : 1.2f, 20);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (shot == null || shot.over || shot.turned || t < shot.launch || shot.red) {
            return Coach.go(me.pos.x, me.pos.z, "Watch the bow");
        }
        float[] p = comet(shot, t);
        Coach go = Coach.run(shot.tx, shot.tz, "Punch it back").lookingAt(shot.fx, shot.fz);
        return me.distanceXZ(p[0], p[2]) <= 3.5f ? go.striking("bolt") : go;
    }
}
