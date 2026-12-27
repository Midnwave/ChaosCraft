package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A drifting spiral shell with one great eye. It whips the floor with its arms in two fans, turns with
 * two ropes of moonlight flung out low, and opens its eye on anyone looking. Its oracle lights a run of
 * pearls that only it can read forwards: punch them out backwards, the most lights first.
 */
final class NautilusOracle extends MoonFiend {
    private static final float PEARLS = 6.5f, ROPE = 10;
    private static final float[] FIRST_FAN = {-0.65f, 0, 0.65f}, SECOND_FAN = {-0.33f, 0.33f};

    private Bone[] pearls, dots;
    private final Bone[] ropes = new Bone[2];
    private Tasks.WeakPoints points;
    private int count, round, demoUntil, demoFrom;
    private final float[][] where = new float[6][2];
    private final String[] names = new String[6];
    /** For each pearl, its place in the run the oracle lights. */
    private int[] place;
    /** An arm reaching out, or a spark back at a wrong punch. */
    private record Reach(Hit hit, int lands) {}
    private final List<Reach> reaches = new ArrayList<>();

    @Override public String model() { return "cc_bm_nautilus"; }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("lash", 1.3f, 3.0f), new Move("gaze", 1.5f, 3.4f), new Move("spin", 1.2f, 3.8f));
    }

    @Override protected float jobSeconds() { return 6 + 2.6f * Math.round(stage.option("pearls")); }
    @Override protected String task() { return "Punch the pearls out backwards: the most lights first"; }

    @Override
    protected int[] loopCount() {
        return new int[]{4, 0, 0, 1};
    }

    @Override
    protected void blocks() {
        count = Math.round(stage.option("pearls"));
        pearls = new Bone[count];
        dots = new Bone[count * (count + 1) / 2];
        for (int i = 0; i < count; i++) {
            pearls[i] = Lunar.orb(bone(), "pearlescent_froglight", 0.42f, 0, 0, 0);
            pearls[i].add(Lunar.box("dark_prismarine", 0, -0.95f, 0, 0.7f, 0.25f, 0.7f));
            pearls[i].add(Lunar.box("prismarine_wall", 0, -0.62f, 0, 0.28f, 0.55f, 0.28f));
        }
        for (int i = 0; i < dots.length; i++) {
            dots[i] = bone();
            dots[i].add(Lunar.box("sea_lantern", 0, 0, 0, 0.2f, 0.2f, 0.2f).rotY(PI / 4).rotX(PI / 4));
        }
        for (int i = 0; i < 2; i++) ropes[i] = Lunar.link(bone(), "purple_stained_glass", 0.3f);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job", "spin" -> new Vector3f();
            default -> beside(5);
        };
    }

    /** The way the two ropes point as it turns, half a turn all told. */
    private static float rope(Act act, int i, float u) {
        return act.yaw + PI / 2 + PI * i - PI * clamp01((u - 1.2f) / 2.0f);
    }

    private static Hit.Lane arm(Act act, float off) {
        return lane(act.origin, act.yaw + off, 1.4f, Math.max(1.6f, Math.min(9.5f, reach(act.origin, act.yaw + off, YARD))),
                1.6f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "lash" -> {
                if (during(act, t, 1.3f, 1.45f)) {
                    for (float off : FIRST_FAN) hits.add(arm(act, off));
                }
                if (during(act, t, 2.1f, 2.25f)) {
                    for (float off : SECOND_FAN) hits.add(arm(act, off));
                }
            }
            case "gaze" -> {
                if (during(act, t, 1.5f, 2.5f)) {
                    hits.add(new Hit.Stare(act.origin.x, act.origin.z, 0, 0, YARD + 2));
                }
            }
            case "spin" -> {
                if (during(act, t, 1.2f, 3.2f)) {
                    for (int i = 0; i < 2; i++) {
                        Vector3f a = ahead(act.origin, rope(act, i, u), 1.2f), b = ahead(act.origin, rope(act, i, u), ROPE);
                        hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 0.6f, 0, 0.55f));
                    }
                }
            }
            case "job" -> {
                for (Reach reach : reaches) {
                    if (t >= reach.lands && t < reach.lands + 3) hits.add(reach.hit);
                }
            }
            default -> {
            }
        }
    }

    /** The second fan is only painted once the first has struck. */
    @Override
    protected boolean unmarked(Hit hit) {
        Act act = act(now);
        if (!act.kind.equals("lash") || !act.set || seconds(act, now) >= 1.45f) return false;
        for (float off : SECOND_FAN) {
            if (hit.equals(arm(act, off))) return true;
        }
        return false;
    }

    @Override
    protected void begin(Act act, Frame f) {
        round++;
        points = new Tasks.WeakPoints();
        reaches.clear();
        Vector3f target = prey().pos;
        float from = Math.hypot(target.x, target.z) < 0.5f ? 0 : (float) Math.atan2(target.x, target.z);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            float a = from + PI / count + TAU * i / count;
            where[i][0] = sin(a) * PEARLS;
            where[i][1] = cos(a) * PEARLS;
            names[i] = "pearl" + round + "_" + i;
            order.add(i);
        }
        Collections.shuffle(order, stage.random);
        place = new int[count];
        for (int k = 0; k < count; k++) place[order.get(k)] = k;
        // The last one lit is the first to be punched
        for (int k = count - 1; k >= 0; k--) {
            int i = order.get(k);
            points.add(names[i], where[i][0], 1.2f, where[i][1], 0.6f, 1);
        }
        demoFrom = now;
        demoUntil = now + count * 10 + 6;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (t < demoUntil) {
            int since = t - demoFrom;
            if (since % 10 == 0 && since / 10 < count) {
                for (int i = 0; i < count; i++) {
                    if (place[i] != since / 10) continue;
                    f.sound("block.note_block.chime", where[i][0], 1.2f, where[i][1], 3f, 0.6f + 0.2f * (since / 10));
                    f.particle("END_ROD", where[i][0], 1.6f, where[i][1], 14, 0.4f);
                }
            }
        } else {
            points.declare(f);
        }
        int since = t - act.go - 24;
        if (since >= 0 && since % 52 == 0) {
            Vector3f prey = prey().pos;
            if (Math.hypot(prey.x - act.origin.x, prey.z - act.origin.z) > 0.3f) {
                float way = heading(act.origin, prey);
                Hit.Lane hit = lane(act.origin, way, 1.4f, Math.max(1.6f, reach(act.origin, way, YARD)), 1.4f);
                reaches.add(new Reach(hit, t + Math.max(stage.warn(), ticks(1.4f))));
                f.sound("entity.elder_guardian.ambient_land", pos.x, 3, pos.z, 2f, 1.2f);
                replan();
            }
        }
        for (Reach reach : reaches) {
            if (t != reach.lands) continue;
            if (reach.hit instanceof Hit.Lane l) {
                f.sound("entity.player.attack.sweep", l.x2(), 0.5f, l.z2(), 3f, 0.6f);
                for (int k = 0; k <= 8; k++) {
                    f.particle("BUBBLE_POP", lerp(l.x1(), l.x2(), k / 8f), 0.5f, lerp(l.z1(), l.z2(), k / 8f), 8, 0.4f);
                }
            } else if (reach.hit instanceof Hit.Circle c) {
                f.sound("entity.guardian.attack", c.x(), 0.5f, c.z(), 3f, 1.4f);
                f.particle("WITCH", c.x(), 0.5f, c.z(), 30, 0.7f);
            }
        }
    }

    @Override
    protected boolean done() {
        return points.allBroken();
    }

    @Override
    protected void struck(String id, Actor by) {
        if (now < demoUntil) return;
        boolean stood = !points.broken(id);
        boolean begun = false;
        for (int i = 0; i < count; i++) begun |= points.broken(names[i]);
        if (points.strikeInOrder(id, now)) return;
        boolean still = false;
        for (int i = 0; i < count; i++) still |= points.broken(names[i]);
        // A wrong pearl relights them all and bites back at whoever punched it
        if (stood && !still) {
            reaches.add(new Reach(spotHit(by.pos.x, by.pos.z, 1.3f), now + Math.max(stage.warn(), ticks(1.2f))));
            if (begun) demoFrom = demoFrom - 1000;
            replan();
        }
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (t < demoUntil) return Coach.go(me.pos.x, me.pos.z, "Watch the pearls light");
        return points.coach(me, "Punch the pearl with the most lights left");
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "lash" -> {
                if (moment(act, t, 0.6f)) f.sound("entity.elder_guardian.ambient", pos.x, 3, pos.z, 2f, 1.4f);
                for (int volley = 0; volley < 2; volley++) {
                    if (!moment(act, t, volley == 0 ? 1.3f : 2.1f)) continue;
                    f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.5f);
                    f.sound("entity.generic.splash", pos.x, 1, pos.z, 2f, 0.6f);
                    for (float off : volley == 0 ? FIRST_FAN : SECOND_FAN) {
                        Hit.Lane l = arm(act, off);
                        for (int k = 0; k <= 8; k++) {
                            f.particle("BUBBLE_POP", lerp(l.x1(), l.x2(), k / 8f), 0.4f, lerp(l.z1(), l.z2(), k / 8f),
                                    10, 0.5f);
                        }
                    }
                }
            }
            case "gaze" -> {
                if (moment(act, t, 0.1f)) f.notice("The eye is opening: don't look at it!", 0xB266FF);
                if (moment(act, t, 0.5f)) f.sound("block.beacon.deactivate", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.5f)) {
                    f.sound("entity.elder_guardian.curse", pos.x, 3, pos.z, 2f, 1.2f);
                    f.particle("FLASH", pos.x, 2.6f, pos.z, 1, 0);
                }
                if (during(act, t, 1.5f, 2.5f) && t % 3 == 0) f.particle("END_ROD", pos.x, 2.6f, pos.z, 10, 1.2f);
            }
            case "spin" -> {
                if (moment(act, t, 0.6f)) f.sound("block.conduit.activate", pos.x, 3, pos.z, 3f, 0.7f);
                if (during(act, t, 1.2f, 3.2f) && t % 6 == 0) f.sound("entity.breeze.shoot", pos.x, 1, pos.z, 2f, 0.5f);
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        for (Bone pearl : pearls) f.bone(pearl).hide();
        for (Bone dot : dots) f.bone(dot).hide();
        for (Bone rope : ropes) f.bone(rope).hide();
        if (act.set && act.kind.equals("spin") && u >= 0.4f && u < 3.2f) {
            for (int i = 0; i < 2; i++) {
                Vector3f a = ahead(act.origin, rope(act, i, u), 1.2f);
                // Short while it winds up, so where they will start from shows
                Vector3f b = ahead(act.origin, rope(act, i, u), 1.2f + (ROPE - 1.2f) * clamp01((u - 0.4f) / 0.7f));
                Lunar.stretch(f.bone(ropes[i]), a.x, 0.3f, a.z, b.x, 0.3f, b.z);
                if (t % 3 == 0) f.particle("END_ROD", b.x, 0.3f, b.z, 2, 0.2f);
            }
        }
        if (!working(act, t)) return;
        int shown = (t - demoFrom) / 10, dot = 0;
        for (int i = 0; i < count; i++) {
            boolean lit = !points.broken(names[i]);
            boolean flash = t < demoUntil && shown == place[i];
            if (lit) {
                Lunar.on(f, pearls[i]).at(where[i][0], 1.2f + 0.08f * sin(t * 0.12f + i), where[i][1])
                        .rotY(t * 0.05f).scale(flash ? 1.5f : 1);
            }
            for (int k = 0; k <= place[i]; k++, dot++) {
                if (!lit || t < demoUntil && shown < place[i]) continue;
                float a = TAU * k / (place[i] + 1) + t * 0.06f;
                Lunar.on(f, dots[dot]).at(where[i][0] + sin(a) * 0.5f, 2.15f, where[i][1] + cos(a) * 0.5f);
            }
        }
    }
}
