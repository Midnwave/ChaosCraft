package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A stag with candles for antlers. It charges, swings its crown at your head, stamps burning wax out in
 * spokes and circles you in the dark. It sinks away and leaves a herd of shadows: only the shadows'
 * flames turn violet, so strike the one whose candles never do. Times match cc_dd_wick_stag.
 */
final class WickStag extends NightBoss {
    private static final int MOST = 5, PICKS = 2, SPOKES = 6;

    private Bone[] spokes;
    private Bone trail, wax;
    private final Bone[] stags = new Bone[MOST], warm = new Bone[MOST], cold = new Bone[MOST];
    private final float[][] places = new float[MOST][2];

    private Tasks.WeakPoints herd;
    private int real, found, shuffled = -1000, sunkAt;
    private boolean right, wrong;
    private int caughtAt = -1000;
    private Actor fooled;
    private final float[] drip = new float[2];
    private int dripAt = -1000;

    private int count() {
        return Math.round(stage.option("shadows"));
    }

    @Override
    public String model() {
        return "cc_dd_wick_stag";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("charge", 1.4f, 3.2f), new Move("antlers", 1.2f, 3.0f),
                new Move("stomp", 1.2f, 3.0f), new Move("snuff", 1.4f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Shadows! Strike the stag whose flames never turn violet, twice.";
    }

    @Override
    protected String voice() {
        return "item.flintandsteel.use";
    }

    /** A stag of shadow, facing -z, about three blocks to the shoulder and antlers above that. */
    private void shadow(Bone bone) {
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                Dream.box(bone, "black_concrete", x * 0.45f, 0.65f, z * 0.75f, 0.24f, 1.3f, 0.26f);
            }
        }
        Dream.box(bone, "black_wool", 0, 1.7f, 0, 1.2f, 0.95f, 2.1f);
        Dream.beam(bone, "black_wool", 0, 1.9f, -0.8f, 0, 2.8f, -1.4f, 0.55f);
        Dream.box(bone, "black_wool", 0, 3.0f, -1.6f, 0.65f, 0.6f, 0.9f);
        Dream.box(bone, "gray_concrete", 0, 2.88f, -2.1f, 0.42f, 0.36f, 0.3f);
        Dream.box(bone, "redstone_block", -0.3f, 3.14f, -1.98f, 0.14f, 0.12f, 0.1f);
        Dream.box(bone, "redstone_block", 0.3f, 3.14f, -1.98f, 0.14f, 0.12f, 0.1f);
        for (int side = -1; side <= 1; side += 2) {
            Dream.beam(bone, "bone_block", side * 0.2f, 3.3f, -1.5f, side * 1.1f, 4.0f, -1.4f, 0.18f);
            Dream.beam(bone, "bone_block", side * 0.65f, 3.65f, -1.45f, side * 0.7f, 4.3f, -1.45f, 0.14f);
            Dream.box(bone, "bone_block", side * 1.1f, 4.2f, -1.4f, 0.2f, 0.4f, 0.2f);
        }
    }

    private void candles(Bone bone, String flame, String heart) {
        float[][] tips = {{-1.1f, 4.4f}, {1.1f, 4.4f}, {-0.7f, 4.3f}, {0.7f, 4.3f}};
        for (float[] tip : tips) {
            Dream.box(bone, flame, tip[0], tip[1] + 0.22f, -1.43f, 0.28f, 0.42f, 0.28f);
            Dream.box(bone, heart, tip[0], tip[1] + 0.52f, -1.43f, 0.14f, 0.24f, 0.14f);
        }
    }

    @Override
    protected void blocks() {
        spokes = bones(SPOKES);
        for (Bone spoke : spokes) {
            Dream.box(spoke, "honeycomb_block", 0, 0, 0, 0.7f, 0.14f, 1);
            Dream.box(spoke, "shroomlight", 0, 0.09f, 0, 0.3f, 0.1f, 1);
        }
        trail = bar("orange_stained_glass", 2.2f, 0.05f);
        wax = bone();
        Dream.orb(wax, "honeycomb_block", 0, 0, 0, 0.5f);
        Dream.flame(wax, 1, "shroomlight", "ochre_froglight");
        for (int i = 0; i < MOST; i++) {
            stags[i] = bone();
            warm[i] = bone();
            cold[i] = bone();
            shadow(stags[i]);
            candles(warm[i], "shroomlight", "ochre_froglight");
            candles(cold[i], "purpur_block", "amethyst_block");
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "charge" -> beside(7);
            case "antlers" -> beside(3.5f);
            case "snuff" -> beside(5);
            default -> beside(5);
        };
    }

    private Vector3f runEnd(Act act) {
        Vector3f far = ahead(act.origin, act.yaw, 11);
        float[] in = within(far.x, far.z, YARD - 1.5f);
        return new Vector3f(in[0], 0, in[1]);
    }

    /** Where it has got to as it circles the spot it aimed at. */
    private Vector3f prowl(Act act, float u) {
        float dx = act.origin.x - act.aim.x, dz = act.origin.z - act.aim.z;
        float a = (float) Math.atan2(dx, dz) + 1.3f * clamp01((u - 0.9f) / 1.8f) * 1.6f;
        float r = (float) Math.hypot(dx, dz);
        float[] in = within(act.aim.x + sin(a) * r, act.aim.z + cos(a) * r, YARD - 1);
        return new Vector3f(in[0], 0, in[1]);
    }

    private float spoke(Act act, int i, int round) {
        return act.yaw + TAU * i / SPOKES + round * TAU / SPOKES / 2;
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "charge" -> {
                if (u >= 1.4f && u < 1.75f) {
                    Vector3f far = runEnd(act);
                    hits.add(new Hit.Lane(o.x, o.z, far.x, far.z, 2.4f * size, 0, 3));
                }
            }
            case "antlers" -> {
                if (during(act, t, 1.2f, 1.4f)) hits.add(wedge(o, act.yaw, 1.4f, 0, 5.5f * size, 1.55f, 2.7f));
                if (during(act, t, 1.9f, 2.1f)) hits.add(strip(o, act.yaw, 0.5f, 8, 2.2f * size, 0, 3));
            }
            case "stomp" -> {
                for (int round = 0; round < 2; round++) {
                    float at = 1.2f + 0.7f * round;
                    if (!during(act, t, at, at + 0.2f)) continue;
                    for (int i = 0; i < SPOKES; i++) hits.add(strip(o, spoke(act, i, round), 1, 9, 0.9f, 0, 0.6f));
                }
            }
            case "snuff" -> {
                if (u >= 1.4f && u < 2.6f) {
                    Vector3f at = prowl(act, u);
                    hits.add(new Hit.Unseen(at.x, at.z, 0, 0, YARD + 3));
                }
            }
            case "job" -> {
                if (t >= dripAt && t < dripAt + 3) hits.add(new Hit.Circle(drip[0], drip[1], 1.6f, 0, 2.5f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "charge" -> {
                Vector3f far = runEnd(act);
                float k = clamp01((u - 1.4f) / 0.35f);
                pos.set(lerp(o.x, far.x, k), 0, lerp(o.z, far.z, k));
                if (moment(act, t, 0.4f)) f.sound("entity.ravager.roar", o.x, 2, o.z, 3, 1.6f);
                if (moment(act, t, 1.4f)) f.sound("entity.ravager.step", o.x, 1, o.z, 4, 0.5f);
                if (u >= 0.4f && u < 1.4f) span(f, trail, o.x, o.z, far.x, far.z, 0.08f).visible = true;
                if (u >= 1.4f && u < 2.0f) f.particle("FLAME", pos.x, 0.6f, pos.z, 16, 0.7f);
            }
            case "antlers" -> {
                if (moment(act, t, 0.4f)) f.sound("item.flintandsteel.use", o.x, 4, o.z, 4, 0.5f);
                if (moment(act, t, 1.2f)) {
                    f.sound("entity.blaze.shoot", o.x, 3, o.z, 4, 0.6f);
                    for (float a = -1.3f; a <= 1.3f; a += 0.26f) {
                        f.particle("FLAME", o.x + sin(act.yaw + a) * 4.5f, 2.1f, o.z + cos(act.yaw + a) * 4.5f, 3, 0.2f);
                    }
                }
                if (moment(act, t, 1.9f)) {
                    f.sound("item.mace.smash_ground", o.x, 0, o.z, 3, 0.7f);
                    for (float r = 1; r <= 8; r += 1) {
                        Vector3f p = ahead(o, act.yaw, r);
                        f.particle("LARGE_SMOKE", p.x, 0.3f, p.z, 6, 0.6f);
                    }
                }
            }
            case "stomp" -> {
                for (int round = 0; round < 2; round++) {
                    float at = 1.2f + 0.7f * round;
                    if (moment(act, t, at)) {
                        f.sound("item.mace.smash_ground_heavy", o.x, 0, o.z, 3, 0.8f);
                        for (int i = 0; i < SPOKES; i++) {
                            Vector3f p = ahead(o, spoke(act, i, round), 5);
                            f.particle("FLAME", p.x, 0.3f, p.z, 10, 1);
                        }
                    }
                    if (u < at - 0.1f || u >= at + 0.35f) continue;
                    for (int i = 0; i < SPOKES; i++) {
                        float a = spoke(act, i, round);
                        Vector3f from = ahead(o, a, 1), to = ahead(o, a, 9);
                        span(f, spokes[i], from.x, from.z, to.x, to.z, 0.1f).visible = true;
                    }
                }
            }
            case "snuff" -> {
                Vector3f at = prowl(act, u);
                pos.set(at.x, 0, at.z);
                yaw = heading(pos, act.aim);
                if (moment(act, t, 0.3f)) {
                    f.notice("The candles gutter: don't take your eyes off it!", 0xFFB030);
                    f.sound("block.candle.extinguish", o.x, 4, o.z, 4, 0.5f);
                }
                if (u >= 0.9f && u < 2.6f) {
                    f.particle("LARGE_SMOKE", pos.x, 1, pos.z, 4, 0.7f);
                    if (t % 10 == 0) f.sound("entity.warden.heartbeat", pos.x, 2, pos.z, 4, 1.2f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the shadows ----

    @Override
    protected void begin(Act act, Frame f) {
        found = 0;
        right = false;
        wrong = false;
        fooled = null;
        dripAt = -1000;
        sunkAt = now;
        scatter(now);
        f.sound("block.candle.extinguish", pos.x, 4, pos.z, 4, 0.5f);
    }

    /** The herd steps round: a new place for every shadow, and a new one that is real. */
    private void scatter(int t) {
        shuffled = t;
        int count = count();
        float turn = roll(0, TAU);
        real = stage.random.nextInt(count);
        herd = new Tasks.WeakPoints();
        for (int i = 0; i < count; i++) {
            places[i] = polar(turn + TAU * i / count, 6.5f);
            herd.add("stag" + i, places[i][0], 2, places[i][1], 1.1f, 1);
        }
    }

    /** Found out, it heaves back up through the floor. */
    @Override
    protected void pose(Act act, int t, Frame f) {
        if (!finished(act) || t >= caughtAt + 14) return;
        height = -9 * (1 - clamp01((t - caughtAt) / 14f));
        if (t == caughtAt) {
            f.sound("entity.blaze.shoot", pos.x, 1, pos.z, 4, 0.5f);
            f.particle("FLAME", pos.x, 0.5f, pos.z, 50, 1.4f);
        }
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (right) {
            right = false;
            f.sound("block.note_block.chime", pos.x, 3, pos.z, 4, 0.8f + 0.3f * found);
            f.notice(found < PICKS ? "That was it! They move again." : "Caught!", 0xFFE080);
            if (found < PICKS) scatter(t);
        }
        if (wrong) {
            wrong = false;
            f.sound("block.candle.extinguish", pos.x, 3, pos.z, 4, 0.5f);
            f.notice("Only a shadow!", 0xFF5050);
            if (fooled != null) frighten(f, fooled);
            scatter(t);
        }
        // It goes down through the floor while its shadows rise out of it, and comes back if time runs out
        float up = clamp01((t - (failAt(act) - secs(1.7f))) / (float) secs(0.6f));
        height = -9 * clamp01((t - sunkAt) / 16f) * (1 - up);
        float rise = smooth(clamp01((t - shuffled) / (float) ticks(14)));
        if (t - shuffled >= ticks(14)) herd.declare(f);
        for (int i = 0; i < count(); i++) {
            float x = places[i][0], z = places[i][1], y = (rise - 1) * 4.5f;
            float facing = (float) Math.atan2(x, z);
            on(f, stags[i], x, y, z).rotY(facing);
            int beat = (t + i * ticks(11)) % ticks(34);
            boolean violet = i != real && beat < ticks(10);
            on(f, violet ? cold[i] : warm[i], x, y + sin(t * 0.3f + i * 2) * 0.04f, z).rotY(facing);
            if (t % 9 == 0) f.particle(violet ? "WITCH" : "SMOKE", x, 4.6f + y, z, 3, 0.6f);
        }
        if (jobTick(act, t) < 0) return;
        int p = jobTick(act, t) % ticks(40);
        if (p == 0) {
            drip[0] = stage.target.pos.x;
            drip[1] = stage.target.pos.z;
            dripAt = t + ticks(30);
            replan();
            f.sound("block.candle.extinguish", drip[0], 4, drip[1], 3, 1.4f);
        }
        if (t < dripAt + 4) {
            float k = clamp01((dripAt - t) / (float) Math.max(1, ticks(30)));
            on(f, wax, drip[0], 0.3f + k * 7, drip[1]).rotY(k * 5);
        }
        if (t == dripAt) {
            f.sound("entity.blaze.shoot", drip[0], 0, drip[1], 3, 1.4f);
            f.particle("FLAME", drip[0], 0.4f, drip[1], 30, 1);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (right || wrong || found >= PICKS || !herd.strike(id, now)) return;
        if (id.equals("stag" + real)) {
            found++;
            right = true;
            if (found >= PICKS) caughtAt = now + 1;
        } else {
            wrong = true;
            fooled = by;
        }
    }

    @Override
    protected boolean done() {
        return found >= PICKS;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (found >= PICKS) return Coach.NONE;
        // Watch a moment before believing what the flames show
        if (t - shuffled < ticks(40)) {
            return Coach.go(me.pos.x, me.pos.z, "Watch their flames...").lookingAt(places[real][0], places[real][1]);
        }
        return herd.coach(me, "stag" + real, "Strike the one that never turned violet!");
    }
}
