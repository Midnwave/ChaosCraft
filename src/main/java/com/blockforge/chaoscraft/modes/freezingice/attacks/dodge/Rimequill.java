package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A porcupine bristling with icicles. It curls up and rolls out and back, shakes off two fans of quills and
 * splits the ice all round itself. When it shakes out quills that stick in the ground, gather every one:
 * without them it has nothing to hide behind. Each one you pull up thaws you.
 * Times match the cc_fi_quillback model's animations.
 */
public class Rimequill extends FiBoss {
    private static final float OUT_FROM = 1.0f, OUT_TO = 1.8f, BACK_FROM = 2.4f, BACK_TO = 3.0f, FAN = 0.46f;

    private Tasks.Pickups quills;
    private float[][] places;
    private Bone[] stuck, shots;
    private Bone wave;
    private int nextDrop;
    private float side = 1, travel;

    @Override
    public String model() {
        return "cc_fi_quillback";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("roll", OUT_FROM, 3.2f), new Move("volley", 1.2f, 2.8f),
                new Move("bristle", 1.2f, 2.6f));
    }

    @Override
    protected float jobSeconds() {
        return 18;
    }

    @Override
    protected int jobFloor() {
        return 80 + 50 * count();
    }

    private int count() {
        return Math.round(stage.option("quills"));
    }

    @Override
    protected String task() {
        return "It has shed its quills: pull up every one!";
    }

    @Override
    protected void blocks() {
        stuck = new Bone[count()];
        for (int i = 0; i < stuck.length; i++) {
            Bone bone = stuck[i] = bone();
            FrostKit.spike(bone, 0, 0, 0, 1.5f, 0.34f);
            FrostKit.box(bone, "sea_lantern", 0, 0.55f, 0, 0.18f, 0.5f, 0.18f);
            FrostKit.ring(bone, "light_blue_concrete", 0.6f, 10, 0.12f, 0.06f, 0.04f);
        }
        shots = new Bone[7];
        for (int i = 0; i < shots.length; i++) {
            Bone bone = shots[i] = bone();
            FrostKit.box(bone, "packed_ice", 0, 0, -0.3f, 0.3f, 0.3f, 0.9f);
            FrostKit.box(bone, "ice", 0, 0, 0.3f, 0.2f, 0.2f, 0.5f);
            FrostKit.box(bone, "light_blue_stained_glass", 0, 0, 0.7f, 0.1f, 0.1f, 0.4f);
        }
        wave = ringBone("blue_ice");
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "roll" -> beside(6.0f);
            case "volley" -> beside(6.0f);
            case "bristle" -> beside(2.8f);
            default -> super.spot(act);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        if (act.kind.equals("roll")) {
            float away = (float) Math.hypot(act.aim.x - act.origin.x, act.aim.z - act.origin.z);
            travel = Math.min(away + 3.5f, reach(act.origin, act.yaw));
            side = stage.random.nextBoolean() ? 1 : -1;
        }
    }

    /** Where the roll is, {u} seconds in: out down one track and home down the one beside it. */
    private Vector3f rolled(Act act, float u) {
        if (u < OUT_FROM) return act.origin;
        Vector3f far = ahead(act.origin, act.yaw, travel);
        Vector3f over = local(far, act.yaw, side * 3.2f, 0);
        if (u < OUT_TO) return ahead(act.origin, act.yaw, travel * (u - OUT_FROM) / (OUT_TO - OUT_FROM));
        if (u < BACK_FROM) {
            float k = smooth((u - OUT_TO) / (BACK_FROM - OUT_TO));
            return new Vector3f(far.x + (over.x - far.x) * k, 0, far.z + (over.z - far.z) * k);
        }
        Vector3f home = local(act.origin, act.yaw, side * 3.2f, 0);
        float k = clamp01((u - BACK_FROM) / (BACK_TO - BACK_FROM));
        return new Vector3f(over.x + (home.x - over.x) * k, 0, over.z + (home.z - over.z) * k);
    }

    /** The angle of one quill of a fan. */
    private float quill(Act act, int wave, int i) {
        return act.yaw + (wave == 0 ? (i - 3) * FAN : (i - 2.5f) * FAN);
    }

    private float burstRing(float u) {
        return u < 1.6f || u > 2.4f ? 0 : (3.4f + (u - 1.6f) * 8.5f) * size;
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "roll" -> {
                boolean out = u >= OUT_FROM && u <= OUT_TO + speed / 20, back = u >= BACK_FROM && u <= BACK_TO
                        + speed / 20;
                if (!out && !back) return;
                Vector3f a = rolled(act, Math.max(out ? OUT_FROM : BACK_FROM, u - speed / 20));
                Vector3f b = rolled(act, Math.min(out ? OUT_TO : BACK_TO, u));
                float length = (float) Math.hypot(b.x - a.x, b.z - a.z);
                if (length < 0.01f) return;
                float way = heading(a, b);
                hits.add(strip(a, way, -0.5f, length + 0.9f * size, 3.0f * size));
            }
            case "volley" -> {
                for (int wave = 0; wave < 2; wave++) {
                    float at = wave == 0 ? 1.2f : 1.9f;
                    if (!during(act, t, at + 0.15f, at + 0.3f)) continue;
                    for (int i = 0; i < (wave == 0 ? 7 : 6); i++) {
                        hits.add(strip(o, quill(act, wave, i), 2.0f, 13, 0.8f));
                    }
                }
            }
            case "bristle" -> {
                if (during(act, t, 1.2f, 1.35f)) hits.add(new Hit.Circle(o.x, o.z, 3.4f * size, 0, 2.6f));
                float r = burstRing(u);
                if (r > 0) hits.add(new Hit.Ring(o.x, o.z, r, 0.45f, 0, 0.6f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "roll" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.hoglin.angry", pos.x, 2, pos.z, 3f, 1.3f);
                if (moment(act, t, OUT_FROM) || moment(act, t, BACK_FROM)) {
                    f.sound("block.snow.break", pos.x, 0.5f, pos.z, 4f, 0.5f);
                    f.sound("entity.breeze.wind_burst", pos.x, 1, pos.z, 3f, 0.6f);
                }
                Vector3f at = rolled(act, Math.min(BACK_TO, u));
                pos.set(at.x, 0, at.z);
                // It turns round to come home
                if (u >= BACK_FROM - 0.3f) yaw = act.yaw + (float) Math.PI;
                if (u >= OUT_FROM && u <= BACK_TO) {
                    f.particle("ITEM_SNOWBALL", pos.x, 0.3f, pos.z, 8, 1.0f);
                    if (t % 3 == 0) f.sound("block.glass.hit", pos.x, 0.5f, pos.z, 2f, 0.5f);
                }
            }
            case "volley" -> {
                if (u < 1.1f && t % 3 == 0) f.sound("block.amethyst_block.chime", pos.x, 2, pos.z, 3f, 1.4f);
                for (int wave = 0; wave < 2; wave++) {
                    float at = wave == 0 ? 1.2f : 1.9f;
                    if (moment(act, t, at)) f.sound("entity.arrow.shoot", pos.x, 2, pos.z, 4f, 0.5f);
                    if (!moment(act, t, at + 0.15f)) continue;
                    f.sound("item.trident.hit_ground", pos.x, 1, pos.z, 4f, 0.8f);
                    for (int i = 0; i < (wave == 0 ? 7 : 6); i++) {
                        for (float d = 4; d < 12; d += 3) {
                            Vector3f spot = ahead(act.origin, quill(act, wave, i), d);
                            f.particle("ITEM_SNOWBALL", spot.x, 0.4f, spot.z, 4, 0.3f);
                        }
                    }
                }
            }
            case "bristle" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.hoglin.ambient", pos.x, 2, pos.z, 3f, 1.4f);
                if (moment(act, t, 1.2f)) {
                    f.sound("block.glass.break", pos.x, 1, pos.z, 4f, 0.4f);
                    f.sound("item.trident.thunder", pos.x, 1, pos.z, 1.5f, 1.6f);
                    FrostKit.thud(f, pos.x, pos.z);
                    burst(f, "ITEM_SNOWBALL", pos.x, pos.z, 3.0f, 20);
                    chill(f, 6, pos.x, pos.z, 3.4f * size);
                }
            }
            default -> {
            }
        }
    }

    // ---- the shed quills ----

    @Override
    protected void begin(Act act, Frame f) {
        quills = new Tasks.Pickups();
        places = new float[count()][2];
        float start = stage.random.nextFloat() * 6.28f;
        for (int i = 0; i < places.length; i++) {
            float radius = i % 2 == 0 ? 6.2f : 8.6f;
            float way = start + (float) (Math.PI * 2 * i / places.length);
            for (int turn = 0; turn < 8; turn++) {
                Vector3f at = ahead(new Vector3f(), way, radius);
                if (stage.target.distanceXZ(at.x, at.z) >= 3) break;
                way += 0.3f;
            }
            Vector3f at = ahead(new Vector3f(), way, radius);
            places[i][0] = at.x;
            places[i][1] = at.z;
            quills.add(at.x, at.z);
            f.particle("ITEM_SNOWBALL", at.x, 0.5f, at.z, 16, 0.4f);
        }
        nextDrop = now + 40;
        f.sound("block.glass.break", pos.x, 2, pos.z, 4f, 0.8f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int got = quills.take(stage.actors);
        if (got >= 0) {
            f.sound("block.amethyst_cluster.break", places[got][0], 0.5f, places[got][1], 3f, 0.8f);
            f.particle("END_ROD", places[got][0], 0.8f, places[got][1], 14, 0.4f);
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(places[got][0], places[got][1]) <= 1.6f) thaw(f, actor, 4);
            }
        }
        if (t >= nextDrop) {
            Actor who = stage.actors.get((t / 30) % stage.actors.size());
            drop(act, t, who.pos.x, who.pos.z, 1.4f);
            nextDrop = t + Math.round(56 / speed);
        }
    }

    @Override
    protected boolean done() {
        return quills != null && quills.all();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return quills == null ? Coach.NONE : quills.coach(me, "Pull up the quills");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        ringAt(f, wave, act.origin, act.kind.equals("bristle") ? burstRing(u) : 0);
        int flying = -1;
        if (act.kind.equals("volley")) {
            if (u >= 1.2f && u < 1.35f) flying = 0;
            if (u >= 1.9f && u < 2.05f) flying = 1;
        }
        for (int i = 0; i < shots.length; i++) {
            if (flying < 0 || i >= (flying == 0 ? 7 : 6)) {
                f.bone(shots[i]).hide();
                continue;
            }
            float k = (u - (flying == 0 ? 1.2f : 1.9f)) / 0.15f;
            float way = quill(act, flying, i);
            Vector3f at = ahead(act.origin, way, 1 + 9 * k);
            f.bone(shots[i]).at(at.x, 2.2f - 1.6f * k, at.z).rotY(way).scale(1.3f, 1.3f, 1.3f);
        }
        boolean job = working(act, t) && quills != null;
        for (int i = 0; i < stuck.length; i++) {
            if (!job || quills.taken(i)) f.bone(stuck[i]).hide();
            else f.bone(stuck[i]).at(places[i][0], -1.5f * (1 - smooth((t - act.go) / 10f)), places[i][1])
                    .rotY(t * 0.05);
        }
    }
}
