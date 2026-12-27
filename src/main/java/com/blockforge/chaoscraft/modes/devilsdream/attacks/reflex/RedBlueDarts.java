package com.blockforge.chaoscraft.modes.devilsdream.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * The devil plays darts with you. One red dart goes where you are going: move. A blue fistful falls all
 * round you and misses the middle: stop dead. Sometimes the colour changes as he lets go.
 */
final class RedBlueDarts extends ReflexHunt {
    private static final int SMALL = 10;

    private Bone hand, red, blue;
    private Bone[] rain;
    private boolean[] still, trick;
    private float[] angle;
    private int darts, aim, flight, cycle, first;
    private float tx, tz, hx, hz;

    @Override
    protected void build() {
        darts = count("throws");
        aim = span(18, 14);
        flight = span(stage.option("flight-ticks"), 14);
        cycle = aim + flight + 10;
        first = Math.max(2, stage.warn() - aim - flight);
        still = new boolean[darts];
        trick = new boolean[darts];
        angle = new float[darts];
        int flip = stage.random.nextInt(2);
        for (int i = 0; i < darts; i++) {
            still[i] = i < 2 ? (i + flip) % 2 == 0 : stage.random.nextInt(5) < 2;
            angle[i] = roll(0, TAU);
        }
        for (int left = Math.min(count("tricks"), darts - 1), tries = 0; left > 0 && tries < 100; tries++) {
            int i = 1 + stage.random.nextInt(darts - 1);
            if (!trick[i]) {
                trick[i] = true;
                left--;
            }
        }
        hand = bone();
        box(hand, "red_concrete", 0, 0, 0, 1.6f, 0.7f, 1.4f);
        for (int i = 0; i < 3; i++) {
            float x = -0.55f + 0.5f * i;
            box(hand, "red_concrete", x, 0.2f, 0.95f, 0.38f, 0.38f, 0.7f);
            box(hand, "red_concrete", x, -0.1f, 1.35f, 0.34f, 0.6f, 0.34f);
            box(hand, "black_concrete", x, -0.45f, 1.35f, 0.22f, 0.25f, 0.22f);
        }
        beam(hand, "red_concrete", -0.8f, -0.1f, 0.2f, -0.9f, -0.4f, 1.1f, 0.38f);
        box(hand, "black_wool", 0, 0, -1.5f, 1.3f, 1.0f, 1.8f);
        box(hand, "gold_block", 0, 0, -0.7f, 1.5f, 1.15f, 0.2f);
        red = dart("red_concrete", 1.5f);
        blue = dart("light_blue_concrete", 1.3f);
        rain = new Bone[SMALL];
        for (int i = 0; i < SMALL; i++) rain[i] = dart("light_blue_concrete", 0.75f);
        hold(Fence.circle(0, 0, 9));
    }

    /** A dart standing point down with its tip at the origin. */
    private Bone dart(String flights, float s) {
        Bone b = bone();
        box(b, "iron_block", 0, 0.3f * s, 0, 0.1f * s, 0.6f * s, 0.1f * s);
        box(b, "gold_block", 0, 0.85f * s, 0, 0.3f * s, 0.55f * s, 0.3f * s);
        box(b, "black_concrete", 0, 1.4f * s, 0, 0.14f * s, 0.6f * s, 0.14f * s);
        box(b, flights, 0, 1.95f * s, 0, 0.9f * s, 0.65f * s, 0.07f * s);
        box(b, flights, 0, 1.95f * s, 0, 0.07f * s, 0.65f * s, 0.9f * s);
        return b;
    }

    @Override
    public int duration() {
        return first + darts * cycle + 16;
    }

    private static float[] ringSpot(int k) {
        return k < 4 ? polar(k * PI / 2 + 0.4f, 1.7f) : polar((k - 4) * PI / 3, 3.3f);
    }

    @Override
    protected void step(int t, Frame f) {
        int i = Math.max(0, Math.min(darts - 1, (t - first) / cycle));
        int into = t - first - i * cycle;
        Actor prey = victim(i);
        if (into <= aim) {
            float[] spot = polar(angle[i], 9);
            float ease = clamp01(0.15f + Math.max(0, into) / 8f);
            hx = lerp(hx, prey.pos.x + spot[0], ease);
            hz = lerp(hz, prey.pos.z + spot[1], ease);
        }
        boolean shown = trick[i] && into < aim - 6 ? !still[i] : still[i];
        if (into >= 0 && trick[i] && into == aim - 6) {
            f.sound("entity.illusioner.mirror_move", hx, 5, hz, 4, 1.4f);
            f.particle("WITCH", hx, 5, hz, 25, 0.6f);
        }
        if (into == aim) {
            float[] spot = still[i] ? new float[]{prey.pos.x, prey.pos.z} : ahead(prey, flight, 8.5f);
            tx = spot[0];
            tz = spot[1];
            Hit zone = still[i]
                    ? new Hit.Sector(tx, tz, 0.9f, 7 * big(), -PI, PI, -1, 3)
                    : new Hit.Circle(tx, tz, 1.2f * big(), -1, 3);
            threats.addUnmarked(zone, t + flight, 3);
            f.sound("item.crossbow.shoot", hx, 5, hz, 4, still[i] ? 1.5f : 0.6f);
        }
        boolean flying = into >= aim && into < aim + flight + 8;
        if (flying) {
            if (still[i]) {
                outline(t, f, new Hit.Circle(tx, tz, 0.6f, 0, 3), 0x40A0FF);
                outline(t, f, new Hit.Circle(tx, tz, 3.8f, 0, 3), 0x40A0FF);
            } else {
                outline(t, f, new Hit.Circle(tx, tz, 1.2f * big(), 0, 3), 0xFF2020);
            }
        }
        float rise = -6 * (1 - smooth(t / 14f));
        float facing = bearing(hx, hz, prey.pos.x, prey.pos.z);
        float draw = into >= 0 && into < aim ? smooth(into / (float) aim) : 0;
        float back = draw * 1.2f;
        float ox = hx - sin(facing) * back, oz = hz - cos(facing) * back;
        put(f, hand, ox, 4.6f + rise, oz).rotY(facing);
        float u = clamp01((into - aim) / (float) flight);
        boolean held = into >= 0 && into < aim;
        float dx = ox + sin(facing) * 1.5f, dz = oz + cos(facing) * 1.5f;

        Frame.State one = f.bone(red);
        if (held && !shown) one.at(dx, 3.6f + rise, dz).rotY(facing).rotX(-1.2);
        else if (flying && !still[i]) {
            one.at(lerp(dx, tx, u), lerp(3.6f, 0, u * u) + sin(u * PI) * 2, lerp(dz, tz, u));
            if (u < 1) one.rotY(facing).rotX(-1.2 * (1 - u));
        } else one.hide();
        Frame.State other = f.bone(blue);
        if (held && shown) other.at(dx, 3.6f + rise, dz).rotY(facing).rotX(-1.2);
        else other.hide();
        for (int k = 0; k < SMALL; k++) {
            if (!flying || !still[i]) {
                f.bone(rain[k]).hide();
                continue;
            }
            float[] spot = ringSpot(k);
            float x = lerp(dx, tx + spot[0], u), z = lerp(dz, tz + spot[1], u);
            f.bone(rain[k]).at(x, lerp(3.6f, 0, u * u) + sin(u * PI) * 4, z);
        }
        if (into == aim + flight) {
            if (still[i]) {
                for (int k = 0; k < SMALL; k++) {
                    float[] spot = ringSpot(k);
                    f.particle("CRIT", tx + spot[0], 0.3f, tz + spot[1], 6, 0.4f);
                }
                f.sound("entity.arrow.hit", tx, 0.5f, tz, 4, 1.5f);
            } else {
                f.particle("EXPLOSION", tx, 0.5f, tz, 1, 0);
                f.particle("FLAME", tx, 0.4f, tz, 30, 0.7f);
                f.sound("item.trident.hit_ground", tx, 0.5f, tz, 5, 0.6f);
            }
        }
        if (held && t % 4 == 0) f.dust(shown ? 0x40A0FF : 0xFF2020, dx, 5, dz, 6, 0.4f, 1.4f);
        if (t == 4) f.notice("Red dart: move. Blue darts: stand dead still", 0xFF8080);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
