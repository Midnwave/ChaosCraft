package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A burrowing beast in moon-silver plates. It curls into a drum and grinds at you, cracks the crust so
 * it erupts, and looses the edges of its plates in spokes. Its armour has no seam until it lands on a
 * boiling vent: stand in the vent to draw its leap, then be somewhere else.
 */
final class CraterPangolin extends MoonFiend {
    private static final float VENT_AT = 6f, VENT = 1.8f, LAND = 2.8f;
    private static final float SHOT = 1.1f;

    private Bone[] vents;
    private int need, flips;
    private final Vector3f[] places = new Vector3f[3];
    private final Vector3f from = new Vector3f(), to = new Vector3f();
    private int vent, boiling = -1, stoodOn, lockAt = -1, landAt = -100, restUntil;
    private boolean flipped;

    @Override public String model() { return "cc_bm_pangolin"; }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("roll", 1.3f, 3.0f), new Move("dig", 1.2f, 2.8f), new Move("bristle", 1.3f, 2.8f));
    }

    @Override protected float jobSeconds() { return 5 + 5.5f * Math.round(stage.option("flips")); }
    @Override protected String task() { return "Stand in the boiling vent to draw its leap, then get clear"; }

    @Override
    protected int[] loopCount() {
        return new int[]{2, 0, 0, 1};
    }

    @Override
    protected int[] stripCount() {
        return new int[]{9, 0, 0, 0};
    }

    @Override
    protected void blocks() {
        need = Math.round(stage.option("flips"));
        vents = new Bone[3];
        for (int i = 0; i < 3; i++) {
            Bone v = vents[i] = bone();
            v.addAll(Shapes.ring("blackstone", 1.25f, 10, 0.55f, 0.3f, 0.12f));
            v.parts.forEach(Part::ghost);
            v.add(Lunar.box("magma_block", 0, 0.03f, 0, 1.5f, 0.06f, 1.5f).rotY(PI / 4));
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> new Vector3f();
            case "roll" -> beside(7);
            case "bristle" -> beside(5);
            default -> beside(6);
        };
    }

    /** Where a roll ends: on through where you stood. */
    private static Vector3f rollEnd(Act act) {
        float far = Math.min(away(act.origin, act.aim) + 4, reach(act.origin, act.yaw, YARD - 1));
        return ahead(act.origin, act.yaw, far);
    }

    private static Vector3f rolled(Act act, float u) {
        Vector3f end = rollEnd(act);
        float k = clamp01((u - 1.3f) / 1.0f);
        return new Vector3f(lerp(act.origin.x, end.x, k), 0, lerp(act.origin.z, end.z, k));
    }

    private Vector3f claws(Act act) {
        return ahead(act.origin, act.yaw, 1.8f * size);
    }

    /** The {@code i}th spoke of a volley of plate edges; the second volley falls between the first's. */
    private static Hit.Lane spoke(Act act, int i, boolean second) {
        float way = act.yaw + TAU * (i + (second ? 0.5f : 0)) / 8;
        return lane(act.origin, way, 2, Math.max(2.1f, reach(act.origin, way, YARD)), SHOT);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "roll" -> {
                if (during(act, t, 1.3f, 2.3f)) {
                    Vector3f p = rolled(act, u);
                    hits.add(spotHit(p.x, p.z, 1.6f));
                }
            }
            case "dig" -> {
                Vector3f claws = claws(act);
                if (during(act, t, 1.2f, 1.35f)) {
                    hits.add(new Hit.Lane(claws.x, claws.z, act.aim.x, act.aim.z, 1.4f, 0, 2.4f));
                }
                if (during(act, t, 1.9f, 2.05f)) hits.add(spotHit(act.aim.x, act.aim.z, 2.5f));
            }
            case "bristle" -> {
                boolean first = during(act, t, 1.3f, 1.45f), second = during(act, t, 2.0f, 2.15f);
                if (first || second) {
                    for (int i = 0; i < 8; i++) hits.add(spoke(act, i, second));
                }
            }
            case "job" -> {
                if (t >= landAt && t < landAt + 3) hits.add(spotHit(to.x, to.z, LAND));
            }
            default -> {
            }
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        flips = 0;
        boiling = -1;
        lockAt = -1;
        landAt = -100;
        restUntil = now + ticks(0.3f);
        Vector3f target = prey().pos;
        float start = Math.hypot(target.x, target.z) < 0.5f ? 0 : (float) Math.atan2(target.x, target.z);
        for (int i = 0; i < 3; i++) {
            float a = start + PI / 3 + TAU * i / 3;
            places[i] = new Vector3f(sin(a) * VENT_AT, 0, cos(a) * VENT_AT);
        }
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (lockAt >= 0) {
            leaping(t, f);
            return;
        }
        if (t < restUntil) return;
        animate(null, 0);
        Vector3f prey = prey().pos;
        if (boiling < 0) {
            // The vent furthest from the one it is after boils next
            vent = 0;
            for (int i = 1; i < 3; i++) {
                if (away(places[i], prey) > away(places[vent], prey)) vent = i;
            }
            boiling = t;
            stoodOn = 0;
            f.sound("block.lava.pop", places[vent].x, 0.5f, places[vent].z, 3f, 0.6f);
            f.sound("block.brewing_stand.brew", places[vent].x, 0.5f, places[vent].z, 3f, 0.7f);
        }
        boolean on = false;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(places[vent].x, places[vent].z) <= VENT) {
                on = true;
                prey = actor.pos;
                break;
            }
        }
        stoodOn = on ? stoodOn + 1 : 0;
        // Long enough to cross the yard to the vent however fast it is
        if (stoodOn >= 8 || t - boiling >= Math.max(70, ticks(3.5f))) lock(t, prey, f);
    }

    private void lock(int t, Vector3f prey, Frame f) {
        flipped = away(prey, places[vent]) <= 2.2f;
        from.set(pos.x, 0, pos.z);
        if (flipped) to.set(places[vent]);
        else inside(to.set(prey.x, 0, prey.z), YARD - 1);
        lockAt = t;
        landAt = t + Math.max(24, ticks(1.6f));
        yaw = away(from, to) > 0.2f ? heading(from, to) : yaw;
        animate("leap", t);
        f.sound("entity.ravager.roar", pos.x, 2, pos.z, 3f, 1.4f);
        replan();
    }

    private void leaping(int t, Frame f) {
        int take = lockAt + ticks(0.4f);
        if (t >= take) {
            float k = clamp01((t - take) / (float) Math.max(1, landAt - take));
            pos.x = lerp(from.x, to.x, k);
            pos.z = lerp(from.z, to.z, k);
            height = (float) Math.sin(k * PI) * 5;
        }
        if (t < landAt) return;
        height = 0;
        lockAt = -1;
        boiling = -1;
        Lunar.impact(f, to.x, to.z, 2.2f);
        if (flipped) {
            flips++;
            restUntil = t + ticks(2.0f);
            animate("stunned", t);
            f.sound("entity.generic.extinguish_fire", to.x, 0.5f, to.z, 3f, 0.6f);
            f.sound("entity.ravager.hurt", to.x, 1, to.z, 3f, 1.3f);
            f.particle("CLOUD", to.x, 1.5f, to.z, 80, 1.2f);
            f.particle("LAVA", to.x, 0.5f, to.z, 20, 1);
            if (flips < need) f.notice("Flipped! " + (need - flips) + " more", 0xFFD84A);
        } else {
            restUntil = t + Math.max(8, ticks(0.6f));
        }
    }

    /** It can't turn round in mid-air. */
    @Override
    protected void jobFacing(Act act, int t) {
        if (lockAt < 0) super.jobFacing(act, t);
    }

    /** The second volley is only painted once the first has flown, so the two can be told apart. */
    @Override
    protected boolean unmarked(Hit hit) {
        Act act = act(now);
        if (!act.kind.equals("bristle") || !act.set || seconds(act, now) >= 1.45f) return false;
        for (int i = 0; i < 8; i++) {
            if (hit.equals(spoke(act, i, true))) return true;
        }
        return false;
    }

    @Override
    protected boolean done() {
        return flips >= need;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (lockAt >= 0 || t < landAt + 3) {
            if (me.distanceXZ(to.x, to.z) > LAND + 0.9f) return Coach.go(me.pos.x, me.pos.z, "Stay clear");
            float out = me.distanceXZ(to.x, to.z) < 0.2f ? (float) Math.atan2(-to.x, -to.z)
                    : (float) Math.atan2(me.pos.x - to.x, me.pos.z - to.z);
            // Turn the way out until it stays on the ground inside the yard
            for (int i = 0; i < 12; i++) {
                float a = out + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * 0.5f;
                Vector3f spot = ahead(to, a, LAND + 1.6f);
                if (Math.hypot(spot.x, spot.z) <= YARD - 0.6f) return Coach.run(spot.x, spot.z, "Get out from under it!");
            }
            return Coach.run(0, 0, "Get out from under it!");
        }
        if (boiling < 0) return Coach.NONE;
        return Coach.run(places[vent].x, places[vent].z, "Stand in the boiling vent");
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "roll" -> {
                if (moment(act, t, 0.8f)) f.sound("entity.armadillo.roll", pos.x, 1, pos.z, 3f, 0.6f);
                if (u >= 1.3f) {
                    Vector3f p = rolled(act, u);
                    pos.x = p.x;
                    pos.z = p.z;
                    if (u < 2.3f) {
                        f.particle("CLOUD", p.x, 0.3f, p.z, 8, 0.8f);
                        if (t % 3 == 0) f.sound("block.deepslate.break", p.x, 0.5f, p.z, 2f, 0.6f);
                    }
                }
            }
            case "dig" -> {
                Vector3f claws = claws(act);
                if (moment(act, t, 0.7f)) f.sound("entity.ravager.attack", pos.x, 2, pos.z, 3f, 0.8f);
                if (moment(act, t, 1.2f)) {
                    Lunar.impact(f, claws.x, claws.z, 1.5f);
                    for (int i = 0; i <= 10; i++) {
                        f.particle("CAMPFIRE_COSY_SMOKE", lerp(claws.x, act.aim.x, i / 10f), 0.2f,
                                lerp(claws.z, act.aim.z, i / 10f), 2, 0.3f);
                    }
                }
                if (moment(act, t, 1.9f)) {
                    Lunar.impact(f, act.aim.x, act.aim.z, 2.5f);
                    f.particle("LAVA", act.aim.x, 0.4f, act.aim.z, 18, 1.2f);
                }
            }
            case "bristle" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.armadillo.scute_drop", pos.x, 1, pos.z, 3f, 0.5f);
                for (int volley = 0; volley < 2; volley++) {
                    if (!moment(act, t, volley == 0 ? 1.3f : 2.0f)) continue;
                    f.sound("item.trident.throw", pos.x, 1.5f, pos.z, 3f, 0.7f);
                    f.sound("block.glass.break", pos.x, 1.5f, pos.z, 3f, 0.7f);
                    for (int i = 0; i < 8; i++) {
                        Hit.Lane spoke = spoke(act, i, volley == 1);
                        for (int k = 0; k <= 4; k++) {
                            f.particle("CRIT", lerp(spoke.x1(), spoke.x2(), k / 4f), 0.9f,
                                    lerp(spoke.z1(), spoke.z2(), k / 4f), 3, 0.3f);
                        }
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        if (act.kind.equals("job") && places[0] != null) {
            for (int i = 0; i < 3; i++) Lunar.on(f, vents[i]).at(places[i].x, 0, places[i].z);
        } else {
            for (Bone v : vents) f.bone(v).hide();
        }
        if (act.set && act.kind.equals("roll") && u < 2.3f) {
            Vector3f end = rollEnd(act);
            strip(f, RED, act.origin.x, act.origin.z, end.x, end.z, 3.2f);
        }
        if (working(act, t) && boiling >= 0) {
            Vector3f v = places[vent];
            loop(f, SAFE, v.x, v.z, VENT);
            if (t % 2 == 0) {
                f.particle("BUBBLE_POP", v.x, 0.4f, v.z, 8, 0.7f);
                f.particle("CAMPFIRE_COSY_SMOKE", v.x, 0.5f + (t % 10) * 0.25f, v.z, 2, 0.3f);
            }
        }
    }
}
