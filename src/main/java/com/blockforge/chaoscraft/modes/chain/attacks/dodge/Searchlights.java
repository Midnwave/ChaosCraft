package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import org.joml.Vector3f;


/**
 * Lights out in the prison yard. Watchtowers sweep it with searchlights and a red one hunts you down:
 * stay in the dark, or put a crate between you and the tower.
 */
public class Searchlights extends DodgeScript {
    private static final float HALF = 9, TOWER = 10.5f, LAMP = 8;
    // Three ticks at a run, so the way it plans is the way it walks
    private static final float STRIDE = 3 * Sim.SPRINT;
    private static final int[][] MOVES = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};
    private static final float[][] CRATES = {{5, 0}, {-5, 0}, {0, 5}, {0, -5}};

    private final Bone[] lamps = new Bone[4], beams = new Bone[4], pools = new Bone[4], towers = new Bone[4];
    private final Bone[] crates = new Bone[4];
    private final Vector3f[] eyes = new Vector3f[4];
    private final float[][] path = new float[3][4]; // speed x, speed z, phase x, phase z
    private float radius, chase, hx, hz;
    private int corner, strideFrom;
    private Coach stride;

    @Override
    protected void build() {
        radius = 1.8f * Math.min(1.3f, stage.size());
        // Capped, so the lights never sweep faster than anyone can run
        float pace = Math.min(1.2f, stage.speed());
        chase = stage.option("hunter-speed") * pace;
        corner = stage.random.nextInt(4);
        // It starts near enough the middle to reach any corner of the yard, even at its slowest
        hx = x(corner) * 3;
        hz = z(corner) * 3;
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

    private float[][] lights(int t) {
        float[][] lights = new float[4][];
        for (int i = 0; i < 4; i++) lights[i] = spot(i, t);
        return lights;
    }

    /** Looks a few seconds ahead for a way through the dark, one three-tick stride at a time. */
    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn() - 24) return Coach.NONE;
        // A stride once started is seen through: it was checked for all three of its ticks
        if (stride != null && t > strideFrom && t < strideFrom + 3) return stride;
        // With room to spare first; failing that, anything at all that stays unlit
        int best = way(me, t, 0.3f);
        if (best < 0) best = way(me, t, 0.02f);
        strideFrom = t;
        if (best < 0) {
            stride = null;
            return escape(me, t);
        }
        if (best == 0) return stride = Coach.go(me.pos.x, me.pos.z, "Hold still in the dark");
        return stride = Coach.run(me.pos.x + MOVES[best][0] * STRIDE, me.pos.z + MOVES[best][1] * STRIDE,
                "Slip between the lights");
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

    /** Does a crate stand between tower l and someone on this spot? A little smaller than the real crate. */
    private boolean shaded(int l, float x, float z) {
        for (float[] crate : CRATES) {
            // The barrel below, and the heart of the smaller crate on top of it
            if (crosses(eyes[l], x, z, crate, 0.75f, 1.55f) || crosses(eyes[l], x, z, crate, 0.5f, 2.4f)) return true;
        }
        return false;
    }

    /** Whether the line from an eye to a chest passes through a box standing on the floor. */
    private static boolean crosses(Vector3f eye, float x, float z, float[] at, float half, float high) {
        float dx = x - eye.x, dy = 1.08f - eye.y, dz = z - eye.z;
        float a = (at[0] - half - eye.x) / dx, b = (at[0] + half - eye.x) / dx;
        float enter = Math.max(0, Math.min(a, b)), leave = Math.min(1, Math.max(a, b));
        a = (at[1] - half - eye.z) / dz;
        b = (at[1] + half - eye.z) / dz;
        enter = Math.max(enter, Math.min(a, b));
        leave = Math.min(leave, Math.max(a, b));
        a = -eye.y / dy;
        b = (high - eye.y) / dy;
        return Math.max(enter, Math.min(a, b)) <= Math.min(leave, Math.max(a, b));
    }

    /**
     * The first stride of the best way through the next few seconds, or -1 when there is none. Each square
     * remembers where the red light would be by then, because where it goes depends on where you go.
     */
    private int way(Actor me, int t, float margin) {
        final int span = 18, size = span * 2 + 1; // strides either way that the search may wander
        float[] redX = new float[size * size], redZ = new float[size * size];
        int[] first = new int[size * size]; // the first stride of the way to each square
        boolean[] here = new boolean[size * size];
        int start = span * size + span, best = -1;
        here[start] = true;
        redX[start] = hx;
        redZ[start] = hz;
        float reach = (radius + margin) * (radius + margin);
        for (int step = 0; step < 18; step++) {
            float[][][] lamps = {lights(t + step * 3), lights(t + step * 3 + 1), lights(t + step * 3 + 2)};
            float[] nextX = new float[size * size], nextZ = new float[size * size], room = new float[size * size];
            int[] from = new int[size * size];
            boolean[] next = new boolean[size * size];
            boolean any = false;
            for (int cell = 0; cell < here.length; cell++) {
                if (!here[cell]) continue;
                for (int m = 0; m < MOVES.length; m++) {
                    int i = cell / size + MOVES[m][0], j = cell % size + MOVES[m][1];
                    if (i < 0 || j < 0 || i >= size || j >= size) continue;
                    float endX = me.pos.x + (i - span) * STRIDE, endZ = me.pos.z + (j - span) * STRIDE;
                    if (m != 0 && (Math.abs(endX) > HALF - 0.1f || Math.abs(endZ) > HALF - 0.1f)) continue;
                    float x = endX - MOVES[m][0] * STRIDE, z = endZ - MOVES[m][1] * STRIDE;
                    float lx = redX[cell], lz = redZ[cell];
                    boolean lit = false;
                    for (int k = 0; k < 3 && !lit; k++) {
                        x += MOVES[m][0] * STRIDE / 3;
                        z += MOVES[m][1] * STRIDE / 3;
                        if (t + step * 3 + k < stage.warn()) continue;
                        float dx = x - lx, dz = z - lz;
                        float d = (float) Math.sqrt(dx * dx + dz * dz);
                        if (d > 0.01f) {
                            float go = Math.min(d, chase) / d;
                            lx += dx * go;
                            lz += dz * go;
                        }
                        for (int l = 0; l < 4 && !lit; l++) {
                            float ex = x - (l == corner ? lx : lamps[k][l][0]);
                            float ez = z - (l == corner ? lz : lamps[k][l][1]);
                            lit = ex * ex + ez * ez <= reach && !shaded(l, x, z);
                        }
                    }
                    if (lit) continue;
                    int to = i * size + j;
                    float away = (float) Math.hypot(endX - lx, endZ - lz);
                    if (next[to] && room[to] >= away) continue;
                    next[to] = true;
                    any = true;
                    room[to] = away;
                    nextX[to] = lx;
                    nextZ[to] = lz;
                    from[to] = step == 0 ? m : first[cell];
                }
            }
            if (!any) break;
            here = next;
            first = from;
            redX = nextX;
            redZ = nextZ;
            float bestScore = -1e9f;
            for (int c = 0; c < here.length; c++) {
                if (!here[c]) continue;
                float px = me.pos.x + (c / size - span) * STRIDE;
                float pz = me.pos.z + (c % size - span) * STRIDE;
                // Stay in open floor with the red light a way off; against a wall there is less room
                float score = Math.min(7, room[c]) - 0.6f * (float) Math.hypot(px, pz)
                        - 0.1f * (float) Math.hypot(px - me.pos.x, pz - me.pos.z)
                        - 2f * (Math.max(0, Math.abs(px) - 6) + Math.max(0, Math.abs(pz) - 6));
                if (score > bestScore) {
                    bestScore = score;
                    best = first[c];
                }
            }
        }
        return best;
    }
}