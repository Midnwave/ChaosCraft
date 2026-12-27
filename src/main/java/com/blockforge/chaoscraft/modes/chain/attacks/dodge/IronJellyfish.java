package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * An iron jellyfish drifts after its prey, dragging two rings of chain tentacles that turn and squeeze
 * in and out. Weave between them as it passes over.
 */
public class IronJellyfish extends DodgeScript {
    private static final int TENTACLES = 12;
    /** One more hangs from the very middle, so standing under it is no shelter. */
    private static final int ALL = TENTACLES + 1;
    private static final int ACTIVE = 220;
    private static final float HEIGHT = 6;

    private final Bone[] tentacles = new Bone[ALL];
    private Bone bell;
    private float cx, cz;
    private int way = 1;

    @Override
    protected void build() {
        float size = stage.size();
        cz = 9 * size;
        way = stage.random.nextBoolean() ? 1 : -1;

        bell = bone();
        for (int ring = 0; ring < 4; ring++) {
            double up = Math.PI / 2 * ring / 4;
            float radius = 4.6f * size * cos(up);
            for (Part part : Shapes.ring(ring == 0 ? "crying_obsidian" : "iron_block", radius, 20 - ring * 3,
                    0.3f, 0.7f, 2.6f * size * sin(up))) {
                bell.add(part.ghost());
            }
        }
        bell.add(Part.box("sea_lantern", 0, 2.6f * size, 0, size, 0.6f, size).glow(0x66E0FF).ghost());
        bell.add(Part.box("sea_lantern", 0, 0.6f, 0, 0.9f * size, 0.9f * size, 0.9f * size).rotY(Math.PI / 4).ghost());

        for (int i = 0; i < ALL; i++) {
            tentacles[i] = bone();
            float length = HEIGHT - 0.2f;
            float thick = i == TENTACLES ? 0.5f : 0.3f;
            for (int k = 0; k < 5; k++) {
                tentacles[i].add(Part.box("iron_chain[axis=y]", 0, 0.2f + length * (k + 0.5f) / 5, 0,
                        thick, length / 5 * 1.02f, thick));
            }
            tentacles[i].add(Part.box("pointed_dripstone[vertical_direction=down]", 0, 0.35f, 0, 0.6f, 0.6f, 0.6f).ghost());
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 8 * stage.size());
    }

    @Override
    public int duration() {
        return stage.warn() + ACTIVE + 16;
    }

    /** How far out of its usual radius the ring is squeezed: between 0.75 and 1.35. */
    private float pulse(int t) {
        return 1.05f + 0.3f * sin(Math.PI * 2 * Math.max(0, t - stage.warn()) * stage.speed() / 80);
    }

    /** Where a tentacle is, relative to the middle. */
    private float[] offset(int i, int t) {
        if (i == TENTACLES) return new float[]{0, 0};
        boolean inner = i < TENTACLES / 2;
        double a = Math.PI * 2 * (i % (TENTACLES / 2)) / (TENTACLES / 2) + (inner ? 0 : Math.PI / 6)
                + way * (inner ? 1 : -1) * 0.02 * stage.speed() * Math.max(0, t - stage.warn());
        float radius = (inner ? 2.2f : 4.6f) * stage.size() * pulse(t);
        return new float[]{sin(a) * radius, cos(a) * radius};
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        boolean live = t >= warn && t < warn + ACTIVE;
        if (live) {
            float dx = stage.target.pos.x - cx;
            float dz = stage.target.pos.z - cz;
            float distance = (float) Math.hypot(dx, dz);
            float drift = 0.07f * stage.speed();
            if (distance > drift) {
                cx += dx / distance * drift;
                cz += dz / distance * drift;
            }
        }
        float rise = smooth(t / (warn * 0.7f));
        float lift = 10 * (1 - rise) + 10 * smooth((t - warn - ACTIVE) / 14f);
        float breath = pulse(t);

        f.bone(bell).at(cx, HEIGHT + lift + 0.3f * sin(t * 0.12), cz).rotY(way * t * 0.01)
                .scale(0.8f + breath * 0.2f, 1.6f - breath * 0.5f, 0.8f + breath * 0.2f);
        for (int i = 0; i < ALL; i++) {
            float[] off = offset(i, t);
            Frame.State state = f.bone(tentacles[i]).at(cx + off[0], lift, cz + off[1]);
            if (live) state.danger();
            if (live && (t + i) % 8 == 0) f.particle("ELECTRIC_SPARK", cx + off[0], 0.2f, cz + off[1], 3, 0.15f);
        }
        if (t == 0) f.sound("entity.phantom.ambient", cx, HEIGHT, cz, 3f, 0.5f);
        if (live && (t - warn) % 40 == 0) f.sound("block.conduit.ambient", cx, HEIGHT, cz, 3f, 0.7f);
        if (live && t % 9 == 0) f.sound("block.chain.step", cx, 1, cz, 2f, 0.7f);
    }

    @Override
    public int immunityTicks() {
        return 16;
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Where the tentacles will be over the next moment, assuming it keeps coming this way
        int ahead = 16;
        float[][][] soon = new float[ahead][ALL][];
        float x = cx, z = cz;
        for (int k = 0; k < ahead; k++) {
            float dx = me.pos.x - x;
            float dz = me.pos.z - z;
            float distance = (float) Math.hypot(dx, dz);
            float drift = 0.07f * stage.speed();
            if (t + k >= stage.warn() && distance > drift) {
                x += dx / distance * drift;
                z += dz / distance * drift;
            }
            for (int i = 0; i < ALL; i++) {
                float[] off = offset(i, t + k);
                soon[k][i] = new float[]{x + off[0], z + off[1]};
            }
        }
        float limit = 8 * stage.size() - 0.4f;
        float[] spot = nearest(me, (px, pz) -> Math.hypot(px, pz) <= limit && clearWalk(me, px, pz, soon, 0.85f), 4);
        if (spot == null) spot = nearest(me, (px, pz) -> Math.hypot(px, pz) <= limit && clearWalk(me, px, pz, soon, 0.65f), 4);
        return spot == null ? Coach.NONE : Coach.run(spot[0], spot[1], "Weave between the chains");
    }

    /** Can the player walk there, and stand there, without meeting a tentacle? */
    private static boolean clearWalk(Actor me, float x, float z, float[][][] soon, float margin) {
        float px = me.pos.x;
        float pz = me.pos.z;
        for (float[][] step : soon) {
            float dx = x - px;
            float dz = z - pz;
            float distance = (float) Math.hypot(dx, dz);
            if (distance > Sim.SPRINT) {
                px += dx / distance * Sim.SPRINT;
                pz += dz / distance * Sim.SPRINT;
            } else {
                px = x;
                pz = z;
            }
            for (float[] tentacle : step) {
                float ox = px - tentacle[0];
                float oz = pz - tentacle[1];
                if (ox * ox + oz * oz < margin * margin) return false;
            }
        }
        return true;
    }
}
