package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A missile is counting down in its silo. Its two launch keys are far apart and both must be struck
 * within a few seconds of each other to abort it, while the silo's flame jets sweep the floor.
 */
public class DeadMansKeys extends DoomScript {
    private static final float CZ = 4;
    private static final float OUT = 9;
    private static final int LOOK = 16;

    private final Bone[] consoles = new Bone[2];
    private final Bone[] levers = new Bone[2];
    private final Bone[] lamps = new Bone[5];
    private Bone silo, missile, jets, blast;
    private int rounds;
    private float[] turns;
    private int[][] struck;
    private boolean[] aborted;
    private float jetAngle;
    private final java.util.Map<Actor, Float> heights = new java.util.HashMap<>();
    private int now;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        turns = new float[rounds];
        struck = new int[rounds][];
        aborted = new boolean[rounds];
        for (int r = 0; r < rounds; r++) {
            turns[r] = Kit.PI / 2 + (r == 0 ? 0 : (stage.random.nextBoolean() ? 1 : -1) * (0.5f + stage.random.nextFloat() * 0.6f));
            struck[r] = new int[]{-1000, -1000};
        }
        jetAngle = stage.random.nextFloat() * Kit.TAU;

        for (int k = 0; k < 2; k++) {
            Bone console = bone();
            console.add(Kit.block("polished_blackstone", 0, 0.55f, 0, 1.6f, 1.1f, 0.9f));
            console.add(Kit.block("iron_block", 0, 1.15f, 0, 1.75f, 0.14f, 1.0f));
            console.add(Kit.block(k == 0 ? "red_concrete" : "blue_concrete", 0, 0.6f, -0.5f, 1.2f, 0.7f, 0.1f));
            console.add(Kit.block("black_stained_glass", 0, 1.75f, 0.35f, 1.3f, 0.9f, 0.1f).rotX(-0.3));
            console.add(Kit.block("iron_block", -0.95f, 1.2f, 0, 0.14f, 2.4f, 0.14f));
            console.add(Kit.block("redstone_block", -0.95f, 2.5f, 0, 0.3f, 0.3f, 0.3f).glow(0xFF3333));
            consoles[k] = console;
            Bone lever = bone();
            lever.add(Kit.block("iron_block", 0, 0.45f, 0, 0.14f, 0.9f, 0.14f));
            lever.add(Kit.block(k == 0 ? "red_concrete" : "blue_concrete", 0, 0.95f, 0, 0.45f, 0.3f, 0.3f)
                    .glow(k == 0 ? 0xFF2222 : 0x2255FF));
            levers[k] = lever;
        }
        silo = bone();
        for (int i = 0; i < 10; i++) {
            double a = Kit.TAU * i / 10;
            silo.add(Kit.block("polished_blackstone_bricks", sin(a) * 1.9f, 0.6f, cos(a) * 1.9f, 1.3f, 1.2f, 0.6f).rotY(a));
            silo.add(Kit.block(i % 2 == 0 ? "yellow_concrete" : "black_concrete", sin(a) * 1.9f, 1.3f, cos(a) * 1.9f, 1.3f, 0.2f, 0.7f).rotY(a));
        }
        missile = bone();
        missile.add(Kit.block("white_concrete", 0, 2.2f, 0, 1.4f, 4.4f, 1.4f));
        missile.add(Kit.block("white_concrete", 0, 2.2f, 0, 1.38f, 4.38f, 1.38f).rotY(Math.PI / 4));
        missile.add(Kit.block("red_concrete", 0, 4.8f, 0, 1.1f, 0.9f, 1.1f).rotY(Math.PI / 4));
        missile.add(Kit.block("red_concrete", 0, 5.55f, 0, 0.6f, 0.7f, 0.6f));
        missile.add(Kit.block("black_concrete", 0, 3.0f, 0, 1.55f, 0.35f, 1.55f));
        for (int i = 0; i < 4; i++) {
            double a = Math.PI / 2 * i;
            missile.add(Kit.block("iron_block", sin(a) * 1.0f, 0.7f, cos(a) * 1.0f, 0.14f, 1.4f, 0.9f).rotY(a));
        }
        for (int i = 0; i < lamps.length; i++) {
            lamps[i] = bone();
            lamps[i].add(Kit.block("shroomlight", 0, 0, 0, 0.55f, 0.55f, 0.55f).glow(0xFF8800));
        }
        jets = bone();
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < 7; i++) {
                float d = side * (4.3f + i * 1.25f);
                jets.add(Kit.block("orange_stained_glass", 0, 0.3f, d, 0.55f, 0.55f, 1.25f));
                jets.add(Kit.block(i % 2 == 0 ? "magma_block" : "shroomlight", 0, 0.2f, d, 0.3f, 0.3f, 0.6f).rotZ(i));
            }
            jets.add(Kit.block("netherite_block", 0, 0.35f, side * 3.6f, 0.7f, 0.7f, 0.6f));
        }
        blast = bone();
        Kit.ball(blast, "orange_stained_glass", 4, 0);
        Kit.ball(blast, "yellow_stained_glass", 2.6f, 0);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, CZ, 11);
    }

    private int count() {
        return Math.max(110, ticks(stage.option("countdown-ticks")));
    }

    private int starts(int r) {
        return Math.max(1, stage.warn() - 10) + r * (count() + 20);
    }

    private int launches(int r) {
        return starts(r) + count();
    }

    @Override
    public int duration() {
        return launches(rounds - 1) + 24;
    }

    private float[] console(int r, int k) {
        float a = turns[r] + k * Kit.PI;
        return new float[]{sin(a) * OUT, CZ + cos(a) * OUT};
    }

    private int current(int t) {
        int r = 0;
        while (r < rounds - 1 && t >= starts(r + 1)) r++;
        return r;
    }

    private int window() {
        int window = Math.round(stage.option("key-window"));
        // One player alone has to cross from key to key, so gets longer
        return stage.actors.size() > 1 ? window : Math.max(window, 110);
    }

    @Override
    public void onStrike(String id, Actor by) {
        if (!id.startsWith("key")) return;
        int r = current(now);
        int k = id.charAt(3) - '0';
        struck[r][k] = now;
        if (Math.abs(struck[r][0] - struck[r][1]) <= window()) aborted[r] = true;
    }

    private boolean turning(int k, int r, int t) {
        return t - struck[r][k] < window();
    }

    @Override
    protected void draw(int t, Frame f) {
        now = t;
        int r = current(t);
        float rise = smooth((t - starts(r)) / 12f);
        float appear = smooth(t / 14f);
        put(f, silo, 0, -2 * (1 - appear), CZ);
        float left = clamp01((launches(r) - t) / (float) count());
        boolean gone = !aborted[r] && t >= launches(r);
        Frame.State bird = put(f, missile, 0, aborted[r] ? -5 * smooth((t - Math.max(struck[r][0], struck[r][1])) / 16f)
                : -3.5f + (1 - left) * 3.5f, CZ).rotY(t * 0.01);
        if (gone) bird.hide();
        for (int i = 0; i < lamps.length; i++) {
            double a = Kit.TAU * i / lamps.length + t * 0.02;
            Frame.State lamp = put(f, lamps[i], sin(a) * 2.7f, 2.6f, CZ + cos(a) * 2.7f);
            if (aborted[r] || gone || left * lamps.length <= i || t < starts(r)) lamp.hide();
        }
        for (int k = 0; k < 2; k++) {
            float[] at = console(r, k);
            float facing = turns[r] + k * Kit.PI;
            put(f, consoles[k], at[0], -2.8f * (1 - rise), at[1]).rotY(facing);
            boolean down = turning(k, r, t) || aborted[r];
            put(f, levers[k], at[0] - sin(facing) * 0.1f, 1.2f - 2.8f * (1 - rise), at[1] - cos(facing) * 0.1f)
                    .rotY(facing).rotZ(down ? 1.3f : -0.4f);
            if (t >= starts(r) + 12 && t < launches(r) && !aborted[r] && !turning(k, r, t)) {
                f.target("key" + k, at[0], 1.3f + ground, at[1], 0.7f);
            }
            if (struck[r][k] == t - 1) {
                sound(f, "block.lever.click", at[0], at[1], 3f, 0.6f);
                sound(f, "block.note_block.chime", at[0], at[1], 3f, aborted[r] ? 1.8f : 1f);
            }
            if (turning(k, r, t) && !aborted[r] && t % 6 == 0) {
                sound(f, "block.note_block.hat", at[0], at[1], 2f, 2f);
                dust(f, k == 0 ? 0xFF3333 : 0x3366FF, at[0], 2.8f, at[1], 10, 0.4f, 2f);
            }
        }

        // The sweeping jets
        if (t >= stage.warn()) jetAngle += Math.min(0.04f, 0.03f * stage.speed()) * (r % 2 == 0 ? 1 : -1);
        // A moment to see where the jets are before they light
        boolean burning = t >= Math.max(stage.warn(), starts(r) + 24) && !aborted[r] && t < launches(r);
        boolean priming = !aborted[r] && t >= starts(r) && t < starts(r) + 24;
        Frame.State flame = put(f, jets, 0, 0, CZ).rotY(jetAngle);
        if (!burning && !(priming && t % 6 < 3)) flame.hide();
        if (priming && t % 4 == 0) {
            for (int side = 0; side < 2; side++) f.warn(Kit.lane(0, CZ, jetAngle + side * Math.PI, 3.9f, 12, 0.6f, 0, 0.6f), 0xFF7711);
        }
        if (burning) {
            for (int side = -1; side <= 1; side += 2) {
                double a = jetAngle + (side < 0 ? Math.PI : 0);
                f.hit(Kit.lane(0, CZ, a, 3.9f, 12.5f, 0.5f, 0, 0.6f));
                if (t % 4 == 0) f.warn(Kit.lane(0, CZ, a + (r % 2 == 0 ? 0.35 : -0.35), 3.9f, 11, 0.6f, 0, 0.6f), 0xFF7711);
                if (t % 2 == 0) burst(f, "SMALL_FLAME", sin(a) * 7, 0.5f, CZ + cos(a) * 7, 8, 1.4f);
            }
        }
        if (t >= stage.warn()) f.hit(new Hit.Circle(0, CZ, 2.4f, 0, 4));

        if (t == starts(r)) {
            sound(f, "block.note_block.didgeridoo", 0, CZ, 4f, 0.5f);
            sound(f, "block.iron_door.close", 0, CZ, 4f, 0.5f);
            f.notice("Strike both keys to abort the launch!", 0xFF5555);
        }
        int until = launches(r) - t;
        if (!aborted[r] && until > 0 && t > starts(r) && t % (until < 40 ? 5 : 20) == 0) {
            sound(f, "block.note_block.bit", 0, CZ, 4f, until < 40 ? 1.8f : 1f);
        }
        if (aborted[r] && t == Math.max(struck[r][0], struck[r][1]) + 1) {
            f.notice("Launch aborted!", 0x66FF66);
            sound(f, "block.beacon.deactivate", 0, CZ, 4f, 1.2f);
        }
        Frame.State boom = put(f, blast, 0, 2, CZ);
        int after = t - launches(r);
        if (gone && after < 12) boom.scale(0.5f + after / 4f).rotY(t * 0.2);
        else boom.hide();
        if (!aborted[r] && after >= 0 && after < 3) f.hit(new Hit.Circle(0, CZ, 24, 0, 6));
        if (!aborted[r] && after == 0) {
            sound(f, "entity.generic.explode", 0, CZ, 4f, 0.4f);
            sound(f, "entity.lightning_bolt.thunder", 0, CZ, 4f, 0.6f);
            burst(f, "EXPLOSION_EMITTER", 0, 2, CZ, 10, 6);
            burst(f, "FLASH", 0, 4, CZ, 3, 2);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        int r = current(t);
        if (t < starts(r) || aborted[r] || t >= launches(r)) {
            if (me.distanceXZ(0, CZ) >= 4.5f) return Coach.NONE;
            float[] out = swung(me, 0);
            return Coach.run(out[0], out[1], "Away from the silo");
        }
        // Two players take a key each and hold it; alone, run from one to the other
        boolean pair = stage.actors.size() > 1;
        int mine = pair && me.id.equals(stage.actors.get(1).id) ? 1 : 0;
        int want = !pair && turning(mine, r, t) ? 1 - mine : mine;
        if (!pair && turning(want, r, t)) return pace(t, me, me.pos.x, me.pos.z, "Hold here");
        float[] at = console(r, want);
        // Go round the silo rather than through it
        float x = at[0], z = at[1];
        float dx = x - me.pos.x, dz = z - me.pos.z;
        float length = dx * dx + dz * dz;
        float u = length < 0.01f ? 0 : Math.max(0, Math.min(1, ((0 - me.pos.x) * dx + (CZ - me.pos.z) * dz) / length));
        float nx = me.pos.x + dx * u, nz = me.pos.z + dz * u;
        float near = (float) Math.hypot(nx, nz - CZ);
        if (near < 3.6f && u > 0.02f && u < 0.98f) {
            float ox = near < 0.1f ? dz / (float) Math.sqrt(length) : nx / near;
            float oz = near < 0.1f ? -dx / (float) Math.sqrt(length) : (nz - CZ) / near;
            x = ox * 4.6f;
            z = CZ + oz * 4.6f;
        }
        return pace(t, me, x, z, "Strike your key!").striking("key" + want);
    }

    /** Runs for the spot, choosing when to hop the jets and which way to drift while in the air. */
    private Coach pace(int t, Actor me, float x, float z, String tip) {
        float turn = current(t) % 2 == 0 ? 0.9f : -0.9f;
        float[] against = swung(me, -turn);
        float[] along = swung(me, turn);
        float far = Math.max(0.1f, (float) Math.hypot(me.pos.x, me.pos.z - CZ));
        float[][] ways = {{x, z, Sim.SPRINT}, {x, z, 0}, {against[0], against[1], Sim.SPRINT}, {along[0], along[1], Sim.SPRINT},
                {me.pos.x * 9 / far, CZ + (me.pos.z - CZ) * 9 / far, Sim.SPRINT}};
        boolean aloft = me.air > 0.001f;
        float before = heights.getOrDefault(me, 0f);
        heights.put(me, me.air);
        int best = -1;
        float[] go = ways[0];
        boolean hop = false;
        // Every plan of walking on (or waiting), hopping after so many ticks, and drifting while up
        for (int walk : new int[]{0, 1, 4}) {
            for (int after = -1; after <= 10; after++) {
                for (int drift = 0; drift < ways.length; drift++) {
                    int lasts = lasts(t, me, ways[walk], ways[drift], aloft ? -1 : after, x, z, before);
                    if (lasts <= best) continue;
                    best = lasts;
                    hop = !aloft && after == 0;
                    go = aloft || hop ? ways[drift] : ways[walk];
                }
            }
        }
        Coach move = go[2] == 0 ? new Coach(null, null, false, false, false, "Wait for it!")
                : new Coach(go[0], go[1], false, false, true, tip);
        return hop ? move.andJump() : move;
    }

    /** A spot further round the silo, far enough out that the straight way there misses it. */
    private float[] swung(Actor me, float turn) {
        float out = Math.max(4.4f, (float) Math.hypot(me.pos.x, me.pos.z - CZ));
        float to = (float) Math.atan2(me.pos.x, me.pos.z - CZ) + turn;
        return new float[]{sin(to) * out, CZ + cos(to) * out};
    }

    /** Ticks a player stays clear of the jets and the silo following one such plan. */
    private int lasts(int t, Actor me, float[] walk, float[] drift, int after, float goalX, float goalZ, float before) {
        float x = me.pos.x, z = me.pos.z, air = me.air;
        // How fast they are rising or falling, from where they were a tick ago
        float rise = air > 0 ? (air - before - 0.08f) * 0.98f : 0;
        float rate = Math.min(0.04f, 0.03f * stage.speed()) * (current(t) % 2 == 0 ? 1 : -1);
        for (int k = 0; k < LOOK; k++) {
            boolean jump = k == after && air <= 0.001f;
            float[] way = air > 0.001f || jump ? drift : walk;
            float dx = way[0] - x, dz = way[1] - z;
            float far = (float) Math.hypot(dx, dz);
            if (far > 1e-4f) {
                x += dx / far * Math.min(way[2], far);
                z += dz / far * Math.min(way[2], far);
            }
            if (jump) rise = 0.42f;
            if (rise != 0 || air > 0) {
                air = Math.max(0, air + rise);
                rise = air == 0 ? 0 : (rise - 0.08f) * 0.98f;
            }
            if (t + k < Math.max(stage.warn(), starts(current(t)) + 24)) continue;
            float d = (float) Math.hypot(x, z - CZ);
            if (d < 2.8f) return k * 1000;
            if (air >= 0.62f || d < 3.35f) continue;
            double slack = Math.asin(Math.min(1, 0.6 / d));
            double off = wrap(Math.atan2(x, z - CZ) - (jetAngle + rate * (k + 1)));
            if (Math.abs(off) < slack || Math.abs(Math.abs(off) - Math.PI) < slack) return k * 1000;
        }
        return LOOK * 1000 - (int) (10 * Math.hypot(x - goalX, z - goalZ));
    }

    @Override
    public int immunityTicks() {
        return 16;
    }
}
