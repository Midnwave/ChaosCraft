package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The dockyard golem built round a chain drum. It casts both claws wide, snaps them shut like scissors
 * (jump) and drags itself down the middle; it spins them round itself on long low chains; and it reels
 * the whole floor in before bursting, then pays it back out into a ring of spikes. Times and reach
 * match the cc_winch_golem model's animations.
 */
public class WinchGolem extends ChainBossScript {
    private static final Vector3f MIDDLE = new Vector3f(0, 0, 3);
    private static final float YARD = 10.5f;
    private static final float REACH = 9f, TRAVEL = 8f;
    private static final float SPREAD = (float) Math.toRadians(32), SHUT = (float) Math.toRadians(2.5f);
    private static final float OMEGA = 180f, FLAIL_LEN = 5.4f, RAMP = 0.4f, FULL = 1.2f, EASE = 4.2f;
    private static final float BURST = 5.5f, RIM = 4f;
    private static final int WALK = 36;
    private static final int SPOKES = 8, LINKS = 7;

    private Bone scissor, chargeLane, burstRing;
    private final Bone[] spokes = new Bone[SPOKES];
    private final Bone[] spikes = new Bone[3];
    private final Bone[] flailArcs = new Bone[2];

    @Override
    public String model() {
        return "cc_winch_golem";
    }

    // ---- the running order ----

    @Override
    protected void plan() {
        pos.set(0, 0, 6);
        int count = Math.round(stage.option("attacks"));
        List<String> kinds = new ArrayList<>(List.of("charge"));
        List<String> rest = new ArrayList<>(List.of("flail", "haul"));
        Collections.shuffle(rest, stage.random);
        kinds.addAll(rest);
        String[] all = {"charge", "flail", "haul"};
        while (kinds.size() < count) {
            String next = all[stage.random.nextInt(all.length)];
            if (!next.equals(kinds.getLast())) kinds.add(next);
        }

        add("spawn", 0, 0, 2.4f);
        int walk = Math.round(WALK / speed);
        for (String kind : kinds.subList(0, count)) {
            switch (kind) {
                case "charge" -> add(kind, walk, 1.25f, 4.0f);
                case "flail" -> add(kind, walk, FULL, FLAIL_LEN);
                default -> add(kind, walk, 2.4f, 5.0f);
            }
        }
        add("death", 0, 0, 2.0f);
        buildBlocks();
        rail(Fence.circle(MIDDLE.x, MIDDLE.z, YARD));
    }

    private void buildBlocks() {
        scissor = bone();
        for (int side = -1; side <= 1; side += 2) {
            float a = side * SPREAD;
            for (float d = 2; d <= REACH; d += 1.4f) {
                scissor.add(Part.box("orange_concrete", sin(a) * d * size, 0.04f, cos(a) * d * size, 0.16f, 0.04f, 0.7f)
                        .rotY(a).ghost());
            }
        }
        chargeLane = bone();
        for (float d = 1; d <= TRAVEL; d += 1) {
            for (int side = -1; side <= 1; side += 2) {
                chargeLane.add(Part.box("red_concrete", side * 1.9f * size, 0.05f, d * size, 0.16f, 0.05f, 0.7f).ghost());
            }
        }
        burstRing = bone().addAll(Shapes.ring("red_concrete", BURST * size, 40, 0.22f, 0.08f, 0.06f));
        burstRing.parts.forEach(Part::ghost);
        // The chains in the floor: they crawl in as it reels and out as it pays out
        for (int i = 0; i < SPOKES; i++) {
            spokes[i] = bone();
            for (int k = 0; k < LINKS; k++) {
                spokes[i].add(Part.box("iron_chain[axis=z]", 0, 0.12f, k * 1.3f * size, 0.5f, 0.5f, 0.9f).ghost());
            }
        }
        float[] radii = {4.8f, 6.9f, 9.2f};
        int[] counts = {14, 20, 26};
        for (int ring = 0; ring < spikes.length; ring++) {
            spikes[ring] = bone();
            for (int i = 0; i < counts[ring]; i++) {
                double a = Math.PI * 2 * (i + ring * 0.4) / counts[ring];
                float r = radii[ring] * size;
                spikes[ring].add(Part.box("pointed_dripstone[thickness=tip,vertical_direction=up]", sin(a) * r, 0.7f,
                        cos(a) * r, 1.1f, 1.4f, 1.1f).ghost());
            }
        }
        for (int i = 0; i < flailArcs.length; i++) {
            flailArcs[i] = bone();
            flailArcs[i].addAll(Shapes.ring("orange_concrete", 1.1f * size, 10, 0.12f, 0.06f, 0.05f));
            flailArcs[i].parts.forEach(Part::ghost);
        }
    }

    // ---- where everything is ----

    @Override
    protected void leave(Act act) {
        if (!act.kind.equals("charge")) {
            act.at.set(MIDDLE);
            return;
        }
        // It squares up on the side of you nearest the middle, so the drag runs through where you are
        Vector3f target = stage.target.pos;
        Vector3f inward = new Vector3f(MIDDLE.x - target.x, 0, MIDDLE.z - target.z);
        if (inward.lengthSquared() < 1) inward.set(pos.x - target.x, 0, pos.z - target.z);
        if (inward.lengthSquared() < 0.1f) inward.set(0, 0, 1);
        inward.normalize().mul(4.5f);
        Vector3f spot = new Vector3f(target.x + inward.x, 0, target.z + inward.z);
        Vector3f out = new Vector3f(spot).sub(MIDDLE);
        if (out.length() > 8.5f) spot.set(out.normalize().mul(8.5f).add(MIDDLE));
        act.at.set(spot);
    }

    @Override
    protected void commit(Act act) {
        Vector3f target = stage.target.pos;
        act.yaw = pos.distanceSquared(target.x, 0, target.z) < 0.04f ? yaw : heading(pos, target);
        act.aim.set(pos);
    }

    private static float claw(float u) {
        return lerp(SPREAD, SHUT, smooth((u - 1.7f) / 0.5f));
    }

    private static float travel(float u) {
        return TRAVEL * smooth((u - 2.45f) / 0.8f);
    }

    /** Degrees the golem has turned in a flail; the same curve the model spins with. */
    private static float spin(float u) {
        if (u < RAMP) return 0;
        if (u < FULL) return OMEGA * (u - RAMP) * (u - RAMP) / (2 * (FULL - RAMP));
        float base = OMEGA * (FULL - RAMP) / 2;
        if (u < EASE) return base + OMEGA * (u - FULL);
        float v = Math.min(u - EASE, FLAIL_LEN - EASE);
        return base + OMEGA * (EASE - FULL) + OMEGA * (v - v * v / (2 * (FLAIL_LEN - EASE)));
    }

    /** Blocks from the middle to each claw during a flail. */
    private static float radius(float u) {
        if (u < RAMP) return 1.6f;
        if (u < FULL) return lerp(1.6f, 5.5f, smooth((u - RAMP) / (FULL - RAMP)));
        if (u <= EASE) return 5.5f + 2.5f * sin(Math.PI * 2 * (u - FULL) / 2.0);
        return lerp(5.5f, 1.6f, smooth((u - EASE) / (5.0f - EASE)));
    }

    /** The attack heading of one of the two claws; the model's angles turn the other way from headings. */
    private float clawHeading(Act act, int side, float u) {
        return act.yaw - (float) Math.toRadians(spin(u) + side * 90);
    }

    @Override
    protected void zones(Act act, int t, List<Hit> hits) {
        if (!act.set || t < act.go) return;
        float u = seconds(act, t);
        float step = speed / 20f;
        Vector3f from = act.aim;
        switch (act.kind) {
            case "charge" -> {
                if (during(act, t, 1.25f, 1.4f)) {
                    for (int side = -1; side <= 1; side += 2) {
                        Vector3f bite = ahead(from, act.yaw + side * SPREAD, REACH * size);
                        hits.add(new Hit.Circle(bite.x, bite.z, 1.6f * size, 0, 1.8f));
                    }
                }
                if (u >= 1.7f - 1e-3f && u <= 2.2f + 1e-3f) {
                    for (int side = -1; side <= 1; side += 2) {
                        float now = act.yaw + side * claw(u), before = act.yaw + side * claw(u - step);
                        hits.add(new Hit.Sector(from.x, from.z, 1.6f * size, REACH * size, before, now, 0, 0.55f));
                        Vector3f tip = ahead(from, now, REACH * size);
                        hits.add(new Hit.Circle(tip.x, tip.z, 0.8f * size, 0, 1.5f));
                    }
                }
                if (u >= 2.45f - 1e-3f && u <= 3.25f + 1e-3f) {
                    Vector3f body = ahead(from, act.yaw, travel(u) * size);
                    hits.add(new Hit.Circle(body.x, body.z, 1.9f * size, 0, 3f));
                }
            }
            case "flail" -> {
                if (u < FULL - 1e-3f || u > EASE + 1e-3f) return;
                float reach = radius(u) * size;
                for (int side = -1; side <= 1; side += 2) {
                    float now = clawHeading(act, side, u), before = clawHeading(act, side, u - step);
                    Vector3f tip = ahead(from, now, reach);
                    hits.add(new Hit.Circle(tip.x, tip.z, 1.1f * size, 0, 1.8f));
                    hits.add(new Hit.Sector(from.x, from.z, 1.6f * size, Math.max(1.8f, reach - 0.8f), before, now,
                            0, 0.55f));
                }
            }
            case "haul" -> {
                if (during(act, t, 2.4f, 2.55f)) hits.add(new Hit.Circle(from.x, from.z, BURST * size, 0, 2.5f));
                if (during(act, t, 4.4f, 4.7f)) {
                    hits.add(new Hit.Sector(from.x, from.z, RIM * size, 2 * YARD, (float) -Math.PI, (float) Math.PI,
                            0, 1.8f));
                }
            }
            default -> {
            }
        }
    }

    // ---- what it does and how it looks ----

    @Override
    public Fence fence(int t) {
        Act act = act(t);
        if (act.kind.equals("death")) return null;
        if (act.kind.equals("flail") && act.set && t >= act.go) {
            return Fence.ring(act.aim.x, act.aim.z, 1.5f * size, 9.3f * size);
        }
        return Fence.circle(MIDDLE.x, MIDDLE.z, YARD);
    }

    @Override
    protected void run(Act act, int t, Frame f) {
        switch (act.kind) {
            case "spawn" -> {
                face(stage.target.pos, 9);
                play("spawn", act.go);
                if (moment(act, t, 0.3f)) f.sound("block.grindstone.use", pos.x, 3, pos.z, 2.5f, 0.6f);
                if (moment(act, t, 1.65f)) {
                    f.sound("block.anvil.land", pos.x, 1, pos.z, 2f, 0.6f);
                    f.particle("CRIT", pos.x, 2.5f, pos.z, 30, 1.2f);
                }
            }
            case "death" -> {
                play("death", act.go);
                if (t == act.go) f.sound("entity.iron_golem.death", pos.x, 3, pos.z, 2.5f, 0.5f);
                if (moment(act, t, 1.25f)) {
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 2f, 0.5f);
                    f.particle("LARGE_SMOKE", pos.x, 1.5f, pos.z, 40, 1.4f);
                }
            }
            default -> {
                if (t < act.commit) walk(act, t, f);
                else if (t < act.go) {
                    turn(act, t);
                    if (!playing("idle")) play("idle", t);
                } else {
                    yaw = act.yaw;
                    play(act.kind, act.go);
                    move(act, t, f);
                }
                if (t == act.commit) warning(act, f);
            }
        }
        pose(act, t, f);
    }

    /** Stomps to where the move starts, arriving exactly as it commits. */
    private void walk(Act act, int t, Frame f) {
        float away = (float) Math.hypot(act.at.x - pos.x, act.at.z - pos.z);
        int left = act.commit - t;
        if (away < 0.05f) {
            face(stage.target.pos, 10);
            if (!playing("idle")) play("idle", t);
            return;
        }
        face(act.at, 30);
        float step = away / Math.max(1, left);
        pos.x += (act.at.x - pos.x) / away * step;
        pos.z += (act.at.z - pos.z) / away * step;
        if (!playing("walk")) play("walk", t);
        if (t % 8 == 0) f.sound("entity.iron_golem.step", pos.x, 0, pos.z, 1.8f, 0.5f);
    }

    private void warning(Act act, Frame f) {
        switch (act.kind) {
            case "charge" -> f.sound("block.piston.contract", pos.x, 3, pos.z, 2.5f, 0.5f);
            case "flail" -> f.sound("block.grindstone.use", pos.x, 3, pos.z, 2.5f, 1.4f);
            case "haul" -> {
                f.sound("block.respawn_anchor.charge", pos.x, 3, pos.z, 2.5f, 0.6f);
                f.notice("It's reeling the floor in!", 0xF0A030);
            }
            default -> {
            }
        }
    }

    private void move(Act act, int t, Frame f) {
        float u = seconds(act, t);
        Vector3f from = act.aim;
        switch (act.kind) {
            case "charge" -> {
                pos.set(ahead(from, act.yaw, travel(u) * size));
                if (moment(act, t, 1.0f)) f.sound("entity.fishing_bobber.throw", from.x, 3, from.z, 3f, 0.4f);
                if (moment(act, t, 1.25f)) {
                    for (int side = -1; side <= 1; side += 2) {
                        Vector3f bite = ahead(from, act.yaw + side * SPREAD, REACH * size);
                        f.sound("block.anvil.land", bite.x, 0, bite.z, 1.5f, 0.7f);
                        f.particle("CRIT", bite.x, 0.3f, bite.z, 30, 0.8f);
                    }
                }
                if (moment(act, t, 1.7f)) f.sound("block.chain.break", from.x, 1, from.z, 3f, 0.5f);
                if (moment(act, t, 2.45f)) f.sound("entity.ravager.roar", pos.x, 3, pos.z, 2f, 0.6f);
                if (u > 2.45f && u < 3.25f && t % 2 == 0) f.particle("LARGE_SMOKE", pos.x, 0.3f, pos.z, 8, 0.8f);
            }
            case "flail" -> {
                if (u >= FULL && u <= EASE && (t - act.go) % 10 == 0) {
                    f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.5f);
                }
                for (int side = -1; side <= 1; side += 2) {
                    if (u < FULL || u > EASE) break;
                    Vector3f tip = ahead(from, clawHeading(act, side, u), radius(u) * size);
                    f.particle("CRIT", tip.x, 0.8f, tip.z, 4, 0.3f);
                }
            }
            case "haul" -> haul(act, t, u, f);
            default -> {
            }
        }
    }

    /** Drags everyone in, then shoves them out again. */
    private void haul(Act act, int t, float u, Frame f) {
        boolean in = u >= 0.8f && u < 2.4f, out = u >= 2.8f && u < 4.4f;
        if ((in || out) && (t - act.go) % 5 == 0) {
            float pull = stage.option("pull") * size;
            for (Actor actor : stage.actors) {
                float dx = act.aim.x - actor.pos.x, dz = act.aim.z - actor.pos.z;
                float away = (float) Math.hypot(dx, dz);
                if (away < (in ? 1.6f : 0.3f) || away > YARD + 3 || out && away > YARD - 1) continue;
                float way = in ? pull / away : -pull / away;
                f.push(actor.pos.x, actor.pos.z, 0.4f, dx * way, 0, dz * way);
            }
            f.sound("block.chain.step", act.aim.x, 1, act.aim.z, 2.5f, in ? 0.5f : 1.3f);
        }
        if (moment(act, t, 0.8f)) f.sound("block.anvil.land", act.aim.x, 0, act.aim.z, 2f, 0.6f);
        if (moment(act, t, 2.4f)) {
            f.sound("entity.generic.explode", act.aim.x, 1, act.aim.z, 2f, 0.6f);
            f.particle("EXPLOSION", act.aim.x, 1, act.aim.z, 14, 3f);
        }
        if (moment(act, t, 4.4f)) {
            f.sound("item.mace.smash_ground_heavy", act.aim.x, 0, act.aim.z, 3f, 0.8f);
            for (int i = 0; i < 16; i++) {
                double a = Math.PI * 2 * i / 16;
                f.particle("CLOUD", act.aim.x + sin(a) * 7 * size, 0.3f, act.aim.z + cos(a) * 7 * size, 5, 0.6f);
            }
        }
    }

    private void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean charge = act.set && act.kind.equals("charge");
        Frame.State marks = f.bone(scissor);
        if (charge && u < 1.7f) marks.at(act.aim.x, 0, act.aim.z).rotY(act.yaw);
        else marks.hide();
        Frame.State lane = f.bone(chargeLane);
        if (charge && u >= 1.7f && u < 3.25f) lane.at(act.aim.x, 0, act.aim.z).rotY(act.yaw);
        else lane.hide();

        boolean flail = act.set && act.kind.equals("flail") && u >= RAMP && u <= EASE;
        for (int i = 0; i < flailArcs.length; i++) {
            Frame.State ring = f.bone(flailArcs[i]);
            if (!flail) {
                ring.hide();
                continue;
            }
            Vector3f tip = ahead(act.aim, clawHeading(act, i * 2 - 1, u), radius(u) * size);
            ring.at(tip.x, 0, tip.z);
        }

        boolean haul = act.set && act.kind.equals("haul") && t >= act.commit;
        Frame.State burst = f.bone(burstRing);
        if (haul && u < 2.55f) {
            float pulse = 1 + 0.025f * sin(t * 0.9);
            burst.at(act.aim.x, 0, act.aim.z).scale(pulse, 1, pulse);
        } else {
            burst.hide();
        }
        boolean flowing = haul && u >= 0.8f && u < 4.4f;
        for (int i = 0; i < SPOKES; i++) {
            Frame.State spoke = f.bone(spokes[i]);
            if (!flowing) {
                spoke.hide();
                continue;
            }
            float a = (float) (Math.PI * 2 * i / SPOKES);
            float crawl = (u * 3.2f) % 1.3f;
            float start = 1.4f + (u < 2.55f ? 1.3f - crawl : crawl);
            spoke.at(act.aim.x + sin(a) * start * size, 0, act.aim.z + cos(a) * start * size).rotY(a);
        }
        for (int ring = 0; ring < spikes.length; ring++) {
            Frame.State row = f.bone(spikes[ring]);
            if (!haul || u < 2.6f || u > 4.95f) {
                row.hide();
                continue;
            }
            // Their points peek out of the floor first, then they spear up
            float up = u < 4.4f ? -1.15f : u < 4.75f ? 0 : -(u - 4.75f) * 7;
            row.at(act.aim.x, up, act.aim.z);
            if (u < 4.4f && t % 6 == 0) {
                double a = stage.random.nextDouble() * Math.PI * 2;
                float r = (RIM + 1 + ring * 2) * size;
                f.particle("SMOKE", act.aim.x + sin(a) * r, 0.2f, act.aim.z + cos(a) * r, 4, 0.3f);
            }
        }
    }

    // ---- the dodge ----

    /** The reel is answered in two moves: get far out before it bursts, then get back in. */
    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (!act.kind.equals("haul") || !act.set || seconds(act, t) > 4.7f) return super.coach(t, me);
        boolean bursting = seconds(act, t) < 2.55f;
        float dx = me.pos.x - act.aim.x, dz = me.pos.z - act.aim.z;
        float away = (float) Math.hypot(dx, dz);
        float wanted = (bursting ? BURST + 1.4f : RIM - 1.8f) * size;
        if (away < 0.1f) {
            dx = 0;
            dz = -1;
            away = 1;
        }
        return Coach.run(act.aim.x + dx / away * wanted, act.aim.z + dz / away * wanted,
                bursting ? "Fight the pull: get far out!" : "Now get back in close!");
    }
}
