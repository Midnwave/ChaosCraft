package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A black hole opens in the floor and pulls, while wreckage spirals down into it. When it has eaten
 * enough it implodes and bursts: run against the pull, then jump the ring. It opens three times over.
 */
final class EventHorizon extends ZoneScript {
    private static final float YARD = 9.5f, HOLE = 2.3f;
    private static final int DEBRIS = 8;
    private static final float BURST_SPEED = 0.55f;
    private static final String[] WRECK = {"cobbled_deepslate", "tuff", "crying_obsidian", "packed_ice", "purpur_block"};

    private Bone hole, disc, lens;
    private final Bone[] debris = new Bone[DEBRIS];
    private final Bone[] ring = new Bone[24];
    private int openings, pullTicks, cycle;
    private float[][] centre;
    private float[] spin, offset;
    private boolean[] aimed;

    @Override
    protected void build() {
        openings = Math.round(stage.option("openings"));
        pullTicks = Math.max(70, Math.round(stage.option("pull-ticks") / stage.speed()));
        cycle = stage.warn() + pullTicks + 40;
        centre = new float[openings][2];
        aimed = new boolean[openings];
        spin = new float[openings];
        offset = new float[openings];
        for (int i = 0; i < openings; i++) {
            spin[i] = (stage.random.nextBoolean() ? 1 : -1) * 0.033f * Math.min(1.2f, stage.speed());
            offset[i] = stage.random.nextFloat() * Lunar.TAU;
        }
        float s = stage.size();
        hole = bone();
        Lunar.orb(hole, "black_concrete", 1.3f * s, 0, 0.7f, 0);
        Lunar.ghosts(hole, Shapes.disc("black_concrete", HOLE * s, 0.1f, 0.05f, 4));
        disc = bone();
        for (int i = 0; i < 30; i++) {
            float a = Lunar.TAU * i / 30 * 2;
            float r = (1.6f + i * 0.07f) * s;
            disc.add(Lunar.box(i % 3 == 0 ? "shroomlight" : i % 3 == 1 ? "magenta_stained_glass" : "purple_stained_glass",
                    sin(a) * r, 0.5f + (i % 2) * 0.12f, cos(a) * r, 0.9f, 0.1f, 0.3f).rotY(a));
        }
        lens = bone();
        Lunar.ghosts(lens, Shapes.ring("sea_lantern", 1.7f * s, 20, 0.14f, 0.14f, 0));
        for (int i = 0; i < DEBRIS; i++) {
            debris[i] = bone();
            String block = WRECK[i % WRECK.length];
            debris[i].add(Lunar.box(block, 0, 0, 0, 0.9f * s, 0.7f * s, 0.8f * s).rotY(i).rotX(i * 0.7f));
            debris[i].add(Lunar.box(WRECK[(i + 2) % WRECK.length], 0.35f, 0.3f, 0.2f, 0.5f * s, 0.5f * s, 0.5f * s).rotZ(i));
            debris[i].add(Lunar.box(block, -0.4f, -0.2f, -0.25f, 0.4f * s, 0.55f * s, 0.4f * s).rotY(i * 2));
        }
        for (int i = 0; i < ring.length; i++) ring[i] = Lunar.link(bone(), "purple_stained_glass", 0.4f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, YARD);
    }

    private int opens(int i) {
        return i * cycle + stage.warn();
    }

    private int bursts(int i) {
        return opens(i) + pullTicks;
    }

    @Override
    public int duration() {
        return bursts(openings - 1) + 40;
    }

    private float[] debrisAt(int opening, int i, int t) {
        float since = t - opens(opening);
        // Each piece falls inward round and round, then starts again from the rim
        float u = (since / 62f + i / (float) DEBRIS) % 1;
        float r = lerp(9.5f, 0.8f, u);
        float a = offset[opening] + Lunar.TAU * i * 4 / DEBRIS + since * spin[opening];
        return new float[]{centre[opening][0] + sin(a) * r, centre[opening][1] + cos(a) * r};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int o = 0; o < openings; o++) {
            if (!aimed[o]) continue;
            float cx = centre[o][0], cz = centre[o][1];
            if (t >= opens(o) && t < bursts(o)) {
                hits.add(new Hit.Circle(cx, cz, HOLE * stage.size(), 0, 3));
                for (int i = 0; i < DEBRIS; i++) {
                    float[] p = debrisAt(o, i, t);
                    hits.add(new Hit.Circle(p[0], p[1], 0.7f * stage.size(), 0, 2.2f));
                }
            }
            float r = (t - bursts(o) - 4) * BURST_SPEED;
            if (t >= bursts(o) + 4 && r < 20) hits.add(new Hit.Ring(cx, cz, r, 0.6f, 0, 0.6f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        int now = Math.min(openings - 1, t / cycle);
        if (t == now * cycle && !aimed[now]) {
            // Opens a few strides off, on the side with the most room
            float px = stage.target.pos.x, pz = stage.target.pos.z;
            float a = Math.hypot(px, pz) > 1.5 ? Lunar.heading(-px, -pz) : offset[now];
            centre[now][0] = px + sin(a) * 5;
            centre[now][1] = pz + cos(a) * 5;
            aimed[now] = true;
            replan();
            f.sound("block.end_portal.spawn", centre[now][0], 1, centre[now][1], 1f, 0.5f);
        }
        float cx = centre[now][0], cz = centre[now][1];
        boolean pulling = t >= opens(now) && t < bursts(now);
        float grow = smooth((t - now * cycle) / Math.max(10f, stage.warn()));
        float crush = smooth((t - bursts(now) + 16) / 16f);
        float gone = smooth((t - bursts(now) - 4) / 6f);
        float scale = grow * (1 + crush * 0.5f * sin(t * 1.5f)) * (1 - gone);
        f.bone(hole).at(cx, 0, cz).scale(Math.max(0.01f, scale));
        f.bone(disc).at(cx, 0, cz).rotY(t * spin[now] * 4).scale(Math.max(0.01f, grow * (1 - crush * 0.6f) * (1 - gone)));
        f.bone(lens).at(cx, 0.7f, cz).rotY(t * 0.11).rotX(0.5).scale(Math.max(0.01f, scale));
        for (int i = 0; i < DEBRIS; i++) {
            Frame.State rock = f.bone(debris[i]);
            if (!pulling) {
                rock.hide();
                continue;
            }
            float[] p = debrisAt(now, i, t);
            rock.at(p[0], 0.8f + 0.3f * sin(t * 0.2f + i), p[1]).rotY(t * 0.2 + i).rotX(t * 0.13);
            if (t % 3 == 0) f.particle("PORTAL", p[0], 1, p[1], 3, 0.3f);
        }
        if (pulling && (t - opens(now)) % 5 == 0) {
            // A tug toward the hole from wherever the player is
            for (Actor actor : stage.actors) {
                float dx = cx - actor.pos.x, dz = cz - actor.pos.z;
                float far = Math.max(0.5f, (float) Math.hypot(dx, dz));
                f.push(actor.pos.x, actor.pos.z, 0.2f, dx / far * 0.14f, 0, dz / far * 0.14f);
            }
        }
        float burst = (t - bursts(now) - 4) * BURST_SPEED;
        for (int i = 0; i < ring.length; i++) {
            Frame.State piece = f.bone(ring[i]);
            if (t < bursts(now) + 4 || burst > 18) {
                piece.hide();
                continue;
            }
            float a = Lunar.TAU * i / ring.length, b = Lunar.TAU * (i + 1) / ring.length;
            Lunar.stretch(piece, cx + sin(a) * burst, 0.3f, cz + cos(a) * burst, cx + sin(b) * burst, 0.3f, cz + cos(b) * burst);
        }
        if (pulling && t % 16 == 0) f.sound("block.portal.ambient", cx, 1, cz, 1.6f, 0.5f);
        if (t == bursts(now) - 20) {
            f.notice("It is collapsing: jump the ring!", Lunar.VIOLET);
            f.sound("entity.warden.sonic_charge", cx, 1, cz, 3f, 0.8f);
        }
        if (t == bursts(now) + 4) {
            f.sound("entity.generic.explode", cx, 1, cz, 4f, 0.5f);
            f.particle("EXPLOSION_EMITTER", cx, 1, cz, 1, 0);
            f.particle("REVERSE_PORTAL", cx, 1, cz, 80, 1.5f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t >= duration()) return Coach.NONE;
        int now = Math.min(openings - 1, t / cycle);
        float wx = me.pos.x, wz = me.pos.z;
        if (aimed[now] && t < bursts(now)) {
            float dx = me.pos.x - centre[now][0], dz = me.pos.z - centre[now][1];
            float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
            if (far < 6) {
                wx = centre[now][0] + dx / far * 6;
                wz = centre[now][1] + dz / far * 6;
            }
        }
        boolean pulled = aimed[now] && t >= opens(now) && t < bursts(now);
        float cx = centre[now][0], cz = centre[now][1];
        Lunar.Flow pull = (x, z) -> {
            if (!pulled) return new float[]{0, 0};
            float far = Math.max(0.5f, (float) Math.hypot(cx - x, cz - z));
            return new float[]{(cx - x) / far * 0.07f, (cz - z) / far * 0.07f};
        };
        return Lunar.plan(this::at, t, me, fence(t), wx, wz, pull, "Get away from the hole");
    }

    @Override
    protected int warningColour() {
        return Lunar.VIOLET;
    }
}
