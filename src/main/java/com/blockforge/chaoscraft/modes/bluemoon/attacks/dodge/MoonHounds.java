package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Four hounds of moonlight prowl round you. One drops low and howls, then charges through where you
 * stand: sidestep it. One that springs high can only be ducked. Later they come in pairs.
 */
final class MoonHounds extends ZoneScript {
    private static final float PROWL = 8, YARD = 7;
    private static final int HOUNDS = 4, RUN = 12;

    private static final class Lunge {
        int lock, hound;
        boolean high, aimed;
        float ax, az, bx, bz;
    }

    private final Bone[] bodies = new Bone[HOUNDS];
    private final Bone[] heads = new Bone[HOUNDS];
    private final Bone[][] legs = new Bone[HOUNDS][4];
    private final Bone[] tails = new Bone[HOUNDS];
    private final List<Lunge> lunges = new ArrayList<>();
    private float way;

    @Override
    protected void build() {
        int count = Math.round(stage.option("lunges"));
        int gap = Math.max(22, Math.round(stage.option("gap-ticks") / stage.speed()));
        way = stage.random.nextBoolean() ? 1 : -1;
        int previous = -1;
        for (int i = 0; i < count; i++) {
            Lunge lunge = new Lunge();
            lunge.lock = i * gap;
            do lunge.hound = stage.random.nextInt(HOUNDS);
            while (lunge.hound == previous);
            previous = lunge.hound;
            lunge.high = stage.random.nextInt(5) < 2;
            lunges.add(lunge);
            // Past the halfway mark every third charge has a partner from across the ring
            if (i >= count / 2 && i % 3 == 2) {
                Lunge partner = new Lunge();
                partner.lock = lunge.lock;
                partner.hound = (lunge.hound + 1 + 2 * stage.random.nextInt(2)) % HOUNDS;
                partner.high = lunge.high;
                lunges.add(partner);
            }
        }
        float s = stage.size();
        for (int i = 0; i < HOUNDS; i++) {
            bodies[i] = bone();
            bodies[i].add(Lunar.box("light_blue_stained_glass", 0, 0, 0.2f, 0.8f * s, 0.75f * s, 1.1f * s));
            bodies[i].add(Lunar.box("blue_stained_glass", 0, -0.05f, -0.75f, 0.6f * s, 0.55f * s, 0.9f * s));
            bodies[i].add(Lunar.box("sea_lantern", 0, 0, 0.1f, 0.3f, 0.3f, 1.3f));
            for (int k = 0; k < 4; k++) {
                bodies[i].add(Lunar.box("white_stained_glass", 0, 0.45f + k * 0.02f, 0.5f - k * 0.38f, 0.14f, 0.45f - k * 0.06f, 0.2f).rotX(-0.5));
            }
            heads[i] = bone();
            heads[i].add(Lunar.box("light_blue_stained_glass", 0, 0.05f, 0, 0.62f, 0.6f, 0.6f));
            heads[i].add(Lunar.box("blue_stained_glass", 0, -0.08f, 0.5f, 0.34f, 0.3f, 0.55f));
            heads[i].add(Lunar.box("quartz_block", 0, -0.28f, 0.55f, 0.28f, 0.08f, 0.45f));
            for (int e = -1; e <= 1; e += 2) {
                heads[i].add(Lunar.box("redstone_block", e * 0.19f, 0.14f, 0.31f, 0.12f, 0.09f, 0.06f));
                heads[i].add(Lunar.box("white_stained_glass", e * 0.2f, 0.45f, -0.05f, 0.14f, 0.34f, 0.14f).rotZ(-e * 0.25));
            }
            for (int k = 0; k < 4; k++) {
                legs[i][k] = bone();
                legs[i][k].add(Lunar.box("blue_stained_glass", 0, -0.35f, 0, 0.2f, 0.75f, 0.24f));
                legs[i][k].add(Lunar.box("sea_lantern", 0, -0.75f, 0.08f, 0.24f, 0.14f, 0.34f));
            }
            tails[i] = bone();
            for (int k = 1; k <= 4; k++) {
                float w = 0.34f - k * 0.05f;
                tails[i].add(Lunar.box("light_blue_stained_glass", 0, k * 0.07f, -k * 0.3f, w, w, 0.36f));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int leaps(Lunge lunge) {
        return lunge.lock + stage.warn();
    }

    @Override
    public int duration() {
        return leaps(lunges.getLast()) + RUN + 20;
    }

    private float[] prowl(int hound, int t) {
        float a = Lunar.TAU * hound / HOUNDS + way * 0.018f * t;
        return new float[]{sin(a) * PROWL, cos(a) * PROWL};
    }

    private float[] along(Lunge lunge, int t) {
        float u = clamp01((t - leaps(lunge)) / (float) RUN);
        return new float[]{lerp(lunge.ax, lunge.bx, u), lerp(lunge.az, lunge.bz, u)};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Lunge lunge : lunges) {
            if (!lunge.aimed || t < leaps(lunge) || t > leaps(lunge) + RUN) continue;
            float[] p = along(lunge, t);
            if (lunge.high) hits.add(new Hit.Circle(p[0], p[1], 1.15f * stage.size(), 1.55f, 3.2f));
            else hits.add(new Hit.Circle(p[0], p[1], 0.9f * stage.size(), 0, 1.8f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        for (Lunge lunge : lunges) {
            if (t != lunge.lock || lunge.aimed) continue;
            float[] p = prowl(lunge.hound, t);
            float px = stage.target.pos.x, pz = stage.target.pos.z;
            float dx = px - p[0], dz = pz - p[1];
            float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
            lunge.ax = p[0];
            lunge.az = p[1];
            lunge.bx = px + dx / far * 7;
            lunge.bz = pz + dz / far * 7;
            lunge.aimed = true;
            replan();
            f.sound("entity.wolf.growl", p[0], 1, p[1], 3f, lunge.high ? 1.3f : 0.6f);
        }
        float grow = smooth(t / 18f);
        for (int i = 0; i < HOUNDS; i++) {
            Lunge mine = null;
            for (Lunge lunge : lunges) {
                if (lunge.hound == i && lunge.aimed && t >= lunge.lock && t <= leaps(lunge) + RUN + 14) mine = lunge;
            }
            float[] p = prowl(i, t);
            float heading = Lunar.TAU * i / HOUNDS + way * 0.018f * t + way * Lunar.PI / 2;
            float y = 1f, pitch = 0, stride = sin(t * 0.55 + i) * 0.6f;
            if (mine != null) {
                float face = Lunar.heading(mine.bx - mine.ax, mine.bz - mine.az);
                if (t < leaps(mine)) {
                    // Crouches and lifts its head: low for a charge, rearing back for a spring
                    p = new float[]{mine.ax, mine.az};
                    heading = face;
                    float wind = smooth((t - mine.lock) / 10f);
                    y = 1f - (mine.high ? 0.05f : 0.4f) * wind;
                    pitch = mine.high ? -0.55f * wind : 0.18f * wind;
                    stride = 0;
                    if (t % 3 == 0) {
                        int colour = mine.high ? Lunar.VIOLET : Lunar.FROST;
                        for (int k = 1; k < 14; k++) {
                            float u = k / 14f;
                            f.dust(colour, lerp(mine.ax, mine.bx, u), mine.high ? 2.1f : 0.2f, lerp(mine.az, mine.bz, u), 1, 0.05f, 1.3f);
                        }
                    }
                } else if (t <= leaps(mine) + RUN) {
                    p = along(mine, t);
                    heading = face;
                    float u = (t - leaps(mine)) / (float) RUN;
                    y = mine.high ? 1f + 2f * sin(Math.PI * Math.min(1, u * 1.1f)) : 0.9f;
                    pitch = mine.high ? -0.35f * cos(Math.PI * u) : 0;
                    stride = sin(t * 1.4) * 0.9f;
                    f.particle("SOUL_FIRE_FLAME", p[0], y, p[1], 8, 0.4f);
                } else {
                    // Trots back out to the ring
                    float u = smooth((t - leaps(mine) - RUN) / 14f);
                    float[] home = prowl(i, leaps(mine) + RUN + 14);
                    heading = Lunar.heading(home[0] - mine.bx, home[1] - mine.bz);
                    p = new float[]{lerp(mine.bx, home[0], u), lerp(mine.bz, home[1], u)};
                }
                if (t == leaps(mine)) {
                    f.sound(mine.high ? "entity.phantom.swoop" : "entity.ravager.attack", mine.ax, 1, mine.az, 3f, mine.high ? 0.7f : 1.4f);
                    if (mine.high) f.notice("Duck!", Lunar.VIOLET);
                }
            }
            float s = Math.max(0.01f, grow);
            f.bone(bodies[i]).at(p[0], y, p[1]).rotY(heading).rotX(pitch).scale(s);
            float hx = p[0] + sin(heading) * 1f * cos(pitch), hz = p[1] + cos(heading) * 1f * cos(pitch);
            float howl = mine != null && t < mine.lock + 12 ? -0.9f : 0;
            f.bone(heads[i]).at(hx, y + 0.35f - sin(pitch), hz).rotY(heading).rotX(pitch + howl).scale(s);
            f.bone(tails[i]).at(p[0] - sin(heading) * 1.1f, y + 0.1f, p[1] - cos(heading) * 1.1f)
                    .rotY(heading + sin(t * 0.3 + i) * 0.3f).rotX(pitch).scale(s);
            for (int k = 0; k < 4; k++) {
                float forward = k < 2 ? 0.55f : -0.85f, side = k % 2 == 0 ? 0.3f : -0.3f;
                float lx = p[0] + sin(heading) * forward + cos(heading) * side;
                float lz = p[1] + cos(heading) * forward - sin(heading) * side;
                f.bone(legs[i][k]).at(lx, y - 0.15f - sin(pitch) * forward, lz).rotY(heading)
                        .rotX(k == 0 || k == 3 ? stride : -stride).scale(s);
            }
        }
    }

    @Override
    protected int warningColour() {
        return Lunar.FROST;
    }
}
