package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * What lives in the wardrobe. Its hanger arms sweep high then low, it throws itself down on its doors,
 * sucks you toward its open doors before slamming them, and spits mothballs. It cannot stand moonlight:
 * hold the moonbeam until it burns, twice. Times match the cc_dd_wardrobe model's animations.
 */
final class Wardrobe extends NightBoss {
    private static final int BALLS = 6;

    private Bone[] ripple, fill;
    private final Bone[] balls = new Bone[BALLS];
    private Bone beam, pool, moon;
    private final float[][] spots = new float[BALLS][2];

    private Tasks.Charge[] light;
    private int lit;

    private int beams() {
        return Math.round(stage.option("moonbeams"));
    }

    @Override
    public String model() {
        return "cc_dd_wardrobe";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("hangers", 1.2f, 2.4f), new Move("slam", 1.2f, 2.6f),
                new Move("gulp", 2.2f, 3.2f), new Move("mothballs", 1.2f, 2.8f));
    }

    @Override
    protected float jobSeconds() {
        return 7 + 4.5f * beams();
    }

    @Override
    protected String task() {
        return beams() == 1 ? "It hates the moonlight: stand in the beam until it burns!"
                : "It hates the moonlight: stand in the beam until it burns, " + beams() + " times!";
    }

    @Override
    protected String voice() {
        return "block.wooden_door.open";
    }

    @Override
    protected void blocks() {
        ripple = wave(40, "purpur_block", "white_wool", 0.34f, 0.3f);
        fill = wave(24, "sea_lantern", "white_concrete", 0.22f, 0.16f);
        for (int i = 0; i < BALLS; i++) {
            balls[i] = bone();
            Dream.orb(balls[i], "calcite", 0, 0, 0, 0.55f);
            Dream.box(balls[i], "white_wool", 0, 0, 0, 0.5f, 0.5f, 0.5f);
        }
        beam = bone();
        Dream.box(beam, "white_stained_glass", 0, 3.4f, 0, 1.4f, 6.8f, 1.4f);
        Dream.box(beam, "light_blue_stained_glass", 0, 3.4f, 0, 0.6f, 6.8f, 0.6f);
        pool = bone();
        Dream.ring(pool, "quartz_block", 1.6f, 20, 0.2f, 0.08f, 0.06f);
        moon = bone();
        Dream.orb(moon, "sea_lantern", 0, 0, 0, 0.9f);
        Dream.orb(moon, "calcite", 0.35f, 0.3f, -0.35f, 0.4f);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "hangers" -> beside(3.5f);
            case "mothballs" -> beside(7.5f);
            default -> beside(5.2f);
        };
    }

    @Override
    protected void aim(Act act) {
        if (!act.kind.equals("mothballs")) return;
        spots[0] = new float[]{act.aim.x, act.aim.z};
        float turn = roll(0, TAU);
        for (int i = 1; i < BALLS; i++) {
            float a = turn + TAU * i / (BALLS - 1);
            float r = roll(2.4f, 4.4f);
            spots[i] = within(act.aim.x + sin(a) * r, act.aim.z + cos(a) * r, YARD - 1);
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "hangers" -> {
                if (during(act, t, 1.2f, 1.4f)) hits.add(new Hit.Circle(o.x, o.z, 5.6f * size, 1.55f, 2.7f));
                if (during(act, t, 1.85f, 2.0f)) hits.add(new Hit.Circle(o.x, o.z, 5.6f * size, 0, 0.6f));
            }
            case "slam" -> {
                Vector3f c = ahead(o, act.yaw, 3.6f * size);
                if (during(act, t, 1.2f, 1.35f)) {
                    hits.add(new Hit.Rect(c.x, c.z, 1.9f * size, 3.0f * size, act.yaw, 0, 3));
                }
                if (u >= 1.5f && u <= 2.2f) hits.add(new Hit.Ring(c.x, c.z, 3.2f + (u - 1.5f) * 9, 0.45f, 0, 0.6f));
            }
            case "gulp" -> {
                if (during(act, t, 2.2f, 2.35f)) {
                    hits.add(wedge(o, act.yaw, 0.95f, 0, 6.5f * size, 0, 3));
                    hits.add(new Hit.Circle(o.x, o.z, 2.3f * size, 0, 3));
                }
            }
            case "mothballs" -> {
                for (int i = 0; i < BALLS; i++) {
                    if (during(act, t, 1.2f + 0.2f * i, 1.32f + 0.2f * i)) {
                        hits.add(new Hit.Circle(spots[i][0], spots[i][1], 1.5f * size, 0, 2.5f));
                    }
                }
            }
            case "job" -> {
                // Its doors slam a ripple to jump, then its arms fling one to duck
                int p = jobTick(act, t) % ticks(72);
                if (p < ticks(30)) hits.add(new Hit.Ring(0, 0, 1.5f + p * 0.38f * speed, 0.45f, 0, 0.6f));
                int q = p - ticks(36);
                if (q >= 0 && q < ticks(30)) {
                    hits.add(new Hit.Ring(0, 0, 1.5f + q * 0.38f * speed, 0.45f, 1.55f, 2.7f));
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
            case "hangers" -> {
                if (moment(act, t, 0.3f)) f.sound("block.wooden_door.open", o.x, 3, o.z, 3, 0.5f);
                if (moment(act, t, 1.2f)) {
                    f.sound("entity.player.attack.sweep", o.x, 2, o.z, 3, 0.5f);
                    for (int i = 0; i < 16; i++) {
                        float a = TAU * i / 16;
                        f.particle("SWEEP_ATTACK", o.x + sin(a) * 4.5f, 2.1f, o.z + cos(a) * 4.5f, 1, 0);
                    }
                }
                if (moment(act, t, 1.85f)) {
                    f.sound("entity.player.attack.sweep", o.x, 0.5f, o.z, 3, 0.8f);
                    burst(f, "CRIT", o.x, o.z, 4.5f, 24);
                }
            }
            case "slam" -> {
                Vector3f c = ahead(o, act.yaw, 3.6f * size);
                if (moment(act, t, 0.4f)) f.sound("block.wooden_door.open", o.x, 3, o.z, 3, 0.6f);
                if (moment(act, t, 1.2f)) {
                    f.sound("item.mace.smash_ground_heavy", c.x, 0, c.z, 3, 0.7f);
                    f.sound("block.wood.break", c.x, 0, c.z, 3, 0.5f);
                    f.particle("EXPLOSION", c.x, 0.4f, c.z, 6, 1.6f);
                    f.particle("LARGE_SMOKE", c.x, 0.3f, c.z, 30, 1.8f);
                }
                if (u >= 1.5f && u <= 2.2f) arc(f, ripple, c.x, c.z, 3.2f + (u - 1.5f) * 9, 0, TAU, 0.15f);
            }
            case "gulp" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.breeze.inhale", o.x, 2, o.z, 4, 0.4f);
                if (moment(act, t, 1.3f)) f.sound("entity.breeze.inhale", o.x, 2, o.z, 4, 0.7f);
                if (u >= 0.5f && u < 2.1f) {
                    for (Actor actor : stage.actors) {
                        float dx = o.x - actor.pos.x, dz = o.z - actor.pos.z;
                        float d = (float) Math.hypot(dx, dz);
                        if (d > 1.5f && d < 10) {
                            f.push(actor.pos.x, actor.pos.z, 0.3f, dx / d * 0.06f, 0, dz / d * 0.06f);
                        }
                    }
                    if (t % 3 == 0) {
                        Vector3f mouth = ahead(o, act.yaw, 3);
                        f.particle("REVERSE_PORTAL", mouth.x, 2, mouth.z, 40, 2.2f);
                    }
                }
                if (moment(act, t, 2.2f)) {
                    f.sound("block.iron_door.close", o.x, 2, o.z, 4, 0.5f);
                    f.sound("block.chest.close", o.x, 2, o.z, 4, 0.5f);
                    Vector3f mouth = ahead(o, act.yaw, 3);
                    f.particle("EXPLOSION", mouth.x, 1.5f, mouth.z, 5, 1.5f);
                }
            }
            case "mothballs" -> {
                for (int i = 0; i < BALLS; i++) {
                    float land = 1.2f + 0.2f * i;
                    if (moment(act, t, land - 0.6f)) f.sound("block.barrel.open", o.x, 1, o.z, 2, 1.4f);
                    if (u >= land - 0.6f && u < land + 0.25f) {
                        float k = clamp01((u - land + 0.6f) / 0.6f);
                        float x = lerp(o.x, spots[i][0], k), z = lerp(o.z, spots[i][1], k);
                        on(f, balls[i], x, 0.5f + (1 - k) * 0.8f + sin(k * PI) * 3.5f, z).rotY(u * 6).rotX(u * 4);
                    }
                    if (moment(act, t, land)) {
                        f.sound("block.wool.break", spots[i][0], 0, spots[i][1], 2, 0.6f);
                        f.particle("WHITE_ASH", spots[i][0], 0.6f, spots[i][1], 30, 1);
                        f.particle("POOF", spots[i][0], 0.3f, spots[i][1], 8, 0.6f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the moonbeam ----

    @Override
    protected void begin(Act act, Frame f) {
        light = new Tasks.Charge[beams()];
        lit = 0;
        float turn = roll(0, TAU);
        // The first beam never falls where you already stand
        for (int i = 0; i < 16; i++) {
            float a = turn + TAU * i / 16;
            if (stage.target.distanceXZ(sin(a) * 6.5f, cos(a) * 6.5f) >= 4.5f) {
                turn = a;
                break;
            }
        }
        for (int i = 0; i < light.length; i++) {
            light[i] = new Tasks.Charge(sin(turn) * 6.5f, cos(turn) * 6.5f, 1.6f, secs(2.2f));
            turn += PI + roll(-0.7f, 0.7f);
        }
        f.sound("block.note_block.chime", light[0].x, 2, light[0].z, 3, 0.8f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Tasks.Charge c = light[Math.min(lit, light.length - 1)];
        boolean inside = c.update(stage.actors);
        on(f, beam, c.x, 0, c.z).rotY(t * 0.04f);
        on(f, pool, c.x, 0, c.z);
        on(f, moon, c.x, 8, c.z).rotY(t * 0.02f);
        if (t % 3 == 0) f.particle("END_ROD", c.x, 3, c.z, inside ? 12 : 3, 1.2f);
        int shown = Math.round(c.fraction() * fill.length);
        for (int i = 0; i < shown; i++) {
            float a = TAU * (i + 0.5f) / fill.length;
            on(f, fill[i], c.x + sin(a) * 2f, 0.15f, c.z + cos(a) * 2f).rotY(a + PI / 2).scale(1, 1, 0.54f);
        }
        if (inside && t % 8 == 0) f.sound("block.note_block.chime", c.x, 2, c.z, 2, 0.6f + c.fraction());
        if (jobTick(act, t) >= 0) {
            int p = jobTick(act, t) % ticks(72);
            int q = p - ticks(36);
            if (p < ticks(30)) arc(f, ripple, 0, 0, 1.5f + p * 0.38f * speed, 0, TAU, 0.15f);
            if (q >= 0 && q < ticks(30)) arc(f, ripple, 0, 0, 1.5f + q * 0.38f * speed, 0, TAU, 1.9f);
            if (p == 0) f.sound("block.wooden_door.close", 0, 1, 0, 3, 0.5f);
            if (q == 0) f.sound("entity.player.attack.sweep", 0, 2, 0, 3, 0.5f);
        }
        if (c.full() && lit < light.length) {
            lit++;
            replan();
            f.sound("entity.blaze.shoot", pos.x, 3, pos.z, 3, 0.5f);
            f.particle("END_ROD", pos.x, 3, pos.z, 60, 1.6f);
            f.notice(lit < light.length ? "It screams! The moon has moved." : "Burnt!", 0xC0E0FF);
        }
    }

    @Override
    protected boolean done() {
        return light != null && lit >= light.length;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return lit >= light.length ? Coach.NONE : light[lit].coach("Stand in the moonlight!");
    }

    @Override
    protected Coach moveCoach(Act act, int t, Actor me, Coach usual) {
        if (!act.kind.equals("gulp") || seconds(act, t) >= 2.4f) return usual;
        // Sideways out of its mouth, and keep running: it is pulling
        Vector3f o = act.origin;
        float mine = (float) Math.atan2(me.pos.x - o.x, me.pos.z - o.z);
        float a = act.yaw + (wrap(mine - act.yaw) >= 0 ? 2.0f : -2.0f);
        float[] spot = within(o.x + sin(a) * 5.4f, o.z + cos(a) * 5.4f, YARD - 0.7f);
        return Coach.run(spot[0], spot[1], "Get out from in front of its doors!");
    }
}
