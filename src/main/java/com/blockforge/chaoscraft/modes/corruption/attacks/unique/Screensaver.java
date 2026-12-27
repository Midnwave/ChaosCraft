package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The world's screensaver: a corrupted logo bouncing round a square screen, aimed through you at every
 * wall. Red it fills the floor; cyan it rides at head height and can be ducked. If it ever hits a corner,
 * everyone is cured a stack.
 */
public class Screensaver extends SysZone {
    private static final float HALF = 9.5f;
    /** Ticks it rests against a wall, harming nobody, before the next pass. */
    private static final int PAUSE = 16;

    private record Leg(float x1, float z1, float x2, float z2, int from, int length, boolean high, boolean corner) {
        float x(int t) {
            return x1 + (x2 - x1) * Math.max(0, Math.min(1, (t - from) / (float) length));
        }

        float z(int t) {
            return z1 + (z2 - z1) * Math.max(0, Math.min(1, (t - from) / (float) length));
        }
    }

    private final List<List<Leg>> paths = new ArrayList<>();
    private Bone[] low, high;
    private float hx, hz, speed;
    private int bounces, logos, ducks, end;

    @Override
    protected void build() {
        bounces = Math.round(stage.option("bounces"));
        logos = Math.round(stage.option("logos"));
        ducks = Math.round(stage.option("ducks-percent"));
        speed = stage.option("logo-speed") * stage.speed();
        hx = 1.6f * stage.size();
        hz = 1.0f * stage.size();
        low = new Bone[logos];
        high = new Bone[logos];
        for (int i = 0; i < logos; i++) {
            low[i] = logo("red_concrete", "crimson_hyphae", 0.05f, 2.2f);
            high[i] = logo("cyan_concrete", "warped_hyphae", 1.62f, 0.95f);
            paths.add(new ArrayList<>());
            // The first leg runs straight through where you stand
            double a = stage.random.nextDouble() * Math.PI * 2;
            float dx = sin(a), dz = cos(a);
            float[] back = toWall(0, 0, -dx, -dz);
            float[] on = toWall(0, 0, dx, dz);
            float way = Sys.dist(back[0], back[1], 0, 0);
            int from = stage.warn() + 16 + i * 34 - Math.round(way / speed);
            add(i, back[0], back[1], on[0], on[1], from, false, false);
        }
        // Held a little inside the screen, so no corner is out of the logo's reach
        yard(Fence.box(0, 0, HALF - 1, HALF - 1));
    }

    private Bone logo(String body, String trim, float bottom, float tall) {
        Bone bone = bone();
        float mid = bottom + tall / 2;
        bone.add(Sys.box(body, 0, mid, 0, 3.2f, tall, 2f));
        bone.add(Sys.box(trim, 0, bottom + 0.06f, 0, 3.3f, 0.12f, 2.1f));
        bone.add(Sys.box(trim, 0, bottom + tall - 0.06f, 0, 3.3f, 0.12f, 2.1f));
        for (int s = -1; s <= 1; s += 2) {
            // A skull of pixels on both faces
            bone.add(Sys.box("white_concrete", 0, mid + tall * 0.12f, s * 1.03f, 1.5f, tall * 0.42f, 0.08f));
            bone.add(Sys.box("white_concrete", 0, mid - tall * 0.2f, s * 1.03f, 0.9f, tall * 0.22f, 0.08f));
            bone.add(Sys.box("black_concrete", -0.36f, mid + tall * 0.12f, s * 1.09f, 0.34f, tall * 0.2f, 0.06f));
            bone.add(Sys.box("black_concrete", 0.36f, mid + tall * 0.12f, s * 1.09f, 0.34f, tall * 0.2f, 0.06f));
            bone.add(Sys.box("black_concrete", 0, mid - tall * 0.22f, s * 1.09f, 0.14f, tall * 0.2f, 0.06f));
            for (int k = -1; k <= 1; k += 2) {
                bone.add(Sys.box("magenta_concrete", k * 1.25f, mid, s * 1.03f, 0.3f, tall * 0.6f, 0.07f));
            }
        }
        return bone;
    }

    /** Where a line from a point reaches the edge the logo's middle can travel to. */
    private float[] toWall(float x, float z, float dx, float dz) {
        float bx = HALF - hx, bz = HALF - hz;
        float t = 1000;
        if (dx > 1e-4f) t = Math.min(t, (bx - x) / dx);
        if (dx < -1e-4f) t = Math.min(t, (-bx - x) / dx);
        if (dz > 1e-4f) t = Math.min(t, (bz - z) / dz);
        if (dz < -1e-4f) t = Math.min(t, (-bz - z) / dz);
        t = Math.max(0, t);
        return new float[]{x + dx * t, z + dz * t};
    }

    private void add(int i, float x1, float z1, float x2, float z2, int from, boolean up, boolean corner) {
        int length = Math.max(12, Math.round(Sys.dist(x1, z1, x2, z2) / speed));
        Leg leg = new Leg(x1, z1, x2, z2, from, length, up, corner);
        paths.get(i).add(leg);
        for (int t = Math.max(0, from); t < from + length; t++) {
            plan(t, 1, new Hit.Rect(leg.x(t), leg.z(t), hx, hz, 0, up ? Sys.HEAD : 0, up ? Sys.ROOF : Sys.FULL));
        }
        end = Math.max(end, from + length);
    }

    /** The leg after the last one: off the wall, through wherever you are now. */
    private void next(int i) {
        List<Leg> legs = paths.get(i);
        Leg last = legs.get(legs.size() - 1);
        float x = last.x2, z = last.z2;
        boolean finale = legs.size() == bounces - 1;
        float bx = HALF - hx, bz = HALF - hz;
        float[] to;
        if (finale) {
            to = new float[]{x > 0 ? -bx : bx, z > 0 ? -bz : bz};
        } else {
            // Aim at the nearest point to you that the logo's middle can reach, so a corner is no refuge
            float dx = Math.max(-bx, Math.min(bx, stage.target.pos.x)) - x;
            float dz = Math.max(-bz, Math.min(bz, stage.target.pos.z)) - z;
            float length = (float) Math.hypot(dx, dz);
            to = length < 0.5f ? new float[]{x, z} : toWall(x, z, dx / length, dz / length);
            for (int tries = 0; tries < 12 && Sys.dist(x, z, to[0], to[1]) < 4; tries++) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                to = toWall(x, z, sin(a), cos(a));
            }
            if (Sys.dist(x, z, to[0], to[1]) < 4) to = toWall(x, z, x > 0 ? -0.8f : 0.8f, z > 0 ? -0.6f : 0.6f);
        }
        boolean up = stage.random.nextInt(100) < ducks;
        add(i, x, z, to[0], to[1], last.from + last.length + PAUSE, up, finale);
    }

    @Override
    public int duration() {
        // Known only as it goes: long enough for every leg at a long average
        return stage.warn() + 40 + logos * 34 + bounces * (Math.round(2.2f * HALF / speed) + PAUSE);
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int i = 0; i < logos; i++) {
            List<Leg> legs = paths.get(i);
            Leg last = legs.get(legs.size() - 1);
            // Aimed as late as still leaves its path to be drawn well ahead
            if (legs.size() < bounces && t >= Math.max(last.from, last.from + last.length - 45)) next(i);
            Leg leg = null;
            // At a wall it sits a moment, already wearing the colour it will leave in
            for (Leg each : legs) if (t >= each.from - PAUSE && t < each.from + each.length) {
                leg = each;
                break;
            }
            if (leg == null) {
                Sys.hide(f, low[i], high[i]);
                continue;
            }
            Bone shown = leg.high ? high[i] : low[i];
            Sys.hide(f, leg.high ? low[i] : high[i]);
            Sys.pose(f, shown).at(leg.x(t), 0, leg.z(t)).scale(stage.size(), 1, stage.size());
            if (t % 3 == 0) {
                f.dust(leg.high ? Sys.DATA : Sys.BAD, leg.x(t), 0.15f, leg.z(t), 5, 1f, 1.5f);
                f.particle("ELECTRIC_SPARK", leg.x(t), 1.8f, leg.z(t), 3, 0.9f);
            }
            if (t == leg.from && t > 0) {
                f.sound("block.note_block.pling", leg.x1, 1, leg.z1, 2.5f, leg.high ? 1.6f : 0.7f);
                f.sound("block.slime_block.step", leg.x1, 1, leg.z1, 2f, 0.6f);
                f.particle("FIREWORK", leg.x1, 1.4f, leg.z1, 12, 0.4f);
            }
            if (leg.corner && t == leg.from + leg.length - 1) {
                f.notice("IT HIT THE CORNER!", Sys.GOLD);
                f.sound("ui.toast.challenge_complete", leg.x2, 2, leg.z2, 3f, 1.2f);
                f.particle("TOTEM_OF_UNDYING", leg.x2, 2, leg.z2, 80, 1.5f);
                f.affect("infection", -1, 0, 0, 30);
            }
        }
        if (t == 1) f.sound("block.beacon.ambient", 0, 3, 0, 3f, 1.8f);
    }
}
