package com.blockforge.chaoscraft.modes.corruption.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Loose pointers ricochet round a box. Each sticks to the wall a moment, finds you, and flies straight
 * through where you are standing to the far side.
 */
public class StrayPointer extends Quick {
    private static final float HALF = 5;

    private int orbs, bounces, length;
    private float radius, pace;
    /** Per orb: the tick it next picks a way, where it is, and the flight it is on. */
    private int[] next, left, leaves, lands;
    private float[][] from, to;
    private Bone walls;
    private Bone[] balls, spikes, paths;

    @Override
    protected void build() {
        orbs = Math.round(stage.option("orbs"));
        bounces = Math.round(stage.option("bounces"));
        radius = stage.option("orb-radius") * stage.size();
        pace = Math.max(0.2f, Math.min(0.42f, 0.3f * stage.speed()));
        next = new int[orbs];
        left = new int[orbs];
        leaves = new int[orbs];
        lands = new int[orbs];
        from = new float[orbs][];
        to = new float[orbs][];
        for (int i = 0; i < orbs; i++) {
            next[i] = Math.max(2, stage.warn() - notice()) + i * 24;
            left[i] = bounces;
            int side = stage.random.nextInt(4);
            float along = (stage.random.nextFloat() - 0.5f) * 8;
            from[i] = new float[]{side < 2 ? (side == 0 ? -HALF : HALF) : along, side < 2 ? along : (side == 2 ? -HALF : HALF)};
        }
        length = next[orbs - 1] + bounces * (notice() + (int) Math.ceil(HALF * 2.9f / pace)) + 16;
        walls = bone();
        for (int i = 0; i <= 10; i++) {
            float c = -5.3f + i * 1.06f;
            for (int s = -1; s <= 1; s += 2) {
                walls.add(box("iron_bars", c, 0.6f, s * 5.45f, 1.0f, 1.2f, 0.1f));
                walls.add(box("iron_bars", s * 5.45f, 0.6f, c, 0.1f, 1.2f, 1.0f));
                walls.add(box("purple_concrete", c, 1.3f, s * 5.45f, 1.06f, 0.14f, 0.2f));
                walls.add(box("purple_concrete", s * 5.45f, 1.3f, c, 0.2f, 0.14f, 1.06f));
            }
        }
        balls = new Bone[orbs];
        spikes = new Bone[orbs];
        paths = new Bone[orbs];
        String[] colours = {"magenta", "cyan", "yellow"};
        for (int i = 0; i < orbs; i++) {
            balls[i] = bone();
            for (Part part : Shapes.orb("crying_obsidian", 0.55f)) balls[i].add(part.ghost());
            spikes[i] = bone();
            for (int k = 0; k < 6; k++) {
                float x = k == 0 ? 1 : k == 1 ? -1 : 0, y = k == 2 ? 1 : k == 3 ? -1 : 0, z = k == 4 ? 1 : k == 5 ? -1 : 0;
                spikes[i].add(beam(colours[i] + "_concrete", x * 0.3f, y * 0.3f, z * 0.3f, x * 1.0f, y * 1.0f, z * 1.0f, 0.16f));
            }
            paths[i] = make(box(colours[i] + "_stained_glass", 0, 0.06f + i * 0.02f, 0.5f, 0.3f, 0.05f, 1));
        }
        yard(Fence.box(0, 0, HALF, HALF));
    }

    @Override
    public int duration() {
        return length;
    }

    private float[] where(int i, int t) {
        if (to[i] == null) return from[i];
        float u = clamp01((t - leaves[i]) / (float) Math.max(1, lands[i] - leaves[i]));
        return new float[]{lerp(from[i][0], to[i][0], u), lerp(from[i][1], to[i][1], u)};
    }

    private void launch(int i, int t) {
        if (to[i] != null) from[i] = to[i];
        float x = from[i][0], z = from[i][1];
        float dx = px() - x, dz = pz() - z;
        float far = (float) Math.hypot(dx, dz);
        if (far < 1.5f) {
            dx = -x;
            dz = -z;
            far = (float) Math.max(0.1, Math.hypot(dx, dz));
        }
        dx /= far;
        dz /= far;
        // On to whichever wall that line meets
        float reach = 30;
        if (Math.abs(dx) > 1e-4f) {
            float d = ((dx > 0 ? HALF : -HALF) - x) / dx;
            if (d > 0.5f) reach = Math.min(reach, d);
        }
        if (Math.abs(dz) > 1e-4f) {
            float d = ((dz > 0 ? HALF : -HALF) - z) / dz;
            if (d > 0.5f) reach = Math.min(reach, d);
        }
        if (reach > 20) reach = far;
        to[i] = new float[]{x + dx * reach, z + dz * reach};
        leaves[i] = t + notice();
        lands[i] = leaves[i] + Math.max(1, (int) Math.ceil(reach / pace));
        for (int k = leaves[i]; k <= lands[i]; k++) {
            float[] p = where(i, k);
            plan(k, 1, new Hit.Circle(p[0], p[1], radius, 0, FULL));
        }
        next[i] = lands[i] + 1;
    }

    @Override
    protected void paint(int t, Frame f) {
        pose(f, walls).at(0, -1.6f * (1 - smooth(t / 14f)), 0);
        for (int i = 0; i < orbs; i++) {
            if (t == next[i] && left[i] > 0) {
                left[i]--;
                launch(i, t);
                f.sound("block.respawn_anchor.charge", from[i][0], 1, from[i][1], 2f, 1.8f);
            }
            boolean done = left[i] == 0 && to[i] != null && t > lands[i] + 4;
            f.bone(paths[i]).hide();
            if (done || t < Math.max(2, stage.warn() - notice()) + i * 24) {
                hide(f, balls[i], spikes[i]);
                continue;
            }
            float[] p = where(i, t);
            boolean waiting = to[i] != null && t < leaves[i];
            float shake = waiting ? sin(t * 3.3f) * 0.08f : 0;
            float s = radius / 0.9f;
            pose(f, balls[i]).at(p[0] + shake, 1.1f, p[1]).rotY(t * 0.3f).rotX(t * 0.17f).scale(s);
            pose(f, spikes[i]).at(p[0] + shake, 1.1f, p[1]).rotY(t * -0.22f).rotZ(t * 0.19f).scale(s * 0.9f);
            f.prop("orb" + i, "end_crystal", p[0], 0.5f, p[1], 0, 0.5f);
            if (waiting) {
                float way = towards(from[i][0], from[i][1], to[i][0], to[i][1]);
                pose(f, paths[i]).at(from[i][0], 0, from[i][1]).rotY(way)
                        .scale(1, 1, dist(from[i][0], from[i][1], to[i][0], to[i][1]));
            } else if (t % 2 == 0) {
                f.particle("REVERSE_PORTAL", p[0], 1.1f, p[1], 6, 0.3f);
            }
            if (to[i] != null && t == leaves[i]) {
                f.sound("item.trident.riptide_3", p[0], 1, p[1], 1.2f, 1.5f);
            }
            if (to[i] != null && t == lands[i]) {
                f.sound("block.amethyst_block.chime", p[0], 1, p[1], 2.5f, 0.6f);
                f.particle("ELECTRIC_SPARK", p[0], 1.1f, p[1], 14, 0.4f);
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
