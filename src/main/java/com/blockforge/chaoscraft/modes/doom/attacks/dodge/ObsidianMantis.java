package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The Obsidian Mantis, a blade of black glass. Its scythes cross, it pounces, it flashes the false eyes on its
 * wings and it reaps at head height. Its job: it springs out of reach and leaves copies of itself on the floor,
 * each with a scythe up. Only one raises the same scythe as the mantis: break that one.
 */
final class ObsidianMantis extends DoomFiend {
    private static final float UP = 9;
    private static final float RING = 6;
    private static final float STAND = 3.2f;

    private final float[][] copies = new float[4][2];
    private final float[] facing = new float[4];
    private int count, right, rounds, needed, shown, nextShard, shardLands, side;
    private final float[] shard = new float[2];
    private int broken = -1, brokeAt;
    private Bone[][] doubles;
    private Bone falling;

    @Override
    public String model() {
        return "cc_do_glass_mantis";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("slash", 1.0f, 2.8f), new Move("lunge", 1.6f, 2.8f),
                new Move("stare", 1.4f, 3.2f), new Move("reap", 0.95f, 3.2f));
    }

    @Override
    protected float reach(String kind) {
        return switch (kind) {
            case "lunge" -> 7;
            case "stare" -> 6;
            default -> 4;
        };
    }

    @Override
    protected float jobSeconds() {
        // Walking to a copy takes as long as it takes, however fast the beast is
        return (80 + Math.round(stage.option("rounds")) * 100) * speed / 20f;
    }

    @Override
    protected String task() {
        return "Break the copy that raises the same scythe as the mantis!";
    }

    @Override
    protected void blocks() {
        doubles = new Bone[4][3];
        for (int c = 0; c < 4; c++) {
            Bone body = bone();
            for (int sx = -1; sx <= 1; sx += 2) {
                body.add(Kit.block("black_stained_glass", sx * 0.75f, 0.65f, 0.35f, 0.16f, 1.3f, 0.16f));
                body.add(Kit.block("black_stained_glass", sx * 0.75f, 0.65f, -0.75f, 0.16f, 1.3f, 0.16f));
                body.add(Kit.block("crying_obsidian", sx * 0.27f, 2.98f, 0.82f, 0.22f, 0.22f, 0.14f));
            }
            body.add(Kit.block("tinted_glass", 0, 1.45f, -0.75f, 0.75f, 0.6f, 1.45f));
            body.add(Kit.block("tinted_glass", 0, 2.05f, 0.2f, 0.55f, 1.15f, 0.55f));
            body.add(Kit.block("obsidian", 0, 2.9f, 0.5f, 0.72f, 0.42f, 0.5f));
            doubles[c][0] = body;
            // 1: its right scythe raised, 2: its left
            for (int k = 1; k <= 2; k++) {
                float up = k == 1 ? -1 : 1, down = -up;
                Bone arms = bone();
                arms.add(Kit.block("obsidian", up * 0.6f, 2.75f, 0.35f, 0.22f, 1.0f, 0.22f));
                arms.add(Kit.block("obsidian", up * 0.85f, 3.55f, 0.45f, 0.22f, 0.9f, 0.22f));
                arms.add(Kit.block("purple_stained_glass", up * 0.95f, 4.05f, 0.85f, 0.18f, 0.24f, 1.1f));
                arms.add(Kit.block("obsidian", down * 0.5f, 2.0f, 0.55f, 0.2f, 0.85f, 0.2f));
                arms.add(Kit.block("purple_stained_glass", down * 0.5f, 1.6f, 0.95f, 0.16f, 0.2f, 0.85f));
                doubles[c][k] = arms;
            }
        }
        falling = bone();
        falling.add(Kit.block("obsidian", 0, 0, 0, 0.3f, 1.1f, 0.3f).rotY(0.5));
        falling.add(Kit.block("purple_stained_glass", 0, 0, 0, 0.6f, 0.6f, 0.2f).rotY(1.3));
    }

    // ---- moves ----

    @Override
    protected void aimed(Act act) {
        act.spots = act.kind.equals("lunge")
                ? new float[][]{{x, z}, inside(act.aim[0], act.aim[1], 2.5f)} : new float[][]{{x, z}};
    }

    private float[] sprung(Act act, float u) {
        float k = smooth((u - 1.0f) / 0.6f);
        return new float[]{lerp(act.spots[0][0], act.spots[1][0], k), lerp(act.spots[0][1], act.spots[1][1], k)};
    }

    /** One scythe coming down across: from out to one side by its feet to past the other further out. */
    private Hit cut(Act act, float from) {
        float[] a = local(act.spots[0][0], act.spots[0][1], act.yaw, from * 3 * size, size);
        float[] b = local(act.spots[0][0], act.spots[0][1], act.yaw, -from * 2.5f * size, 6 * size);
        return new Hit.Lane(a[0], a[1], b[0], b[1], 1.8f, -1, 2.8f);
    }

    /** Which way the scythes point as it reaps. */
    private static float reaped(float u) {
        if (u < 1.6f) return track(u, 0.95f, 1.29f, 1.2f, 0, 1.45f, -1.22f);
        return track(u, 1.75f, -1.29f, 2.0f, 0, 2.25f, 1.22f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        float sx = act.spots[0][0], sz = act.spots[0][1];
        switch (act.kind) {
            case "slash" -> {
                if (during(act, t, 1.0f, 1.2f)) hits.add(cut(act, 1));
                if (during(act, t, 1.5f, 1.7f)) hits.add(cut(act, -1));
            }
            case "lunge" -> {
                if (during(act, t, 1.6f, 1.75f)) {
                    float[] end = act.spots[1];
                    hits.add(new Hit.Circle(end[0], end[1], 2.8f * size, -1, 3));
                    hits.add(strip(end[0], end[1], act.yaw, 0, 6 * size, 2, -1, 3));
                }
            }
            case "stare" -> {
                if (u >= 1.4f && u < 2.2f) hits.add(new Hit.Stare(sx, sz, 0, 0, YARD + 1));
            }
            case "reap" -> {
                if (u >= 0.95f && u < 1.45f || u >= 1.75f && u < 2.25f) {
                    hits.add(wedge(sx, sz, act.yaw + reaped(u), 0.45f, 0, 6.2f * size, 1.5f, 2.6f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "slash" -> {
                for (int from = -1; from <= 1; from += 2) {
                    if (!moment(act, t, from > 0 ? 1.0f : 1.5f)) continue;
                    sound(f, "entity.player.attack.sweep", x, z, 3f, 0.8f);
                    for (int i = 0; i <= 8; i++) {
                        float k = i / 8f;
                        float[] p = local(x, z, act.yaw, from * lerp(3, -2.5f, k) * size, lerp(1, 6, k) * size);
                        burst(f, "SWEEP_ATTACK", p[0], 1, p[1], 1, 0);
                        dust(f, 0x9040FF, p[0], 0.5f, p[1], 3, 0.3f, 1.6f);
                    }
                }
            }
            case "lunge" -> {
                float[] c = sprung(act, u);
                x = c[0];
                z = c[1];
                if (moment(act, t, 1.0f)) sound(f, "entity.ender_dragon.flap", x, z, 3f, 1.2f);
                if (moment(act, t, 1.6f)) {
                    sound(f, "block.glass.break", x, z, 3f, 0.5f);
                    sound(f, "entity.generic.explode", x, z, 2f, 1.1f);
                    burst(f, "LARGE_SMOKE", x, 0.4f, z, 30, 1.8f);
                    burst(f, "CRIT", x, 1, z, 40, 2f);
                }
            }
            case "stare" -> {
                if (moment(act, t, 0.5f)) f.notice("Its wings are opening - look away!", 0xC060FF);
                if (moment(act, t, 1.4f)) {
                    f.notice("Don't look!", 0xFF4040);
                    sound(f, "entity.elder_guardian.curse", x, z, 2f, 1.4f);
                }
                if (u >= 1.4f && u < 2.2f && t % 2 == 0) {
                    dust(f, 0xC040FF, x, 4.5f * size, z, 30, 1.6f, 2.2f);
                    burst(f, "END_ROD", x, 4 * size, z, 4, 1.4f);
                }
            }
            case "reap" -> {
                if (moment(act, t, 0.4f)) f.notice("Scythes at head height - duck!", 0xC060FF);
                if (moment(act, t, 0.95f) || moment(act, t, 1.75f)) {
                    sound(f, "entity.player.attack.sweep", x, z, 3f, 0.4f);
                }
                if (u >= 0.95f && u < 1.45f || u >= 1.75f && u < 2.25f) {
                    float a = act.yaw + reaped(u);
                    for (int k = 2; k <= 7; k++) {
                        dust(f, 0x9040FF, x + sin(a) * k * 0.85f, 2.0f, z + cos(a) * k * 0.85f, 3, 0.15f, 1.7f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: find the true copy ----

    @Override
    protected void begin(Act act, int t, Frame f) {
        Actor who = stage.target;
        count = Math.round(stage.option("copies"));
        needed = Math.round(stage.option("rounds"));
        rounds = 0;
        broken = -1;
        shardLands = 0;
        float best = -1, turn = 0;
        float offset = stage.random.nextFloat() * Kit.TAU;
        for (int i = 0; i < 16; i++) {
            float a = offset + Kit.TAU * i / (16 * count);
            float nearest = 99;
            for (int c = 0; c < count; c++) {
                float b = a + Kit.TAU * c / count;
                nearest = Math.min(nearest, far(sin(b) * RING, cos(b) * RING, who.pos.x, who.pos.z));
            }
            if (nearest > best) {
                best = nearest;
                turn = a;
            }
        }
        for (int c = 0; c < count; c++) {
            float a = turn + Kit.TAU * c / count;
            copies[c][0] = sin(a) * RING;
            copies[c][1] = cos(a) * RING;
            facing[c] = a + Kit.PI;
        }
        // Up it goes, then the first set
        shown = t + seconds(1.0f);
        nextShard = act.go + stage.warn() + 20;
        deal();
        sound(f, "entity.ender_dragon.flap", x, z, 3f, 0.8f);
    }

    /** Picks which copy is true and which scythe the mantis raises. */
    private void deal() {
        side = stage.random.nextBoolean() ? 1 : 2;
        right = stage.random.nextInt(count);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Actor who = stage.target;
        int gone = t - act.go;
        float rise = smooth((gone - seconds(0.4f)) / (float) Math.max(1, seconds(0.5f)));
        int landing = failAt(act) - seconds(1.0f);
        height = UP * size * rise * (t < landing ? 1 : 1 - smooth((t - landing) / (float) Math.max(1, seconds(0.6f))));
        if (gone < seconds(1.0f)) animate("leap", act.go, act.go + seconds(1.0f));
        else animate(side == 1 ? "signal_r" : "signal_l", shown, failAt(act));
        face(who.pos.x, who.pos.z, 0.2f);
        for (int c = 0; c < count; c++) {
            // Each copy turns to face you, so their scythes read the same way as the mantis's
            float want = Kit.angle(who.pos.x - copies[c][0], who.pos.z - copies[c][1]);
            facing[c] = wrap(facing[c] + Math.max(-0.25f, Math.min(0.25f, wrap(want - facing[c]))));
            if (t >= shown + 12) f.target("copy" + c, copies[c][0], ground + 1.8f, copies[c][1], 1.0f);
        }
        if (t == shown) {
            sound(f, "block.amethyst_block.chime", x, z, 3f, 0.6f);
            for (int c = 0; c < count; c++) burst(f, "CRIT", copies[c][0], 1.5f, copies[c][1], 20, 0.9f);
        }
        if (broken >= 0 && brokeAt == t - 1) {
            sound(f, "block.glass.break", copies[broken][0], copies[broken][1], 3f, 0.7f);
            burst(f, "CRIT", copies[broken][0], 2, copies[broken][1], 40, 1.4f);
        }
        if (t >= nextShard && t + stage.warn() < failAt(act)) {
            float[] spot = inside(who.pos.x, who.pos.z, 0.4f);
            shard[0] = spot[0];
            shard[1] = spot[1];
            shardLands = t + stage.warn() + 2;
            book(shardLands, 3, new Hit.Circle(shard[0], shard[1], 1.3f, -1, 3));
            nextShard = t + Math.max(stage.warn() + 12, ticks(40));
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!id.startsWith("copy") || now < shown + 12 || rounds >= needed) return;
        int c = id.charAt(4) - '0';
        broken = c;
        brokeAt = now;
        if (c == right) {
            rounds++;
            stage.release(by);
        } else {
            // A false one bursts
            book(now + 8, 3, new Hit.Circle(copies[c][0], copies[c][1], 3, -1, 3));
        }
        shown = now + 14;
        deal();
    }

    @Override
    protected boolean done() {
        return needed > 0 && rounds >= needed;
    }

    @Override
    protected void reel(int t, int done, Frame f) {
        float k = clamp01((t - done) / 10f);
        height = UP * size * (1 - k * k);
        play("stunned", done);
        if (t == done + 10) {
            sound(f, "entity.generic.explode", x, z, 2f, 0.9f);
            burst(f, "LARGE_SMOKE", x, 0.4f, z, 30, 1.8f);
        }
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        float[] to = copies[right];
        float dx = -to[0], dz = -to[1];
        float length = (float) Math.hypot(dx, dz);
        Coach go = Coach.run(to[0] + dx / length * STAND, to[1] + dz / length * STAND, "Find the same scythe");
        return t >= shown + 14 && me.distanceXZ(to[0], to[1]) <= 4.2f ? go.striking("copy" + right) : go;
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        for (int c = 0; c < 4; c++) {
            if (!on || c >= count || t < shown) {
                for (Bone part : doubles[c]) f.bone(part).hide();
                continue;
            }
            float rise = smooth((t - shown) / 10f);
            int raised = c == right ? side : 3 - side;
            put(f, doubles[c][0], copies[c][0], -2.5f * (1 - rise), copies[c][1]).rotY(facing[c]);
            put(f, doubles[c][raised], copies[c][0], -2.5f * (1 - rise), copies[c][1]).rotY(facing[c]);
            f.bone(doubles[c][3 - raised]).hide();
        }
        int left = shardLands - t;
        if (on && shardLands > 0 && left >= 0 && left <= 20) {
            put(f, falling, shard[0], 0.5f + left * 0.6f, shard[1]).rotY(t * 0.5);
            if (left == 0) {
                sound(f, "block.glass.break", shard[0], shard[1], 2.5f, 1.2f);
                burst(f, "CRIT", shard[0], 0.3f, shard[1], 24, 1f);
            }
        } else {
            f.bone(falling).hide();
        }
    }
}
