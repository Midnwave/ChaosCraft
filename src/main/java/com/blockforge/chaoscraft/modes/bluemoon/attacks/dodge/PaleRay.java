package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * A pale manta swimming through the air. It swoops the length of the yard with its wings at head
 * height, turns once with its barb scraping the floor, and stabs the floor with its tail so the sting
 * spreads. It can only be brought down by dragging moon weights under it while it hovers out of reach.
 */
final class PaleRay extends MoonFiend {
    private static final float GOAL = 1.8f, PEARL = 1.3f, WEIGHTS_AT = 7f;
    private static final float STING_FULL = 4.1f;

    private Bone[] weights, pearls;
    private Bone shadow;
    private int count, delivered;
    private final float[][] at = new float[4][2];
    private final UUID[] carrier = new UUID[4];
    private final boolean[] home = new boolean[4];
    /** A drop of pale light falling at somebody. */
    private record Drip(float x, float z, int from, int lands) {}
    private final List<Drip> drips = new ArrayList<>();

    @Override public String model() { return "cc_bm_ray"; }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("swoop", 1.3f, 3.0f), new Move("lash", 1.2f, 3.6f), new Move("sting", 1.5f, 3.0f));
    }

    @Override protected float jobSeconds() { return 6 + 3 * Math.round(stage.option("weights")); }
    @Override protected String task() { return "It's out of reach: drag the moon weights into its shadow"; }

    @Override
    protected int[] loopCount() {
        return new int[]{6, 0, 0, 1};
    }

    @Override
    protected int[] stripCount() {
        return new int[]{1, 0, 2, 0};
    }

    @Override
    protected void blocks() {
        count = Math.round(stage.option("weights"));
        weights = new Bone[count];
        for (int i = 0; i < count; i++) {
            Bone w = weights[i] = bone();
            w.add(Lunar.box("polished_blackstone", 0, 0.4f, 0, 0.7f, 0.7f, 0.7f));
            w.add(Lunar.box("crying_obsidian", 0, 0.4f, 0, 0.76f, 0.24f, 0.76f));
            w.add(Lunar.box("sea_lantern", 0, 0.84f, 0, 0.26f, 0.2f, 0.26f).rotY(PI / 4));
        }
        pearls = new Bone[5];
        for (int i = 0; i < pearls.length; i++) {
            pearls[i] = Lunar.orb(bone(), "pearlescent_froglight", 0.36f, 0, 0, 0);
        }
        shadow = bone();
        shadow.addAll(Shapes.disc("black_stained_glass", GOAL, 0.05f, 0.03f, 5));
        shadow.parts.forEach(Part::ghost);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> new Vector3f();
            case "swoop" -> beside(8);
            case "lash" -> beside(4);
            // The barb comes down about three blocks in front of it
            default -> beside(3);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        if (act.kind.equals("sting")) inside(act.aim, YARD - 1);
    }

    /** Where a swoop ends up: on past you. */
    private static Vector3f past(Act act) {
        return inside(ahead(act.aim, act.yaw, 6), YARD - 0.5f);
    }

    /** Where the ray is along its swoop, from 0 to 1. */
    private static Vector3f along(Act act, float k) {
        Vector3f end = past(act);
        return new Vector3f(lerp(act.origin.x, end.x, k), 0, lerp(act.origin.z, end.z, k));
    }

    /** Which way the barb points while it turns: behind it at first, then once around. */
    private static float barb(Act act, float u) {
        return act.yaw + PI - TAU * clamp01((u - 1.2f) / 2.0f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "swoop" -> {
                if (during(act, t, 1.3f, 2.1f)) {
                    Vector3f p = along(act, clamp01((u - 1.3f) / 0.8f));
                    hits.add(spotHit(p.x, p.z, 1.5f));
                    hits.add(new Hit.Rect(p.x, p.z, 4, 0.8f, act.yaw, 1.55f, 2.6f));
                }
            }
            case "lash" -> {
                if (during(act, t, 1.2f, 3.2f)) {
                    float way = barb(act, u);
                    Vector3f a = ahead(act.origin, way, 1), b = ahead(act.origin, way, 5.6f);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 0.8f, 0, 0.55f));
                }
            }
            case "sting" -> {
                if (during(act, t, 1.5f, 2.7f)) {
                    hits.add(spotHit(act.aim.x, act.aim.z, Math.min(STING_FULL, 1.2f + (u - 1.5f) * 2.4f)));
                }
            }
            case "job" -> {
                for (Drip drip : drips) {
                    if (t >= drip.lands && t < drip.lands + 3) hits.add(spotHit(drip.x, drip.z, PEARL));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        delivered = 0;
        drips.clear();
        Vector3f target = prey().pos;
        float from = Math.hypot(target.x, target.z) < 0.5f ? 0 : (float) Math.atan2(target.x, target.z);
        for (int i = 0; i < count; i++) {
            // Never at anyone's feet: the first sits half a step round from where the prey stands
            float a = from + PI / count + TAU * i / count;
            at[i][0] = sin(a) * WEIGHTS_AT;
            at[i][1] = cos(a) * WEIGHTS_AT;
            carrier[i] = null;
            home[i] = false;
        }
    }

    private Actor holding(int i) {
        for (Actor actor : stage.actors) if (actor.id.equals(carrier[i])) return actor;
        return null;
    }

    private boolean laden(Actor actor) {
        for (int i = 0; i < count; i++) {
            if (!home[i] && actor.id.equals(carrier[i])) return true;
        }
        return false;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        height += (4 - 2.6f * delivered / count - height) * 0.08f;
        for (int i = 0; i < count; i++) {
            if (home[i]) continue;
            Actor who = holding(i);
            if (who == null) {
                carrier[i] = null;
                for (Actor actor : stage.actors) {
                    if (!laden(actor) && actor.distanceXZ(at[i][0], at[i][1]) <= 1.3f && actor.air < 1.3f) {
                        carrier[i] = actor.id;
                        stage.release(actor);
                        f.sound("item.armor.equip_netherite", at[i][0], 1, at[i][1], 2f, 0.7f);
                        break;
                    }
                }
                continue;
            }
            at[i][0] = who.pos.x;
            at[i][1] = who.pos.z;
            if (who.distanceXZ(0, 0) <= GOAL) {
                home[i] = true;
                delivered++;
                at[i][0] = sin(TAU * i / count) * 1.1f;
                at[i][1] = cos(TAU * i / count) * 1.1f;
                f.sound("block.anvil.land", 0, 0.5f, 0, 1.5f, 0.6f);
                f.sound("entity.phantom.hurt", pos.x, 4, pos.z, 3f, 0.6f);
                f.particle("END_ROD", 0, 1, 0, 24, 1);
                if (delivered < count) f.notice("It sags! " + (count - delivered) + " to go", 0xFFD84A);
            }
        }
        int since = t - act.go - 16;
        if (since >= 0 && since % 36 == 0) {
            Vector3f target = inside(new Vector3f(prey().pos.x, 0, prey().pos.z), YARD - 0.5f);
            int lands = t + Math.max(stage.warn(), ticks(1.4f));
            drips.add(new Drip(target.x, target.z, t, lands));
            f.sound("block.amethyst_block.resonate", pos.x, 4, pos.z, 3f, 1.4f);
            replan();
        }
        for (Drip drip : drips) {
            if (t == drip.lands) {
                f.sound("block.glass.break", drip.x, 0.5f, drip.z, 2f, 0.8f);
                f.particle("END_ROD", drip.x, 0.4f, drip.z, 24, 0.6f);
            }
        }
    }

    @Override
    protected boolean done() {
        return delivered >= count;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int nearest = -1;
        for (int i = 0; i < count; i++) {
            if (home[i]) continue;
            if (me.id.equals(carrier[i])) return Coach.run(0, 0, "Take it into the shadow");
            if (carrier[i] == null
                    && (nearest < 0 || me.distanceXZ(at[i][0], at[i][1]) < me.distanceXZ(at[nearest][0], at[nearest][1]))) {
                nearest = i;
            }
        }
        return nearest < 0 ? Coach.NONE : Coach.run(at[nearest][0], at[nearest][1], "Pick up a moon weight");
    }

    @Override
    protected void travel(Act act, int t, Frame f) {
        float high = height;
        super.travel(act, t, f);
        height = high * 0.85f;
    }

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 12 == 0) f.sound("entity.phantom.flap", pos.x, 3, pos.z, 2f, 0.6f);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "swoop" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.phantom.ambient", pos.x, 3, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.2f)) f.sound("entity.phantom.swoop", pos.x, 2, pos.z, 3f, 0.6f);
                if (u >= 1.3f) {
                    Vector3f p = along(act, clamp01((u - 1.3f) / 0.8f));
                    pos.x = p.x;
                    pos.z = p.z;
                    if (u < 2.1f) f.particle("CLOUD", p.x, 0.6f, p.z, 6, 1);
                }
            }
            case "lash" -> {
                if (moment(act, t, 1.2f)) f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.5f);
                if (during(act, t, 1.2f, 3.2f)) {
                    Vector3f tip = ahead(act.origin, barb(act, u), 5);
                    f.particle("CRIT", tip.x, 0.2f, tip.z, 6, 0.3f);
                    if (t % 8 == 0) f.sound("entity.player.attack.sweep", tip.x, 0.4f, tip.z, 2f, 0.8f);
                }
            }
            case "sting" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.phantom.bite", pos.x, 4, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.5f)) {
                    Lunar.impact(f, act.aim.x, act.aim.z, 1.8f);
                    f.sound("entity.bee.sting", act.aim.x, 0.5f, act.aim.z, 3f, 0.5f);
                }
                if (during(act, t, 1.5f, 2.7f) && t % 3 == 0) {
                    burst(f, "WITCH", act.aim.x, act.aim.z, Math.min(STING_FULL, 1.2f + (u - 1.5f) * 2.4f), 12);
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        for (Bone w : weights) f.bone(w).hide();
        for (Bone pearl : pearls) f.bone(pearl).hide();
        f.bone(shadow).hide();
        if (act.set && act.kind.equals("swoop") && u < 2.1f) {
            Vector3f end = past(act);
            strip(f, RED, act.origin.x, act.origin.z, end.x, end.z, 3);
            float ax = cos(act.yaw) * 2.9f, az = -sin(act.yaw) * 2.9f;
            strip(f, DUCK, act.origin.x + ax, act.origin.z + az, end.x + ax, end.z + az, 2.2f);
            strip(f, DUCK, act.origin.x - ax, act.origin.z - az, end.x - ax, end.z - az, 2.2f);
        }
        if (act.set && act.kind.equals("sting") && u < 2.7f) {
            loop(f, RED, act.aim.x, act.aim.z, STING_FULL);
            if (u >= 1.5f) loop(f, RED, act.aim.x, act.aim.z, Math.min(STING_FULL, 1.2f + (u - 1.5f) * 2.4f));
        }
        if (working(act, t)) {
            Lunar.on(f, shadow).at(0, 0, 0).rotY(t * 0.01f);
            loop(f, SAFE, 0, 0, GOAL);
            for (int i = 0; i < count; i++) {
                float y = home[i] ? 0 : carrier[i] == null ? 0.1f * (1 + sin(t * 0.15f + i)) : 2.1f;
                Lunar.on(f, weights[i]).at(at[i][0], y, at[i][1]).rotY(carrier[i] == null && !home[i] ? t * 0.05f : 0);
            }
            int used = 0;
            for (Drip drip : drips) {
                if (t >= drip.lands || used >= pearls.length) continue;
                float k = (t - drip.from) / (float) Math.max(1, drip.lands - drip.from);
                Lunar.on(f, pearls[used++]).at(lerp(pos.x, drip.x, Math.min(1, k * 2)),
                        lerp(height + 2, 0.4f, k * k), lerp(pos.z, drip.z, Math.min(1, k * 2))).rotY(t * 0.3f);
            }
        }
    }
}
