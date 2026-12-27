package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The Kiln Tortoise, a walking furnace. It rears and stamps rings out of the floor, spins at you in its
 * shell, blows its chimney over your head and sweeps a hot breath across the yard at head height. Its job:
 * stand on the winch and crank a millstone down onto the chimney to choke it.
 */
final class KilnTortoise extends DoomFiend {
    private static final float WINCH_REACH = 1.8f;
    private static final float WINCH_OUT = 8;
    private static final float GLOB = 1.2f;

    private final float[] winch = new float[2];
    private float crank, turned;
    private int need, nextGlob, globLands, quarter;
    private float[] globAt;
    private final float[] globAway = new float[2];
    private Bone ring, wheel, stone, glob;
    private Bone[] bombs;

    @Override
    public String model() {
        return "cc_do_kiln_tortoise";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("stomp", 1.2f, 3.4f), new Move("spin", 1.0f, 3.4f),
                new Move("erupt", 2.2f, 3.2f), new Move("breathe", 1.2f, 3.0f));
    }

    @Override
    protected float reach(String kind) {
        return kind.equals("spin") || kind.equals("breathe") ? 7 : 6;
    }

    @Override
    protected float jobSeconds() {
        // The cranking, and time to get to the winch and step round what it flicks at you
        return (ticks(stage.option("crank-ticks")) + 130) * speed / 20f;
    }

    @Override
    protected String task() {
        return "Stand on the winch and drop the millstone on its chimney!";
    }

    @Override
    protected void blocks() {
        ring = bone();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            ring.add(Kit.block("cut_copper", sin(a) * WINCH_REACH, 0.1f, cos(a) * WINCH_REACH, 0.9f, 0.18f, 0.22f).rotY(a));
        }
        ring.add(Kit.block("dark_oak_planks", 0, 0.04f, 0, 1.8f, 0.08f, 1.8f));
        wheel = bone();
        wheel.add(Kit.block("spruce_log", 0, 0, 0, 1.5f, 0.18f, 0.18f));
        wheel.add(Kit.block("spruce_log", 0, 0, 0, 0.18f, 0.18f, 1.5f));
        wheel.add(Kit.block("dark_oak_planks", 0, -0.55f, 0, 0.3f, 1.1f, 0.3f));
        wheel.add(Kit.block("raw_gold_block", 0, 0.12f, 0, 0.3f, 0.2f, 0.3f));
        stone = bone();
        stone.add(Kit.block("stone_bricks", 0, 0, 0, 2.6f, 0.6f, 2.6f));
        stone.add(Kit.block("polished_andesite", 0, 0.04f, 0, 2.4f, 0.62f, 2.4f).rotY(Math.PI / 4));
        for (int i = 0; i < 3; i++) stone.add(Kit.block("iron_chain", 0, 0.8f + i, 0, 0.6f, 1, 0.6f));
        glob = bone();
        glob.add(Kit.block("magma_block", 0, 0, 0, 0.9f, 0.9f, 0.9f).rotY(0.6));
        glob.add(Kit.block("shroomlight", 0, 0.35f, 0, 0.5f, 0.5f, 0.5f));
        bombs = new Bone[7];
        for (int i = 0; i < bombs.length; i++) {
            bombs[i] = bone();
            bombs[i].add(Kit.block("blackstone", 0, 0, 0, 0.85f, 0.85f, 0.85f).rotY(i));
            bombs[i].add(Kit.block("magma_block", 0, 0.1f, 0, 0.6f, 0.9f, 0.6f).rotY(i + 0.8));
        }
    }

    // ---- moves ----

    @Override
    protected void aimed(Act act) {
        switch (act.kind) {
            case "spin" -> {
                float dx = act.aim[0] - x, dz = act.aim[1] - z;
                float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
                act.spots = new float[][]{{x, z},
                        inside(act.aim[0] + dx / length * 2.5f, act.aim[1] + dz / length * 2.5f, 3)};
            }
            case "erupt" -> {
                Actor who = quarry();
                int count = Math.min(bombs.length, Math.round(stage.option("bombs")) + Math.min(3, stage.stacks(who)));
                float[] first = inside(who.pos.x, who.pos.z, 0.5f);
                List<float[]> spots = new ArrayList<>();
                spots.add(first);
                float turn = stage.random.nextFloat() * Kit.TAU;
                for (int i = 1; i < count; i++) {
                    float a = turn + Kit.TAU * i / (count - 1);
                    float out = 2.8f + 2.4f * stage.random.nextFloat();
                    spots.add(inside(first[0] + sin(a) * out, first[1] + cos(a) * out, 0.8f));
                }
                act.spots = spots.toArray(float[][]::new);
            }
            default -> act.spots = new float[][]{{x, z}};
        }
    }

    private float[] spun(Act act, float u) {
        float k = smooth((u - 1.0f) / 1.8f);
        return new float[]{lerp(act.spots[0][0], act.spots[1][0], k), lerp(act.spots[0][1], act.spots[1][1], k)};
    }

    /** How far round from straight ahead the breath points. */
    private static float swung(float u) {
        return lerp(-0.95f, 0.95f, (u - 1.2f) / 1.2f);
    }

    private float[] mouth(Act act, float u) {
        float off = swung(u);
        float[] neck = local(act.spots[0][0], act.spots[0][1], act.yaw, 0, 1.75f * size);
        float a = act.yaw + off * 0.6f, b = act.yaw + off;
        return new float[]{neck[0] + (sin(a) * 0.75f + sin(b) * 1.55f) * size,
                neck[1] + (cos(a) * 0.75f + cos(b) * 1.55f) * size};
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "stomp" -> {
                float[] feet = local(act.spots[0][0], act.spots[0][1], act.yaw, 0, 2 * size);
                // The second ring hangs back when it is fast, so there is always time to land and jump again
                for (float start : new float[]{1.2f, Math.max(1.9f, 1.2f + 0.8f * speed)}) {
                    if (u >= start && u < start + 1) {
                        hits.add(new Hit.Ring(feet[0], feet[1], 2.5f + 8.4f * (u - start), 0.9f, -1, 0.6f));
                    }
                }
            }
            case "spin" -> {
                if (u >= 1.0f && u < 2.8f) {
                    float[] c = spun(act, u);
                    hits.add(new Hit.Circle(c[0], c[1], 3 * size, -1, 2.5f));
                }
            }
            case "erupt" -> {
                for (int i = 0; i < act.spots.length; i++) {
                    float land = 2.2f + 0.15f * i;
                    if (during(act, t, land, land + 0.15f)) {
                        hits.add(new Hit.Circle(act.spots[i][0], act.spots[i][1], 1.8f, -1, 3));
                    }
                }
            }
            case "breathe" -> {
                if (u >= 1.2f && u < 2.4f) {
                    float[] m = mouth(act, u);
                    hits.add(strip(m[0], m[1], act.yaw + swung(u), 0, 8 * size, 1.2f, 1.5f, 2.6f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "stomp" -> {
                float[] feet = local(x, z, act.yaw, 0, 2 * size);
                for (float at : new float[]{1.2f, 1.9f}) {
                    if (!moment(act, t, at)) continue;
                    sound(f, "entity.generic.explode", feet[0], feet[1], 1.8f, 0.6f);
                    burst(f, "LARGE_SMOKE", feet[0], 0.3f, feet[1], 30, 1.8f);
                    burst(f, "LAVA", feet[0], 0.3f, feet[1], 14, 1.4f);
                }
            }
            case "spin" -> {
                float[] c = spun(act, u);
                x = c[0];
                z = c[1];
                if (u >= 1.0f && u < 2.8f && t % 3 == 0) {
                    sound(f, "block.grindstone.use", x, z, 2f, 0.5f);
                    for (int i = 0; i < 8; i++) {
                        float a = Kit.TAU * i / 8 + u * 9;
                        burst(f, "FLAME", x + sin(a) * 2.6f, 0.6f, z + cos(a) * 2.6f, 2, 0.2f);
                    }
                }
            }
            case "erupt" -> {
                if (moment(act, t, 1.4f)) {
                    sound(f, "entity.generic.explode", x, z, 2.5f, 0.9f);
                    burst(f, "LAVA", x, 5, z, 50, 0.8f);
                    burst(f, "LARGE_SMOKE", x, 5.5f, z, 30, 1f);
                }
                for (int i = 0; i < act.spots.length; i++) {
                    if (!moment(act, t, 2.2f + 0.15f * i)) continue;
                    float[] s = act.spots[i];
                    sound(f, "entity.generic.explode", s[0], s[1], 1.2f, 1.4f);
                    burst(f, "LAVA", s[0], 0.3f, s[1], 18, 1.2f);
                    burst(f, "EXPLOSION", s[0], 0.6f, s[1], 2, 0.5f);
                }
            }
            case "breathe" -> {
                if (moment(act, t, 1.2f)) sound(f, "entity.ender_dragon.shoot", x, z, 3f, 0.6f);
                if (u >= 1.2f && u < 2.4f) {
                    float[] m = mouth(act, u);
                    float a = act.yaw + swung(u);
                    for (int i = 0; i < 12; i++) {
                        float d = 0.6f + i * 0.65f * size;
                        burst(f, "FLAME", m[0] + sin(a) * d, 2.0f, m[1] + cos(a) * d, 3, 0.25f);
                    }
                    if (t % 4 == 0) sound(f, "item.firecharge.use", m[0], m[1], 2f, 0.6f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: stop up the chimney ----

    @Override
    protected void begin(Act act, int t, Frame f) {
        Actor who = stage.target;
        float theirs = far(who.pos.x, who.pos.z, 0, 0) < 0.5f ? stage.random.nextFloat() * Kit.TAU
                : Kit.angle(who.pos.x, who.pos.z);
        float side = stage.random.nextBoolean() ? Kit.PI / 2 : -Kit.PI / 2;
        winch[0] = sin(theirs + side) * WINCH_OUT;
        winch[1] = cos(theirs + side) * WINCH_OUT;
        need = ticks(stage.option("crank-ticks"));
        crank = 0;
        quarter = 0;
        turned = 0;
        globAt = null;
        nextGlob = act.go + stage.warn() + 12;
        int every = Math.max(stage.warn() + 16, ticks(80));
        for (int at = act.go + stage.warn() + 40; at < failAt(act) - seconds(1); at += every) {
            for (int k = 0; k < 28; k++) book(at + k, 1, new Hit.Ring(0, 0, 2 + 0.36f * k, 0.9f, -1, 0.5f));
        }
        sound(f, "block.chain.place", winch[0], winch[1], 3f, 0.5f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Actor who = stage.target;
        boolean cranking = false;
        for (Actor actor : stage.actors) {
            if (actor.distanceXZ(winch[0], winch[1]) <= WINCH_REACH) cranking = true;
        }
        if (cranking) {
            crank += 1;
            turned += 0.25f;
            if (t % 5 == 0) sound(f, "block.chain.step", winch[0], winch[1], 2f, 0.6f + crank / need);
        } else {
            crank = Math.max(0, crank - 0.25f);
        }
        int reached = (int) (crank * 4 / need);
        if (reached > quarter && reached < 4) {
            quarter = reached;
            f.notice("Millstone " + reached * 25 + "% down", 0xFFD060);
        }
        // Burning tar flicked at whoever is at the winch: a step to the other side of it dodges it
        if (t >= nextGlob && t + stage.warn() < failAt(act)) {
            float dx = who.pos.x - winch[0], dz = who.pos.z - winch[1];
            float length = (float) Math.hypot(dx, dz);
            if (length < 0.15f) {
                float a = stage.random.nextFloat() * Kit.TAU;
                dx = sin(a);
                dz = cos(a);
                length = 1;
            }
            globAway[0] = dx / length;
            globAway[1] = dz / length;
            globAt = new float[]{winch[0] + globAway[0] * 0.9f, winch[1] + globAway[1] * 0.9f};
            globLands = t + stage.warn() + 2;
            book(globLands, 3, new Hit.Circle(globAt[0], globAt[1], GLOB, -1, 3));
            nextGlob = t + Math.max(stage.warn() + 14, ticks(55));
            sound(f, "entity.blaze.shoot", x, z, 2f, 0.7f);
        }
    }

    @Override
    protected boolean done() {
        return crank >= need;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        float toX = winch[0], toZ = winch[1];
        if (globAt != null && t < globLands + 4) {
            toX -= globAway[0];
            toZ -= globAway[1];
        }
        return Coach.go(toX, toZ, "Stand on the winch!");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        boolean job = act.kind.equals("job") && act.set && t >= act.go;
        boolean on = job && t < failAt(act);
        if (on) {
            float rise = smooth((t - act.go) / 10f);
            put(f, ring, winch[0], -0.3f * (1 - rise), winch[1]);
            put(f, wheel, winch[0], 1.15f * rise - 0.2f, winch[1]).rotY(turned);
            float down = finished(act) ? 1 : clamp01(crank / need);
            float[] top = local(x, z, yaw, 0, -0.125f * size);
            float y = lerp(10, 5.1f * size, down);
            // It comes to rest on the chimney, which sags with the beast
            if (finished(act)) y -= 0.9f * smooth((t - act.go - 4) / 30f) * size;
            put(f, stone, top[0], y, top[1]).rotY(turned * 0.3f);
            if (!finished(act) && t % 6 == 0) {
                dust(f, 0x60FF80, winch[0], 2.0f, winch[1], 3, 0.2f, 1.6f);
                dust(f, 0xFFB030, top[0], 4.8f * size, top[1], 4, 0.4f, 1.4f);
            }
        } else {
            f.bone(ring).hide();
            f.bone(wheel).hide();
            f.bone(stone).hide();
        }
        int left = globLands - t;
        if (on && !finished(act) && globAt != null && left >= 0 && left <= 16) {
            float k = 1 - left / 16f;
            put(f, glob, lerp(x, globAt[0], k), lerp(5, 0.4f, k) + 3 * sin(Math.PI * k), lerp(z, globAt[1], k))
                    .rotX(t * 0.4);
            if (left == 0) burst(f, "LAVA", globAt[0], 0.3f, globAt[1], 16, 0.9f);
        } else {
            f.bone(glob).hide();
        }
        for (int i = 0; i < bombs.length; i++) {
            float u = act.kind.equals("erupt") && act.set && t >= act.go ? into(act, t) : -1;
            float land = 2.2f + 0.15f * i;
            if (u < 1.4f || u >= land || i >= act.spots.length) {
                f.bone(bombs[i]).hide();
                continue;
            }
            float k = (u - 1.4f) / (land - 1.4f);
            put(f, bombs[i], lerp(x, act.spots[i][0], k), lerp(4.8f * size, 0.4f, k) + 8 * sin(Math.PI * k),
                    lerp(z, act.spots[i][1], k)).rotX(u * 7).rotY(i);
        }
    }
}
