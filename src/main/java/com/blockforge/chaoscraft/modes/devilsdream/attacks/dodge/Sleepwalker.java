package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A giant walking in its sleep. It gropes left and right, snores ripples low and high, topples flat and
 * swings its candle round in two rings of flame. Then it comes looking for you, in straight lines and
 * never waking: put a bed between you and it and it trips. Times match cc_dd_sleepwalker's animations.
 */
final class Sleepwalker extends NightBoss {
    private static final int MOST = 3;
    /** Blocks a tick it shuffles at normal speed. */
    private static final float PACE = 0.22f;

    private Bone[] ripple, flames;
    private final Bone[] beds = new Bone[MOST], broken = new Bone[MOST];
    private final float[][] places = new float[MOST][2];
    private final boolean[] used = new boolean[MOST];
    private int trips, tripAt = -1000, walkFrom = -1000, walkTo = -1000;
    private float fromX, fromZ, course;

    private int count() {
        return Math.round(stage.option("beds"));
    }

    @Override
    public String model() {
        return "cc_dd_sleepwalker";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("grope", 1.2f, 3.0f), new Move("snore", 1.2f, 3.4f),
                new Move("topple", 1.4f, 3.4f), new Move("candle", 1.2f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 4 + 6 * count();
    }

    @Override
    protected String task() {
        return "It is sleepwalking your way: get a bed between you, so it trips!";
    }

    @Override
    protected String voice() {
        return "entity.sniffer.sniffing";
    }

    private void bed(Bone bone) {
        Dream.box(bone, "dark_oak_planks", 0, 0.25f, 0, 2.6f, 0.3f, 1.4f);
        Dream.box(bone, "red_wool", 0.25f, 0.55f, 0, 2.0f, 0.35f, 1.3f);
        Dream.box(bone, "white_wool", -1.0f, 0.62f, 0, 0.55f, 0.35f, 1.1f);
        Dream.box(bone, "dark_oak_planks", -1.38f, 0.75f, 0, 0.18f, 1.5f, 1.45f);
        Dream.box(bone, "dark_oak_planks", 1.38f, 0.45f, 0, 0.18f, 0.9f, 1.45f);
    }

    @Override
    protected void blocks() {
        ripple = wave(40, "light_blue_concrete", "white_wool", 0.34f, 0.3f);
        flames = bones(28);
        for (Bone flame : flames) Dream.flame(flame, 1.2f, "shroomlight", "ochre_froglight");
        for (int i = 0; i < MOST; i++) {
            beds[i] = bone();
            bed(beds[i]);
            broken[i] = bone();
            Dream.box(broken[i], "dark_oak_planks", -0.7f, 0.15f, 0.3f, 1.3f, 0.18f, 0.6f);
            Dream.box(broken[i], "red_wool", 0.5f, 0.1f, -0.2f, 1.2f, 0.14f, 1.0f);
            Dream.box(broken[i], "white_wool", -0.4f, 0.22f, -0.6f, 0.5f, 0.3f, 0.5f);
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "candle" -> beside(4);
            case "snore" -> beside(5.5f);
            default -> beside(4.5f);
        };
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "grope" -> {
                if (during(act, t, 1.2f, 1.4f)) hits.add(wedge(o, act.yaw + 0.6f, 0.75f, 0, 6 * size, 0, 3));
                if (during(act, t, 2.0f, 2.2f)) hits.add(wedge(o, act.yaw - 0.6f, 0.75f, 0, 6 * size, 0, 3));
            }
            case "snore" -> {
                if (u >= 1.2f && u < 2.1f) {
                    hits.add(new Hit.Ring(o.x, o.z, 0.8f + (u - 1.2f) * 8, 0.45f, 0, 0.6f));
                }
                if (u >= 2.3f && u < 3.2f) {
                    hits.add(new Hit.Ring(o.x, o.z, 0.8f + (u - 2.3f) * 8, 0.45f, 1.55f, 2.7f));
                }
            }
            case "topple" -> {
                Vector3f c = ahead(o, act.yaw, 3.5f * size);
                if (during(act, t, 1.4f, 1.6f)) {
                    hits.add(new Hit.Rect(c.x, c.z, 1.9f * size, 3.6f * size, act.yaw, 0, 3));
                }
                if (u >= 1.9f && u < 2.6f) hits.add(new Hit.Ring(c.x, c.z, 3.8f + (u - 1.9f) * 8, 0.45f, 0, 0.6f));
            }
            case "candle" -> {
                if (during(act, t, 1.2f, 1.4f)) hits.add(wedge(o, act.yaw, 2.0f, 2.8f * size, 4.6f * size, 0, 2.5f));
                if (during(act, t, 2.0f, 2.2f)) hits.add(wedge(o, act.yaw, 2.0f, 5.6f * size, 7.6f * size, 0, 2.5f));
            }
            case "job" -> {
                if (walkFrom >= 0 && t >= walkFrom && t < walkTo) {
                    float[] at = walked(t);
                    hits.add(new Hit.Circle(at[0], at[1], 1.5f, 0, 3));
                }
            }
            default -> {
            }
        }
    }

    /** Flames standing along an arc. */
    private void blaze(Frame f, Vector3f o, float yaw, float radius, int from, int count) {
        for (int i = 0; i < count; i++) {
            float a = yaw - 2 + 4 * (i + 0.5f) / count;
            on(f, flames[from + i], o.x + sin(a) * radius, 0.4f + sin(now * 0.8f + i) * 0.1f, o.z + cos(a) * radius);
            if ((now + i) % 6 == 0) f.particle("FLAME", o.x + sin(a) * radius, 1, o.z + cos(a) * radius, 2, 0.2f);
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "grope" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.sniffer.sniffing", o.x, 3, o.z, 3, 0.5f);
                for (float at : new float[]{1.2f, 2.0f}) {
                    if (!moment(act, t, at)) continue;
                    float turn = act.yaw + (at < 1.5f ? 0.6f : -0.6f);
                    f.sound("entity.iron_golem.attack", o.x, 2, o.z, 3, 0.5f);
                    for (float r = 2; r <= 5.5f; r += 1.1f) {
                        f.particle("SWEEP_ATTACK", o.x + sin(turn) * r, 1.4f, o.z + cos(turn) * r, 1, 0);
                    }
                }
            }
            case "snore" -> {
                if (moment(act, t, 0.3f)) f.sound("entity.breeze.inhale", o.x, 3, o.z, 4, 0.4f);
                if (moment(act, t, 1.2f) || moment(act, t, 2.3f)) {
                    f.sound("entity.warden.roar", o.x, 3, o.z, 3, 1.6f);
                    f.particle("CLOUD", o.x, 4, o.z, 30, 0.8f);
                }
                if (u >= 1.2f && u < 2.1f) arc(f, ripple, o.x, o.z, 0.8f + (u - 1.2f) * 8, 0, TAU, 0.15f);
                if (u >= 2.3f && u < 3.2f) arc(f, ripple, o.x, o.z, 0.8f + (u - 2.3f) * 8, 0, TAU, 1.9f);
            }
            case "topple" -> {
                Vector3f c = ahead(o, act.yaw, 3.5f * size);
                if (moment(act, t, 0.5f)) f.sound("entity.sniffer.sniffing", o.x, 3, o.z, 4, 0.4f);
                if (moment(act, t, 1.4f)) {
                    f.sound("item.mace.smash_ground_heavy", c.x, 0, c.z, 4, 0.5f);
                    f.particle("EXPLOSION", c.x, 0.4f, c.z, 8, 1.8f);
                    f.particle("LARGE_SMOKE", c.x, 0.3f, c.z, 40, 2);
                }
                if (u >= 1.9f && u < 2.6f) arc(f, ripple, c.x, c.z, 3.8f + (u - 1.9f) * 8, 0, TAU, 0.15f);
            }
            case "candle" -> {
                if (moment(act, t, 0.4f)) f.sound("item.flintandsteel.use", o.x, 3, o.z, 4, 0.5f);
                if (moment(act, t, 1.2f) || moment(act, t, 2.0f)) f.sound("entity.blaze.shoot", o.x, 2, o.z, 4, 0.7f);
                if (u >= 1.2f && u < 1.65f) blaze(f, o, act.yaw, 3.7f * size, 0, 11);
                if (u >= 2.0f && u < 2.45f) blaze(f, o, act.yaw, 6.6f * size, 11, 17);
            }
            default -> {
            }
        }
    }

    // ---- the walk ----

    /** Where its straight line has taken it by a tick. */
    private float[] walked(int t) {
        float far = PACE * speed * Math.max(0, Math.min(t, walkTo) - walkFrom);
        return new float[]{fromX + sin(course) * far, fromZ + cos(course) * far};
    }

    @Override
    protected void begin(Act act, Frame f) {
        trips = 0;
        tripAt = -1000;
        walkFrom = walkTo = -1000;
        float turn = roll(0, TAU);
        // No bed starts out under anyone's feet
        for (int i = 0; i < 12; i++) {
            float a = turn + TAU * i / 36;
            boolean clear = true;
            for (int k = 0; k < count(); k++) {
                float[] at = polar(a + TAU * k / count(), 5);
                clear &= stage.target.distanceXZ(at[0], at[1]) > 2.2f;
            }
            if (clear) {
                turn = a;
                break;
            }
        }
        for (int i = 0; i < count(); i++) {
            places[i] = polar(turn + TAU * i / count(), 5);
            used[i] = false;
            f.particle("POOF", places[i][0], 0.6f, places[i][1], 30, 1.2f);
        }
        f.sound("block.wool.place", pos.x, 3, pos.z, 4, 0.5f);
    }

    @Override
    protected void jobFacing(Act act) {}

    @Override
    protected void jobPose(Act act, int t) {
        if (t < tripAt + ticks(30)) play("stumble", tripAt);
        else if (walkFrom >= 0 && t >= walkFrom && t < walkTo) play("walk", walkFrom);
        else if (!playing("idle")) play("idle", t);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        for (int i = 0; i < count(); i++) {
            on(f, used[i] ? broken[i] : beds[i], places[i][0], 0, places[i][1])
                    .rotY(Math.atan2(places[i][0], places[i][1]));
        }
        // It stops where it is when the time is up
        if (jobTick(act, t) < 0 || t < tripAt + ticks(30) || t >= failAt(act) - secs(1.1f)) return;
        if (walkFrom >= 0 && t <= walkTo) {
            float[] at = walked(t);
            pos.set(at[0], 0, at[1]);
            yaw = course;
            if (t % 8 == 0) f.sound("entity.iron_golem.step", pos.x, 0, pos.z, 3, 0.5f);
            for (int i = 0; i < count(); i++) {
                if (used[i] || Math.hypot(places[i][0] - pos.x, places[i][1] - pos.z) > 1.7f) continue;
                trip(i, t, f);
                break;
            }
            return;
        }
        // Stopped: it casts about, then sets off again in a straight line for where you are
        int resting = t - Math.max(walkTo, Math.max(tripAt + ticks(30), act.go + stage.warn()));
        face(stage.target.pos, 14);
        if (resting < ticks(12)) return;
        course = yaw = heading(pos, stage.target.pos);
        fromX = pos.x;
        fromZ = pos.z;
        walkFrom = t;
        // No further than the wall
        float along = fromX * sin(course) + fromZ * cos(course);
        float reach = -along + (float) Math.sqrt(Math.max(0, along * along - fromX * fromX - fromZ * fromZ
                + (YARD - 1.5f) * (YARD - 1.5f)));
        walkTo = t + Math.min(ticks(30), Math.max(1, (int) (reach / (PACE * speed))));
        replan();
        f.sound("entity.sniffer.sniffing", pos.x, 3, pos.z, 3, 0.6f);
    }

    private void trip(int bed, int t, Frame f) {
        used[bed] = true;
        trips++;
        tripAt = t;
        walkTo = t;
        replan();
        f.sound("block.wood.break", pos.x, 1, pos.z, 4, 0.5f);
        f.sound("item.mace.smash_ground", pos.x, 0, pos.z, 3, 0.6f);
        f.particle("POOF", places[bed][0], 0.6f, places[bed][1], 40, 1.4f);
        f.notice(trips < count() ? "Down it goes!" : "That woke it!", 0x80C0FF);
    }

    @Override
    protected boolean done() {
        return trips >= count();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int best = -1;
        for (int i = 0; i < count(); i++) {
            if (used[i]) continue;
            if (best < 0 || me.distanceXZ(places[i][0], places[i][1]) < me.distanceXZ(places[best][0], places[best][1])) {
                best = i;
            }
        }
        if (best < 0) return Coach.NONE;
        // While it walks, stay put unless in its way
        float dx = places[best][0] - pos.x, dz = places[best][1] - pos.z;
        float d = (float) Math.hypot(dx, dz);
        float[] spot = within(places[best][0] + dx / d * 3, places[best][1] + dz / d * 3, YARD - 0.8f);
        return Coach.run(spot[0], spot[1], "Get the bed between you!");
    }
}
