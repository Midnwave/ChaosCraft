package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A night-blue lion with a black moon for a mane. It pounces twice, roars over your head and rakes the
 * floor with one paw and then the other. Then it leaps out of sight and leaves four masks hanging: only
 * the true one turns to watch you, and punching a false one bites.
 */
final class DuskLion extends MoonFiend {
    private static final float MASKS = 7f, REACH = 6.2f, ROAR = 8f;
    private static final int FACES = 4;

    private final Bone[] masks = new Bone[FACES];
    private Tasks.WeakPoints points;
    private int rounds, found, round, truth, readyAt;
    private final float[][] where = new float[FACES][2];
    private final float[] looking = new float[FACES];
    private float followed;
    private final Vector3f second = new Vector3f();
    /** A claw mark opening under somebody. */
    private record Claw(float x, float z, int lands) {}
    private final List<Claw> claws = new ArrayList<>();

    @Override public String model() { return "cc_bm_lion"; }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("pounce", 1.4f, 3.8f), new Move("roar", 1.3f, 3.2f), new Move("swipe", 1.2f, 3.6f));
    }

    @Override protected float jobSeconds() { return 5 + 6 * Math.round(stage.option("rounds")); }
    @Override protected String task() { return "It hides in the dark: punch the mask that watches you"; }

    @Override
    protected int[] loopCount() {
        return new int[]{4, 0, 3, 0};
    }

    @Override
    protected int[] stripCount() {
        return new int[]{0, 3, 0, 0};
    }

    @Override
    protected void blocks() {
        rounds = Math.round(stage.option("rounds"));
        for (int i = 0; i < FACES; i++) {
            Bone m = masks[i] = bone();
            m.add(Lunar.box("black_concrete", 0, 0, -0.05f, 1.6f, 1.6f, 0.24f));
            m.add(Lunar.box("black_concrete", 0, 0, -0.06f, 1.6f, 1.6f, 0.22f).rotZ(PI / 4));
            for (int k = 0; k < 8; k++) {
                float a = TAU * k / 8;
                m.add(Lunar.box("gold_block", sin(a) * 1.22f, cos(a) * 1.22f, -0.05f, 0.2f, 0.55f, 0.14f).rotZ(-a));
            }
            m.add(Lunar.box("blue_concrete", 0, -0.05f, 0.16f, 0.95f, 0.95f, 0.24f));
            m.add(Lunar.box("ochre_froglight", -0.24f, 0.16f, 0.31f, 0.22f, 0.16f, 0.08f));
            m.add(Lunar.box("ochre_froglight", 0.24f, 0.16f, 0.31f, 0.22f, 0.16f, 0.08f));
            m.add(Lunar.box("light_blue_terracotta", 0, -0.27f, 0.32f, 0.5f, 0.36f, 0.14f));
            m.add(Lunar.box("black_concrete", 0, -0.17f, 0.41f, 0.22f, 0.16f, 0.08f));
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job" -> new Vector3f();
            case "pounce" -> beside(7);
            case "swipe" -> beside(3.5f);
            default -> beside(5);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        if (act.kind.equals("pounce")) {
            inside(act.aim, ROAM);
            second.set(act.aim);
        }
    }

    /** Where the raking paw points {@code k} of the way through its sweep. */
    private static float rake(Act act, int paw, float k) {
        float side = paw == 0 ? 1 : -1;
        return act.yaw + side * (1.35f - 2.7f * clamp01(k));
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "pounce" -> {
                if (during(act, t, 1.4f, 1.55f)) hits.add(spotHit(act.aim.x, act.aim.z, 2.8f));
                if (during(act, t, 3.0f, 3.15f)) hits.add(spotHit(second.x, second.z, 2.8f));
            }
            case "roar" -> {
                for (int i = 0; i < 3; i++) {
                    float from = 1.3f + 0.5f * i;
                    if (!during(act, t, from, from + 1.35f)) continue;
                    hits.add(new Hit.Ring(act.origin.x, act.origin.z, 1.5f + (u - from) * ROAR, 0.45f, 1.55f, 2.6f));
                }
            }
            case "swipe" -> {
                for (int paw = 0; paw < 2; paw++) {
                    float from = paw == 0 ? 1.2f : 2.8f;
                    if (!during(act, t, from, from + 0.3f)) continue;
                    float way = rake(act, paw, (u - from) / 0.25f);
                    Vector3f a = ahead(act.origin, way, 0.8f), b = ahead(act.origin, way, REACH);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 1.6f, 0, 0.55f));
                }
            }
            case "job" -> {
                for (Claw claw : claws) {
                    if (t >= claw.lands && t < claw.lands + 3) hits.add(spotHit(claw.x, claw.z, 1.4f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        found = 0;
        claws.clear();
        readyAt = now + ticks(1.0f);
        animate("veil", now);
        deal();
    }

    /** Hangs the four masks up afresh, none of them close to the one it is after. */
    private void deal() {
        round++;
        points = new Tasks.WeakPoints();
        Vector3f target = prey().pos;
        float from = Math.hypot(target.x, target.z) < 0.5f ? 0 : (float) Math.atan2(target.x, target.z);
        truth = stage.random.nextInt(FACES);
        for (int i = 0; i < FACES; i++) {
            float a = from + PI / FACES + TAU * i / FACES;
            where[i][0] = sin(a) * MASKS;
            where[i][1] = cos(a) * MASKS;
            // The false ones stare off into the night, well away from anyone
            looking[i] = a + (stage.random.nextBoolean() ? 1 : -1) * (0.5f + stage.random.nextFloat() * 0.7f);
            points.add(mask(i), where[i][0], 2.2f, where[i][1], 0.8f, 1);
        }
        followed = 0;
    }

    private String mask(int i) {
        return "mask" + round + "_" + i;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        // Up and out of sight
        if (t >= act.go + ticks(0.6f)) {
            height += (15 - height) * 0.25f;
            pos.x *= 0.85f;
            pos.z *= 0.85f;
        }
        if (t < readyAt) return;
        points.declare(f);
        Vector3f prey = prey().pos;
        followed = (float) Math.atan2(prey.x - where[truth][0], prey.z - where[truth][1]);
        int since = t - act.go - 30;
        if (since >= 0 && since % 34 == 0) {
            Vector3f target = inside(new Vector3f(prey.x, 0, prey.z), YARD - 0.5f);
            claws.add(new Claw(target.x, target.z, t + Math.max(stage.warn(), ticks(1.3f))));
            f.sound("entity.cat.hiss", target.x, 2, target.z, 2f, 0.5f);
            replan();
        }
        for (Claw claw : claws) {
            if (t != claw.lands) continue;
            f.sound("entity.player.attack.sweep", claw.x, 0.5f, claw.z, 3f, 0.7f);
            f.particle("SWEEP_ATTACK", claw.x, 0.6f, claw.z, 4, 0.7f);
            f.particle("WITCH", claw.x, 0.4f, claw.z, 16, 0.7f);
        }
    }

    @Override
    protected boolean done() {
        return found >= rounds;
    }

    @Override
    protected void struck(String id, Actor by) {
        if (now < readyAt) return;
        for (int i = 0; i < FACES; i++) {
            if (!id.equals(mask(i)) || !points.strike(id, now)) continue;
            if (i == truth) {
                found++;
                stage.release(by);
                if (found < rounds) {
                    readyAt = now + ticks(0.8f);
                    deal();
                }
            } else {
                claws.add(new Claw(by.pos.x, by.pos.z, now + Math.max(stage.warn(), ticks(1.2f))));
                replan();
            }
        }
    }

    @Override
    protected void reward(Frame f) {
        super.reward(f);
        f.sound("entity.ravager.hurt", 0, 3, 0, 3f, 0.6f);
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (t < readyAt) return Coach.go(me.pos.x, me.pos.z, "Watch the masks");
        return points.coach(me, mask(truth), "Punch the mask that turns to watch you");
    }

    @Override
    protected void travel(Act act, int t, Frame f) {
        // Drops back out of the dark as it sets off
        float high = height;
        super.travel(act, t, f);
        height = high < 0.3f ? 0 : high * 0.7f;
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "pounce" -> {
                for (int leap = 0; leap < 2; leap++) {
                    float off = leap == 0 ? 0.9f : 2.5f, down = off + 0.5f;
                    if (moment(act, t, off)) f.sound("entity.ravager.attack", pos.x, 2, pos.z, 3f, 1.3f);
                    Vector3f from = leap == 0 ? act.origin : act.aim, to = leap == 0 ? act.aim : second;
                    if (u >= off && u < down) {
                        float k = (u - off) / 0.5f;
                        pos.x = lerp(from.x, to.x, k);
                        pos.z = lerp(from.z, to.z, k);
                        height = (float) Math.sin(k * PI) * 3.5f;
                        yaw = away(from, to) > 0.3f ? heading(from, to) : yaw;
                    }
                    if (moment(act, t, down)) {
                        pos.x = to.x;
                        pos.z = to.z;
                        height = 0;
                        Lunar.impact(f, to.x, to.z, 2f);
                        burst(f, "CLOUD", to.x, to.z, 2.6f, 12);
                    }
                }
                // It picks where the second leap goes as it lands from the first
                if (moment(act, t, 1.55f)) {
                    Vector3f prey = prey().pos;
                    inside(second.set(prey.x, 0, prey.z), ROAM);
                    replan();
                }
            }
            case "roar" -> {
                if (moment(act, t, 0.5f)) f.sound("entity.polar_bear.warning", pos.x, 3, pos.z, 3f, 0.5f);
                for (int i = 0; i < 3; i++) {
                    if (moment(act, t, 1.3f + 0.5f * i)) {
                        f.sound("entity.ravager.roar", pos.x, 3, pos.z, 3f, 0.8f + 0.15f * i);
                    }
                }
            }
            case "swipe" -> {
                for (int paw = 0; paw < 2; paw++) {
                    float from = paw == 0 ? 1.2f : 2.8f;
                    if (moment(act, t, from)) f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.5f);
                    if (during(act, t, from, from + 0.3f)) {
                        Vector3f tip = ahead(act.origin, rake(act, paw, (u - from) / 0.25f), 4.5f);
                        f.particle("SWEEP_ATTACK", tip.x, 0.4f, tip.z, 2, 0.5f);
                        f.particle("CRIT", tip.x, 0.3f, tip.z, 8, 0.6f);
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        for (Bone m : masks) f.bone(m).hide();
        if (act.set && act.kind.equals("swipe") && u < 3.0f) {
            // The wedge the next paw will rake
            int paw = u < 1.5f ? 0 : 1;
            for (int k = 0; k < 3; k++) {
                Vector3f a = ahead(act.origin, rake(act, paw, k / 2f), 0.8f);
                Vector3f b = ahead(act.origin, rake(act, paw, k / 2f), REACH);
                strip(f, HOP, a.x, a.z, b.x, b.z, 0.5f);
            }
        }
        if (working(act, t)) {
            float up = clamp01((t - (readyAt - ticks(0.8f))) / (float) ticks(0.8f));
            for (int i = 0; i < FACES; i++) {
                if (points.broken(mask(i)) && t >= readyAt) continue;
                float way = i == truth ? followed : looking[i];
                Lunar.on(f, masks[i]).at(where[i][0], 2.2f * up + 0.08f * sin(t * 0.1f + i * 2), where[i][1])
                        .rotY(way).scale(Math.max(0.05f, up));
                if (t % 5 == 0) f.particle("SQUID_INK", where[i][0], 1.3f, where[i][1], 3, 0.6f);
            }
        }
    }
}
