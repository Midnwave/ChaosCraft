package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The one who collects teeth. Its pliers snip crossways, its sack swings at your head, it drags floss
 * along the floor and sends teeth chattering after you. It drops its collection in the middle of it
 * all: gather every tooth first and it has nothing left. Times match the cc_dd_tooth_collector model.
 */
final class ToothCollector extends NightBoss {
    private static final int HOPS = 6;
    private static final float FLOSS_HALF = 5;

    private final Bone[] teeth = new Bone[6], hoppers = new Bone[HOPS];
    private final float[][] hops = new float[HOPS][2];
    private Bone floss, jawA, jawB;

    private Tasks.Pickups dropped;
    private int gathered;
    private final float[] snip = new float[3];
    private int snipAt = -1000;

    private int count() {
        return Math.round(stage.option("teeth"));
    }

    @Override
    public String model() {
        return "cc_dd_tooth_collector";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("snip", 1.2f, 2.8f), new Move("sack", 1.3f, 3.0f),
                new Move("floss", 1.2f, 3.0f), new Move("chatter", 1.2f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 4 + 2.2f * count();
    }

    @Override
    protected String task() {
        return "It dropped its teeth: gather all " + count() + " before it does!";
    }

    @Override
    protected String voice() {
        return "entity.piglin.angry";
    }

    private void tooth(Bone bone) {
        Dream.box(bone, "smooth_quartz", 0, 0.62f, 0, 0.62f, 0.45f, 0.5f);
        Dream.box(bone, "bone_block", -0.18f, 0.24f, 0, 0.2f, 0.42f, 0.24f);
        Dream.box(bone, "bone_block", 0.18f, 0.24f, 0, 0.2f, 0.42f, 0.24f);
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < teeth.length; i++) {
            teeth[i] = bone();
            tooth(teeth[i]);
            Dream.ring(teeth[i], "gold_block", 0.8f, 12, 0.1f, 0.04f, 0.04f);
        }
        for (int i = 0; i < HOPS; i++) {
            hoppers[i] = bone();
            tooth(hoppers[i]);
            Dream.box(hoppers[i], "red_concrete", 0, 0.45f, 0, 0.7f, 0.12f, 0.56f);
        }
        floss = bar("white_concrete", 0.12f, 0.12f);
        jawA = bone();
        jawB = bone();
        for (Bone jaw : new Bone[]{jawA, jawB}) {
            Dream.box(jaw, "iron_block", 0, 0, 0, 0.3f, 0.3f, 7);
            for (int i = -3; i <= 3; i++) Dream.box(jaw, "smooth_quartz", 0, 0.26f, i, 0.18f, 0.22f, 0.3f);
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "sack" -> beside(3.5f);
            case "chatter" -> beside(7);
            default -> beside(5);
        };
    }

    @Override
    protected void aim(Act act) {
        if (!act.kind.equals("chatter")) return;
        for (int i = 0; i < HOPS; i++) {
            Vector3f at = ahead(act.origin, act.yaw, 1.8f + 1.8f * i);
            hops[i] = within(at.x, at.z, YARD - 0.6f);
        }
    }

    /** One of the two crossing cuts, through the spot it aimed at. */
    private Hit.Lane cut(Act act, float turn) {
        float a = act.yaw + turn;
        return strip(act.aim, a, -8, 8, 1.3f * size, 0, 3);
    }

    /** How far out the floss has been dragged. */
    private float drag(float u) {
        return 1.5f + (u - 1.2f) * 7;
    }

    private Hit.Lane wire(Act act, float distance) {
        Vector3f middle = ahead(act.origin, act.yaw, distance);
        Vector3f a = ahead(middle, act.yaw + PI / 2, FLOSS_HALF), b = ahead(middle, act.yaw - PI / 2, FLOSS_HALF);
        return new Hit.Lane(a.x, a.z, b.x, b.z, 0.4f, 0, 0.55f);
    }

    /** Where the sack is on its way round: it starts out behind its left shoulder, as the model holds it. */
    private float swung(Act act, float u) {
        return act.yaw + 2.45f + TAU * clamp01(u - 1.3f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "snip" -> {
                if (during(act, t, 1.2f, 1.4f)) hits.add(cut(act, 0.78f));
                if (during(act, t, 1.9f, 2.1f)) hits.add(cut(act, -0.78f));
            }
            case "sack" -> {
                if (u >= 1.3f && u < 2.3f) {
                    float now = swung(act, u), before = swung(act, Math.max(1.3f, u - speed / 20));
                    hits.add(new Hit.Sector(o.x, o.z, 0.5f, 6.5f * size, before - 0.12f, now + 0.12f, 1.55f, 2.7f));
                }
            }
            case "floss" -> {
                if (u >= 1.2f && u < 2.4f) hits.add(wire(act, drag(u)));
            }
            case "chatter" -> {
                for (int i = 0; i < HOPS; i++) {
                    if (during(act, t, 1.2f + 0.22f * i, 1.34f + 0.22f * i)) {
                        hits.add(new Hit.Circle(hops[i][0], hops[i][1], 1.4f * size, 0, 2.5f));
                    }
                }
            }
            case "job" -> {
                if (t >= snipAt && t < snipAt + 3) {
                    Vector3f at = new Vector3f(snip[0], 0, snip[1]);
                    hits.add(strip(at, snip[2], -7, 7, 1.4f, 0, 3));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "snip" -> {
                if (moment(act, t, 0.3f)) f.sound("block.tripwire.click_on", o.x, 3, o.z, 3, 0.6f);
                for (int cut = 0; cut < 2; cut++) {
                    float at = 1.2f + 0.7f * cut;
                    if (!moment(act, t, at)) continue;
                    float a = act.yaw + (cut == 0 ? 0.78f : -0.78f);
                    f.sound("block.anvil.land", act.aim.x, 1, act.aim.z, 2, 1.6f);
                    f.sound("entity.player.attack.sweep", act.aim.x, 1, act.aim.z, 3, 0.6f);
                    for (int i = -7; i <= 7; i += 2) {
                        Vector3f p = ahead(act.aim, a, i);
                        f.particle("CRIT", p.x, 0.6f, p.z, 6, 0.3f);
                    }
                }
            }
            case "sack" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.skeleton.step", o.x, 2, o.z, 4, 0.5f);
                if (moment(act, t, 1.3f)) f.sound("entity.player.attack.sweep", o.x, 2, o.z, 4, 0.5f);
                if (u >= 1.3f && u < 2.3f) {
                    float a = swung(act, u);
                    span(f, floss, o.x, o.z, o.x + sin(a) * 6.5f * size, o.z + cos(a) * 6.5f * size, 2.1f).visible = true;
                    f.particle("SWEEP_ATTACK", o.x + sin(a) * 5, 2.1f, o.z + cos(a) * 5, 1, 0);
                    f.particle("WHITE_ASH", o.x + sin(a) * 4, 2, o.z + cos(a) * 4, 6, 0.4f);
                }
            }
            case "floss" -> {
                if (moment(act, t, 0.6f)) f.sound("block.tripwire.click_on", o.x, 1, o.z, 3, 1.4f);
                if (moment(act, t, 1.2f)) f.sound("block.chain.break", o.x, 1, o.z, 3, 1.6f);
                if (u >= 0.8f && u < 2.4f) {
                    Hit.Lane wire = wire(act, drag(Math.max(1.2f, u)));
                    span(f, floss, wire.x1(), wire.z1(), wire.x2(), wire.z2(), 0.35f).visible = true;
                }
            }
            case "chatter" -> {
                for (int i = 0; i < HOPS; i++) {
                    float land = 1.2f + 0.22f * i;
                    Vector3f from = i == 0 ? o : new Vector3f(hops[i - 1][0], 0, hops[i - 1][1]);
                    float start = i == 0 ? 0.8f : land - 0.22f;
                    if (u >= start && u < land + 0.18f) {
                        float k = clamp01((u - start) / (land - start));
                        on(f, hoppers[i], lerp(from.x, hops[i][0], k), sin(k * PI) * 2.2f,
                                lerp(from.z, hops[i][1], k)).rotY(u * 8);
                    }
                    if (moment(act, t, land)) {
                        f.sound("block.bone_block.break", hops[i][0], 0, hops[i][1], 2, 1.3f);
                        f.particle("POOF", hops[i][0], 0.3f, hops[i][1], 10, 0.6f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the teeth ----

    @Override
    protected void begin(Act act, Frame f) {
        dropped = new Tasks.Pickups();
        gathered = 0;
        snipAt = -1000;
        float turn = roll(0, TAU);
        int count = count();
        for (int i = 0; i < count; i++) {
            float a = turn + TAU * i / count + roll(-0.25f, 0.25f);
            float r = i % 2 == 0 ? roll(7, 8.5f) : roll(4, 5.5f);
            float x = sin(a) * r, z = cos(a) * r;
            if (stage.target.distanceXZ(x, z) < 2.5f) {
                x = sin(a + 0.6f) * r;
                z = cos(a + 0.6f) * r;
            }
            dropped.add(x, z);
            f.particle("WHITE_ASH", x, 1, z, 20, 0.5f);
        }
        f.sound("block.bone_block.break", pos.x, 3, pos.z, 4, 0.6f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int taken = dropped.take(stage.actors);
        if (taken >= 0) {
            gathered++;
            f.sound("block.note_block.chime", dropped.x(taken), 1, dropped.z(taken), 3, 0.6f + 0.2f * gathered);
            f.particle("END_ROD", dropped.x(taken), 1, dropped.z(taken), 16, 0.5f);
        }
        for (int i = 0; i < dropped.size(); i++) {
            if (dropped.taken(i)) continue;
            on(f, teeth[i], dropped.x(i), sin(t * 0.2f + i) * 0.1f, dropped.z(i)).rotY(t * 0.07f);
        }
        if (jobTick(act, t) < 0) return;
        int p = jobTick(act, t) % ticks(46);
        if (p == 0) {
            // The pliers come for wherever you are
            snip[0] = stage.target.pos.x;
            snip[1] = stage.target.pos.z;
            snip[2] = roll(0, PI);
            snipAt = t + ticks(32);
            replan();
            f.sound("block.tripwire.click_on", snip[0], 1, snip[1], 3, 0.6f);
        }
        if (t < snipAt + 4) {
            float open = 2.4f * clamp01((snipAt - t) / (float) ticks(10));
            Vector3f at = new Vector3f(snip[0], 0, snip[1]);
            Vector3f a = ahead(at, snip[2] + PI / 2, 0.4f + open), b = ahead(at, snip[2] - PI / 2, 0.4f + open);
            on(f, jawA, a.x, 0.3f, a.z).rotY(snip[2]);
            on(f, jawB, b.x, 0.3f, b.z).rotY(snip[2]);
        }
        if (t == snipAt) {
            f.sound("block.anvil.land", snip[0], 1, snip[1], 2, 1.6f);
            f.particle("CRIT", snip[0], 0.6f, snip[1], 24, 0.8f);
        }
    }

    @Override
    protected boolean done() {
        return dropped != null && gathered >= dropped.size();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return dropped.coach(me, "Gather the teeth!");
    }
}
