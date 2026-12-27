package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A stone beast off the prison wall. It claws with one side and then the other, leaps and slams down, and
 * screeches out rings that alternate low (jump) and high (sneak). When it starts to rage, hold the sun plate
 * until the lamp over it is bright enough to turn the thing back to stone, while shards rain on you and
 * rings roll off its feet. Times match the cc_chained_gargoyle model's animations.
 */
public class ChainedGargoyle extends JailBoss {
    private static final float[] SCREECH = {1.2f, 2.15f, 3.1f};
    private static final float CLAW = 5.2f, PLATE = 2.4f, SHARD = 1.3f;

    private final Bone[] lows = new Bone[2], claws = new Bone[2];
    private Bone high, plate, lamp, beam, roll;

    private Tasks.Charge sun;
    private final List<Hit.Circle> shards = new ArrayList<>();
    private final List<Integer> shardAt = new ArrayList<>();
    private final List<Integer> ringAt = new ArrayList<>();
    private int nextShard, nextRing;

    @Override
    public String model() {
        return "cc_chained_gargoyle";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("swipe", 1.1f, 2.6f), new Move("dive", 1.6f, 3.0f), new Move("screech", 1.2f, 4.0f));
    }

    @Override
    protected float jobSeconds() {
        return 24;
    }

    @Override
    protected String task() {
        return "Stand on the sun plate until the lamp turns it to stone!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < 2; i++) {
            Bone low = lows[i] = bone();
            low.addAll(Shapes.ring("deepslate_tiles", 1, 40, 0.05f, 0.26f, 0.16f));
            low.parts.forEach(Part::ghost);
            Bone claw = claws[i] = bone();
            for (float d = 1.6f; d <= CLAW; d += 0.9f) {
                claw.add(Part.box("cobbled_deepslate", 0, 0.1f, d, 0.22f, 0.16f, 0.6f).ghost());
            }
        }
        high = bone();
        high.addAll(Shapes.ring("light_gray_stained_glass", 1, 40, 2.0f, 0.2f, 0.16f));
        high.parts.forEach(Part::ghost);
        roll = bone();
        roll.addAll(Shapes.ring("cobblestone", 1, 40, 0.05f, 0.24f, 0.16f));
        roll.parts.forEach(Part::ghost);
        plate = bone();
        plate.addAll(Shapes.ring("gold_block", PLATE, 28, 0.02f, 0.3f, 0.1f));
        plate.parts.forEach(Part::ghost);
        plate.add(Part.box("yellow_concrete", 0, 0.03f, 0, 1.6f, 0.05f, 1.6f).glow(0xFFE060).ghost());
        lamp = bone();
        lamp.add(Part.box("glowstone", 0, 0, 0, 0.8f, 0.8f, 0.8f).glow(0xFFE060).ghost());
        lamp.add(Part.box("gold_block", 0, 0.5f, 0, 1.1f, 0.2f, 1.1f).ghost());
        lamp.add(Part.box("iron_bars", 0, 1.4f, 0, 0.3f, 1.6f, 0.3f).ghost());
        beam = bone();
        beam.add(Part.box("yellow_stained_glass", 0, 2.5f, 0, 1, 5, 1).glow(0xFFF090).ghost());
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "swipe" -> beside(4);
            case "dive" -> beside(8);
            case "screech" -> beside(7);
            default -> super.spot(act);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        act.origin.set(pos);
        if (act.kind.equals("dive")) {
            act.at.set(act.aim);
            if (act.at.length() > 9.5f) act.at.normalize().mul(9.5f);
        }
    }

    /** The middle of each claw's side: the right one first. */
    private static float clawWay(Act act, int side) {
        return act.yaw + (side == 0 ? -0.75f : 0.75f);
    }

    private static float screechRadius(float u, int i) {
        float r = 1.5f + (u - SCREECH[i]) * 11;
        return u >= SCREECH[i] && r <= 11.5f ? r : -1;
    }

    private float ringRadius(int born, int t) {
        float r = 2 + (t - born) * 0.62f;
        return t >= born && r <= YARD ? r : -1;
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        if (act.kind.equals("job")) {
            for (int i = 0; i < shards.size(); i++) {
                if (t >= shardAt.get(i) && t < shardAt.get(i) + 5) hits.add(shards.get(i));
            }
            for (int born : ringAt) {
                float r = ringRadius(born, t);
                if (r > 0) hits.add(new Hit.Ring(0, 0, r, 0.3f, 0, 0.35f));
            }
            return;
        }
        Vector3f start = act.origin;
        switch (act.kind) {
            case "swipe" -> {
                for (int side = 0; side < 2; side++) {
                    float at = side == 0 ? 1.1f : 1.6f;
                    if (during(act, t, at, at + 0.15f)) {
                        hits.add(wedge(start, clawWay(act, side), 0.95f, 0, CLAW * size, 0, 2.4f));
                    }
                }
            }
            case "dive" -> {
                if (during(act, t, 1.6f, 1.75f)) {
                    hits.add(new Hit.Circle(act.at.x, act.at.z, 3.0f * size, 0, 2.6f));
                }
                if (u >= 1.85f && u <= 2.6f) {
                    hits.add(new Hit.Ring(act.at.x, act.at.z, (3 + (u - 1.85f) * 8) * size, 0.4f, 0, 0.55f));
                }
            }
            case "screech" -> {
                for (int i = 0; i < SCREECH.length; i++) {
                    float r = screechRadius(u, i);
                    if (r < 0) continue;
                    if (i == 1) hits.add(new Hit.Ring(start.x, start.z, r, 0.4f, 1.55f, 2.8f));
                    else hits.add(new Hit.Ring(start.x, start.z, r, 0.4f, 0, 0.55f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "swipe" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.ravager.ambient", pos.x, 2, pos.z, 2f, 1.3f);
                for (int side = 0; side < 2; side++) {
                    if (!moment(act, t, side == 0 ? 1.1f : 1.6f)) continue;
                    Vector3f at = ahead(act.origin, clawWay(act, side), 3);
                    f.sound("entity.player.attack.sweep", at.x, 1, at.z, 3f, 0.5f);
                    f.sound("block.stone.break", at.x, 0, at.z, 3f, 0.6f);
                    f.particle("SWEEP_ATTACK", at.x, 1, at.z, 6, 1.4f);
                }
            }
            case "dive" -> {
                float k = clamp01((u - 0.9f) / 0.7f);
                pos.set(act.origin).lerp(act.at, smooth(k));
                height = u < 1.6f ? sin(Math.PI * k) * 4.5f : 0;
                if (moment(act, t, 0.9f)) f.sound("entity.ender_dragon.flap", pos.x, 3, pos.z, 3f, 0.8f);
                if (moment(act, t, 1.6f)) {
                    f.sound("item.mace.smash_ground_heavy", act.at.x, 0, act.at.z, 3f, 0.6f);
                    f.sound("block.stone.break", act.at.x, 0, act.at.z, 3f, 0.5f);
                    burst(f, "CLOUD", act.at.x, act.at.z, 2.6f, 16);
                    f.particle("CRIT", act.at.x, 0.4f, act.at.z, 30, 1.6f);
                }
            }
            case "screech" -> {
                for (int i = 0; i < SCREECH.length; i++) {
                    if (!moment(act, t, SCREECH[i])) continue;
                    f.sound("entity.phantom.death", pos.x, 3, pos.z, 3f, i == 1 ? 1.4f : 0.6f);
                    f.particle("SONIC_BOOM", pos.x + sin(yaw) * 1.8f, i == 1 ? 2.2f : 1, pos.z + cos(yaw) * 1.8f, 1, 0);
                }
            }
            default -> {
            }
        }
    }

    // ---- the sun plate ----

    @Override
    protected void begin(Act act, Frame f) {
        Vector3f target = stage.target.pos;
        float away = (float) Math.atan2(target.x, target.z) + (float) Math.PI
                + (stage.random.nextFloat() - 0.5f) * 1.6f;
        Vector3f at = ahead(new Vector3f(), away, 6.8f);
        sun = new Tasks.Charge(at.x, at.z, PLATE, Math.round(150 / speed));
        f.sound("block.beacon.activate", at.x, 1, at.z, 3f, 1.2f);
        f.particle("END_ROD", at.x, 0.5f, at.z, 30, 1.6f);
        shards.clear();
        shardAt.clear();
        ringAt.clear();
        nextShard = now + Math.max(30, stage.warn() + 10);
        nextRing = now + Math.max(50, stage.warn() + 30);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        boolean lit = sun.update(stage.actors);
        if (lit && t % 6 == 0) {
            f.particle("END_ROD", sun.x, 0.6f, sun.z, 6, 1.2f);
            f.sound("block.note_block.chime", sun.x, 1, sun.z, 2f, 0.6f + 1.2f * sun.fraction());
        }
        if (t >= nextShard && t + lead() < failAt(act)) {
            Vector3f at = stage.target.pos;
            shards.add(new Hit.Circle(at.x, at.z, SHARD * size, 0, 2.4f));
            shardAt.add(t + Math.max(24, lead()));
            nextShard = t + Math.round(46 / speed);
            replan();
        }
        if (t >= nextRing && t + lead() + 20 < failAt(act)) {
            ringAt.add(t + Math.max(24, lead()));
            nextRing = t + Math.round(90 / speed);
            f.sound("entity.ravager.roar", 0, 2, 0, 3f, 1.2f);
            replan();
        }
        for (int i = 0; i < shards.size(); i++) {
            Hit.Circle c = shards.get(i);
            int left = shardAt.get(i) - t;
            if (left > 0 && left <= 10) f.prop("shard" + shardAt.get(i), "item:flint", c.x(), left * 0.7f, c.z(),
                    t * 0.4f, 3);
            if (left == 0) {
                f.particle("CRIT", c.x(), 0.4f, c.z(), 20, 0.6f);
                f.sound("block.deepslate.break", c.x(), 0, c.z(), 2f, 0.8f);
            }
        }
    }

    @Override
    protected boolean done() {
        return sun != null && sun.full();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return sun == null ? Coach.NONE : sun.coach("Hold the sun plate");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        if (!(act.kind.equals("dive") && act.set && t >= act.go)) height = 0;
        for (int side = 0; side < 2; side++) {
            float at = side == 0 ? 1.1f : 1.6f;
            if (act.kind.equals("swipe") && u >= at && u < at + 0.35f) {
                float sweep = clamp01((u - at) / 0.15f);
                float way = clawWay(act, side) + (side == 0 ? -1 : 1) * 0.8f * (1 - 2 * sweep);
                f.bone(claws[side]).at(act.origin.x, 0, act.origin.z).rotY(way);
            } else {
                f.bone(claws[side]).hide();
            }
        }
        for (int i = 0; i < 2; i++) {
            float r = act.kind.equals("screech") ? screechRadius(u, i * 2) : -1;
            if (i == 0 && act.kind.equals("dive") && u >= 1.85f && u <= 2.6f) {
                r = (3 + (u - 1.85f) * 8) * size;
                f.bone(lows[0]).at(act.at.x, 0, act.at.z).scale(r, 1, r);
            } else if (r > 0) {
                f.bone(lows[i]).at(act.origin.x, 0, act.origin.z).scale(r, 1, r);
            } else {
                f.bone(lows[i]).hide();
            }
        }
        float top = act.kind.equals("screech") ? screechRadius(u, 1) : -1;
        if (top > 0) f.bone(high).at(act.origin.x, 0, act.origin.z).scale(top, 1, top);
        else f.bone(high).hide();

        boolean job = act.kind.equals("job") && act.set && t >= act.go && sun != null && t < failAt(act);
        float r = -1;
        if (job && !finished(act)) {
            for (int born : ringAt) {
                float at = ringRadius(born, t);
                if (at > 0) r = at;
            }
        }
        if (r > 0) f.bone(roll).at(0, 0, 0).scale(r, 1, r);
        else f.bone(roll).hide();
        if (!job) {
            f.bone(plate).hide();
            f.bone(lamp).hide();
            f.bone(beam).hide();
            return;
        }
        float bright = sun.fraction();
        f.bone(plate).at(sun.x, 0, sun.z).rotY(t * 0.02f);
        f.bone(lamp).at(sun.x, 5.5f, sun.z).rotY(t * 0.06f).scale(0.6f + bright * 0.9f, 1, 0.6f + bright * 0.9f);
        f.bone(beam).at(sun.x, 0, sun.z).scale(0.08f + bright * 0.6f, 1, 0.08f + bright * 0.6f);
        if (finished(act) && t % 3 == 0) {
            for (float d = 0; d <= 1; d += 0.12f) {
                f.particle("END_ROD", sun.x + (pos.x - sun.x) * d, 5.5f - 3.5f * d, sun.z + (pos.z - sun.z) * d, 1, 0.1f);
            }
        }
    }
}
