package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The tide's old walrus. It flops across the yard and sends a swell out from where it lands, gouges
 * furrows with its tusks, and bellows over your head. Its flood only goes down while somebody holds
 * the drain stone, which keeps sliding round the yard as the walrus sends waves and water at them.
 */
final class TideWalrus extends MoonFiend {
    private static final float DRAIN = 1.7f, OUT = 6f;
    private static final float SPLASH = 1.55f;

    private Bone stone, water;
    private Bone[][] shards;
    private int needed, held;
    private float startAngle;
    /** Water thrown up at somebody: where it comes down and when. */
    private record Gout(float x, float z, int lands) {}
    private final List<Gout> gouts = new ArrayList<>();

    @Override public String model() { return "cc_bm_walrus"; }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("flop", 1.4f, 3.2f), new Move("furrow", 1.2f, 3.0f), new Move("bellow", 1.4f, 3.2f));
    }

    @Override protected float jobSeconds() { return 5 + 0.11f * Math.round(stage.option("hold-ticks")); }
    @Override protected String task() { return "The yard floods! Hold the drain stone as it slides"; }

    @Override
    protected int[] loopCount() {
        return new int[]{6, 1, 0, 1};
    }

    @Override
    protected void blocks() {
        needed = Math.round(stage.option("hold-ticks"));
        stone = bone();
        stone.add(Lunar.box("dark_prismarine", 0, 0.1f, 0, 1.1f, 0.2f, 1.1f));
        stone.add(Lunar.box("dark_prismarine", 0, 0.11f, 0, 1.1f, 0.2f, 1.1f).rotY(PI / 4));
        stone.add(Lunar.box("sea_lantern", 0, 0.24f, 0, 0.45f, 0.1f, 0.45f).rotY(PI / 8));
        water = bone();
        water.addAll(Shapes.disc("light_blue_stained_glass", 1, 0.12f, 0.09f, 5));
        water.parts.forEach(Part::ghost);
        shards = new Bone[3][4];
        for (int lane = 0; lane < 3; lane++) {
            for (int i = 0; i < 4; i++) {
                shards[lane][i] = Lunar.spike(bone(), "packed_ice", "blue_ice", 0, 0, 1.6f, 0.8f);
            }
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> new Vector3f();
            case "furrow" -> beside(7);
            default -> beside(6);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        if (act.kind.equals("flop")) inside(act.aim, ROAM);
    }

    /** Where the gouges and the bellow leave from: just past its tusks. */
    private Vector3f muzzle(Act act) {
        return ahead(act.origin, act.yaw, 2.2f * size);
    }

    private float furrowHeading(Act act, int lane) {
        return act.yaw + (lane == 0 ? -0.3f : lane == 1 ? 0.3f : 0);
    }

    private Vector3f drain(Act act, int t) {
        float a = startAngle + (t - act.go) * 0.0105f * speed;
        return new Vector3f(sin(a) * OUT, 0, cos(a) * OUT);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "flop" -> {
                if (during(act, t, 1.4f, 1.55f)) hits.add(spotHit(act.aim.x, act.aim.z, 3.2f));
                if (during(act, t, 1.75f, 3.1f)) hits.add(ripple(act.aim.x, act.aim.z, 2 + (u - 1.75f) * 6.4f));
            }
            case "furrow" -> {
                Vector3f from = muzzle(act);
                for (int lane = 0; lane < 3; lane++) {
                    float at = lane < 2 ? 1.2f : 1.9f;
                    if (!during(act, t, at, at + 0.2f)) continue;
                    float heading = furrowHeading(act, lane);
                    hits.add(lane(from, heading, 0, reach(from, heading, YARD), 1.4f));
                }
            }
            case "bellow" -> {
                if (during(act, t, 1.4f, 2.4f)) {
                    hits.add(wedge(act.origin, act.yaw, 0.7f, 0, 12, 1.55f, 2.6f));
                }
            }
            case "job" -> {
                for (Gout gout : gouts) {
                    if (t >= gout.lands && t < gout.lands + 3) hits.add(spotHit(gout.x, gout.z, SPLASH));
                }
                // Quicker than a walk by enough that one jump clears it, even running for the stone
                int since = t - act.go - stage.warn();
                float r = 2.4f + (since % 46) * 0.38f;
                if (since >= 0 && r < 14) hits.add(ripple(act.origin.x, act.origin.z, r));
            }
            default -> {
            }
        }
    }

    /** The middle furrow is only painted once the two outer ones have gone. */
    @Override
    protected boolean unmarked(Hit hit) {
        Act act = act(now);
        if (!act.kind.equals("furrow") || !act.set || seconds(act, now) >= 1.35f) return false;
        Vector3f from = muzzle(act);
        float way = furrowHeading(act, 2);
        return hit.equals(lane(from, way, 0, reach(from, way, YARD), 1.4f));
    }

    @Override
    protected void begin(Act act, Frame f) {
        held = 0;
        gouts.clear();
        Vector3f target = prey().pos;
        startAngle = Math.hypot(target.x, target.z) < 0.5f ? PI
                : (float) Math.atan2(-target.x, -target.z);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Vector3f spot = drain(act, t);
        boolean stood = false;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(spot.x, spot.z) <= DRAIN && actor.air < 1.6f) stood = true;
        }
        if (stood) {
            held++;
            if (held % 8 == 0) {
                f.sound("block.bubble_column.upwards_inside", spot.x, 0.5f, spot.z, 2f, 0.6f + held / (float) needed);
                f.particle("BUBBLE_POP", spot.x, 0.4f, spot.z, 12, 0.8f);
            }
            if (held == needed / 2) f.notice("Half drained!", 0x70D6FF);
        }
        // Water thrown at whoever it is after, now and then
        int since = t - act.go - 20;
        if (since >= 0 && since % 66 == 0) {
            Vector3f target = inside(new Vector3f(prey().pos.x, 0, prey().pos.z), YARD - 0.5f);
            gouts.add(new Gout(target.x, target.z, t + Math.max(stage.warn(), ticks(1.4f))));
            f.sound("entity.player.splash.high_speed", pos.x, 3, pos.z, 3f, 0.6f);
            replan();
        }
        for (Gout gout : gouts) {
            if (t == gout.lands) {
                f.sound("entity.generic.splash", gout.x, 0.5f, gout.z, 2f, 0.7f);
                f.particle("SPLASH", gout.x, 0.5f, gout.z, 60, 0.9f);
            }
        }
    }

    @Override
    protected boolean done() {
        return held >= needed;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        Vector3f spot = drain(act, t + 4);
        return Coach.run(spot.x, spot.z, "Hold the drain stone").lookingAt(pos.x, pos.z);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "flop" -> {
                if (moment(act, t, 0.7f)) f.sound("entity.hoglin.angry", pos.x, 2, pos.z, 3f, 0.6f);
                if (u >= 0.7f && u < 1.4f) {
                    float k = (u - 0.7f) / 0.7f;
                    pos.x = lerp(act.origin.x, act.aim.x, k);
                    pos.z = lerp(act.origin.z, act.aim.z, k);
                    height = (float) Math.sin(k * PI) * 4;
                } else if (u >= 1.4f) {
                    pos.x = act.aim.x;
                    pos.z = act.aim.z;
                    height = 0;
                }
                if (moment(act, t, 1.4f)) {
                    Lunar.impact(f, pos.x, pos.z, 2.5f);
                    f.particle("SPLASH", pos.x, 0.5f, pos.z, 120, 2.2f);
                    f.sound("entity.generic.splash", pos.x, 0.5f, pos.z, 3f, 0.5f);
                }
            }
            case "furrow" -> {
                for (int i = 0; i < 2; i++) {
                    float at = i == 0 ? 1.2f : 1.9f;
                    if (!moment(act, t, at)) continue;
                    Vector3f from = muzzle(act);
                    Lunar.impact(f, from.x, from.z, 1.6f);
                    for (int lane = i == 0 ? 0 : 2; lane < (i == 0 ? 2 : 3); lane++) {
                        for (float d = 1; d < reach(from, furrowHeading(act, lane), YARD); d += 2) {
                            Vector3f p = ahead(from, furrowHeading(act, lane), d);
                            f.particle("SNOWFLAKE", p.x, 0.4f, p.z, 5, 0.4f);
                        }
                    }
                }
            }
            case "bellow" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.polar_bear.warning", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.4f)) f.sound("entity.hoglin.converted_to_zombified", pos.x, 3, pos.z, 3f, 0.5f);
                if (during(act, t, 1.4f, 2.4f) && t % 2 == 0) {
                    float d = 2 + (u - 1.4f) * 9;
                    for (int i = -2; i <= 2; i++) {
                        Vector3f p = ahead(act.origin, act.yaw + i * 0.28f, d);
                        if (Math.hypot(p.x, p.z) <= YARD + 1) f.particle("CLOUD", p.x, 2.1f, p.z, 3, 0.2f);
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        for (Bone[] lane : shards) {
            for (Bone shard : lane) f.bone(shard).hide();
        }
        f.bone(stone).hide();
        f.bone(water).hide();
        if (act.kind.equals("furrow") && u >= 1.2f && u < 2.8f) {
            Vector3f from = muzzle(act);
            for (int lane = 0; lane < 3; lane++) {
                float at = lane < 2 ? 1.2f : 1.9f;
                if (u < at || u > at + 0.8f) continue;
                float far = reach(from, furrowHeading(act, lane), YARD);
                float rise = clamp01((u - at) / 0.1f) * clamp01((at + 0.8f - u) / 0.3f);
                for (int i = 0; i < 4; i++) {
                    Vector3f p = ahead(from, furrowHeading(act, lane), far * (i + 0.6f) / 4.2f);
                    Lunar.on(f, shards[lane][i]).at(p.x, 0, p.z).scale(1, Math.max(0.05f, rise), 1);
                }
            }
        }
        if (working(act, t)) {
            Vector3f spot = drain(act, t);
            float k = held / (float) needed;
            Lunar.on(f, stone).at(spot.x, 0, spot.z).rotY(t * 0.05f);
            Lunar.on(f, water).at(spot.x, 0, spot.z).scale(0.25f + 1.35f * (1 - k), 1, 0.25f + 1.35f * (1 - k));
            loop(f, SAFE, spot.x, spot.z, DRAIN);
            if (t % 4 == 0) f.particle("BUBBLE_POP", spot.x, 0.5f, spot.z, 3, 0.9f);
        }
    }
}
