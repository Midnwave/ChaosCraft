package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A crow the size of a cart with a gibbet cage hanging from one leg. It swoops along a line through you, beats
 * a gale at head height (sneak) and hops down on you pecking. When it perches to shriek, snatch the five keys
 * it has scattered while it pelts you with feathers and beats rings off the floor. Times match the
 * cc_gibbet_crow model's animations.
 */
public class GibbetCrow extends JailBoss {
    private static final int KEYS = 5;
    private static final float EDGE = 10.3f, GUST = 1.0f, GUST_REACH = 11, FEATHER = 1.7f;

    private final Bone[] pads = new Bone[KEYS];
    private final Bone[] plumes = new Bone[6];
    private Bone ring, shadow, runway;

    private Tasks.Pickups keys;
    private final List<Hit.Circle> bombs = new ArrayList<>();
    private final List<Integer> bombAt = new ArrayList<>();
    private final List<Integer> ringAt = new ArrayList<>();
    private int nextBomb, nextRing;

    @Override
    public String model() {
        return "cc_gibbet_crow";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("dive", 1.3f, 2.8f), new Move("gust", 1.2f, 2.8f), new Move("peck", 1.1f, 2.6f));
    }

    @Override
    protected float jobSeconds() {
        return 22;
    }

    @Override
    protected String task() {
        return "Snatch all five keys before it shrieks!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < KEYS; i++) {
            Bone pad = pads[i] = bone();
            pad.add(Part.box("gold_block", 0, 0.06f, 0, 0.9f, 0.12f, 0.9f).glow(0xFFD040).ghost());
            pad.add(Part.box("iron_bars", 0, 0.45f, -0.4f, 0.9f, 0.7f, 0.12f).ghost());
        }
        for (int i = 0; i < plumes.length; i++) {
            Bone plume = plumes[i] = bone();
            plume.add(Part.box("black_concrete", 0, 0, 0, 0.14f, 0.06f, 1.1f).ghost());
            plume.add(Part.box("purple_terracotta", 0, 0, 0.1f, 0.42f, 0.04f, 0.6f).ghost());
        }
        ring = bone();
        ring.addAll(Shapes.ring("black_wool", 1, 36, 0.05f, 0.24f, 0.16f));
        ring.parts.forEach(Part::ghost);
        shadow = bone();
        shadow.add(Part.box("black_concrete", 0, 0.02f, 0, 2.2f, 0.04f, 3.0f).ghost());
        runway = bone();
        for (float d = 1.5f; d < 18; d += 1.5f) {
            runway.add(Part.box("purple_wool", -0.35f, 0.04f, d, 0.16f, 0.05f, 0.8f).rotY(0.6).ghost());
            runway.add(Part.box("purple_wool", 0.35f, 0.04f, d, 0.16f, 0.05f, 0.8f).rotY(-0.6).ghost());
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "dive" -> beside(8);
            case "gust" -> beside(6);
            case "peck" -> beside(4);
            default -> super.spot(act);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        act.origin.set(pos);
        if (act.kind.equals("dive")) {
            float run = (float) Math.hypot(act.aim.x - pos.x, act.aim.z - pos.z) + 5;
            act.at.set(ahead(pos, act.yaw, Math.min(run, reach(pos, act.yaw))));
        }
    }

    /** How far it can fly along a heading before the edge of the yard. */
    private static float reach(Vector3f start, float heading) {
        float dx = sin(heading), dz = cos(heading);
        float along = start.x * dx + start.z * dz;
        float inside = EDGE * EDGE - (start.x * start.x + start.z * start.z);
        return Math.max(0, -along + (float) Math.sqrt(Math.max(0, along * along + inside)));
    }

    /** How far along its swoop it is. */
    private static float swoop(float u) {
        return smooth((u - 1.0f) / 0.9f);
    }

    /** How far off the floor the swoop carries it: up, down to skim, up again and land. */
    private static float soar(float u) {
        if (u < 0.35f || u >= 2.5f) return 0;
        if (u < 0.9f) return 4 * smooth((u - 0.35f) / 0.55f);
        if (u < 1.3f) return 4 - 3.8f * smooth((u - 0.9f) / 0.4f);
        if (u < 1.85f) return 0.2f;
        if (u < 2.1f) return 0.2f + 1.8f * smooth((u - 1.85f) / 0.25f);
        return 2 * (1 - smooth((u - 2.1f) / 0.4f));
    }

    /** The three places it pecks, out from where it stood. */
    private static float peckAt(Act act, int i) {
        float away = (float) Math.hypot(act.aim.x - act.origin.x, act.aim.z - act.origin.z);
        return Math.max(2.2f, away + (i - 1) * 2.4f);
    }

    private static Vector3f offset(Act act) {
        return new Vector3f(act.aim.x - cos(act.yaw) * 3, 0, act.aim.z + sin(act.yaw) * 3);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        if (act.kind.equals("job")) {
            for (int i = 0; i < bombs.size(); i++) {
                if (t >= bombAt.get(i) && t < bombAt.get(i) + 5) hits.add(bombs.get(i));
            }
            for (int born : ringAt) {
                float r = ringRadius(born, t);
                if (r > 0) hits.add(new Hit.Ring(0, 0, r, 0.4f, 0, 0.55f));
            }
            return;
        }
        Vector3f start = act.origin;
        switch (act.kind) {
            case "dive" -> {
                if (u < 1.3f || u > 1.9f) return;
                float total = start.distance(act.at);
                Vector3f a = ahead(start, act.yaw, total * swoop(u - speed / 10) - 0.6f);
                Vector3f b = ahead(start, act.yaw, total * swoop(u) + 1.4f);
                hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 3.0f * size, 0, 2.4f));
            }
            case "gust" -> {
                if (u >= 1.2f && u <= 2.0f) {
                    hits.add(wedge(start, act.yaw, GUST, 1, GUST_REACH * size, 1.55f, 3));
                }
                // Then the feathers it beat loose come down, once you have had time to stand up and run
                if (during(act, t, 2.55f, 2.7f)) {
                    Vector3f at = offset(act);
                    hits.add(new Hit.Circle(act.aim.x, act.aim.z, 1.7f * size, 0, 2.4f));
                    hits.add(new Hit.Circle(at.x, at.z, 1.7f * size, 0, 2.4f));
                }
            }
            case "peck" -> {
                for (int i = 0; i < 3; i++) {
                    float at = 1.1f + i * 0.4f;
                    if (!during(act, t, at, at + 0.15f)) continue;
                    Vector3f spot = ahead(start, act.yaw, peckAt(act, i));
                    hits.add(new Hit.Circle(spot.x, spot.z, 1.5f * size, 0, 2.4f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "dive" -> {
                pos.set(act.origin).lerp(act.at, swoop(u));
                height = soar(u);
                if (moment(act, t, 0.5f)) f.sound("entity.phantom.flap", pos.x, 3, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.0f)) f.sound("entity.phantom.swoop", pos.x, 3, pos.z, 3f, 0.6f);
                if (u >= 1.3f && u <= 1.9f) f.particle("CLOUD", pos.x, 0.3f, pos.z, 8, 0.9f);
            }
            case "gust" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.parrot.imitate.phantom", pos.x, 3, pos.z, 3f, 0.6f);
                if (u < 1.2f || u > 2.0f) return;
                if ((t - act.go) % 5 == 0) f.sound("entity.ender_dragon.flap", pos.x, 2, pos.z, 2f, 1.2f);
                for (int i = 0; i < 6; i++) {
                    float way = act.yaw + (stage.random.nextFloat() * 2 - 1) * GUST;
                    Vector3f at = ahead(act.origin, way, 2 + stage.random.nextFloat() * 8);
                    f.particle("CLOUD", at.x, 2.1f, at.z, 1, 0.3f);
                    f.particle("SQUID_INK", at.x, 2.0f, at.z, 1, 0.2f);
                }
                for (Actor actor : stage.actors) {
                    float dx = actor.pos.x - act.origin.x, dz = actor.pos.z - act.origin.z;
                    float away = (float) Math.hypot(dx, dz);
                    if (away < 1 || away > GUST_REACH * size) continue;
                    if (Math.abs(wrap((float) Math.atan2(dx, dz) - act.yaw)) > GUST) continue;
                    f.push(actor.pos.x, actor.pos.z, 0.4f, dx / away * 0.04f, 0, dz / away * 0.04f);
                }
            }
            case "peck" -> {
                // It hops forward after its beak
                float from = Math.max(0, peckAt(act, 0) - 3);
                float along = from;
                if (u > 1.2f) along += (Math.max(0, peckAt(act, 1) - 3) - from) * smooth((u - 1.2f) / 0.25f);
                if (u > 1.6f) {
                    float second = Math.max(0, peckAt(act, 1) - 3);
                    along = second + (Math.max(0, peckAt(act, 2) - 3) - second) * smooth((u - 1.6f) / 0.25f);
                }
                Vector3f at = ahead(act.origin, act.yaw, Math.min(along * smooth(u / 1.0f), reach(act.origin, act.yaw)));
                pos.set(at);
                for (int i = 0; i < 3; i++) {
                    if (!moment(act, t, 1.1f + i * 0.4f)) continue;
                    Vector3f spot = ahead(act.origin, act.yaw, peckAt(act, i));
                    f.sound("item.trident.hit_ground", spot.x, 0, spot.z, 3f, 0.5f);
                    f.particle("CRIT", spot.x, 0.4f, spot.z, 20, 0.6f);
                    f.particle("LARGE_SMOKE", spot.x, 0.2f, spot.z, 6, 0.4f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the keys ----

    @Override
    protected void begin(Act act, Frame f) {
        keys = new Tasks.Pickups();
        // Set out so that none lands next to where you are standing
        Vector3f target = stage.target.pos;
        float turn = (float) Math.atan2(target.x, target.z) + (float) Math.PI / KEYS;
        for (int i = 0; i < KEYS; i++) {
            float a = turn + (float) Math.PI * 2 * i / KEYS;
            float r = i % 2 == 0 ? 8.8f : 7.6f;
            keys.add(sin(a) * r, cos(a) * r);
            f.particle("WAX_ON", sin(a) * r, 0.8f, cos(a) * r, 16, 0.6f);
        }
        f.sound("block.chain.break", 0, 2, 0, 3f, 1.4f);
        bombs.clear();
        bombAt.clear();
        ringAt.clear();
        nextBomb = now + Math.max(10, stage.warn() + 4 - lead());
        nextRing = now + Math.max(30, stage.warn() + 4 - lead()) + 20;
    }

    /** A ring starts at the perch a warning after it is called and rolls out to the wall. */
    private float ringRadius(int born, int t) {
        float r = 1.5f + (t - born) * 0.24f;
        return t >= born && r <= YARD ? r : -1;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int got = keys.take(stage.actors);
        if (got >= 0) {
            f.sound("item.trident.return", keys.x(got), 1, keys.z(got), 2f, 1.4f);
            f.sound("block.chain.place", keys.x(got), 1, keys.z(got), 2f, 1.6f);
            f.particle("WAX_ON", keys.x(got), 1, keys.z(got), 20, 0.5f);
        }
        if (t >= nextBomb && t + lead() < failAt(act)) {
            Vector3f at = stage.target.pos;
            bombs.add(new Hit.Circle(at.x, at.z, FEATHER * size, 0, 2.4f));
            bombAt.add(t + Math.max(24, lead()));
            nextBomb = t + Math.round(55 / speed);
            replan();
        }
        if (t >= nextRing && t + lead() + 20 < failAt(act)) {
            ringAt.add(t + Math.max(24, lead()));
            nextRing = t + Math.round(95 / speed);
            f.sound("entity.ender_dragon.flap", 0, 2, 0, 3f, 0.7f);
            replan();
        }
        for (int i = 0; i < bombs.size(); i++) {
            Hit.Circle c = bombs.get(i);
            int left = bombAt.get(i) - t;
            if (left > 0 && left <= 10) f.prop("bomb" + bombAt.get(i), "item:feather", c.x(), left * 0.7f, c.z(),
                    t * 0.5f, 3);
            if (left == 0) {
                f.particle("SQUID_INK", c.x(), 0.4f, c.z(), 16, 0.7f);
                f.sound("entity.phantom.bite", c.x(), 0, c.z(), 2f, 0.6f);
            }
        }
        if (t % 24 == 0) f.sound("entity.parrot.imitate.vex", 0, 3, 0, 2f, 0.5f + urgency(act, t) * 0.8f);
    }

    @Override
    protected boolean done() {
        return keys != null && keys.all();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return keys == null ? Coach.NONE : keys.coach(me, "Grab the keys");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean diving = act.kind.equals("dive") && act.set && t >= act.go;
        if (!diving) height = 0;
        if (height > 0.5f) f.bone(shadow).at(pos.x, 0, pos.z).rotY(yaw).scale(1.2f - height * 0.1f, 1, 1.2f - height * 0.1f);
        else f.bone(shadow).hide();
        if (act.kind.equals("dive") && u >= 0 && u <= 1.3f) {
            f.bone(runway).at(act.origin.x, 0, act.origin.z).rotY(act.yaw).scale(1, 1, act.origin.distance(act.at) / 18);
        } else {
            f.bone(runway).hide();
        }
        boolean job = act.kind.equals("job") && act.set && t >= act.go && keys != null && !finished(act)
                && t < failAt(act);
        for (int i = 0; i < KEYS; i++) {
            if (!job || keys.taken(i)) {
                f.bone(pads[i]).hide();
                continue;
            }
            f.bone(pads[i]).at(keys.x(i), 0, keys.z(i));
            f.prop("key" + i, "item:trial_key", keys.x(i), 1.1f + 0.2f * sin(t * 0.2 + i), keys.z(i), t * 0.12f, 1.8f);
            if (t % 10 == i * 2) f.particle("END_ROD", keys.x(i), 1.6f, keys.z(i), 2, 0.3f);
        }
        float r = -1;
        if (job) {
            for (int born : ringAt) {
                float at = ringRadius(born, t);
                if (at > 0) r = at;
            }
        }
        if (r > 0) f.bone(ring).at(0, 0, 0).scale(r, 1, r);
        else f.bone(ring).hide();
        boolean gusting = act.kind.equals("gust") && u >= 1.2f && u <= 2.0f;
        for (int i = 0; i < plumes.length; i++) {
            if (!gusting) {
                f.bone(plumes[i]).hide();
                continue;
            }
            float way = act.yaw + GUST * (i - 2.5f) / 3;
            float run = ((u - 1.2f) * 14 + i * 1.7f) % 9 + 1.5f;
            Vector3f at = ahead(act.origin, way, run);
            f.bone(plumes[i]).at(at.x, 2.0f + 0.4f * sin(t * 0.7 + i), at.z).rotY(way).rotX(sin(t * 0.9 + i) * 0.5f);
        }
    }
}
