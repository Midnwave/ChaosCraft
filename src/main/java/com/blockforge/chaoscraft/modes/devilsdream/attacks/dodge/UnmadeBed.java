package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A bed nobody has made in a very long time. It pitches forward on you, sends its springs up in rings,
 * whips its blanket across the yard at head height and hurls its pillows. It throws its springs out
 * around the yard: punch every one in and it falls apart. Times match the cc_dd_unmade_bed model.
 */
final class UnmadeBed extends NightBoss {
    private static final int MOST = 6, PILLOWS = 5;
    private static final float[] RINGS = {2.6f, 5.6f, 8.6f};

    private Bone[] ripple, coil;
    private final Bone[] springs = new Bone[MOST], stubs = new Bone[MOST], pillows = new Bone[PILLOWS];
    private Bone blanket, lump;
    private final float[][] places = new float[MOST][2], spots = new float[PILLOWS][2];

    private Tasks.WeakPoints sprung;
    private int broke, heard;
    private final float[] drop = new float[2];
    private int dropAt = -1000;

    private int count() {
        return Math.round(stage.option("springs"));
    }

    @Override
    public String model() {
        return "cc_dd_unmade_bed";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("flop", 1.2f, 3.0f), new Move("springs", 1.2f, 3.0f),
                new Move("blanket", 1.2f, 3.0f), new Move("pillows", 1.2f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 4 + 2.5f * count();
    }

    @Override
    protected String task() {
        return "Its springs have burst out: punch every one of them in!";
    }

    @Override
    protected String voice() {
        return "entity.iron_golem.step";
    }

    private void cushion(Bone bone) {
        Dream.box(bone, "white_wool", 0, 0, 0, 1.3f, 0.45f, 0.9f);
        Dream.box(bone, "light_gray_wool", 0, 0, 0, 1.0f, 0.55f, 0.65f);
        Dream.box(bone, "red_wool", 0.2f, 0.29f, 0, 0.3f, 0.05f, 0.25f);
    }

    @Override
    protected void blocks() {
        ripple = wave(40, "light_gray_concrete", "white_wool", 0.34f, 0.3f);
        coil = wave(36, "iron_block", "waxed_copper_block", 0.3f, 1.1f);
        for (int i = 0; i < MOST; i++) {
            springs[i] = bone();
            for (int k = 0; k < 5; k++) {
                Dream.ring(springs[i], k % 2 == 0 ? "iron_block" : "waxed_copper_block", 0.45f, 8, 0.12f, 0.12f,
                        0.3f + 0.34f * k);
            }
            Dream.box(springs[i], "redstone_block", 0, 2.05f, 0, 0.45f, 0.2f, 0.45f);
            stubs[i] = bone();
            Dream.ring(stubs[i], "iron_block", 0.45f, 8, 0.12f, 0.12f, 0.1f);
        }
        for (int i = 0; i < PILLOWS; i++) {
            pillows[i] = bone();
            cushion(pillows[i]);
        }
        lump = bone();
        cushion(lump);
        blanket = bone();
        Dream.box(blanket, "red_wool", 0, 0, 0, 12, 0.12f, 0.8f);
        for (int i = -5; i <= 5; i += 2) Dream.box(blanket, "white_wool", i, 0, 0, 0.8f, 0.14f, 0.82f);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "flop" -> beside(4);
            case "springs" -> beside(4);
            case "blanket" -> beside(5.5f);
            default -> beside(7);
        };
    }

    @Override
    protected void aim(Act act) {
        if (!act.kind.equals("pillows")) return;
        spots[0] = new float[]{act.aim.x, act.aim.z};
        float turn = roll(0, TAU);
        for (int i = 1; i < PILLOWS; i++) {
            float a = turn + TAU * i / (PILLOWS - 1);
            float r = roll(2.6f, 4.2f);
            spots[i] = within(act.aim.x + sin(a) * r, act.aim.z + cos(a) * r, YARD - 1);
        }
    }

    /** How far out the blanket has been whipped. */
    private float whip(float u) {
        return -1 + (u - 1.2f) * 8;
    }

    private Hit.Lane sheet(Act act, float distance) {
        Vector3f middle = ahead(act.origin, act.yaw, distance);
        Vector3f a = ahead(middle, act.yaw + PI / 2, 6), b = ahead(middle, act.yaw - PI / 2, 6);
        return new Hit.Lane(a.x, a.z, b.x, b.z, 0.9f, 1.55f, 2.7f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "flop" -> {
                Vector3f c = ahead(o, act.yaw, 3.3f * size);
                if (during(act, t, 1.2f, 1.4f)) {
                    hits.add(new Hit.Rect(c.x, c.z, 2.3f * size, 3.2f * size, act.yaw, 0, 3));
                }
                if (u >= 1.6f && u < 2.3f) hits.add(new Hit.Ring(c.x, c.z, 3.6f + (u - 1.6f) * 8, 0.45f, 0, 0.6f));
            }
            case "springs" -> {
                for (int i = 0; i < RINGS.length; i++) {
                    if (during(act, t, 1.2f + 0.5f * i, 1.4f + 0.5f * i)) {
                        hits.add(new Hit.Ring(o.x, o.z, RINGS[i] * size, 0.7f, 0, 3));
                    }
                }
            }
            case "blanket" -> {
                if (u >= 1.2f && u < 2.5f) hits.add(sheet(act, whip(u)));
            }
            case "pillows" -> {
                for (int i = 0; i < PILLOWS; i++) {
                    if (during(act, t, 1.2f + 0.22f * i, 1.34f + 0.22f * i)) {
                        hits.add(new Hit.Circle(spots[i][0], spots[i][1], 1.7f * size, 0, 2.5f));
                    }
                }
            }
            case "job" -> {
                int p = jobTick(act, t) % ticks(56);
                if (p < ticks(30)) hits.add(new Hit.Ring(0, 0, 1.5f + p * 0.38f * speed, 0.45f, 0, 0.6f));
                if (t >= dropAt && t < dropAt + 3) hits.add(new Hit.Circle(drop[0], drop[1], 1.6f, 0, 2.5f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "flop" -> {
                Vector3f c = ahead(o, act.yaw, 3.3f * size);
                if (moment(act, t, 0.4f)) f.sound("block.wood.break", o.x, 2, o.z, 3, 0.5f);
                if (moment(act, t, 1.2f)) {
                    f.sound("item.mace.smash_ground_heavy", c.x, 0, c.z, 3, 0.6f);
                    f.sound("block.wool.break", c.x, 0, c.z, 4, 0.5f);
                    f.particle("POOF", c.x, 0.4f, c.z, 60, 2.2f);
                    f.particle("EXPLOSION", c.x, 0.4f, c.z, 4, 1.6f);
                }
                if (u >= 1.6f && u < 2.3f) arc(f, ripple, c.x, c.z, 3.6f + (u - 1.6f) * 8, 0, TAU, 0.15f);
            }
            case "springs" -> {
                if (moment(act, t, 0.4f)) f.sound("block.chain.hit", o.x, 1, o.z, 4, 0.5f);
                for (int i = 0; i < RINGS.length; i++) {
                    float at = 1.2f + 0.5f * i;
                    if (moment(act, t, at)) {
                        f.sound("block.anvil.land", o.x, 1, o.z, 2, 1.4f + 0.2f * i);
                        burst(f, "CRIT", o.x, o.z, RINGS[i] * size, 30);
                    }
                    if (u >= at && u < at + 0.4f) arc(f, coil, o.x, o.z, RINGS[i] * size, 0, TAU, 0.6f);
                }
            }
            case "blanket" -> {
                if (moment(act, t, 0.5f)) f.sound("block.wool.place", o.x, 2, o.z, 4, 0.5f);
                if (moment(act, t, 1.2f)) f.sound("entity.player.attack.sweep", o.x, 2, o.z, 4, 0.6f);
                if (u >= 0.9f && u < 2.5f) {
                    Vector3f middle = ahead(o, act.yaw, whip(Math.max(1.2f, u)));
                    on(f, blanket, middle.x, 2.1f + sin(u * 20) * 0.08f, middle.z).rotY(act.yaw);
                }
            }
            case "pillows" -> {
                for (int i = 0; i < PILLOWS; i++) {
                    float land = 1.2f + 0.22f * i;
                    if (moment(act, t, land - 0.6f)) f.sound("block.wool.place", o.x, 2, o.z, 3, 1.4f);
                    if (u >= land - 0.6f && u < land + 0.25f) {
                        float k = clamp01((u - land + 0.6f) / 0.6f);
                        on(f, pillows[i], lerp(o.x, spots[i][0], k), 0.3f + (1 - k) * 2 + sin(k * PI) * 3,
                                lerp(o.z, spots[i][1], k)).rotY(u * 6).rotX(k * TAU);
                    }
                    if (moment(act, t, land)) {
                        f.sound("block.wool.break", spots[i][0], 0, spots[i][1], 3, 0.7f);
                        f.particle("POOF", spots[i][0], 0.5f, spots[i][1], 30, 1.2f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the springs ----

    @Override
    protected void begin(Act act, Frame f) {
        sprung = new Tasks.WeakPoints();
        broke = 0;
        heard = 0;
        dropAt = -1000;
        float turn = roll(0, TAU);
        int count = count();
        for (int i = 0; i < count; i++) {
            float a = turn + TAU * i / count;
            places[i] = polar(a, i % 2 == 0 ? 7 : 5);
            sprung.add("spring" + i, places[i][0], 1.3f, places[i][1], 0.8f, 2);
            f.particle("CRIT", places[i][0], 1, places[i][1], 20, 0.6f);
        }
        f.sound("block.chain.break", pos.x, 2, pos.z, 4, 0.5f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        sprung.declare(f);
        for (int i = 0; i < count(); i++) {
            String id = "spring" + i;
            if (sprung.broken(id)) {
                on(f, stubs[i], places[i][0], 0, places[i][1]);
                continue;
            }
            // Half beaten in, it sits half as tall
            float tall = sprung.health(id) == 2 ? 1 : 0.62f;
            on(f, springs[i], places[i][0], 0, places[i][1]).scale(1, tall + sin(t * 0.3f + i) * 0.05f, 1);
        }
        if (broke > heard) {
            heard = broke;
            f.sound("block.anvil.land", pos.x, 2, pos.z, 3, 1.2f + 0.1f * broke);
        }
        if (jobTick(act, t) < 0) return;
        int p = jobTick(act, t) % ticks(56);
        if (p < ticks(30)) arc(f, ripple, 0, 0, 1.5f + p * 0.38f * speed, 0, TAU, 0.15f);
        if (p == 0) f.sound("block.wool.break", 0, 1, 0, 3, 0.5f);
        if (p == ticks(8)) {
            drop[0] = stage.target.pos.x;
            drop[1] = stage.target.pos.z;
            dropAt = t + ticks(32);
            replan();
        }
        if (t < dropAt + 6) {
            float k = clamp01((dropAt - t) / (float) Math.max(1, ticks(32)));
            on(f, lump, drop[0], 0.3f + k * 7, drop[1]).rotY(k * 5);
        }
        if (t == dropAt) {
            f.sound("block.wool.break", drop[0], 0, drop[1], 3, 0.7f);
            f.particle("POOF", drop[0], 0.5f, drop[1], 30, 1.2f);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (sprung.strike(id, now) && sprung.broken(id)) broke++;
    }

    @Override
    protected boolean done() {
        return sprung != null && sprung.allBroken();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return sprung.coach(me, "Punch the spring in!");
    }
}
