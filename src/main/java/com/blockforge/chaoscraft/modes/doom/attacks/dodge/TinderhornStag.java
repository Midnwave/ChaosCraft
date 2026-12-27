package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The Tinderhorn Stag, antlers alight. It charges and leaves the floor burning, scythes low with its
 * antlers, and stamps the air hot so that anyone who stops catches fire. Its job: the burning tines it has
 * shed lie about the yard; gather them all before they set it alight again.
 */
final class TinderhornStag extends DoomFiend {
    private final float[][] tines = new float[6][2];
    private final boolean[] taken = new boolean[6];
    private int count, got, nextFlare, nextDash, dashAt = -1, dashTicks, flareLands;
    private final float[] dashFrom = new float[2], dashTo = new float[2], flare = new float[2];
    private Bone[] prongs, embers;
    private Bone coal;

    @Override
    public String model() {
        return "cc_do_tinder_stag";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("charge", 1.1f, 3.0f), new Move("sweep", 0.95f, 3.6f),
                new Move("kindle", 1.2f, 3.6f));
    }

    @Override
    protected float reach(String kind) {
        return switch (kind) {
            case "charge" -> 8;
            case "sweep" -> 4;
            default -> 5;
        };
    }

    @Override
    protected float jobReach() {
        return 7;
    }

    @Override
    protected boolean watches() {
        return false;
    }

    @Override
    protected float jobSeconds() {
        // Gathering is walking, however fast the beast is
        return (90 + Math.round(stage.option("tines")) * 45) * speed / 20f;
    }

    @Override
    protected String task() {
        return "Gather its burning tines!";
    }

    @Override
    protected void blocks() {
        prongs = new Bone[6];
        for (int i = 0; i < 6; i++) {
            prongs[i] = bone();
            prongs[i].add(Kit.block("bone_block", 0, 0, 0, 0.22f, 1.0f, 0.22f));
            prongs[i].add(Kit.block("bone_block", 0.22f, 0.2f, 0, 0.5f, 0.18f, 0.18f));
            prongs[i].add(Kit.block("bone_block", 0.42f, 0.42f, 0, 0.18f, 0.42f, 0.18f));
            prongs[i].add(Kit.block("shroomlight", 0, 0.62f, 0, 0.34f, 0.34f, 0.34f));
        }
        embers = new Bone[5];
        for (int i = 0; i < embers.length; i++) {
            embers[i] = bone();
            embers[i].add(Kit.block("magma_block", 0, 0, 0, 0.6f, 0.6f, 0.6f).rotY(i));
            embers[i].add(Kit.block("shroomlight", 0, 0, 0, 0.4f, 0.75f, 0.4f).rotY(i + 0.7));
        }
        coal = bone();
        coal.add(Kit.block("magma_block", 0, 0, 0, 0.8f, 0.8f, 0.8f).rotY(0.5));
        coal.add(Kit.block("shroomlight", 0, 0, 0, 0.55f, 0.95f, 0.55f).rotY(1.2));
    }

    // ---- moves ----

    @Override
    protected void aimed(Act act) {
        switch (act.kind) {
            case "charge" -> {
                Actor who = quarry();
                float dx = who.pos.x - x, dz = who.pos.z - z;
                float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
                float[] end = inside(who.pos.x + dx / length * 3, who.pos.z + dz / length * 3, 1.5f);
                act.spots = new float[][]{{x, z}, end};
                act.yaw = Kit.angle(end[0] - x, end[1] - z);
            }
            case "kindle" -> {
                act.spots = new float[embers.length + 1][];
                act.spots[0] = new float[]{x, z};
                float turn = stage.random.nextFloat() * Kit.TAU;
                for (int i = 0; i < embers.length; i++) {
                    float a = turn + Kit.TAU * i / embers.length;
                    float out = i == 0 ? 0 : 3.2f + stage.random.nextFloat();
                    act.spots[i + 1] = inside(act.aim[0] + sin(a) * out, act.aim[1] + cos(a) * out, 0.6f);
                }
            }
            default -> act.spots = new float[][]{{x, z}};
        }
    }

    private float[] ran(Act act, float u) {
        float k = smooth((u - 1.1f) / 1.0f);
        return new float[]{lerp(act.spots[0][0], act.spots[1][0], k), lerp(act.spots[0][1], act.spots[1][1], k)};
    }

    /** Which way the antlers point as they scythe. */
    private static float scythe(float u) {
        if (u < 2.0f) return track(u, 0.95f, -1.25f, 1.2f, 0, 1.45f, 1.2f);
        return track(u, 2.5f, 1.29f, 2.75f, 0, 3.0f, -1.19f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        float sx = act.spots[0][0], sz = act.spots[0][1];
        switch (act.kind) {
            case "charge" -> {
                if (u >= 1.1f && u < 2.1f) {
                    float[] c = ran(act, u);
                    hits.add(new Hit.Circle(c[0], c[1], 1.6f * size, -1, 3));
                }
                if (u >= 1.35f && u < 2.7f) {
                    float[] c = ran(act, Math.min(u - 0.2f, 2.1f));
                    hits.add(new Hit.Lane(sx, sz, c[0], c[1], 1.2f, -1, 0.5f));
                }
            }
            case "sweep" -> {
                if (u >= 0.95f && u < 1.45f || u >= 2.5f && u < 3.0f) {
                    hits.add(wedge(sx, sz, act.yaw + scythe(u), 0.45f, 0, 5.8f * size, -1, 0.8f));
                }
            }
            case "kindle" -> {
                if (u >= 1.8f && u < 2.6f) hits.add(new Hit.Idle(0, 0, YARD + 1));
                // The stamp sends a ring out: hop it, then keep your feet going
                // Quick and thin, so one hop clears it even while you walk away from it
                if (u >= 1.2f && u < 1.8f) hits.add(new Hit.Ring(sx, sz, 1.5f * size + 12 * (u - 1.2f), 0.7f, -1, 0.5f));
                for (int i = 0; i < embers.length; i++) {
                    float land = 2.75f + 0.15f * i;
                    if (during(act, t, land, land + 0.15f)) {
                        hits.add(new Hit.Circle(act.spots[i + 1][0], act.spots[i + 1][1], 1.2f, -1, 3));
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "charge" -> {
                float[] c = ran(act, u);
                x = c[0];
                z = c[1];
                if (moment(act, t, 0.65f) || moment(act, t, 0.25f)) {
                    sound(f, "entity.horse.gallop", x, z, 2f, 0.5f);
                    burst(f, "LARGE_SMOKE", x, 0.3f, z, 10, 0.8f);
                }
                if (u >= 1.1f && u < 2.1f && t % 2 == 0) {
                    burst(f, "FLAME", x, 0.4f, z, 12, 1.0f);
                    sound(f, "entity.horse.gallop", x, z, 2.5f, 0.7f);
                }
                if (u >= 1.35f && u < 2.7f && t % 3 == 0) {
                    float[] e = ran(act, Math.min(u - 0.2f, 2.1f));
                    for (int i = 0; i < 6; i++) {
                        float k = i / 5f;
                        burst(f, "FLAME", lerp(act.spots[0][0], e[0], k), 0.2f, lerp(act.spots[0][1], e[1], k), 3,
                                0.35f);
                    }
                }
            }
            case "sweep" -> {
                if (moment(act, t, 0.95f) || moment(act, t, 2.5f)) {
                    sound(f, "entity.player.attack.sweep", x, z, 3f, 0.5f);
                    sound(f, "item.firecharge.use", x, z, 2f, 0.7f);
                }
                if (u >= 0.95f && u < 1.45f || u >= 2.5f && u < 3.0f) {
                    float a = act.yaw + scythe(u);
                    for (int i = 2; i <= 6; i++) {
                        burst(f, "FLAME", x + sin(a) * i * 0.9f, 0.45f, z + cos(a) * i * 0.9f, 3, 0.2f);
                    }
                }
            }
            case "kindle" -> {
                if (moment(act, t, 0.45f)) f.notice("Don't stop moving!", 0xFFB030);
                if (moment(act, t, 1.2f)) {
                    sound(f, "entity.generic.explode", x, z, 2f, 0.7f);
                    sound(f, "item.firecharge.use", x, z, 3f, 0.5f);
                    burst(f, "LAVA", x, 0.3f, z, 30, 1.8f);
                }
                if (u >= 1.8f && u < 2.6f && t % 3 == 0) {
                    for (int i = 0; i < 20; i++) {
                        float a = Kit.TAU * i / 20 + u * 2;
                        float out = 2 + (i * 7 % 10);
                        burst(f, "SMALL_FLAME", sin(a) * out, 0.2f, cos(a) * out, 2, 0.4f);
                    }
                }
                for (int i = 0; i < embers.length; i++) {
                    if (!moment(act, t, 2.75f + 0.15f * i)) continue;
                    float[] s = act.spots[i + 1];
                    sound(f, "block.fire.extinguish", s[0], s[1], 2f, 0.8f);
                    burst(f, "LAVA", s[0], 0.3f, s[1], 12, 0.9f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: gather the tines ----

    @Override
    protected void begin(Act act, int t, Frame f) {
        Actor who = stage.target;
        count = Math.round(stage.option("tines"));
        got = 0;
        dashAt = -1;
        flareLands = 0;
        float turn = stage.random.nextFloat() * Kit.TAU;
        for (int i = 0; i < count; i++) {
            float[] spot = {0, 0};
            for (int tries = 0; tries < 30; tries++) {
                float a = turn + Kit.TAU * (i + 0.6f * (stage.random.nextFloat() - 0.5f)) / count;
                float out = 5 + 3 * stage.random.nextFloat();
                spot = new float[]{sin(a) * out, cos(a) * out};
                if (far(spot[0], spot[1], who.pos.x, who.pos.z) >= 4) break;
            }
            tines[i] = spot;
            taken[i] = false;
        }
        nextFlare = act.go + seconds(0.6f);
        nextDash = act.go + 24;
        sound(f, "block.bone_block.break", x, z, 3f, 0.6f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Actor who = stage.target;
        for (int i = 0; i < count; i++) {
            if (taken[i] || t < act.go + 10) continue;
            for (Actor actor : stage.actors) {
                if (actor.distanceXZ(tines[i][0], tines[i][1]) > 1.1f) continue;
                taken[i] = true;
                got++;
                if (got % 2 == 0) stage.release(actor);
                sound(f, "entity.experience_orb.pickup", tines[i][0], tines[i][1], 2f, 0.6f + got * 0.2f);
                burst(f, "FLAME", tines[i][0], 0.8f, tines[i][1], 14, 0.5f);
                if (got < count) f.notice(got + " of " + count + " tines", 0x60FF80);
                break;
            }
        }
        if (t >= nextFlare && t + stage.warn() < failAt(act)) {
            float[] spot = inside(who.pos.x, who.pos.z, 0.4f);
            flare[0] = spot[0];
            flare[1] = spot[1];
            flareLands = t + stage.warn() + 2;
            book(flareLands, 4, new Hit.Circle(flare[0], flare[1], 1.6f, -1, 3));
            nextFlare = t + Math.max(stage.warn() + 14, ticks(stage.option("flare-every")));
        }
        // And now and then it runs at you, straight through where you are
        if (t >= nextDash && t + stage.warn() + 20 < failAt(act)) {
            float dx = who.pos.x - x, dz = who.pos.z - z;
            float length = (float) Math.hypot(dx, dz);
            if (length > 1.5f) {
                float[] end = inside(who.pos.x + dx / length * 3.5f, who.pos.z + dz / length * 3.5f, 1.5f);
                dashFrom[0] = x;
                dashFrom[1] = z;
                dashTo[0] = end[0];
                dashTo[1] = end[1];
                dashAt = t + Math.max(stage.warn() + 2, seconds(1.1f));
                dashTicks = Math.max(6, seconds(0.7f));
                book(dashAt, dashTicks, new Hit.Lane(dashFrom[0], dashFrom[1], dashTo[0], dashTo[1], 2.6f, -1, 3));
                nextDash = dashAt + Math.max(stage.warn() + 40, ticks(90));
            } else {
                nextDash = t + 10;
            }
        }
        boolean dashing = dashAt >= 0 && t < dashAt + dashTicks + seconds(0.6f);
        if (dashing) {
            yaw = Kit.angle(dashTo[0] - dashFrom[0], dashTo[1] - dashFrom[1]);
            int since = dashAt - seconds(1.1f);
            if (t >= since) animate("charge", since, dashAt + dashTicks + seconds(0.6f));
            if (t >= dashAt) {
                float k = smooth((t + 1 - dashAt) / (float) dashTicks);
                x = lerp(dashFrom[0], dashTo[0], k);
                z = lerp(dashFrom[1], dashTo[1], k);
                if (t % 2 == 0 && k < 1) {
                    sound(f, "entity.horse.gallop", x, z, 2.5f, 0.7f);
                    burst(f, "FLAME", x, 0.4f, z, 14, 1.0f);
                }
            } else if (t % 8 == 0) {
                sound(f, "entity.horse.gallop", x, z, 2f, 0.5f);
            }
        } else {
            face(who.pos.x, who.pos.z, 0.09f);
        }
    }

    @Override
    protected boolean done() {
        return got >= count;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int best = -1;
        float near = 999;
        for (int i = 0; i < count; i++) {
            if (taken[i]) continue;
            float away = me.distanceXZ(tines[i][0], tines[i][1]);
            if (away < near) {
                near = away;
                best = i;
            }
        }
        return best < 0 ? Coach.NONE : Coach.run(tines[best][0], tines[best][1], "Grab the next tine!");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        for (int i = 0; i < prongs.length; i++) {
            if (!on || i >= count || taken[i]) {
                f.bone(prongs[i]).hide();
                continue;
            }
            float rise = smooth((t - act.go) / 14f);
            put(f, prongs[i], tines[i][0], 0.7f * rise + 0.12f * sin(t * 0.15 + i), tines[i][1]).rotY(t * 0.07 + i);
            if (t % 5 == 0) dust(f, 0xFFB030, tines[i][0], 2.0f, tines[i][1], 2, 0.15f, 1.6f);
        }
        int left = flareLands - t;
        if (on && left >= -1 && left <= 20 && flareLands > 0) {
            put(f, coal, flare[0], 0.4f + Math.max(0, left) * 0.55f, flare[1]).rotX(t * 0.4);
            if (left == 0) {
                sound(f, "block.fire.extinguish", flare[0], flare[1], 2f, 0.6f);
                burst(f, "LAVA", flare[0], 0.3f, flare[1], 20, 1.1f);
            }
        } else {
            f.bone(coal).hide();
        }
        for (int i = 0; i < embers.length; i++) {
            float u = act.kind.equals("kindle") && act.set && t >= act.go ? into(act, t) : -1;
            float land = 2.75f + 0.15f * i;
            if (u < land - 0.6f || u >= land) {
                f.bone(embers[i]).hide();
                continue;
            }
            float[] s = act.spots[i + 1];
            put(f, embers[i], s[0], 0.3f + (land - u) * 13, s[1]).rotX(u * 8);
        }
    }
}
