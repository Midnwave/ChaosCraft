package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * A hazmat giant taken over by what it was spraying. It sweeps its lance low across its front, rams it into
 * the floor to send a wall of foam with one gap in it, and slams down before its tanks vent three gas clouds.
 * Its job: a bubble of clean air wanders the yard. Stay in it, out of the gas, until the showers are charged.
 * Times match the cc_co_decontaminator model's animations.
 */
public class Decontaminator extends Strain {
    private static final float BUBBLE = 2.2f, PATH = 5.5f, GAP = 1.8f, WALL = 11, CLOUD = 1.8f;
    private static final int BLOBS = 22;

    private final Bone[] foam = new Bone[BLOBS], clouds = new Bone[3];
    private Bone ring, lid, fill;
    private float startAngle;
    private int begunAt, charge, nextLane;
    private boolean half;
    private final Map<UUID, Integer> breathed = new HashMap<>();
    /** The foam wall now crossing: where it set out, its heading, where its gap is and when it left. */
    private final Vector3f wallFrom = new Vector3f();
    private float wallYaw, gap, wallEnd;
    private int wallStart = Integer.MAX_VALUE;
    private final Vector3f[] puffs = new Vector3f[3];

    @Override
    public String model() {
        return "cc_co_decontaminator";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("spray", 1.2f, 3.0f), new Move("flush", 1.4f, 3.4f), new Move("slam", 1.3f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Stay in the clean air bubble until the showers charge!";
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "spray", "slam" -> beside(4.5f);
            case "flush" -> beside(7);
            default -> super.spot(act);
        };
    }

    @Override
    protected void dress() {
        for (int i = 0; i < BLOBS; i++) {
            foam[i] = bone();
            foam[i].add(Glitch.box("snow_block", 0, 0.6f, 0, 1.15f, 1.2f, 0.7f));
            foam[i].add(Glitch.box("white_stained_glass", 0, 1.45f, 0.05f, 0.85f, 0.7f, 0.55f)
                    .rotY(i % 3 * 0.3 - 0.3));
            if (i % 3 == 0) foam[i].add(Glitch.box("lime_stained_glass", 0.2f, 2.0f, 0, 0.4f, 0.4f, 0.4f));
        }
        for (int i = 0; i < 3; i++) {
            clouds[i] = bone();
            clouds[i].add(Glitch.box("lime_stained_glass", 0, 0.7f, 0, 2.2f, 1.2f, 2.2f));
            clouds[i].add(Glitch.box("green_stained_glass", 0.3f, 1.4f, -0.2f, 1.5f, 1.1f, 1.5f).rotY(0.7));
            clouds[i].add(Glitch.box("lime_stained_glass", -0.5f, 0.6f, 0.5f, 1.3f, 0.9f, 1.3f).rotY(1.1));
        }
        ring = bone();
        Glitch.hoop(ring, "light_blue_stained_glass", BUBBLE, 16, 0.2f, 0.1f);
        lid = bone();
        Glitch.hoop(lid, "white_stained_glass", BUBBLE * 0.75f, 12, 0.1f, 2.6f);
        fill = bone();
        Glitch.hoop(fill, "white_concrete", 1, 16, 0.14f, 0.14f);
    }

    // ---- moves ----

    @Override
    protected void plot(Act act) {
        Vector3f here = act.origin;
        switch (act.kind) {
            case "spray" -> {
                float yaw = act.yaw, reach = 10 * size;
                sweep(act, 1.2f, 2.4f, k -> wedge(here, yaw - 1.2f + 2.4f * k, 0.18f, 1.2f, reach, 0, LOW));
                mark(act.commit, when(act, 1.2f), wedge(here, yaw, 1.3f, 1.2f, reach, 0, LOW));
            }
            case "flush" -> {
                wallFrom.set(here);
                wallYaw = act.yaw;
                float off = 2 + stage.random.nextFloat() * 2;
                gap = stage.random.nextBoolean() ? off : -off;
                // Where the gap would be off the floor, it goes on the other side
                if (local(here, wallYaw, gap, 5).length() > YARD - 1.5f) gap = -gap;
                wallStart = when(act, 1.4f);
                wallEnd = -(here.x * sin(wallYaw) + here.z * cos(wallYaw)) + YARD + 1;
                float away = (float) Math.hypot(act.aim.x - here.x, act.aim.z - here.z);
                float step = 11 * speed / 20;
                for (int i = 0; 1.5f + step * i <= wallEnd; i++) plan(wallStart + i, 1, wall(1.5f + step * i));
                mark(act.commit, wallStart, wall(1.8f));
                mark(act.commit, wallStart, wall(Math.max(3, away)));
            }
            case "slam" -> {
                float far = (float) Math.hypot(act.aim.x - here.x, act.aim.z - here.z);
                act.at.set(inside(ahead(here, act.yaw, Math.max(0, far - 2.8f)), 10));
                strike(act, 1.3f, 1.45f, circle(act.aim, 2.6f * size));
                float turn = stage.random.nextFloat() * 6.28f;
                for (int i = 0; i < 3; i++) {
                    puffs[i] = ahead(act.aim, turn + i * 2.094f, 3.6f);
                    later(act, 2.1f, 2.8f, 1.45f, circle(puffs[i], CLOUD * size));
                }
            }
            default -> {
            }
        }
    }

    /** The two halves of the foam wall when it is this far out. */
    private Hit[] wall(float out) {
        Vector3f a = local(wallFrom, wallYaw, -WALL, out), b = local(wallFrom, wallYaw, gap - GAP, out),
                c = local(wallFrom, wallYaw, gap + GAP, out), d = local(wallFrom, wallYaw, WALL, out);
        return new Hit[]{new Hit.Lane(a.x, a.z, b.x, b.z, 0.9f, 0, FULL),
                new Hit.Lane(c.x, c.z, d.x, d.z, 0.9f, 0, FULL)};
    }

    @Override
    protected void perform(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "spray" -> {
                if (moment(act, t, 0.3f)) f.sound("block.piston.extend", pos.x, 3, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.2f)) f.sound("block.fire.extinguish", pos.x, 1, pos.z, 3f, 0.6f);
                if (u >= 1.2f && u <= 2.4f) {
                    float a = act.yaw - 1.2f + 2.4f * (u - 1.2f) / 1.2f;
                    for (float d = 2; d < 10; d += 1.6f) {
                        Vector3f p = ahead(act.origin, a, d);
                        f.particle("CLOUD", p.x, 0.4f, p.z, 3, 0.25f);
                        f.particle("HAPPY_VILLAGER", p.x, 0.5f, p.z, 1, 0.3f);
                    }
                    if (t % 4 == 0) f.sound("block.bubble_column.upwards_inside", pos.x, 1, pos.z, 3f, 1.4f);
                }
            }
            case "flush" -> {
                if (moment(act, t, 0.3f)) {
                    f.notice("A wall of foam: find the gap!", 0xE0FFE0);
                    f.sound("block.brewing_stand.brew", pos.x, 3, pos.z, 3f, 0.5f);
                }
                if (moment(act, t, 1.4f)) {
                    f.sound("entity.generic.splash", pos.x, 0, pos.z, 3f, 0.5f);
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 1.5f, 0.8f);
                }
                if (t >= wallStart && t % 5 == 0) {
                    Vector3f p = local(wallFrom, wallYaw, 0, 1.5f + 11 * speed / 20 * (t - wallStart));
                    f.sound("entity.generic.splash", p.x, 1, p.z, 2f, 1.3f);
                }
            }
            case "slam" -> {
                if (u >= 0.6f && u <= 1.35f) pos.set(act.origin).lerp(act.at, smooth(clamp01((u - 0.6f) / 0.65f)));
                if (moment(act, t, 0.5f)) f.sound("entity.ravager.roar", pos.x, 3, pos.z, 1.5f, 0.7f);
                if (moment(act, t, 1.3f)) {
                    f.sound("entity.generic.explode", act.aim.x, 0, act.aim.z, 2f, 0.8f);
                    f.particle("EXPLOSION", act.aim.x, 0.4f, act.aim.z, 4, 1.2f);
                    Glitch.burst(f, act.aim.x, 0.5f, act.aim.z, 1.4f);
                }
                if (moment(act, t, 2.1f)) {
                    f.sound("block.fire.extinguish", pos.x, 3, pos.z, 3f, 0.8f);
                    for (Vector3f cloud : puffs) {
                        f.particle("SNEEZE", cloud.x, 0.9f, cloud.z, 24, 0.8f);
                        f.sound("entity.puffer_fish.blow_out", cloud.x, 1, cloud.z, 2f, 0.6f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the bubble ----

    /** Where the middle of the bubble is at a tick. */
    private Vector3f bubble(int t) {
        float a = startAngle + 0.012f * speed * (t - begunAt);
        return new Vector3f(sin(a) * PATH, 0, cos(a) * PATH);
    }

    private int hold() {
        return ticks(stage.option("hold-seconds"));
    }

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f target = stage.target.pos;
        // Starts a short walk from the target, not under their feet
        startAngle = (float) Math.atan2(target.x, target.z) + (stage.random.nextBoolean() ? 1.1f : -1.1f);
        begunAt = now;
        charge = 0;
        half = false;
        breathed.clear();
        nextLane = now + ticks(3.0f);
        Vector3f at = bubble(now);
        f.particle("END_ROD", at.x, 1, at.z, 30, 1.5f);
        f.sound("block.conduit.activate", at.x, 1, at.z, 3f, 1.6f);
        animate(null, 0);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Vector3f at = bubble(t);
        boolean anyone = false;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(at.x, at.z) > BUBBLE) continue;
            anyone = true;
            int stay = breathed.merge(actor.id, 1, Integer::sum);
            if (stay % 60 == 0) stage.release(actor);
        }
        if (anyone) {
            charge++;
            if (charge % 6 == 0) {
                f.sound("block.note_block.chime", at.x, 1, at.z, 1.5f, 0.6f + 1.4f * charge / hold());
            }
            if (!half && charge * 2 >= hold()) {
                half = true;
                f.notice("Half charged: stay with it!", 0x80E0FF);
            }
        }
        if (t >= nextLane && t + lead() + 6 < failAt(act)) {
            Vector3f then = bubble(t + lead());
            float way = (float) Math.atan2(then.x, then.z);
            Hit.Lane gas = strip(new Vector3f(), way, 1.5f, YARD, 1.1f);
            plan(t + lead(), 3, gas);
            mark(t, t + lead(), gas);
            f.sound("block.respawn_anchor.charge", then.x, 1, then.z, 2f, 1.5f);
            nextLane = t + Math.max(lead() + 14, ticks(1.8f));
        }
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Lane lane) {
                for (float k = 0; k <= 1; k += 0.08f) {
                    f.particle("SNEEZE", lerp(lane.x1(), lane.x2(), k), 0.6f, lerp(lane.z1(), lane.z2(), k), 4, 0.3f);
                }
            }
        }
        if (t % 5 == 0) f.particle("END_ROD", at.x, 2.2f, at.z, 3, 1.2f);
    }

    @Override
    protected boolean done() {
        return charge >= hold();
    }

    @Override
    protected void beaten(Act act, Frame f) {
        f.notice("Decontamination shower!", 0x80E0FF);
        f.sound("block.water.ambient", pos.x, 4, pos.z, 3f, 1.4f);
        f.sound("block.fire.extinguish", pos.x, 3, pos.z, 3f, 0.5f);
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        Vector3f at = bubble(t + 3);
        return Coach.run(at.x, at.z, "Stay in the clean air");
    }

    @Override
    protected void pose(Act act, int t, boolean job, Frame f) {
        if (job) {
            Vector3f at = bubble(t);
            Glitch.pose(f, ring).at(at.x, 0, at.z).rotY(t * 0.04);
            Glitch.pose(f, lid).at(at.x, 0.15f * sin(t * 0.2), at.z).rotY(-t * 0.06);
            float share = Math.max(0.05f, clamp01(charge / (float) hold()));
            Glitch.pose(f, fill).at(at.x, 0, at.z).scale(BUBBLE * share, 1, BUBBLE * share);
        } else {
            f.bone(ring).hide();
            f.bone(lid).hide();
            f.bone(fill).hide();
        }
        if (finished(act) && t % 2 == 0) {
            f.particle("SPLASH", pos.x, 5, pos.z, 40, 1.2f);
            f.particle("FALLING_WATER", pos.x, 6, pos.z, 16, 1.4f);
        }
        int used = 0;
        if (act.kind.equals("flush") && t >= wallStart) {
            float out = 1.5f + 11 * speed / 20 * (t - wallStart);
            if (out <= wallEnd) {
                for (float x = -WALL + 0.5f; x < WALL && used < BLOBS; x += 1.1f) {
                    if (Math.abs(x - gap) < GAP + 0.4f) continue;
                    Vector3f p = local(wallFrom, wallYaw, x, out);
                    if (p.length() > YARD + 1) continue;
                    Glitch.pose(f, foam[used]).at(p.x, 0.1f * sin(t * 0.8 + used), p.z).rotY(wallYaw);
                    used++;
                }
            }
        }
        for (int i = used; i < BLOBS; i++) f.bone(foam[i]).hide();
        float u = act.kind.equals("slam") && t >= act.go ? seconds(act, t) : 0;
        for (int i = 0; i < 3; i++) {
            if (u >= 2.1f && u < 2.85f) {
                float grown = 0.7f + 0.3f * clamp01((u - 2.1f) / 0.2f);
                Glitch.pose(f, clouds[i]).at(puffs[i].x, 0, puffs[i].z).rotY(t * 0.1 + i)
                        .scale(grown * size, grown, grown * size);
            } else {
                f.bone(clouds[i]).hide();
            }
        }
    }
}
