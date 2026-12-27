package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A stilt-legged fool that keeps five little moons in the air. It lobs three in a row, spins them out
 * low and then head high, and bounces a great one down the yard. For its encore it throws them at you
 * one by one: stand on the green ring and punch each back before it lands.
 */
final class OrbitJuggler extends MoonFiend {
    private static final float CATCH = 1.8f;
    /** Blocks a ring rolls in a second of its animation. */
    private static final float SPIN = 6.6f;

    private Bone[] lobbed, ring;
    private Bone great, shot;
    private Tasks.Volley volley;
    private int returns, sent, lands, nextThrow, thrownAt;
    private boolean incoming;
    private float toX, toZ;

    @Override public String model() { return "cc_bm_juggler"; }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("toss", 1.6f, 3.0f), new Move("orbit", 1.2f, 4.9f), new Move("bounce", 1.4f, 3.2f));
    }

    /** A few seconds for every moon it asks back. */
    @Override protected float jobSeconds() { return 3.5f + 3.7f * Math.round(stage.option("returns")); }
    @Override protected String task() { return "Encore! Stand on the green ring and punch its moons back"; }

    @Override
    protected int[] loopCount() {
        return new int[]{6, 1, 1, 1};
    }

    @Override
    protected void blocks() {
        returns = Math.round(stage.option("returns"));
        lobbed = new Bone[3];
        for (int i = 0; i < lobbed.length; i++) lobbed[i] = Lunar.orb(bone(), "sea_lantern", 0.55f, 0, 0, 0);
        ring = new Bone[5];
        for (int i = 0; i < ring.length; i++) {
            ring[i] = Lunar.orb(bone(), i % 2 == 0 ? "pearlescent_froglight" : "sea_lantern", 0.34f, 0, 0, 0);
        }
        great = Lunar.orb(bone(), "sea_lantern", 1.15f, 0, 0, 0);
        shot = Lunar.orb(bone(), "pearlescent_froglight", 0.6f, 0, 0, 0);
    }

    @Override
    protected Vector3f spot(Act act) {
        if (act.kind.equals("orbit")) return beside(5);
        if (!act.kind.equals("job")) return beside(7);
        Vector3f target = prey().pos;
        Vector3f way = new Vector3f(-target.x, 0, -target.z);
        if (way.lengthSquared() < 0.5f) way.set(0, 0, 1);
        return way.normalize().mul(6);
    }

    /** Where the three lobbed moons come down: on you, then a few blocks to either side. */
    private static Vector3f lob(Act act, int i) {
        float side = i == 0 ? 0 : i == 1 ? 3.4f : -3.4f;
        return inside(new Vector3f(act.aim.x + cos(act.yaw) * side, 0, act.aim.z - sin(act.yaw) * side), YARD - 0.5f);
    }

    /** Where the great moon touches down: short, on you, and past you. */
    private static Vector3f hop(Act act, int i) {
        float far = away(act.origin, act.aim);
        if (i == 1) return new Vector3f(act.aim);
        return inside(ahead(act.origin, act.yaw, i == 0 ? far * 0.55f : far + 3.5f), YARD - 0.5f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "toss" -> {
                for (int i = 0; i < 3; i++) {
                    float at = 1.6f + 0.45f * i;
                    if (during(act, t, at, at + 0.2f)) {
                        Vector3f p = lob(act, i);
                        hits.add(spotHit(p.x, p.z, 2.2f));
                    }
                }
            }
            case "orbit" -> {
                if (during(act, t, 1.2f, 2.8f)) {
                    hits.add(ripple(act.origin.x, act.origin.z, 1.5f + (u - 1.2f) * SPIN));
                }
                if (during(act, t, 3.2f, 4.8f)) {
                    hits.add(new Hit.Ring(act.origin.x, act.origin.z, 1.5f + (u - 3.2f) * SPIN, 0.45f, 1.55f, 2.6f));
                }
            }
            case "bounce" -> {
                for (int i = 0; i < 3; i++) {
                    float at = 1.4f + 0.6f * i;
                    if (during(act, t, at, at + 0.15f)) {
                        Vector3f p = hop(act, i);
                        hits.add(spotHit(p.x, p.z, 2.4f));
                    }
                }
            }
            case "job" -> {
                if (incoming && t >= lands && t < lands + 3) hits.add(spotHit(toX, toZ, CATCH));
                // A low ripple off its stilts every few breaths
                int since = t - act.go - stage.warn();
                float r = 1.2f + (since % 70) * 0.3f;
                if (since >= 0 && r < 16) hits.add(ripple(act.origin.x, act.origin.z, r));
            }
            default -> {
            }
        }
    }

    @Override
    protected boolean meet(Hit hit) {
        return hit instanceof Hit.Circle c && c.radius() == CATCH && c.x() == toX && c.z() == toZ;
    }

    /** The catching spot has its own green ring. */
    @Override
    protected boolean unmarked(Hit hit) {
        return meet(hit);
    }

    @Override
    protected void begin(Act act, Frame f) {
        sent = 0;
        volley = null;
        incoming = false;
        nextThrow = now + ticks(0.3f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (volley == null) {
            if (t >= nextThrow) throwAt(t, f);
            return;
        }
        if (t >= thrownAt + ticks(3.0f)) animate(null, 0);
        if (volley.update(f, t)) {
            Lunar.impact(f, toX, toZ, 1.5f);
            volley = null;
            nextThrow = t + 8;
            return;
        }
        if (volley.returned() > 0) {
            sent++;
            volley = null;
            nextThrow = t + 6;
            f.sound("block.amethyst_block.break", pos.x, 4, pos.z, 3f, 0.7f);
            f.particle("END_ROD", pos.x, 4, pos.z, 20, 0.8f);
            if (sent < returns) f.notice((returns - sent) + " more!", 0xFFD84A);
        }
    }

    private void throwAt(int t, Frame f) {
        Vector3f target = inside(new Vector3f(prey().pos.x, 0, prey().pos.z), YARD - 1);
        toX = target.x;
        toZ = target.z;
        int first = t + ticks(1.0f);
        int flight = Math.max(24, Math.round(38 / speed));
        volley = new Tasks.Volley(pos.x, 4.4f * size, pos.z, toX, toZ, first, flight, 0);
        lands = first + flight;
        incoming = true;
        thrownAt = t;
        animate("toss", t);
        f.sound("entity.allay.item_thrown", pos.x, 4, pos.z, 3f, 0.6f);
        replan();
    }

    @Override
    protected boolean done() {
        return sent >= returns;
    }

    @Override
    protected void struck(String id, Actor by) {
        if (volley != null && id.equals(Tasks.Volley.ID) && volley.strike(now)) {
            incoming = false;
            replan();
        }
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (volley == null) return Coach.go(me.pos.x, me.pos.z, "Watch for the next throw");
        return volley.coach(me, now, "Stand on the green ring and punch it back");
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "toss" -> {
                for (int i = 0; i < 3; i++) {
                    if (moment(act, t, 1.0f + 0.35f * i)) f.sound("entity.snowball.throw", pos.x, 4, pos.z, 3f, 0.5f);
                    if (moment(act, t, 1.6f + 0.45f * i)) {
                        Vector3f p = lob(act, i);
                        Lunar.impact(f, p.x, p.z, 1.2f);
                    }
                }
            }
            case "orbit" -> {
                if (moment(act, t, 1.2f) || moment(act, t, 3.2f)) {
                    f.sound("entity.breeze.shoot", pos.x, 2, pos.z, 3f, 0.6f);
                    f.sound("block.amethyst_block.chime", pos.x, 2, pos.z, 3f, 0.5f);
                }
                if (moment(act, t, 2.4f)) f.notice("Head high next: sneak!", 0xB266FF);
            }
            case "bounce" -> {
                if (moment(act, t, 1.25f)) f.sound("entity.breeze.jump", pos.x, 5, pos.z, 3f, 0.5f);
                for (int i = 0; i < 3; i++) {
                    if (moment(act, t, 1.4f + 0.6f * i)) {
                        Vector3f p = hop(act, i);
                        Lunar.impact(f, p.x, p.z, 2f);
                        burst(f, "END_ROD", p.x, p.z, 2.2f, 10);
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        for (Bone moon : lobbed) f.bone(moon).hide();
        for (Bone moon : ring) f.bone(moon).hide();
        f.bone(great).hide();
        f.bone(shot).hide();
        switch (act.kind) {
            case "toss" -> {
                for (int i = 0; i < 3; i++) {
                    float leave = 1.0f + 0.35f * i, land = 1.6f + 0.45f * i;
                    if (u < leave || u >= land + 0.1f) continue;
                    Vector3f p = lob(act, i);
                    float k = clamp01((u - leave) / (land - leave));
                    Lunar.on(f, lobbed[i]).at(lerp(pos.x, p.x, k),
                            lerp(5.2f * size, 0.5f, k) + (float) Math.sin(k * PI) * 2, lerp(pos.z, p.z, k))
                            .rotY(u * 6);
                }
            }
            case "orbit" -> {
                boolean high = u >= 3.2f && u < 4.8f;
                if (!high && (u < 1.2f || u >= 2.8f)) return;
                float r = 1.5f + (u - (high ? 3.2f : 1.2f)) * SPIN;
                for (int i = 0; i < ring.length; i++) {
                    float a = TAU * i / ring.length + u * 2;
                    float x = act.origin.x + sin(a) * r, z = act.origin.z + cos(a) * r;
                    if (Math.hypot(x, z) > YARD + 1.5f) continue;
                    Lunar.on(f, ring[i]).at(x, high ? 2.05f : 0.34f, z).rotY(u * 8);
                }
            }
            case "bounce" -> {
                if (u < 1.25f || u >= 3.0f) return;
                Vector3f from = new Vector3f(pos.x, 6.4f * size, pos.z), to;
                float start, end, arc;
                if (u < 1.4f) {
                    to = hop(act, 0);
                    start = 1.25f;
                    end = 1.4f;
                    arc = 0;
                } else if (u < 2.6f) {
                    int i = u < 2.0f ? 0 : 1;
                    from.set(hop(act, i)).y = 0;
                    to = hop(act, i + 1);
                    start = 1.4f + 0.6f * i;
                    end = start + 0.6f;
                    arc = 3.2f;
                } else {
                    from.set(hop(act, 2));
                    to = ahead(from, act.yaw, 2);
                    start = 2.6f;
                    end = 3.0f;
                    arc = 1.6f;
                }
                float k = clamp01((u - start) / (end - start));
                Lunar.on(f, great).at(lerp(from.x, to.x, k),
                        lerp(from.y + (u < 1.4f ? 0 : 1.1f), 1.1f, k) + (float) Math.sin(k * PI) * arc,
                        lerp(from.z, to.z, k)).rotY(u * 4).rotX(u * 5);
            }
            case "job" -> {
                if (volley == null || !working(act, t)) return;
                if (volley.flying(t)) {
                    float[] at = volley.at(t);
                    Lunar.on(f, shot).at(at[0], at[1], at[2]).rotY(t * 0.4f);
                    if (t % 2 == 0) f.particle("END_ROD", at[0], at[1], at[2], 2, 0.2f);
                }
                if (!volley.returning()) {
                    loop(f, SAFE, toX, toZ, CATCH);
                    if (t % 4 == 0) f.particle("HAPPY_VILLAGER", toX, 0.3f, toZ, 4, 0.7f);
                }
            }
            default -> {
            }
        }
    }
}
