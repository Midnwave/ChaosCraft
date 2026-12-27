package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A crab grown over a lodestone, stuck all over with the iron it has dragged out of the gaol. It hauls you
 * in by your shackles and slams where you end up, charges sideways, claps its claws into rings and shakes
 * its load off onto you. Its trick: it winds up to pull the whole yard down on itself. Ground it from the
 * copper plate while the anvils it has called fly past. Times match the cc_lodestone_crab model.
 */
public class LodestoneCrab extends Fiend {
    private static final float SLAM = 3.6f;

    private final Bone[] irons = new Bone[5], field = new Bone[3];
    private Bone anvil, plate, gauge, spark;

    private Tasks.Charge ground;
    private final List<float[]> thrown = new ArrayList<>();
    private int count;

    @Override
    public String model() {
        return "cc_lodestone_crab";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("drag", 1.6f, 3.2f), new Move("scuttle", 1.2f, 2.8f), new Move("clang", 1.2f, 3.1f),
                new Move("shed", 1.4f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 17;
    }

    @Override
    protected String task() {
        return "It is pulling the yard down on itself. Stand on the copper plate to ground it!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < irons.length; i++) {
            Bone iron = irons[i] = bone();
            switch (i % 3) {
                case 0 -> {
                    iron.add(Part.box("anvil", 0, 0, 0, 1.5f, 1.5f, 1.5f).ghost());
                }
                case 1 -> {
                    iron.add(Part.box("iron_block", 0, 0, 0, 1.6f, 0.4f, 0.4f).ghost());
                    iron.add(Part.box("iron_bars", 0, 0, 0, 0.5f, 1.6f, 0.5f).ghost());
                }
                default -> {
                    iron.add(Part.box("cauldron", 0, 0, 0, 1.3f, 1.3f, 1.3f).ghost());
                }
            }
        }
        for (int i = 0; i < field.length; i++) {
            field[i] = bone();
            field[i].addAll(Shapes.ring("light_blue_stained_glass", 1, 20, 0.14f, 0.1f, 0));
            field[i].parts.forEach(Part::ghost);
        }
        anvil = bone();
        anvil.add(Part.box("anvil", 0, 0, 0, 1.4f, 1.3f, 1.4f).ghost());
        plate = bone();
        for (Part part : Shapes.disc("waxed_cut_copper", 1.4f, 0.12f, 0.08f, 3)) plate.add(part.ghost());
        for (Part part : Shapes.ring("waxed_copper_block", 1.5f, 16, 0.18f, 0.2f, 0.1f)) plate.add(part.ghost());
        gauge = bone();
        gauge.add(Part.box("sea_lantern", 0, 0, 0, 0.3f, 1, 0.3f).ghost().glow(0x60E0FF));
        spark = bone();
        spark.add(Part.box("lightning_rod", 0, 0.5f, 0, 1, 1, 1).ghost().glow(0x60E0FF));
    }

    @Override
    protected int[] loopCount() {
        return new int[]{7, 3, 0, 1};
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> new Vector3f();
            case "drag" -> beside(4.8f);
            case "scuttle" -> beside(7);
            default -> beside(4);
        };
    }

    // ---- the moves ----

    private float run(Act act) {
        return Math.min(reach(act.origin, act.yaw, ROAM + 1), away(act.origin, act.aim) + 3);
    }

    /** Where each lump of iron lands: one on you, the rest round about. */
    private Vector3f landing(Act act, int i) {
        return i == 0 ? act.aim : ahead(act.aim, act.yaw + 0.8f + i * (float) Math.PI / 2, 3.6f);
    }

    private float fall(int i) {
        return i == 0 ? 1.4f : 1.75f;
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "drag" -> {
                if (moment(act, t, 0.4f)) f.sound("block.beacon.power_select", pos.x, 2, pos.z, 3f, 0.5f);
                if (u >= 0.5f && u < 1.6f) {
                    if (t % 5 == 0) f.sound("block.respawn_anchor.ambient", pos.x, 2, pos.z, 3f, 1.6f);
                    double a = t * 0.9;
                    float r = 7 - (t % 10) * 0.55f;
                    for (int i = 0; i < 3; i++) {
                        f.particle("ELECTRIC_SPARK", pos.x + sin(a + i * 2.09) * r, 0.8f, pos.z + cos(a + i * 2.09) * r, 3,
                                0.2f);
                    }
                }
                if (moment(act, t, 1.6f)) {
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.5f);
                    burst(f, "LARGE_SMOKE", pos.x, pos.z, 2.6f, 20);
                }
            }
            case "scuttle" -> {
                // Sideways on, as crabs go
                yaw = wrap(act.yaw + Math.PI / 2);
                float k = clamp01((u - 1.2f) / 0.8f);
                if (u < 1.2f) yaw = wrap(act.yaw + Math.PI / 2 * smooth(u / 0.6f));
                pos.set(ahead(act.origin, act.yaw, run(act) * k));
                if (moment(act, t, 0.6f)) f.sound("entity.spider.ambient", pos.x, 1, pos.z, 3f, 0.5f);
                if (during(act, t, 1.2f, 2.0f) && t % 2 == 0) {
                    f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 6, 1.2f);
                    f.sound("entity.iron_golem.step", pos.x, 0, pos.z, 2f, 1.2f);
                }
            }
            case "clang" -> {
                if (moment(act, t, 0.7f)) f.sound("block.chain.place", pos.x, 2, pos.z, 3f, 0.5f);
                for (float at : new float[]{1.2f, 2.2f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("block.anvil.land", pos.x, 1, pos.z, 4f, 1.1f);
                    f.sound("block.bell.use", pos.x, 1, pos.z, 3f, 0.6f);
                    Vector3f between = ahead(pos, yaw, 3);
                    f.particle("ELECTRIC_SPARK", between.x, 1.2f, between.z, 30, 0.8f);
                }
            }
            case "shed" -> {
                if (moment(act, t, 0.6f)) f.sound("block.chain.break", pos.x, 2, pos.z, 4f, 0.6f);
                for (int i = 0; i < irons.length; i++) {
                    if (!moment(act, t, fall(i))) continue;
                    Vector3f at = landing(act, i);
                    f.sound("block.anvil.land", at.x, 0, at.z, 2f, 0.8f);
                    f.particle("LARGE_SMOKE", at.x, 0.3f, at.z, 12, 0.9f);
                }
            }
            default -> {
            }
        }
    }

    /** The haul itself: a shove toward it on every tick it pulls. */
    private void haul(Act act, float u, Frame f) {
        if (!act.kind.equals("drag") || u < 0.5f || u >= 1.6f) return;
        float pull = stage.option("pull");
        for (Actor actor : stage.actors) {
            float far = actor.distanceXZ(pos.x, pos.z);
            if (far < 0.8f || far > 16) continue;
            f.push(actor.pos.x, actor.pos.z, 0.2f, (pos.x - actor.pos.x) / far * pull, 0,
                    (pos.z - actor.pos.z) / far * pull);
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "drag" -> {
                if (u >= 1.6f && u < 1.8f) hits.add(spotHit(act.origin.x, act.origin.z, SLAM));
            }
            case "scuttle" -> {
                if (u < 1.2f || u >= 2.05f) return;
                float front = run(act) * clamp01((u - 1.2f) / 0.8f);
                Vector3f a = ahead(act.origin, act.yaw, Math.max(0, front - 2.2f));
                Vector3f b = ahead(act.origin, act.yaw, front + 1.4f);
                hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 3.4f, 0, 2.4f));
            }
            case "clang" -> {
                for (float from : new float[]{1.2f, 2.2f}) {
                    float r = 2 + (u - from) * 9;
                    if (u >= from && r <= 11) hits.add(ripple(act.origin.x, act.origin.z, r));
                }
            }
            case "shed" -> {
                for (int i = 0; i < irons.length; i++) {
                    if (u < fall(i) || u >= fall(i) + 0.2f) continue;
                    Vector3f at = landing(act, i);
                    hits.add(spotHit(at.x, at.z, 1.6f));
                }
            }
            case "job" -> {
                for (float[] iron : thrown) {
                    if (t < iron[0] || t >= iron[0] + 4) continue;
                    hits.add(new Hit.Lane(iron[1], iron[2], 0, 0, 1.4f, 0, 2.4f));
                }
            }
            default -> {
            }
        }
    }

    /** While it pulls you, running straight out from it is the whole of the answer. */
    @Override
    protected Coach dodge(Act act, int t, Actor me) {
        if (act.kind.equals("drag") && act.set && seconds(act, t) < 1.8f) {
            float far = me.distanceXZ(act.origin.x, act.origin.z);
            float dx = far < 0.1f ? 0 : (me.pos.x - act.origin.x) / far, dz = far < 0.1f ? 1 : (me.pos.z - act.origin.z) / far;
            float x = act.origin.x + dx * 6.5f, z = act.origin.z + dz * 6.5f;
            float out = (float) Math.hypot(x, z);
            if (out > YARD - 1) {
                // The wall is in the way: round it instead
                x = act.origin.x - dz * 6.5f * 0.3f + dx * 2 - act.origin.x * 0.5f;
                z = act.origin.z + dx * 6.5f * 0.3f + dz * 2 - act.origin.z * 0.5f;
            }
            return Coach.run(x, z, "Run from the magnet!");
        }
        return super.dodge(act, t, me);
    }

    // ---- the job: ground it ----

    @Override
    protected void begin(Act act, Frame f) {
        float way = heading(new Vector3f(), stage.target.pos) + (stage.random.nextBoolean() ? 2.2f : -2.2f);
        ground = new Tasks.Charge(sin(way) * 6.5f, cos(way) * 6.5f, 1.5f, ticks(4.2f));
        thrown.clear();
        count = 0;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (ground.update(stage.actors) && t % 5 == 0) {
            f.sound("block.copper_bulb.turn_on", ground.x, 0.3f, ground.z, 3f, 0.6f + ground.fraction());
            f.particle("ELECTRIC_SPARK", ground.x, 0.5f, ground.z, 14, 1.2f);
        }
        // Anvils torn out of the walls, flying to it through wherever you are
        if (t >= act.go + stage.warn() - ticks(1.4f) && (thrown.isEmpty() || t >= thrown.getLast()[0] + ticks(0.3f))) {
            Vector3f on = stage.target.pos;
            float way = on.x * on.x + on.z * on.z < 1 ? count * 2.4f : heading(new Vector3f(), on);
            way += (count % 3 - 1) * 0.12f;
            thrown.add(new float[]{t + ticks(1.6f), sin(way) * 12.5f, cos(way) * 12.5f});
            count++;
            replan();
        }
    }

    @Override
    protected boolean done() {
        return ground.full();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return ground.coach("Stand on the plate");
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 4 == 0) f.sound("entity.spider.step", pos.x, 0, pos.z, 2f, 0.6f);
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        haul(act, u, f);
        // Rings drawing in while it pulls, so the pull can be seen
        boolean pulling = act.kind.equals("drag") && act.set && u >= 0 && u < 1.6f;
        for (int i = 0; i < field.length; i++) {
            if (!pulling) {
                f.bone(field[i]).hide();
                continue;
            }
            float r = 2 + 6 * ((2.0f - u * 1.4f + i / 3f) % 1);
            f.bone(field[i]).at(act.origin.x, 0.4f, act.origin.z).scale(r, 1, r);
        }
        if (act.kind.equals("drag") && act.set && u < 1.8f) loop(f, RED, act.origin.x, act.origin.z, SLAM);
        if (act.kind.equals("scuttle") && act.set && u < 1.2f) {
            Vector3f end = ahead(act.origin, act.yaw, run(act) + 1.4f);
            strip(f, RED, act.origin.x, act.origin.z, end.x, end.z, 3.4f);
        }
        for (int i = 0; i < irons.length; i++) {
            Frame.State iron = f.bone(irons[i]);
            if (!act.kind.equals("shed") || !act.set || u < 0.7f || u > fall(i) + 0.6f) {
                iron.hide();
                continue;
            }
            Vector3f to = landing(act, i);
            float k = clamp01((u - 0.7f) / (fall(i) - 0.7f));
            float x = act.origin.x + (to.x - act.origin.x) * k, z = act.origin.z + (to.z - act.origin.z) * k;
            float y = 2.4f * (1 - k) + 0.6f * k + 4 * k * (1 - k) * 4.5f;
            iron.at(x, y, z).rotY(k * 4 + i).rotX(k < 1 ? k * 7 : 0.2f);
        }
        poseJob(act, t, f);
    }

    private void poseJob(Act act, int t, Frame f) {
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        float[] flying = null;
        for (float[] iron : thrown) {
            if (on && t >= iron[0] - 5 && t < iron[0] + 4) flying = iron;
        }
        if (flying == null) {
            f.bone(anvil).hide();
        } else {
            float k = clamp01((t - flying[0] + 5) / 8f);
            f.bone(anvil).at(flying[1] * (1 - k), 1.2f, flying[2] * (1 - k)).rotY(t * 0.7f).rotX(t * 0.5f);
            if (t == (int) flying[0]) f.sound("entity.ender_dragon.flap", flying[1] / 2, 1, flying[2] / 2, 3f, 1.5f);
        }
        if (!on) {
            f.bone(plate).hide();
            f.bone(gauge).hide();
            f.bone(spark).hide();
            return;
        }
        f.bone(plate).at(ground.x, 0, ground.z);
        loop(f, SAFE, ground.x, ground.z, 1.75f);
        f.bone(gauge).at(ground.x, 1.6f + ground.fraction() * 1.2f, ground.z)
                .scale(1, 0.1f + ground.fraction() * 2.4f, 1);
        f.bone(spark).at(ground.x, 0.1f, ground.z).scale(0.6f, 1.2f, 0.6f).rotY(t * 0.1f);
        if (t % 6 == 0) {
            // Force lines from the crab's magnet up into the yard
            float a = t * 0.53f;
            f.particle("ELECTRIC_SPARK", pos.x + sin(a) * 4, 3 + sin(a * 1.7f), pos.z + cos(a) * 4, 8, 1.5f);
        }
    }
}
