package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A great pond skater walking on moonlight. It stabs with its fore stilts, lays one hind stilt along the
 * floor and turns right round, and drops low to listen for anyone moving. When its moon-drops spill,
 * gather every one while it stabs at you.
 */
final class Moonstrider extends MoonFiend {
    private static final float STAB = 2.0f, TOE = 5.2f;
    /** Where the laid-out stilt points from the way it faces, radians. */
    private static final float STILT = (float) Math.PI + 0.86f;

    /** Streaks of moonlight falling where a stilt is about to come down. */
    private final Bone[] lances = new Bone[4];
    private Bone[] drops;
    private Tasks.Pickups spilt;
    private int count;
    /** A stab coming down at somebody during the job. */
    private record Stab(float x, float z, int lands) {}
    private final List<Stab> stabs = new ArrayList<>();

    @Override public String model() { return "cc_bm_strider"; }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("stab", 1.2f, 3.0f), new Move("sweep", 1.0f, 3.4f), new Move("listen", 1.8f, 3.4f));
    }

    @Override protected float jobSeconds() { return 5 + 2.3f * Math.round(stage.option("drops")); }
    @Override protected String task() { return "Its moon-drops have spilled: gather every one"; }

    @Override
    protected int[] loopCount() {
        return new int[]{5, 0, 0, 8};
    }

    @Override
    protected int[] stripCount() {
        return new int[]{0, 1, 0, 0};
    }

    @Override
    protected void blocks() {
        count = Math.round(stage.option("drops"));
        drops = new Bone[count];
        for (int i = 0; i < count; i++) {
            drops[i] = Lunar.orb(bone(), "sea_lantern", 0.27f, 0, 0, 0);
            drops[i].add(Lunar.box("light_blue_stained_glass", 0, 0, 0, 0.56f, 0.56f, 0.56f).rotY(PI / 4).rotX(PI / 4));
        }
        for (int i = 0; i < lances.length; i++) {
            lances[i] = bone();
            lances[i].add(Lunar.box("sea_lantern", 0, 0.25f, 0, 0.3f, 0.5f, 0.3f));
            lances[i].add(Lunar.box("light_blue_stained_glass", 0, 1.6f, 0, 0.18f, 2.4f, 0.18f));
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> new Vector3f();
            case "stab" -> beside(4.5f);
            case "sweep" -> beside(3.5f);
            default -> beside(5);
        };
    }

    /** The four places its fore stilts come down: on you, to its left, then on you and to its right. */
    private static Vector3f prick(Act act, int i) {
        float left = i == 1 ? 3 : i == 3 ? -3 : 0;
        return inside(new Vector3f(act.aim.x + cos(act.yaw) * left, 0, act.aim.z - sin(act.yaw) * left), YARD - 0.5f);
    }

    private static float prickAt(int i) {
        return i == 0 ? 1.2f : i == 1 ? 1.7f : 2.2f;
    }

    private static float stilt(Act act, float u) {
        return act.yaw + STILT - TAU * clamp01((u - 1.0f) / 1.8f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "stab" -> {
                for (int i = 0; i < 4; i++) {
                    if (!during(act, t, prickAt(i), prickAt(i) + 0.15f)) continue;
                    Vector3f p = prick(act, i);
                    hits.add(spotHit(p.x, p.z, STAB));
                }
            }
            case "sweep" -> {
                if (during(act, t, 1.0f, 2.8f)) {
                    Vector3f a = ahead(act.origin, stilt(act, u), 1), b = ahead(act.origin, stilt(act, u), TOE);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 0.7f, 0, 0.55f));
                }
            }
            case "listen" -> {
                if (during(act, t, 1.8f, 2.8f)) hits.add(new Hit.Motion(0, 0, YARD + 2));
            }
            case "job" -> {
                for (Stab stab : stabs) {
                    if (t >= stab.lands && t < stab.lands + 3) hits.add(spotHit(stab.x, stab.z, STAB));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        spilt = new Tasks.Pickups();
        stabs.clear();
        for (int i = 0; i < count; i++) {
            float x = 0, z = 0;
            // Spread about the yard, none of them at anyone's feet
            for (int tries = 0; tries < 200; tries++) {
                float a = stage.random.nextFloat() * TAU, r = 3 + stage.random.nextFloat() * 6;
                x = sin(a) * r;
                z = cos(a) * r;
                boolean clear = true;
                for (Actor actor : stage.actors) clear &= actor.distanceXZ(x, z) >= 4.5f;
                for (int k = 0; k < spilt.size(); k++) clear &= Math.hypot(x - spilt.x(k), z - spilt.z(k)) > 2.4;
                if (clear) break;
            }
            spilt.add(x, z);
        }
        f.sound("block.amethyst_block.break", pos.x, 3, pos.z, 3f, 0.5f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int taken = spilt.take(stage.actors);
        if (taken >= 0) {
            Actor by = stage.target;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(spilt.x(taken), spilt.z(taken)) < by.distanceXZ(spilt.x(taken), spilt.z(taken))) {
                    by = actor;
                }
            }
            stage.release(by);
            int left = 0;
            for (int i = 0; i < count; i++) left += spilt.taken(i) ? 0 : 1;
            f.sound("entity.experience_orb.pickup", spilt.x(taken), 1, spilt.z(taken), 2f, 0.7f);
            f.particle("END_ROD", spilt.x(taken), 0.8f, spilt.z(taken), 14, 0.3f);
            if (left > 0 && left <= 2) f.notice(left + " to go", 0xFFD84A);
        }
        int since = t - act.go - 20;
        if (since >= 0 && since % 40 == 0) {
            Vector3f target = inside(new Vector3f(prey().pos.x, 0, prey().pos.z), YARD - 0.5f);
            int lands = t + Math.max(stage.warn(), ticks(1.4f));
            stabs.add(new Stab(target.x, target.z, lands));
            animate("stab", lands - ticks(1.2f));
            yaw = away(pos, target) > 0.2f ? heading(pos, target) : yaw;
            f.sound("entity.spider.ambient", pos.x, 3, pos.z, 3f, 0.6f);
            replan();
        }
        for (Stab stab : stabs) {
            if (t != stab.lands) continue;
            f.sound("item.trident.hit_ground", stab.x, 0.5f, stab.z, 3f, 0.7f);
            f.particle("CRIT", stab.x, 0.4f, stab.z, 30, 0.9f);
        }
    }

    /** It faces what it stabs, not whoever wanders past. */
    @Override
    protected void jobFacing(Act act, int t) {
    }

    @Override
    protected boolean done() {
        return spilt.all();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return spilt.coach(me, "Gather the moon-drops");
    }

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 5 == 0) f.sound("entity.spider.step", pos.x, 0, pos.z, 2f, 0.6f);
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "stab" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.spider.ambient", pos.x, 3, pos.z, 3f, 0.5f);
                for (int i = 0; i < 4; i++) {
                    if (!moment(act, t, prickAt(i))) continue;
                    Vector3f p = prick(act, i);
                    f.sound("item.trident.hit_ground", p.x, 0.5f, p.z, 3f, 0.6f);
                    f.particle("CRIT", p.x, 0.4f, p.z, 30, 0.9f);
                    f.particle("SNOWFLAKE", p.x, 0.3f, p.z, 12, 0.7f);
                }
            }
            case "sweep" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.spider.ambient", pos.x, 2, pos.z, 3f, 0.8f);
                if (during(act, t, 1.0f, 2.8f)) {
                    Vector3f toe = ahead(act.origin, stilt(act, u), 4.5f);
                    f.particle("CRIT", toe.x, 0.2f, toe.z, 6, 0.3f);
                    if (t % 7 == 0) f.sound("entity.player.attack.sweep", toe.x, 0.4f, toe.z, 2f, 0.6f);
                }
            }
            case "listen" -> {
                if (moment(act, t, 0.2f)) f.notice("It is listening: get ready to freeze", 0x70D6FF);
                if (moment(act, t, 1.0f)) f.sound("block.note_block.hat", pos.x, 3, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.4f)) f.sound("block.note_block.hat", pos.x, 3, pos.z, 3f, 0.8f);
                if (moment(act, t, 1.8f)) {
                    f.notice("Freeze!", 0xFF6060);
                    f.sound("block.bell.resonate", pos.x, 3, pos.z, 3f, 1.6f);
                }
                if (during(act, t, 1.8f, 2.8f) && t % 4 == 0) {
                    float r = 2 + (u - 1.8f) * 9;
                    burst(f, "END_ROD", act.origin.x, act.origin.z, r, 20);
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        for (Bone drop : drops) f.bone(drop).hide();
        int falling = 0;
        if (act.set && act.kind.equals("stab")) {
            for (int i = 0; i < 4; i++) {
                if (u < prickAt(i) - 0.35f || u > prickAt(i) + 0.15f) continue;
                Vector3f p = prick(act, i);
                fall(f, falling++, p.x, p.z, (prickAt(i) - u) / 0.35f);
            }
        } else if (working(act, t)) {
            for (Stab stab : stabs) {
                if (t < stab.lands - ticks(0.6f) || t > stab.lands + 3) continue;
                fall(f, falling++, stab.x, stab.z, (stab.lands - t) / (float) ticks(0.6f));
            }
        }
        for (int i = Math.min(falling, lances.length); i < lances.length; i++) f.bone(lances[i]).hide();
        if (act.set && act.kind.equals("sweep") && u < 2.8f) {
            Vector3f a = ahead(act.origin, stilt(act, u), 1), b = ahead(act.origin, stilt(act, u), TOE);
            strip(f, HOP, a.x, a.z, b.x, b.z, 0.6f);
        }
        if (working(act, t)) {
            for (int i = 0; i < count; i++) {
                if (spilt.taken(i)) continue;
                Lunar.on(f, drops[i]).at(spilt.x(i), 0.6f + 0.12f * sin(t * 0.15f + i), spilt.z(i)).rotY(t * 0.08f);
                loop(f, SAFE, spilt.x(i), spilt.z(i), 0.7f);
            }
        }
    }

    /** A streak still so far to fall, 1 at the top. */
    private void fall(Frame f, int slot, float x, float z, float left) {
        if (slot < lances.length) Lunar.on(f, lances[slot]).at(x, clamp01(left) * 5, z);
    }
}
