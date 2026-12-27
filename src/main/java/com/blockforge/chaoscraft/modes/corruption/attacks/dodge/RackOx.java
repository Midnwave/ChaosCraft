package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * An ox hauling a server rack that is cooking itself. Its cable horns rip a cross of arcs and then another
 * turned, it stamps a ring out and charges, and it vents five hot spots. Its job: it is overheating. Carry the
 * coolant to its port, one can at a time, hopping the heat that rolls off it.
 * Times match the cc_co_rack_ox model's animations.
 */
public class RackOx extends Strain {
    private static final float PORT = 3.6f, AWAY = 8, HOT = 1.6f, WIDE = 1.4f;
    private static final int SPOTS = 5;

    private final Bone[] spots = new Bone[SPOTS];
    private Bone port, hose, can, ring;
    private final Vector3f[] hot = new Vector3f[SPOTS];
    private final Vector3f dock = new Vector3f();
    private Tasks.Carry[] cans;
    private int poured, nextWave;

    @Override
    public String model() {
        return "cc_co_rack_ox";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("gore", 1.2f, 3.0f), new Move("stomp", 1.4f, 3.2f), new Move("vent", 1.5f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "It's overheating: carry the coolant to its port!";
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "gore", "vent" -> beside(5);
            case "stomp" -> beside(6);
            default -> super.spot(act);
        };
    }

    @Override
    protected void dress() {
        for (int i = 0; i < SPOTS; i++) {
            spots[i] = bone();
            spots[i].add(Glitch.box("magma_block", 0, 0.02f, 0, 2.2f, 0.04f, 2.2f));
            spots[i].add(Glitch.box("shroomlight", 0, 0.03f, 0, 0.9f, 0.05f, 0.9f).rotY(Math.PI / 4).glow(0xFF8020));
        }
        port = bone();
        port.add(Glitch.box("iron_block", 0, 0.12f, 0, 1.4f, 0.24f, 1.4f));
        port.add(Glitch.box("sea_lantern", 0, 0.27f, 0, 0.8f, 0.08f, 0.8f).glow(0x50D0FF));
        for (int side = -1; side <= 1; side += 2) {
            port.add(Glitch.box("light_blue_concrete", side * 0.62f, 0.55f, 0, 0.14f, 0.8f, 0.14f));
        }
        hose = bone();
        hose.add(Glitch.box("light_blue_concrete", 0, 0, 0.5f, 0.24f, 0.24f, 1));
        can = bone();
        can.add(Glitch.box("iron_block", 0, 0.5f, 0, 0.55f, 0.8f, 0.55f));
        can.add(Glitch.box("light_blue_concrete", 0, 0.5f, 0, 0.6f, 0.3f, 0.6f));
        can.add(Glitch.box("iron_block", 0, 0.98f, 0, 0.3f, 0.16f, 0.3f));
        can.add(Glitch.box("blue_ice", 0, 1.1f, 0, 0.18f, 0.12f, 0.18f).glow(0x80E0FF));
        ring = bone();
        Glitch.hoop(ring, "light_blue_concrete", 0.9f, 10, 0.12f, 0.1f);
    }

    // ---- moves ----

    @Override
    protected void plot(Act act) {
        Vector3f here = act.origin, aim = act.aim;
        float far = (float) Math.hypot(aim.x - here.x, aim.z - here.z);
        switch (act.kind) {
            case "gore" -> {
                // Two arcs cross at the spot, then a second pair turned an eighth
                Vector3f right = local(here, act.yaw, 1.8f, 1.2f), leftward = local(here, act.yaw, -1.8f, 1.2f);
                strike(act, 1.2f, 1.35f, through(right, aim), through(leftward, aim));
                later(act, 2.0f, 2.15f, 1.2f, through(here, aim),
                        lane(local(aim, act.yaw, -4, 0), local(aim, act.yaw, 4, 0)));
            }
            case "stomp" -> {
                Vector3f feet = ahead(here, act.yaw, 1.4f);
                roll(act, 1.4f, feet.x, feet.z, 2, 11, 9);
                act.at.set(inside(ahead(here, act.yaw, far + 1.5f), 10));
                float length = (float) Math.hypot(act.at.x - here.x, act.at.z - here.z), heading = act.yaw;
                sweep(act, 2.4f, 2.8f, k -> strip(here, heading, Math.max(0, k * length - 1.4f), k * length + 1.6f,
                        3 * size));
                mark(act.commit, when(act, 2.4f), strip(here, heading, 0, length + 1.6f, 3 * size));
            }
            case "vent" -> {
                hot[0] = new Vector3f(aim);
                for (int i = 1; i < SPOTS; i++) hot[i] = ahead(aim, act.yaw + (float) (Math.PI * (0.25 + i * 0.5)), 3.4f);
                strike(act, 1.5f, 3.1f, circle(hot[0], HOT * size));
                for (int i = 1; i < SPOTS; i++) later(act, 2.1f, 3.1f, 1.0f, circle(hot[i], HOT * size));
            }
            default -> {
            }
        }
    }

    private static Hit.Lane lane(Vector3f a, Vector3f b) {
        return new Hit.Lane(a.x, a.z, b.x, b.z, WIDE, 0, FULL);
    }

    /** An arc from a spot through another and on past it. */
    private static Hit.Lane through(Vector3f from, Vector3f to) {
        float way = heading(from, to);
        return lane(from, ahead(to, way, 3.5f));
    }

    @Override
    protected void perform(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "gore" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.ravager.roar", pos.x, 2, pos.z, 1.5f, 0.6f);
                if (moment(act, t, 1.2f) || moment(act, t, 2.0f)) {
                    f.sound("entity.ravager.attack", pos.x, 2, pos.z, 3f, 0.7f);
                    f.sound("entity.lightning_bolt.impact", act.aim.x, 0, act.aim.z, 2f, 1.8f);
                    for (Hit hit : at(t)) {
                        if (!(hit instanceof Hit.Lane l)) continue;
                        for (float k = 0; k <= 1; k += 0.1f) {
                            f.particle("ELECTRIC_SPARK", lerp(l.x1(), l.x2(), k), 0.7f, lerp(l.z1(), l.z2(), k), 4,
                                    0.3f);
                        }
                    }
                }
            }
            case "stomp" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.hoglin.angry", pos.x, 2, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.4f)) {
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 2f, 0.5f);
                    f.sound("entity.generic.explode", pos.x, 0, pos.z, 2f, 0.7f);
                    Glitch.burst(f, pos.x, 0.4f, pos.z, 2);
                }
                if (u >= 2.4f && u <= 2.85f) {
                    pos.set(act.origin).lerp(act.at, clamp01((u - 2.4f) / 0.4f));
                    f.particle("CAMPFIRE_COSY_SMOKE", pos.x, 0.4f, pos.z, 6, 0.8f);
                    if (t % 3 == 0) f.sound("entity.ravager.step", pos.x, 0, pos.z, 3f, 0.6f);
                }
            }
            case "vent" -> {
                if (moment(act, t, 0.5f)) {
                    f.notice("It's about to vent: mind the hot spots!", 0xFF9030);
                    f.sound("block.blastfurnace.fire_crackle", pos.x, 3, pos.z, 3f, 0.6f);
                    f.sound("block.beacon.power_select", pos.x, 3, pos.z, 3f, 0.6f);
                }
                if (u < 1.5f && t % 3 == 0) f.particle("SMOKE", pos.x, 3.8f, pos.z, 16, 0.6f);
                if (moment(act, t, 1.5f)) {
                    f.sound("entity.blaze.shoot", pos.x, 3, pos.z, 3f, 0.5f);
                    f.particle("CAMPFIRE_SIGNAL_SMOKE", pos.x, 4, pos.z, 8, 0.6f);
                }
                if (moment(act, t, 1.5f)) f.particle("LAVA", hot[0].x, 0.3f, hot[0].z, 20, 0.8f);
                if (moment(act, t, 2.1f)) {
                    for (int i = 1; i < SPOTS; i++) f.particle("LAVA", hot[i].x, 0.3f, hot[i].z, 14, 0.8f);
                    f.sound("entity.blaze.shoot", act.aim.x, 1, act.aim.z, 3f, 0.8f);
                }
                if (u >= 1.5f && u < 3.1f && t % 4 == 0) {
                    for (int i = 0; i < (u < 2.1f ? 1 : SPOTS); i++) {
                        f.particle("FLAME", hot[i].x, 0.3f, hot[i].z, 10, 0.9f);
                    }
                    f.sound("block.fire.ambient", act.aim.x, 0, act.aim.z, 2f, 1.2f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the coolant ----

    @Override
    protected void begin(Act act, Frame f) {
        float base = stage.random.nextFloat() * 6.283f;
        dock.set(sin(base) * PORT, 0, cos(base) * PORT);
        int count = Math.round(stage.option("cans"));
        cans = new Tasks.Carry[count];
        for (int i = 0; i < count; i++) {
            float a = base + 6.283f * (i + 1) / (count + 1);
            cans[i] = new Tasks.Carry(sin(a) * AWAY, cos(a) * AWAY, dock.x, dock.z);
        }
        poured = 0;
        nextWave = now + ticks(3.5f);
        f.particle("SNOWFLAKE", cans[0].x(), 1, cans[0].z(), 24, 0.6f);
        f.sound("block.copper_bulb.turn_on", dock.x, 1, dock.z, 3f, 0.8f);
        animate(null, 0);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (t >= nextWave && t + lead() + 30 < failAt(act)) {
            roll(t + lead(), 0, 0, 2, 12, 7);
            f.sound("block.blastfurnace.fire_crackle", pos.x, 1, pos.z, 3f, 0.8f);
            nextWave = t + ticks(4.5f);
        }
        if (poured >= cans.length) return;
        Tasks.Carry one = cans[poured];
        boolean was = one.held();
        one.update(stage.actors);
        if (!was && one.held()) f.sound("entity.item.pickup", one.x(), 1, one.z(), 3f, 0.6f);
        if (one.delivered()) {
            Actor by = null;
            for (Actor actor : stage.actors) {
                if (by == null || actor.distanceXZ(dock.x, dock.z) < by.distanceXZ(dock.x, dock.z)) by = actor;
            }
            stage.release(by);
            poured++;
            f.notice("Coolant in! " + poured + " / " + cans.length, 0x80E0FF);
            f.sound("item.bucket.empty", dock.x, 1, dock.z, 3f, 0.7f);
            f.sound("block.fire.extinguish", pos.x, 3, pos.z, 3f, 0.7f);
            f.particle("SNOWFLAKE", dock.x, 0.8f, dock.z, 30, 0.8f);
            f.particle("CLOUD", pos.x, 3.4f, pos.z, 30, 0.9f);
            if (poured < cans.length) {
                f.particle("SNOWFLAKE", cans[poured].x(), 1, cans[poured].z(), 24, 0.6f);
            }
        }
    }

    @Override
    protected boolean done() {
        return cans != null && poured >= cans.length;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (poured >= cans.length) return Coach.NONE;
        return cans[poured].coach(me, "Grab the coolant", "Carry it to the port");
    }

    @Override
    protected void pose(Act act, int t, boolean job, Frame f) {
        if (job) {
            float way = heading(new Vector3f(), dock);
            Glitch.pose(f, port).at(dock.x, 0, dock.z).rotY(way);
            Glitch.pose(f, hose).at(0, 0.45f, 0).rotY(way).scale(1, 1, PORT);
            if (poured < cans.length) {
                Tasks.Carry one = cans[poured];
                Glitch.pose(f, can).at(one.x(), one.held() ? 2.3f : 0, one.z()).rotY(t * 0.08);
                if (one.held()) f.bone(ring).hide();
                else Glitch.pose(f, ring).at(one.x(), 0, one.z()).rotY(t * 0.1);
                f.particle("SNOWFLAKE", one.x(), one.held() ? 3.1f : 0.9f, one.z(), 1, 0.2f);
            } else {
                f.bone(can).hide();
                f.bone(ring).hide();
            }
            if (t % 3 == 0) f.particle("SMOKE", pos.x, 3.8f, pos.z, 6, 0.6f);
        } else {
            f.bone(port).hide();
            f.bone(hose).hide();
            f.bone(can).hide();
            f.bone(ring).hide();
        }
        float u = act.kind.equals("vent") && t >= act.go ? seconds(act, t) : 0;
        for (int i = 0; i < SPOTS; i++) {
            boolean lit = u >= (i == 0 ? 1.5f : 2.1f) && u < 3.1f;
            if (lit) Glitch.pose(f, spots[i]).at(hot[i].x, 0, hot[i].z).rotY(i).scale(size, 1, size);
            else f.bone(spots[i]).hide();
        }
    }
}
