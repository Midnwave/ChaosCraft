package com.blockforge.chaoscraft.modes.freezingice.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.display.IceShapes.*;

/**
 * A chandelier of ice as big as a room. It swings over at head height, comes back scraping the floor,
 * and then drops from its chain and shatters into a ring.
 */
public class ColdChandelier extends ZoneScript {
    private static final float SPAN = 7, PIVOT = 11;
    private static final int LEAD = 36;

    private static final class Round {
        int start;
        float x, z, way, dropX, dropZ;
        boolean aimed, marked;
    }

    private Round[] rounds;
    private int swing;
    private float size;
    private Bone lamp, hanger, rim;
    private final Bone[] links = new Bone[3];

    @Override
    protected void build() {
        swing = Math.max(30, Math.round(44 / stage.speed()));
        size = clamp(stage.size(), 0.85f, 1.25f);
        rounds = new Round[Math.round(stage.option("rounds"))];
        for (int i = 0; i < rounds.length; i++) {
            rounds[i] = new Round();
            rounds[i].start = stage.warn() + i * period();
            rounds[i].way = (float) (stage.random.nextDouble() * Math.PI * 2);
        }

        lamp = bone();
        box(lamp, "packed_ice", 0, 1.3f * size, 0, 0.35f, 2.0f * size, 0.35f);
        ring(lamp, "packed_ice", 1.5f * size, 18, 0.24f, 0.22f, 0.6f * size);
        ring(lamp, "blue_ice", 1.0f * size, 14, 0.2f, 0.18f, 1.35f * size);
        ring(lamp, "packed_ice", 0.5f * size, 10, 0.16f, 0.14f, 2.0f * size);
        orb(lamp, "sea_lantern", 0, 0.45f * size, 0, 0.3f);
        for (int i = 0; i < 9; i++) {
            double a = Math.PI * 2 * i / 9;
            icicle(lamp, sin(a) * 1.5f * size, 0.55f * size, cos(a) * 1.5f * size, 0.55f * size, 0.24f);
            beam(lamp, "blue_ice", 0, 0.9f * size, 0, sin(a) * 1.45f * size, 0.62f * size, cos(a) * 1.45f * size, 0.1f);
            if (i % 3 == 0) {
                box(lamp, "soul_lantern", sin(a) * 1.5f * size, 0.95f * size, cos(a) * 1.5f * size, 0.32f, 0.4f, 0.32f)
                        .glow(0x55DDFF);
                icicle(lamp, sin(a) * 1.0f * size, 1.3f * size, cos(a) * 1.0f * size, 0.45f, 0.18f);
            }
        }
        for (int i = 0; i < 3; i++) bar(links[i] = bone(), "iron_chain[axis=z]", 0.7f);
        hanger = bone();
        ring(hanger, "dark_oak_log", 1.1f, 12, 0.35f, 0.35f, 0);
        box(hanger, "dark_oak_log", 0, 0, 0, 2.4f, 0.35f, 0.35f);
        box(hanger, "dark_oak_log", 0, 0, 0, 0.35f, 0.35f, 2.4f);
        for (int i = 0; i < 8; i++) icicle(hanger, sin(i * 0.8) * 1.1f, -0.1f, cos(i * 0.8) * 1.1f, 0.7f, 0.2f);
        rim = bone();
        IceShapes.rim(rim, 9.6f);
    }

    /** Ticks into a round at which each part begins: the high swing, the low one, and the drop. */
    private int low() {
        return LEAD + swing + 6;
    }

    private int drop() {
        return low() + swing + LEAD;
    }

    private int period() {
        return drop() + 30;
    }

    @Override
    public int duration() {
        return rounds[rounds.length - 1].start + drop() + 40;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    @Override
    protected int lead() {
        return 34;
    }

    /** Where the foot of the lamp is as it swings: {x, y, z}, or null while it is not swinging. */
    private float[] swinging(Round r, int into) {
        boolean high = into >= LEAD && into <= LEAD + swing;
        boolean back = into >= low() && into <= low() + swing;
        if (!high && !back) return null;
        float u = high ? -cos(Math.PI * (into - LEAD) / swing) : cos(Math.PI * (into - low()) / swing);
        float floor = high ? 1.58f + 3 * u * u : 0.1f + 3.6f * u * u;
        return new float[]{r.x + sin(r.way) * u * SPAN, floor, r.z + cos(r.way) * u * SPAN};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (Round r : rounds) {
            int into = t - r.start;
            if (r.aimed) {
                float[] at = swinging(r, into);
                if (at != null) hits.add(new Hit.Circle(at[0], at[2], 1.45f * size, at[1], at[1] + 2.2f));
            }
            if (!r.marked) continue;
            int since = into - drop();
            if (since >= 0 && since < 3) hits.add(new Hit.Circle(r.dropX, r.dropZ, 2.3f * size, 0, 3));
            float radius = 2.3f * size + (since - 2) * 0.34f;
            if (since >= 3 && radius < 12) hits.add(new Hit.Ring(r.dropX, r.dropZ, radius, 0.45f, 0, 0.6f));
        }
        return hits;
    }

    private float[] near(Actor prey, float most) {
        float x = prey.pos.x, z = prey.pos.z;
        float d = length(x, z);
        if (d > most) {
            x *= most / d;
            z *= most / d;
        }
        return new float[]{x, z};
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 20f)), 0);
        for (int i = 0; i < rounds.length; i++) {
            Round r = rounds[i];
            Actor prey = stage.actors.get(i % stage.actors.size());
            if (t == r.start) {
                float[] p = near(prey, 5);
                r.x = p[0];
                r.z = p[1];
                r.aimed = true;
                replan();
                f.sound("block.chain.step", r.x, 5, r.z, 4f, 0.5f);
                f.sound("block.bell.resonate", r.x, 6, r.z, 3f, 1.4f);
            }
            if (t == r.start + low() + swing) {
                float[] p = near(prey, 6);
                r.dropX = p[0];
                r.dropZ = p[1];
                r.marked = true;
                replan();
                f.sound("entity.breeze.inhale", r.dropX, 6, r.dropZ, 4f, 0.5f);
            }
        }

        // Which round is on show, and where its lamp is
        Round r = rounds[0];
        for (Round each : rounds) if (t >= each.start - 8) r = each;
        int into = t - r.start;
        float x, y, z, px, pz;
        boolean broken = false;
        if (into < LEAD) {
            float u = smooth(into / (float) LEAD);
            px = r.x;
            pz = r.z;
            x = r.x - sin(r.way) * SPAN * u;
            z = r.z - cos(r.way) * SPAN * u;
            y = 7 - (7 - 4.58f) * u;
        } else {
            px = r.x;
            pz = r.z;
            float[] at = swinging(r, into);
            if (at != null) {
                x = at[0];
                y = at[1];
                z = at[2];
                if (t % 3 == 0) frost(f, x, y + 0.3f, z, 8, 0.9f);
                if (Math.abs(into - LEAD - swing / 2) == 0 || into - low() - swing / 2 == 0) {
                    f.sound("entity.phantom.swoop", x, y, z, 4f, 0.5f);
                }
                if (into >= low() && y < 0.5f) f.particle("CRIT", x, 0.2f, z, 12, 1.0f);
            } else if (into < low()) {
                x = r.x + sin(r.way) * SPAN;
                z = r.z + cos(r.way) * SPAN;
                y = 4.58f;
            } else {
                float u = smooth((into - low() - swing) / 22f);
                px = lerp(r.x, r.dropX, u);
                pz = lerp(r.z, r.dropZ, u);
                x = lerp(r.x - sin(r.way) * SPAN, r.dropX, u);
                z = lerp(r.z - cos(r.way) * SPAN, r.dropZ, u);
                float fall = clamp01((into - drop() + 7) / 7f);
                y = lerp(3.7f, 6.5f, u) * (1 - fall * fall);
                broken = into > drop() + 3;
            }
        }
        float rise = smooth(t / 24f);
        y += 8 * (1 - rise);
        Frame.State body = f.bone(lamp).at(x, y, z).rotY(t * 0.05);
        if (broken) body.hide();
        f.bone(hanger).at(px, PIVOT + 6 * (1 - rise), pz).rotY(t * 0.01);
        for (int k = 0; k < 3; k++) {
            float a = k / 3f, b = (k + 1) / 3f;
            Frame.State link = stretch(f, links[k], lerp(px, x, a), lerp(PIVOT, y + 2.3f * size, a), lerp(pz, z, a),
                    lerp(px, x, b), lerp(PIVOT, y + 2.3f * size, b), lerp(pz, z, b));
            if (broken && k == 2) link.hide();
        }
        if (into == drop() && r.marked) {
            thud(f, r.dropX, r.dropZ);
            f.sound("block.glass.break", r.dropX, 1, r.dropZ, 5f, 0.4f);
            for (int k = 0; k < 10; k++) {
                double a = k * Math.PI / 5;
                shatter(f, r.dropX + sin(a) * 2, 0.6f, r.dropZ + cos(a) * 2);
            }
            chill(f, 5, r.dropX, r.dropZ, 4);
        }
        float radius = 2.3f * size + (into - drop() - 2) * 0.34f;
        if (r.marked && into >= drop() + 3 && radius < 12 && t % 2 == 0) {
            dustRing(f, r.dropX, r.dropZ, radius, 0xBFEFFF, 48);
        }
        if (t == 4) f.notice("Duck the high swing, leave the low one", 0x9FE8FF);
    }
}
