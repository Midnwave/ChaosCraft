package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import org.joml.Vector3f;

/**
 * Lights out in the prison yard. Watchtowers sweep it with searchlights and a red one hunts you down:
 * stay in the dark, or put a crate between you and the tower.
 */
public class Searchlights extends DodgeScript {
    private static final float HALF = 9, TOWER = 10.5f, LAMP = 8;
    private static final float STRIDE = 0.8f;
    private static final int[][] MOVES = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final float[][] CRATES = {{5, 0}, {-5, 0}, {0, 5}, {0, -5}};

    private final Bone[] lamps = new Bone[4], beams = new Bone[4], pools = new Bone[4], towers = new Bone[4];
    private final Bone[] crates = new Bone[4];
    private final Vector3f[] eyes = new Vector3f[4];
    private final float[][] path = new float[3][4]; // speed x, speed z, phase x, phase z
    private float radius, chase, hx, hz;
    private int corner;

    @Override
    protected void build() {
        radius = 1.8f * Math.min(1.3f, stage.size());
        // Capped, so the lights never sweep faster than anyone can run
        float pace = Math.min(1.2f, stage.speed());
        chase = stage.option("hunter-speed") * pace;
        corner = stage.random.nextInt(4);
        hx = x(corner) * 7;
        hz = z(corner) * 7;
        for (int i = 0; i < 3; i++) {
            path[i][0] = (0.024f + stage.random.nextFloat() * 0.008f) * pace;
            path[i][1] = (0.015f + stage.random.nextFloat() * 0.007f) * pace;
            path[i][2] = stage.random.nextFloat() * 6.283f;
            path[i][3] = stage.random.nextFloat() * 6.283f;
        }
        for (int i = 0; i < 4; i++) {
            eyes[i] = new Vector3f(x(i) * TOWER, LAMP, z(i) * TOWER);
            towers[i] = bone();
            for (int a = -1; a <= 1; a += 2) {
                for (int b = -1; b <= 1; b += 2) {
                    IronWorks.beam(towers[i], "dark_oak_log", a * 1.2f, 0, b * 1.2f, a * 0.8f, 6.8f, b * 0.8f, 0.35f);
                }
                IronWorks.beam(towers[i], "iron_block", a * 1.1f, 1, -1.1f, a * 0.9f, 4.5f, 0.9f, 0.15f);
                IronWorks.beam(towers[i], "iron_block", -1.1f, 1, a * 1.1f, 0.9f, 4.5f, a * 0.9f, 0.15f);
            }
            IronWorks.box(towers[i], "dark_oak_planks", 0, 6.95f, 0, 2.4f, 0.3f, 2.4f);
            IronWorks.box(towers[i], "polished_blackstone", 0, 9.3f, 0, 2.7f, 0.3f, 2.7f);
            lamps[i] = bone();
            IronWorks.box(lamps[i], "iron_block", 0, 0, 0, 0.9f, 0.9f, 1.0f);
            IronWorks.box(lamps[i], i == corner ? "redstone_block" : "sea_lantern", 0, 0, 0.55f, 0.65f, 0.65f, 0.15f)
                    .glow(i == corner ? 0xFF3030 : 0xFFF0B0);
            beams[i] = bone();
            IronWorks.box(beams[i], i == corner ? "red_stained_glass" : "yellow_stained_glass", 0, 0, 0.5f, 0.18f, 0.18f, 1);
            pools[i] = bone();
            IronWorks.disc(pools[i], i == corner ? "red_stained_glass" : "yellow_stained_glass", radius, 0.05f, 0.06f);
            IronWorks.ring(pools[i], i == corner ? "redstone_block" : "ochre_froglight", radius, 16, 0.14f, 0.08f, 0.1f);
        }
        for (int i = 0; i < 4; i++) {
            crates[i] = bone();
            IronWorks.box(crates[i], "barrel", 0, 0.8f, 0, 1.7f, 1.6f, 1.7f);
            IronWorks.box(crates[i], "spruce_planks", 0, 2.1f, 0, 1.5f, 1.0f, 1.5f).rotY(0.3);
            IronWorks.box(crates[i], "iron_block", 0, 1.6f, 0, 1.8f, 0.12f, 1.8f);
        }
        rail(fence(0));
    }

    private static int x(int corner) {
        return corner == 0 || corner == 1 ? 1 : -1;
    }

    private static int z(int corner) {
        return corner == 0 || corner == 3 ? 1 : -1;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, HALF, HALF);
    }

    @Override
    public int duration() {
        return stage.warn() + Math.round(stage.option("active-ticks")) + 10;
    }

    @Override
    public boolean givesCover(Bone bone) {
        for (Bone crate : crates) {
            if (bone == crate) return true;
        }
        return false;
    }

    /** Where light i points on a tick; the hunter's spot is wherever it has got to. */
    private float[] spot(int i, int t) {
        if (i == corner) return new float[]{hx, hz};
        float[] p = path[i < corner ? i : i - 1];
        return new float[]{6.8f * sin(p[0] * t + p[2]), 6.8f * sin(p[1] * t + p[3])};
    }

    @Override
    protected void frame(int t, Frame f) {
        int warn = stage.warn();
        boolean live = t >= warn && t < duration() - 10;
        float rise = smooth(t / (warn * 0.6f));
        if (live) {
            float dx = stage.target.pos.x - hx;
            float dz = stage.target.pos.z - hz;
            float d = (float) Math.hypot(dx, dz);
            if (d > 0.01f) {
                hx += dx / d * Math.min(d, chase);
                hz += dz / d * Math.min(d, chase);
            }
        }
        for (int i = 0; i < 4; i++) {
            f.bone(towers[i]).at(x(i) * TOWER, -10 * (1 - rise), z(i) * TOWER);
            float[] p = spot(i, t);
            float y = LAMP - 10 * (1 - rise);
            float dx = p[0] - eyes[i].x;
            float dz = p[1] - eyes[i].z;
            float flat = (float) Math.hypot(dx, dz);
            double yaw = Math.atan2(dx, dz);
            double pitch = Math.atan2(y, flat);
            f.bone(lamps[i]).at(eyes[i].x, y, eyes[i].z).rotY(yaw).rotX(pitch);
            Frame.State beam = f.bone(beams[i]).at(eyes[i].x, y, eyes[i].z).rotY(yaw).rotX(pitch)
                    .scale(1, 1, (float) Math.hypot(flat, y));
            Frame.State pool = f.bone(pools[i]).at(p[0], 0, p[1]);
            if (t < warn * 0.6f || t >= duration() - 10) {
                beam.hide();
                pool.hide();
                continue;
            }
            if (live) f.hit(new Hit.Gaze(eyes[i], p[0], p[1], radius));
            if (t % 5 == 0) f.particle("END_ROD", p[0], 0.3f, p[1], 3, radius * 0.6f);
            if (i == corner && t % 14 == 0) f.sound("block.note_block.bit", p[0], 1, p[1], 3f, 0.6f);
        }
        for (int i = 0; i < 4; i++) f.bone(crates[i]).at(CRATES[i][0], -3 * (1 - rise), CRATES[i][1]);
        if (t == 0) f.sound("block.iron_door.close", 0, 3, 0, 3f, 0.5f);
        if (t == (int) (warn * 0.6f)) {
            f.sound("block.respawn_anchor.set_spawn", 0, 3, 0, 3f, 0.6f);
            f.notice("Keep out of the light: the red one hunts you", 0xFF6040);
        }
        if (t % 60 == 30) f.sound("block.bell.resonate", 0, 4, 0, 2f, 0.7f);
    }

    @Override
    public int immunityTicks() {
        return 18;
    }

    /** Is a spot unlit k ticks from now, the lamps then pointing at these places? */
    private boolean dark(float px, float pz, float[][] lights, int k, float margin) {
        for (int i = 0; i < 4; i++) {
            float dx = px - lights[i][0];
            float dz = pz - lights[i][1];
            float d = (float) Math.sqrt(dx * dx + dz * dz);
            // The red one heads your way, but turns with you, so only its near future counts
            if (i == corner) d -= chase * Math.min(k, 18);
            if (d <= radius + margin) return false;
        }
        return true;
    }

    private float[][] lights(int t) {
        float[][] lights = new float[4][];
        for (int i = 0; i < 4; i++) lights[i] = spot(i, t);
        return lights;
    }

    /** Looks a few seconds ahead for a way through the dark, one three-tick stride at a time. */
    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn() - 24) return Coach.NONE;
        // With room to spare first; failing that, anything at all that stays unlit
        int best = way(me, t, 0.35f);
        if (best < 0) best = way(me, t, 0.02f);
        if (best < 0) return escape(me, t);
        if (best == 0) return Coach.go(me.pos.x, me.pos.z, "Hold still in the dark");
        return Coach.run(me.pos.x + MOVES[best][0] * STRIDE, me.pos.z + MOVES[best][1] * STRIDE, "Slip between the lights");
    }

    /** Caught in the light: make for whichever side is furthest from all of them. */
    private Coach escape(Actor me, int t) {
        float[][] lights = lights(t + 6);
        float bestX = 0;
        float bestZ = 0;
        float best = -1e9f;
        for (int a = 0; a < 16; a++) {
            float x = Math.max(1 - HALF, Math.min(HALF - 1, me.pos.x + sin(a * Math.PI / 8) * 1.7f));
            float z = Math.max(1 - HALF, Math.min(HALF - 1, me.pos.z + cos(a * Math.PI / 8) * 1.7f));
            float room = 9;
            for (float[] light : lights) room = Math.min(room, (float) Math.hypot(x - light[0], z - light[1]));
            if (room > best) {
                best = room;
                bestX = x;
                bestZ = z;
            }
        }
        return Coach.run(bestX, bestZ, "Get out of the light");
    }

    /** The first stride of the best way through the next few seconds, or -1 when there is none. */
    private int way(Actor me, int t, float margin) {
        final int span = 12; // strides either way that the search may wander
        int size = span * 2 + 1;
        int[] first = new int[size * size]; // the first stride of the way to each square
        boolean[] here = new boolean[size * size];
        here[span * size + span] = true;
        int best = -1;
        for (int step = 1; step <= 18; step++) {
            boolean[] next = new boolean[size * size];
            int[] from = new int[size * size];
            boolean any = false;
            // The k-th move is made against where the lamps point on tick t + k - 1
            float[][] soon = lights(t + step * 3 - 3);
            float[][] then = lights(t + step * 3 - 1);
            for (int i = 0; i < size; i++) {
                for (int j = 0; j < size; j++) {
                    if (!here[i * size + j]) continue;
                    for (int m = 0; m < MOVES.length; m++) {
                        int a = i + MOVES[m][0];
                        int b = j + MOVES[m][1];
                        if (a < 0 || b < 0 || a >= size || b >= size || next[a * size + b]) continue;
                        float px = me.pos.x + (a - span) * STRIDE;
                        float pz = me.pos.z + (b - span) * STRIDE;
                        if (m != 0 && (Math.abs(px) > HALF - 0.1f || Math.abs(pz) > HALF - 0.1f)) continue;
                        if (!dark(px, pz, then, step * 3, margin) || !dark(px, pz, soon, step * 3 - 2, margin)
                                || !dark(px, pz, lights(t + step * 3 - 2), step * 3 - 1, margin)) continue;
                        next[a * size + b] = true;
                        from[a * size + b] = step == 1 ? m : first[i * size + j];
                        any = true;
                    }
                }
            }
            if (!any) break;
            here = next;
            first = from;
            float bestScore = -1e9f;
            for (int c = 0; c < here.length; c++) {
                if (!here[c]) continue;
                float px = me.pos.x + (c / size - span) * STRIDE;
                float pz = me.pos.z + (c % size - span) * STRIDE;
                // Prefer open floor: a corner is where the red light traps people
                float score = Math.min(7, (float) Math.hypot(px - hx, pz - hz)) - 0.7f * (float) Math.hypot(px, pz)
                        - 0.1f * (float) Math.hypot(px - me.pos.x, pz - me.pos.z);
                if (score > bestScore) {
                    bestScore = score;
                    best = first[c];
                }
            }
        }
        return best;
    }
}