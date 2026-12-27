package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A great snow crab that wears an igloo. It pinches left then right, sidles across the yard, springs and
 * cracks the ice round where it lands, and coughs lumps of snow from its chimney. It hides among empty
 * igloos: punch the one whose chimney smokes and whose eyes peek out. A wrong one falls on you.
 * Times match the cc_fi_igloo_hermit model's animations.
 */
public class IglooHermit extends FiBoss {
    private static final float RING = 7;
    private static final int SETTLE = 24, SHOWN = 30;

    private float[][] places;
    private Bone[] igloos;
    private Bone eyes;

    private int real, found, shownAt, hideFrom, scoldAt = -1;
    private final Vector3f scold = new Vector3f();
    private int nextDrop;
    private float travel;

    @Override
    public String model() {
        return "cc_fi_igloo_hermit";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("pinch", 1.1f, 2.4f), new Move("barge", 1.1f, 3.0f), new Move("drop", 1.45f, 3.0f),
                new Move("lob", 1.5f, 2.6f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected int jobFloor() {
        return 60 + 100 * finds();
    }

    private int finds() {
        return Math.round(stage.option("finds"));
    }

    @Override
    protected String task() {
        return "It's hiding: punch the igloo that's breathing!";
    }

    @Override
    protected void blocks() {
        int count = Math.round(stage.option("igloos"));
        places = new float[count][2];
        igloos = new Bone[count];
        double start = stage.random.nextDouble() * Math.PI * 2;
        for (int i = 0; i < count; i++) {
            double a = start + Math.PI * 2 * i / count;
            places[i][0] = sin(a) * RING;
            places[i][1] = cos(a) * RING;
            Bone bone = igloos[i] = bone();
            dome(bone);
        }
        eyes = bone();
        for (int side = -1; side <= 1; side += 2) {
            FrostKit.box(eyes, "sea_lantern", side * 0.32f, 0.95f, 1.75f, 0.3f, 0.34f, 0.2f);
            FrostKit.box(eyes, "black_concrete", side * 0.32f, 0.95f, 1.86f, 0.12f, 0.16f, 0.05f);
        }
    }

    /** An igloo as blocks, its door to +z. */
    private void dome(Bone bone) {
        float[][] tiers = {{1.5f, 0.45f, 0.45f}, {1.38f, 1.15f, 0.45f}, {1.12f, 1.7f, 0.36f}, {0.78f, 2.1f, 0.28f},
                {0.4f, 2.4f, 0.16f}};
        for (int i = 0; i < tiers.length; i++) {
            float r = tiers[i][0];
            String block = i % 2 == 0 ? "snow_block" : "white_concrete";
            float height = i < 2 ? 0.8f : tiers[i][2] * 1.4f;
            FrostKit.box(bone, block, 0, tiers[i][1], 0, r * 2, height, r * 1.4f);
            FrostKit.box(bone, block, 0, tiers[i][1], 0, r * 1.4f, height * 0.98f, r * 2);
        }
        FrostKit.box(bone, "packed_ice", 0, 1.75f, 1.55f, 1.6f, 0.32f, 0.6f);
        FrostKit.box(bone, "packed_ice", -0.66f, 0.8f, 1.55f, 0.3f, 1.6f, 0.6f);
        FrostKit.box(bone, "packed_ice", 0.66f, 0.8f, 1.55f, 0.3f, 1.6f, 0.6f);
        FrostKit.box(bone, "black_concrete", 0, 0.8f, 1.4f, 1.05f, 1.55f, 0.5f);
        FrostKit.box(bone, "cobblestone", 0.5f, 2.6f, -0.4f, 0.45f, 0.8f, 0.45f);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "pinch" -> beside(3.6f);
            case "barge" -> beside(6.5f);
            case "drop", "lob" -> beside(6.0f);
            default -> super.spot(act);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        float away = (float) Math.hypot(act.aim.x - act.origin.x, act.aim.z - act.origin.z);
        if (act.kind.equals("barge")) {
            travel = Math.min(away + 3.5f, reach(act.origin, act.yaw));
            // It goes sideways: it faces a quarter turn off the way it is going
            act.yaw = wrap(act.yaw + (float) Math.PI / 2);
        }
        if (act.kind.equals("drop")) {
            float out = (float) Math.hypot(act.aim.x, act.aim.z);
            if (out > EDGE) act.aim.mul(EDGE / out);
        }
    }

    private float course(Act act) {
        return act.yaw - (float) Math.PI / 2;
    }

    /** How far along its scuttle it is. */
    private static float scuttled(float u) {
        return clamp01((u - 1.1f) / 1.1f);
    }

    private Vector3f lump(Act act, int i) {
        return ahead(act.origin, act.yaw, 3 + 2 * i);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "pinch" -> {
                if (during(act, t, 1.1f, 1.25f)) {
                    hits.add(new Hit.Sector(o.x, o.z, 0, 5.5f * size, act.yaw - 0.15f, act.yaw + 1.5f, 0, 2.2f));
                }
                if (during(act, t, 1.7f, 1.85f)) {
                    hits.add(new Hit.Sector(o.x, o.z, 0, 5.5f * size, act.yaw - 1.5f, act.yaw + 0.15f, 0, 2.2f));
                }
            }
            case "barge" -> {
                if (u < 1.1f || u > 2.2f + speed / 20) return;
                float a = scuttled(u - speed / 20) * travel, b = scuttled(u) * travel;
                if (b - a > 0.01f) hits.add(strip(o, course(act), a - 0.6f, b + 1.0f * size, 3.4f * size));
            }
            case "drop" -> {
                if (during(act, t, 1.45f, 1.6f)) hits.add(new Hit.Circle(act.aim.x, act.aim.z, 3.0f * size, 0, 2.4f));
                if (during(act, t, 1.9f, 2.05f)) {
                    for (int i = 0; i < 8; i++) {
                        hits.add(strip(act.aim, spoke(act, i), 3.0f * size, 10, 0.8f));
                    }
                }
            }
            case "lob" -> {
                for (int i = 0; i < 4; i++) {
                    if (during(act, t, 1.5f + 0.15f * i, 1.62f + 0.15f * i)) {
                        Vector3f at = lump(act, i);
                        hits.add(new Hit.Circle(at.x, at.z, 1.6f * size, 0, 2.4f));
                    }
                }
            }
            default -> {
            }
        }
    }

    private float spoke(Act act, int i) {
        return act.yaw + (float) (Math.PI / 8 + Math.PI / 4 * i);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "pinch" -> {
                if (moment(act, t, 0.5f)) f.sound("block.bone_block.hit", pos.x, 2, pos.z, 3f, 0.5f);
                for (int side = 1; side >= -1; side -= 2) {
                    if (!moment(act, t, side > 0 ? 1.1f : 1.7f)) continue;
                    Vector3f claw = ahead(pos, act.yaw + 0.6f * side, 3.2f);
                    f.sound("entity.player.attack.sweep", claw.x, 1, claw.z, 3f, 0.6f);
                    f.sound("block.piston.contract", claw.x, 1, claw.z, 2f, 0.6f);
                    for (float a = 0.1f; a < 1.5f; a += 0.28f) {
                        Vector3f at = ahead(pos, act.yaw + a * side, 4.2f);
                        f.particle("SWEEP_ATTACK", at.x, 0.9f, at.z, 1, 0);
                    }
                }
            }
            case "barge" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.spider.ambient", pos.x, 2, pos.z, 3f, 0.5f);
                if (u >= 1.1f) {
                    Vector3f at = ahead(act.origin, course(act), scuttled(u) * travel);
                    pos.set(at.x, 0, at.z);
                    if (u <= 2.2f) {
                        f.particle("SNOWFLAKE", pos.x, 0.4f, pos.z, 10, 1.2f);
                        if (t % 3 == 0) f.sound("block.powder_snow.step", pos.x, 0, pos.z, 3f, 0.5f);
                    }
                }
            }
            case "drop" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.spider.ambient", pos.x, 2, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.05f)) f.sound("entity.breeze.wind_burst", pos.x, 1, pos.z, 3f, 0.6f);
                float k = clamp01((u - 1.05f) / 0.4f);
                pos.set(act.origin.x + (act.aim.x - act.origin.x) * k, 0, act.origin.z + (act.aim.z - act.origin.z) * k);
                height = (float) Math.sin(k * Math.PI) * 4;
                if (moment(act, t, 1.45f)) {
                    f.sound("item.mace.smash_ground_heavy", pos.x, 0, pos.z, 4f, 0.5f);
                    FrostKit.thud(f, pos.x, pos.z);
                    burst(f, "SNOWFLAKE", pos.x, pos.z, 3, 18);
                    chill(f, 6, pos.x, pos.z, 3.0f * size);
                }
                if (moment(act, t, 1.9f)) {
                    f.sound("block.glass.break", pos.x, 0, pos.z, 4f, 0.5f);
                    for (int i = 0; i < 8; i++) {
                        for (float d = 3.6f; d < 10; d += 1.6f) {
                            Vector3f at = ahead(act.aim, spoke(act, i), d);
                            f.particle("ITEM_SNOWBALL", at.x, 0.4f, at.z, 4, 0.3f);
                        }
                    }
                }
            }
            case "lob" -> {
                if (moment(act, t, 1.2f)) {
                    f.sound("entity.generic.explode", pos.x, 3, pos.z, 1.5f, 1.4f);
                    f.particle("CAMPFIRE_COSY_SMOKE", pos.x, 3.4f, pos.z, 8, 0.3f);
                }
                for (int i = 0; i < 4; i++) {
                    Vector3f at = lump(act, i);
                    float from = 1.2f + 0.08f * i, to = 1.5f + 0.15f * i;
                    if (u >= from && u < to) {
                        float k = (u - from) / (to - from);
                        float y = 3.4f * (1 - k) + 0.6f * k + (float) Math.sin(k * Math.PI) * 2.5f;
                        f.prop("lump" + i, "item:snow_block", pos.x + (at.x - pos.x) * k, y,
                                pos.z + (at.z - pos.z) * k, k * 6, 2.2f);
                    }
                    if (moment(act, t, to)) {
                        FrostKit.shatter(f, at.x, 0.4f, at.z);
                        f.sound("block.snow.break", at.x, 0.5f, at.z, 3f, 0.6f);
                        chill(f, 5, at.x, at.z, 1.6f * size);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- hide and seek ----

    @Override
    protected void begin(Act act, Frame f) {
        found = 0;
        shownAt = -1;
        hideFrom = now;
        scoldAt = -1;
        real = stage.random.nextInt(places.length);
        nextDrop = now + 40;
        f.particle("SNOWFLAKE", pos.x, 1, pos.z, 80, 1.8f);
        f.sound("block.snow.break", pos.x, 1, pos.z, 4f, 0.4f);
        pos.set(0, 0, 0);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (shownAt >= 0 && t >= shownAt + SHOWN) {
            // Down it goes again, and comes up somewhere else
            shownAt = -1;
            hideFrom = t;
            real = (real + 1 + stage.random.nextInt(places.length - 1)) % places.length;
            f.particle("SNOWFLAKE", pos.x, 1, pos.z, 60, 1.8f);
            f.sound("block.snow.break", pos.x, 1, pos.z, 4f, 0.5f);
            pos.set(0, 0, 0);
        }
        if (searching(t)) {
            for (int i = 0; i < places.length; i++) f.target("igloo" + i, places[i][0], 1.3f, places[i][1], 1.3f);
            float x = places[real][0], z = places[real][1];
            if (t % 5 == 0) f.particle("CAMPFIRE_COSY_SMOKE", x, 3.2f, z, 1, 0.05f);
            if (t % 30 == 0) f.sound("entity.spider.ambient", x, 1, z, 1.5f, 1.6f);
        }
        if (scoldAt >= 0) {
            chill(f, 10, scold.x, scold.z, 0.3f);
            f.sound("block.snow.break", scold.x, 1, scold.z, 3f, 0.4f);
            f.notice("Empty! Look for the smoke", 0xFF8070);
            drop(act, t, scold.x, scold.z, 2.0f);
            scoldAt = -1;
        }
        if (t >= nextDrop) {
            Actor who = stage.actors.get((t / 50) % stage.actors.size());
            drop(act, t, who.pos.x, who.pos.z, 1.5f);
            nextDrop = t + Math.round(70 / speed);
        }
    }

    private boolean searching(int t) {
        return shownAt < 0 && t >= hideFrom + SETTLE && !done();
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!searching(now) || !id.startsWith("igloo")) return;
        int which = Integer.parseInt(id.substring(5));
        if (which == real) {
            found++;
            shownAt = now;
            pos.set(places[real][0], 0, places[real][1]);
            yaw = heading(pos, new Vector3f());
            replan();
        } else if (scoldAt < 0) {
            scoldAt = now;
            scold.set(by.pos.x, 0, by.pos.z);
        }
    }

    @Override
    protected void jobStance(Act act, int t, Frame f) {
        if (shownAt >= 0) play("stunned", shownAt);
        else play("channel", act.go);
    }

    @Override
    protected boolean done() {
        return found >= finds();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (done() || shownAt >= 0) return Coach.NONE;
        float x = places[real][0], z = places[real][1];
        float back = 2.0f / RING;
        Coach go = Coach.run(x - x * back, z - z * back, "Punch the one that's breathing").lookingAt(x, z);
        return searching(t) && me.distanceXZ(x, z) <= 3.5f ? go.striking("igloo" + real) : go;
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        boolean job = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        // Under the snow while the empty houses stand about
        if (job && shownAt < 0 && t < failAt(act) - ticks(1.0f)) height = -6;
        for (int i = 0; i < igloos.length; i++) {
            if (!job || shownAt >= 0 && i == real) {
                f.bone(igloos[i]).hide();
                continue;
            }
            float rise = -2.8f * (1 - smooth((t - hideFrom) / 16f));
            float x = places[i][0], z = places[i][1];
            f.bone(igloos[i]).at(x, rise, z).rotY(heading(new Vector3f(x, 0, z), new Vector3f()));
        }
        if (job && searching(t) && (t / 10) % 3 != 0) {
            float x = places[real][0], z = places[real][1];
            f.bone(eyes).at(x, 0, z).rotY(heading(new Vector3f(x, 0, z), new Vector3f()));
        } else {
            f.bone(eyes).hide();
        }
    }
}
