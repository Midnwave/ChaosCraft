package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Gritmaw, the Coal Mole. It swipes with one paw and then the other, tunnels at you, and drums the floor
 * before listening for anything that moves. Its job: it goes down and comes up out of another hole; whack it
 * while it is up, before its paws come round.
 */
final class CoalMole extends DoomFiend {
    private static final float HOLE_OUT = 6;
    private static final float SWIPE = 3.0f;
    private static final float STAND = 3.6f;

    private final float[][] holes = new float[5][2];
    /** 0 rumbling under a hole, 1 up out of it, 2 digging back down. */
    private int phase, phaseStart, phaseEnd, hole, whacks, needed, swipeAt;
    private Bone[] rims, rocks;
    private final float[][] rockAt = new float[2][];
    private final int[] rockLands = new int[2];
    private int rock;

    @Override
    public String model() {
        return "cc_do_coal_mole";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("swipe", 1.04f, 2.6f), new Move("burrow", 1.2f, 3.0f), new Move("drum", 1.4f, 3.2f));
    }

    @Override
    protected float reach(String kind) {
        return switch (kind) {
            case "swipe" -> 4;
            case "burrow" -> 8;
            default -> 5;
        };
    }

    @Override
    protected float jobSeconds() {
        // Every pop up it takes, whatever the settings
        int rumble = ticks(30);
        int up = Math.max(ticks(stage.option("up-ticks")), Math.max(stage.warn() + 8, rumble + ticks(38)) - rumble + 6);
        return (50 + Math.round(stage.option("whacks")) * (rumble + up + ticks(16))) * speed / 20f;
    }

    @Override
    protected String task() {
        return "Whack the mole when it pops up, then get clear of its paws!";
    }

    @Override
    protected void blocks() {
        rims = new Bone[5];
        for (int h = 0; h < 5; h++) {
            rims[h] = bone();
            for (int i = 0; i < 8; i++) {
                double a = Math.PI * 2 * i / 8 + h;
                rims[h].add(Kit.block(i % 2 == 0 ? "coarse_dirt" : "soul_soil", sin(a) * 1.45f, 0.18f, cos(a) * 1.45f,
                        0.75f, 0.36f, 0.5f).rotY(a));
            }
            rims[h].add(Kit.block("black_concrete_powder", 0, 0.03f, 0, 2.3f, 0.06f, 2.3f));
        }
        rocks = new Bone[2];
        for (int i = 0; i < 2; i++) {
            rocks[i] = bone();
            rocks[i].add(Kit.block("coal_block", 0, 0, 0, 1.2f, 1.0f, 1.2f).rotY(0.4));
            rocks[i].add(Kit.block("blackstone", -0.3f, 0.45f, 0.2f, 0.7f, 0.6f, 0.7f).rotY(1.0));
        }
    }

    // ---- moves ----

    @Override
    protected void aimed(Act act) {
        if (act.kind.equals("burrow")) {
            act.spots = new float[][]{{x, z}, inside(act.aim[0], act.aim[1], 2.5f)};
        } else {
            act.spots = new float[][]{{x, z}};
        }
    }

    /** Where the hump of the tunnel is. */
    private float[] mound(Act act, float u) {
        float k = smooth((u - 1.2f) / 0.8f);
        return new float[]{lerp(act.spots[0][0], act.spots[1][0], k), lerp(act.spots[0][1], act.spots[1][1], k)};
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        float sx = act.spots[0][0], sz = act.spots[0][1];
        switch (act.kind) {
            case "swipe" -> {
                // Its right paw first, then its left
                if (during(act, t, 1.04f, 1.2f)) {
                    hits.add(wedge(sx, sz, act.yaw - 0.875f, 1.025f, 0, 5.5f * size, -1, 2.5f));
                }
                if (during(act, t, 1.64f, 1.8f)) {
                    hits.add(wedge(sx, sz, act.yaw + 0.875f, 1.025f, 0, 5.5f * size, -1, 2.5f));
                }
            }
            case "burrow" -> {
                if (u >= 1.2f && u < 2.0f) {
                    float[] c = mound(act, u);
                    hits.add(new Hit.Circle(c[0], c[1], 1.4f * size, -1, 2));
                }
                float[] end = act.spots[1];
                if (during(act, t, 2.14f, 2.3f)) hits.add(new Hit.Circle(end[0], end[1], 3 * size, -1, 3));
                if (u >= 2.25f && u < 3.0f) {
                    hits.add(new Hit.Ring(end[0], end[1], 3 * size + 7.5f * (u - 2.25f), 0.9f, -1, 0.5f));
                }
            }
            case "drum" -> {
                if (u >= 1.4f && u < 2.4f) hits.add(new Hit.Motion(0, 0, YARD + 1));
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "swipe" -> {
                for (int side = -1; side <= 1; side += 2) {
                    if (!moment(act, t, side < 0 ? 1.04f : 1.64f)) continue;
                    sound(f, "entity.player.attack.sweep", x, z, 3f, 0.6f);
                    for (int i = 0; i < 9; i++) {
                        float a = act.yaw + side * (0.1f + i * 0.21f);
                        burst(f, "SWEEP_ATTACK", x + sin(a) * 3.5f, 1, z + cos(a) * 3.5f, 1, 0);
                        burst(f, "LARGE_SMOKE", x + sin(a) * 4.6f, 0.3f, z + cos(a) * 4.6f, 3, 0.4f);
                    }
                }
            }
            case "burrow" -> {
                float[] c = mound(act, u);
                x = c[0];
                z = c[1];
                if (u >= 0.6f && u < 2.0f && t % 2 == 0) {
                    burst(f, "LARGE_SMOKE", x, 0.3f, z, 5, 0.8f);
                    burst(f, "CAMPFIRE_COSY_SMOKE", x, 0.4f, z, 1, 0.4f);
                    sound(f, "block.gravel.break", x, z, 2f, 0.6f);
                }
                if (moment(act, t, 2.14f)) {
                    sound(f, "entity.generic.explode", x, z, 2f, 0.7f);
                    burst(f, "EXPLOSION", x, 1, z, 4, 1.4f);
                    burst(f, "LAVA", x, 0.4f, z, 20, 1.6f);
                }
            }
            case "drum" -> {
                for (int n = 0; n < 8; n++) {
                    if (!moment(act, t, 0.2f + n * 0.13f)) continue;
                    sound(f, "block.basalt.hit", x, z, 3f, 0.5f + n * 0.05f);
                    burst(f, "LARGE_SMOKE", x, 0.2f, z, 6, 1.2f);
                }
                if (moment(act, t, 0.3f)) f.notice("It's listening - be ready to freeze!", 0xFFB030);
                if (moment(act, t, 1.4f)) {
                    f.notice("Freeze!", 0xFF4040);
                    sound(f, "entity.warden.heartbeat", x, z, 4f, 0.8f);
                }
                if (u >= 1.4f && u < 2.4f && t % 4 == 0) {
                    for (int i = 0; i < 12; i++) {
                        float a = Kit.TAU * i / 12;
                        dust(f, 0x9060FF, x + sin(a) * 2.6f, 0.4f, z + cos(a) * 2.6f, 2, 0.1f, 1.4f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: whack it ----

    @Override
    protected void begin(Act act, int t, Frame f) {
        Actor who = stage.target;
        float best = -1, turn = 0;
        float offset = stage.random.nextFloat() * Kit.TAU;
        for (int i = 0; i < 10; i++) {
            float a = offset + Kit.TAU * i / 50;
            float nearest = 99;
            for (int h = 0; h < 5; h++) {
                float b = a + Kit.TAU * h / 5;
                nearest = Math.min(nearest, far(sin(b) * HOLE_OUT, cos(b) * HOLE_OUT, who.pos.x, who.pos.z));
            }
            if (nearest > best) {
                best = nearest;
                turn = a;
            }
        }
        for (int h = 0; h < 5; h++) {
            float a = turn + Kit.TAU * h / 5;
            holes[h][0] = sin(a) * HOLE_OUT;
            holes[h][1] = cos(a) * HOLE_OUT;
        }
        needed = Math.round(stage.option("whacks"));
        whacks = 0;
        hole = -1;
        // It starts by digging in where it stands
        phase = 2;
        phaseStart = t;
        phaseEnd = t + ticks(16);
        sound(f, "block.gravel.break", x, z, 3f, 0.5f);
    }

    /** Another hole: not under your feet, and not so far that you cannot get to it in time. */
    private int pick() {
        Actor who = stage.target;
        float walk = Sim.WALK * Math.max(0, ticks(30) + ticks(stage.option("up-ticks")) - 12) + STAND;
        List<Integer> good = new ArrayList<>();
        int closest = 0;
        float best = 99;
        for (int h = 0; h < 5; h++) {
            if (h == hole) continue;
            float away = far(holes[h][0], holes[h][1], who.pos.x, who.pos.z);
            if (away >= 4 && away <= walk) good.add(h);
            if (Math.abs(away - 5) < best) {
                best = Math.abs(away - 5);
                closest = h;
            }
        }
        return good.isEmpty() ? closest : good.get(stage.random.nextInt(good.size()));
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (t >= phaseEnd) {
            phase = (phase + 1) % 3;
            phaseStart = t;
            if (phase == 0) {
                hole = pick();
                x = holes[hole][0];
                z = holes[hole][1];
                yaw = Kit.angle(stage.target.pos.x - x, stage.target.pos.z - z);
                int rumble = ticks(30);
                phaseEnd = t + rumble;
                swipeAt = t + Math.max(stage.warn() + 8, rumble + ticks(38));
                book(swipeAt, 3, new Hit.Circle(x, z, SWIPE, -1, 3));
                // Its digging shakes coal off the roof onto where you stood
                float[] spot = inside(stage.target.pos.x, stage.target.pos.z, 0.5f);
                rockAt[rock] = spot;
                rockLands[rock] = t + stage.warn() + 4;
                book(rockLands[rock], 3, new Hit.Circle(spot[0], spot[1], 1.4f, -1, 3));
                rock = 1 - rock;
                sound(f, "block.gravel.break", x, z, 3f, 0.5f);
            } else if (phase == 1) {
                phaseEnd = t + Math.max(ticks(stage.option("up-ticks")), swipeAt - t + 6);
                sound(f, "entity.ravager.ambient", x, z, 2f, 1.3f);
                burst(f, "LAVA", x, 0.4f, z, 12, 1f);
            } else {
                phaseEnd = t + ticks(16);
                sound(f, "block.gravel.break", x, z, 2f, 0.7f);
            }
        }
        animate(phase == 0 ? "channel" : phase == 1 ? "peek" : "dig", phaseStart, phaseEnd);
        if (phase == 1) {
            f.target("mole", x, ground + 1.4f * size, z, 1.1f);
            if (t == swipeAt) {
                sound(f, "entity.player.attack.sweep", x, z, 3f, 0.6f);
                for (int i = 0; i < 12; i++) {
                    float a = Kit.TAU * i / 12;
                    burst(f, "SWEEP_ATTACK", x + sin(a) * 2.4f, 1, z + cos(a) * 2.4f, 1, 0);
                }
            }
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!id.equals("mole") || phase != 1) return;
        whacks++;
        stage.release(by);
        unbook(hit -> hit instanceof Hit.Circle c && c.radius() == SWIPE);
        phase = 2;
        phaseStart = now;
        phaseEnd = now + ticks(16);
    }

    @Override
    protected boolean done() {
        return whacks >= needed;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (phase == 2) return Coach.NONE;
        float dx = me.pos.x - x, dz = me.pos.z - z;
        float length = (float) Math.hypot(dx, dz);
        if (length < 0.1f) {
            dx = 1;
            dz = 0;
            length = 1;
        }
        float[] stand = inside(x + dx / length * STAND, z + dz / length * STAND, 0.8f);
        Coach go = Coach.run(stand[0], stand[1], "Get to the hole and whack it!");
        return phase == 1 && length <= 4.4f ? go.striking("mole") : go;
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act);
        for (int h = 0; h < 5; h++) {
            if (!on) {
                f.bone(rims[h]).hide();
                continue;
            }
            float rise = smooth((t - act.go) / 10f);
            put(f, rims[h], holes[h][0], -0.4f * (1 - rise), holes[h][1]);
        }
        if (on && !finished(act) && phase == 0 && hole >= 0 && t % 3 == 0) {
            burst(f, "LARGE_SMOKE", x, 0.4f, z, 5, 0.9f);
            dust(f, 0xFFB030, x, 2.4f, z, 3, 0.2f, 1.6f);
        }
        if (on && !finished(act) && phase == 1 && t % 4 == 0) dust(f, 0x60FF80, x, 3.6f * size, z, 3, 0.2f, 1.6f);
        for (int i = 0; i < 2; i++) {
            int left = rockLands[i] - t;
            if (rockAt[i] == null || left < 0 || left > 20 || finished(act)) {
                f.bone(rocks[i]).hide();
                continue;
            }
            put(f, rocks[i], rockAt[i][0], 0.6f + left * 0.7f, rockAt[i][1]).rotX(left * 0.25);
            if (left == 0) {
                sound(f, "block.basalt.break", rockAt[i][0], rockAt[i][1], 2f, 0.6f);
                burst(f, "LARGE_SMOKE", rockAt[i][0], 0.3f, rockAt[i][1], 14, 0.8f);
            }
        }
    }
}
