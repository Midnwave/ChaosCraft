package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * The Three-Throated Cinder, a hydra. Its heads bite one after another, breathe three fans of fire, and it
 * spins round to scythe its tail through your ankles. Its job: the heads call out one at a time, then hang
 * low; punch them in the order they called.
 */
final class CinderHydra extends DoomFiend {
    private static final String[] HEADS = {"l", "m", "r"};
    /** Where each head hangs while it waits: right, up and ahead. */
    private static final float[][] LOW = {{-1.91f, 1.17f, 2.66f}, {0, 1.83f, 3.44f}, {1.89f, 1.12f, 2.62f}};

    private int[] order;
    private int showing, progress, punched, nextBall, ballThrown, ballLands;
    private boolean answering, wrong;
    private int stepStart;
    private final float[] ball = new float[2];
    private Bone fireball;
    private Bone[] lamps;

    @Override
    public String model() {
        return "cc_do_cinder_hydra";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("bite", 1.0f, 3.2f), new Move("breath", 1.4f, 3.2f), new Move("lash", 1.0f, 3.0f));
    }

    @Override
    protected float reach(String kind) {
        return kind.equals("breath") ? 6 : 4;
    }

    @Override
    protected float jobReach() {
        return 8;
    }

    @Override
    protected boolean watches() {
        return false;
    }

    private int call() {
        return ticks(stage.option("roar-ticks"));
    }

    @Override
    protected float jobSeconds() {
        // Time to hear them twice over and answer, whatever the settings
        int heads = Math.round(stage.option("sequence"));
        return (100 + 2 * heads * (call() + 4) + heads * 15) * speed / 20f;
    }

    @Override
    protected String task() {
        return "Watch which heads call, then punch them in that order!";
    }

    @Override
    protected void blocks() {
        fireball = bone();
        fireball.add(Kit.block("magma_block", 0, 0, 0, 0.8f, 0.8f, 0.8f).rotY(0.5));
        fireball.add(Kit.block("shroomlight", 0, 0, 0, 0.55f, 0.95f, 0.55f).rotY(1.2));
        lamps = new Bone[5];
        for (int i = 0; i < lamps.length; i++) {
            lamps[i] = bone();
            lamps[i].add(Kit.block("pearlescent_froglight", 0, 0, 0, 0.35f, 0.35f, 0.35f));
        }
    }

    // ---- moves ----

    @Override
    protected void aimed(Act act) {
        act.spots = new float[][]{{x, z}};
    }

    /** Which way its tail points as it turns right round. */
    private static float tail(float yaw, float u) {
        return yaw - (float) Math.toRadians(167 - 306 * (u - 1.0f));
    }

    private Hit fang(Act act, float right, float from, float to) {
        float[] a = local(act.spots[0][0], act.spots[0][1], act.yaw, right * size, from * size);
        float[] b = local(act.spots[0][0], act.spots[0][1], act.yaw, right * size, to * size);
        return new Hit.Lane(a[0], a[1], b[0], b[1], 1.6f, -1, 3);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        float sx = act.spots[0][0], sz = act.spots[0][1];
        switch (act.kind) {
            case "bite" -> {
                if (during(act, t, 1.0f, 1.2f)) hits.add(fang(act, -1.75f, 1.6f, 4.6f));
                if (during(act, t, 1.5f, 1.7f)) hits.add(fang(act, 1.75f, 1.6f, 4.6f));
                if (during(act, t, 2.0f, 2.2f)) hits.add(fang(act, 0, 2.2f, 5.2f));
            }
            case "breath" -> {
                if (u >= 1.4f && u < 2.1f) {
                    for (int i = -1; i <= 1; i++) {
                        hits.add(wedge(sx, sz, act.yaw + i * 0.7f, 0.21f, 2 * size, 10 * size, -1, 3));
                    }
                }
            }
            case "lash" -> {
                if (u >= 1.0f && u < 2.1f) {
                    hits.add(wedge(sx, sz, tail(act.yaw, u), 0.3f, 1.5f * size, 5.2f * size, -1, 0.85f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "bite" -> {
                float[][] jaws = {{1.0f, -1.75f, 3.4f}, {1.5f, 1.75f, 3.4f}, {2.0f, 0, 4.4f}};
                for (float[] jaw : jaws) {
                    if (!moment(act, t, jaw[0])) continue;
                    float[] p = local(x, z, act.yaw, jaw[1] * size, jaw[2] * size);
                    sound(f, "entity.evoker_fangs.attack", p[0], p[1], 3f, 0.6f);
                    burst(f, "LARGE_SMOKE", p[0], 0.4f, p[1], 20, 0.9f);
                    burst(f, "FLAME", p[0], 0.8f, p[1], 20, 0.8f);
                }
            }
            case "breath" -> {
                if (moment(act, t, 0.9f)) sound(f, "entity.blaze.ambient", x, z, 3f, 0.5f);
                if (moment(act, t, 1.4f)) sound(f, "entity.ender_dragon.shoot", x, z, 3f, 0.8f);
                if (u >= 1.4f && u < 2.1f) {
                    for (int i = -1; i <= 1; i++) {
                        float a = act.yaw + i * 0.7f;
                        for (int k = 0; k < 8; k++) {
                            float d = (2.6f + k) * size;
                            burst(f, "FLAME", x + sin(a) * d, 0.7f, z + cos(a) * d, 3, 0.2f + k * 0.05f);
                        }
                    }
                }
            }
            case "lash" -> {
                if (moment(act, t, 1.0f)) sound(f, "entity.player.attack.sweep", x, z, 3f, 0.4f);
                if (u >= 1.0f && u < 2.1f) {
                    float a = tail(act.yaw, u);
                    for (int k = 2; k <= 6; k++) {
                        burst(f, "LARGE_SMOKE", x + sin(a) * k * 0.8f, 0.4f, z + cos(a) * k * 0.8f, 2, 0.2f);
                    }
                    if (t % 5 == 0) sound(f, "entity.ender_dragon.flap", x, z, 2f, 0.7f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: answer them in order ----

    private float[] head(int i) {
        return local(x, z, yaw, LOW[i][0] * size, LOW[i][2] * size);
    }

    @Override
    protected void begin(Act act, int t, Frame f) {
        order = new int[Math.round(stage.option("sequence"))];
        for (int i = 0; i < order.length; i++) order[i] = stage.random.nextInt(3);
        nextBall = act.go + stage.warn() + 8;
        ballLands = 0;
        wrong = false;
        again(t + seconds(0.5f));
    }

    private void again(int from) {
        answering = false;
        showing = 0;
        progress = 0;
        punched = -99;
        stepStart = from;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Actor who = stage.target;
        if (wrong) {
            wrong = false;
            sound(f, "block.note_block.didgeridoo", x, z, 3f, 0.5f);
            f.notice("Wrong head! Listen again", 0xFF4040);
            brand(f, who.pos.x, who.pos.z, 3);
            again(t + seconds(0.6f));
        }
        if (!answering) {
            if (t >= stepStart && showing < order.length) {
                int i = order[showing];
                if (t == stepStart) {
                    sound(f, "entity.ender_dragon.growl", head(i)[0], head(i)[1], 2.5f, 0.7f + i * 0.45f);
                }
                animate("roar_" + HEADS[i], stepStart, stepStart + call());
                if (t >= stepStart + call() + 3) {
                    showing++;
                    stepStart = t + 1;
                }
            } else if (showing >= order.length && t >= stepStart) {
                answering = true;
                f.notice("Now punch them in order", 0x60FF80);
            }
        }
        if (answering) {
            for (int i = 0; i < 3; i++) {
                float[] p = head(i);
                f.target("head_" + HEADS[i], p[0], ground + LOW[i][1] * size, p[1], 0.8f);
            }
        }
        if (t >= nextBall && t + stage.warn() < failAt(act)) {
            float[] spot = inside(who.pos.x, who.pos.z, 0.4f);
            ball[0] = spot[0];
            ball[1] = spot[1];
            ballThrown = t;
            ballLands = t + stage.warn() + 2;
            book(ballLands, 3, new Hit.Circle(ball[0], ball[1], 1.4f, -1, 3));
            nextBall = t + Math.max(stage.warn() + 12, ticks(40));
            sound(f, "entity.blaze.shoot", x, z, 2.5f, 0.6f);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!answering || !id.startsWith("head_") || progress >= order.length || now - punched < 5) return;
        punched = now;
        if (id.equals("head_" + HEADS[order[progress]])) progress++;
        else {
            wrong = true;
            answering = false;
        }
    }

    @Override
    protected boolean done() {
        return order != null && progress >= order.length;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        float[] spot = inside(x + sin(yaw) * 5.2f * size, z + cos(yaw) * 5.2f * size, 0.5f);
        Coach go = Coach.run(spot[0], spot[1], answering ? "Punch them in order!" : "Watch the heads");
        if (!answering || progress >= order.length || t - punched < 8) return go;
        float[] p = head(order[progress]);
        return me.distanceXZ(p[0], p[1]) <= 4.1f ? go.striking("head_" + HEADS[order[progress]]) : go;
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        if (on && !answering && showing < order.length && t >= stepStart && t < stepStart + call()) {
            float[] p = head(order[showing]);
            dust(f, 0x60FF80, p[0], 3.4f * size, p[1], 8, 0.3f, 2f);
        }
        // A lamp for every head to answer, lit as they are answered
        for (int i = 0; i < lamps.length; i++) {
            if (!on || order == null || i >= order.length || !answering) {
                f.bone(lamps[i]).hide();
                continue;
            }
            float[] p = local(x, z, yaw, (i - (order.length - 1) / 2f) * 0.6f, 1.2f);
            put(f, lamps[i], p[0], i < progress ? 5.2f * size : 4.7f * size, p[1]).rotY(t * 0.1);
            if (i < progress && t % 5 == 0) dust(f, 0x60FF80, p[0], 5.6f * size, p[1], 2, 0.1f, 1.2f);
        }
        int left = ballLands - t;
        if (on && ballLands > 0 && left >= 0) {
            float k = clamp01((t - ballThrown) / (float) Math.max(1, ballLands - ballThrown));
            float[] mouth = head(1);
            put(f, fireball, lerp(mouth[0], ball[0], k), lerp(3, 0.4f, k) + 5 * sin(Math.PI * k),
                    lerp(mouth[1], ball[1], k)).rotX(t * 0.4);
            if (t % 2 == 0) burst(f, "SMALL_FLAME", ball[0], 0.2f, ball[1], 6, 0.8f);
            if (left == 0) {
                sound(f, "entity.generic.explode", ball[0], ball[1], 1.4f, 1.3f);
                burst(f, "LAVA", ball[0], 0.3f, ball[1], 16, 1f);
            }
        } else {
            f.bone(fireball).hide();
        }
    }
}
