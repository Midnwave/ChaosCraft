package com.blockforge.chaoscraft.modes.chain.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A ballista fires barbed bolts on chains through where you stand. Step off the line, and remember that each
 * chain stays stretched at ankle height afterwards: the next dodge may have to hop one.
 */
public class TriplineBolts extends Reflex {
    private static final float BACK = 9, LENGTHS = 12;
    private static final int LIE = 8;

    private int aim, linger;
    private int[] fire;
    private float[] angle;
    private float[][] line;
    private Bone ballista, head;
    private Bone[][] chains;
    private Bone[] barbs, pegs;

    @Override
    protected void build() {
        int shots = Math.round(stage.option("bolts"));
        aim = beat(20, 17);
        linger = Math.round(stage.option("linger-ticks"));
        int interval = beat(27, 20);
        fire = new int[shots];
        angle = new float[shots];
        line = new float[shots][];
        for (int i = 0; i < shots; i++) {
            fire[i] = stage.warn() + aim + i * interval;
            angle[i] = (float) (stage.random.nextDouble() * Math.PI * 2);
        }
        int pool = Math.min(shots, (linger + 8) / interval + 2);
        chains = new Bone[pool][];
        barbs = new Bone[pool];
        pegs = new Bone[pool];
        for (int i = 0; i < pool; i++) {
            chains[i] = rope((int) LENGTHS, 0.36f);
            barbs[i] = bone();
            Gear.box(barbs[i], "iron_block", 0, 0, 0, 0.2f, 0.2f, 1.1f);
            Gear.box(barbs[i], "netherite_block", 0, 0, 0.6f, 0.42f, 0.14f, 0.42f).rotY(Math.PI / 4);
            for (int s = -1; s <= 1; s += 2) {
                Gear.beam(barbs[i], "iron_block", 0, 0, 0.55f, s * 0.4f, 0, 0.05f, 0.1f);
            }
            pegs[i] = bone();
            Gear.stake(pegs[i], 0, 0, 0.8f);
        }
        ballista = bone();
        for (int s = -1; s <= 1; s += 2) {
            Gear.box(ballista, "dark_oak_log", s * 0.55f, 0.5f, -0.2f, 0.3f, 1.0f, 0.3f);
            Gear.box(ballista, "polished_blackstone", s * 0.85f, 0.35f, 0.1f, 0.2f, 0.7f, 0.7f).rotX(Math.PI / 4);
        }
        head = bone();
        Gear.box(head, "dark_oak_planks", 0, 1.15f, 0, 0.5f, 0.3f, 2.2f);
        for (int s = -1; s <= 1; s += 2) {
            Gear.beam(head, "iron_block", 0, 1.3f, 0.8f, s * 1.4f, 1.3f, 0.2f, 0.22f);
            Gear.beam(head, "iron_chain[axis=z]", s * 1.4f, 1.3f, 0.2f, 0, 1.35f, -0.7f, 0.16f);
        }
        Gear.box(head, "iron_block", 0, 1.38f, 0.5f, 0.14f, 0.14f, 1.4f);
    }

    @Override
    public int duration() {
        return fire[fire.length - 1] + Math.max(20, Math.min(linger, 60));
    }

    private boolean flying(int i, int t) {
        return line[i] != null && t >= fire[i] && t < fire[i] + 2;
    }

    private boolean laid(int i, int t) {
        return line[i] != null && t >= fire[i] + LIE && t < fire[i] + linger;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < fire.length; i++) {
            float[] l = line[i];
            if (flying(i, t)) hits.add(new Hit.Lane(l[0], l[1], l[2], l[3], 1.1f, 0, 2.2f));
            if (laid(i, t)) hits.add(new Hit.Lane(l[0], l[1], l[2], l[3], 0.3f, 0, 0.45f));
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        blank(f);
        int current = -1;
        for (int i = 0; i < fire.length; i++) {
            if (t == fire[i] - aim) {
                float[] to = ahead(aim + 1);
                float bx = to[0] - sin(angle[i]) * BACK, bz = to[1] - cos(angle[i]) * BACK;
                line[i] = new float[]{bx, bz, to[0] + sin(angle[i]) * 5, to[1] + cos(angle[i]) * 5};
                replan();
                f.sound("block.grindstone.use", bx, 1, bz, 2.5f, 0.6f);
            }
            if (t >= fire[i] - aim && t < fire[i] + 8) current = i;
            float[] l = line[i];
            if (l == null || t >= fire[i] + linger) continue;
            int slot = i % chains.length;
            if (t < fire[i]) {
                mark(f, t, new Hit.Lane(l[0], l[1], l[2], l[3], 1.1f, 0, 0.3f), 0xFF3020);
                if (t == fire[i] - 7) f.sound("item.crossbow.loading_end", l[0], 1.3f, l[1], 3f, 0.6f);
                continue;
            }
            float u = clamp01((t - fire[i] + 1) / 3f);
            float x = lerp(l[0], l[2], u), z = lerp(l[1], l[3], u);
            float drop = smooth((t - fire[i] - 2) / (float) (LIE - 2));
            float y = lerp(1.2f, 0.22f, drop);
            put(f, barbs[slot], x, y, z).rotY(angle[i]);
            stretch(f, chains[slot], l[0], y, l[1], x, y, z);
            put(f, pegs[slot], l[0], 0, l[1]);
            if (t == fire[i]) {
                f.sound("item.crossbow.shoot", l[0], 1.3f, l[1], 3f, 0.5f);
                f.sound("item.trident.throw", x, 1, z, 3f, 0.8f);
            }
            if (t == fire[i] + 2) f.sound("item.trident.hit_ground", l[2], 0.5f, l[3], 3f, 0.7f);
            if (t == fire[i] + LIE) f.sound("block.tripwire.attach", x, 0.3f, z, 2.5f, 0.7f);
            if (laid(i, t)) mark(f, t, new Hit.Lane(l[0], l[1], l[2], l[3], 0.3f, 0, 0.45f), 0xFF8800);
        }
        if (current >= 0 && line[current] != null) {
            float[] l = line[current];
            float rise = smooth((t - fire[current] + aim) / 5f);
            put(f, ballista, l[0], -1.5f * (1 - rise), l[1]).rotY(angle[current]);
            put(f, head, l[0], -1.5f * (1 - rise), l[1]).rotY(angle[current]);
        }
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (clear(t, me.pos.x, me.pos.z)) return Coach.NONE;
        float[] spot = nearest(me, (x, z) -> clear(t, x, z), 8);
        if (spot == null) return Coach.NONE;
        Coach go = Coach.run(spot[0], spot[1], "Off the line");
        if (me.air > 0.001f) return go;
        float dx = spot[0] - me.pos.x, dz = spot[1] - me.pos.z;
        float far = (float) Math.hypot(dx, dz);
        if (far < 0.05f) return go;
        // Hop any chain that lies between here and there, taking off a stride short of it
        for (int i = 0; i < fire.length; i++) {
            float[] l = line[i];
            if (!laid(i, t + 2)) continue;
            float now = fromLine(me.pos.x, me.pos.z, l[0], l[1], l[2], l[3]);
            boolean inTheWay = false;
            for (float step : new float[]{0.3f, 0.6f, 0.9f, 1.2f}) {
                float s = Math.min(step, far);
                inTheWay |= fromLine(me.pos.x + dx / far * s, me.pos.z + dz / far * s, l[0], l[1], l[2], l[3]) < 0.45f;
            }
            if (!inTheWay) continue;
            if (now >= 0.75f) return go.andJump().saying("Hop the chain");
            // Too close to clear it: step straight back from it first
            float lx = l[2] - l[0], lz = l[3] - l[1];
            float along = (float) Math.hypot(lx, lz);
            float nx = lz / along, nz = -lx / along;
            float side = (me.pos.x - l[0]) * nx + (me.pos.z - l[1]) * nz >= 0 ? 1 : -1;
            return Coach.run(me.pos.x + nx * side, me.pos.z + nz * side, "Hop the chain");
        }
        return go;
    }

    /** Away from every bolt on its way and every chain lying or about to. */
    private boolean clear(int t, float x, float z) {
        for (int i = 0; i < fire.length; i++) {
            float[] l = line[i];
            if (l == null || t >= fire[i] + linger) continue;
            float need = t < fire[i] + 2 ? 1.1f : 0.68f;
            if (fromLine(x, z, l[0], l[1], l[2], l[3]) < need) return false;
        }
        return true;
    }
}
