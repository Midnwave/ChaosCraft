package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;
import java.util.UUID;

/**
 * Old Bellows, a forge toad. Its tongue whips out along the floor, it leaps and lands on you, and it belches
 * a furnace breath over your head. Its job: it sits with its mouth open; carry powder kegs from the heaps
 * to its jaws before their fuses run down.
 */
final class BellowsToad extends DoomFiend {
    private static final float HEAP_OUT = 7;
    private static final float DROP = 1.6f;
    /** Ticks before its end that a fuse burns through the carrier's grip. */
    private static final int SLIP = 20;

    private final float[][] heaps = new float[3][2];
    private final float[] drop = new float[2], fallen = new float[2];
    private UUID carrier;
    private int picked, fuse, fed, needed, fedAt = -100, nextLash, lashAt = -1, bangAt = -1;
    private float home, lashYaw;
    private Bone ring, held, loose;
    private Bone[] piles;

    @Override
    public String model() {
        return "cc_do_bellows_toad";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("tongue", 1.0f, 2.6f), new Move("flop", 1.7f, 3.0f), new Move("belch", 1.4f, 3.2f));
    }

    @Override
    protected float reach(String kind) {
        return switch (kind) {
            case "tongue" -> 7;
            case "flop" -> 8;
            default -> 6;
        };
    }

    @Override
    protected float jobReach() {
        // Far enough that the ring in front of its mouth is not already under your feet
        return 7.5f;
    }

    @Override
    protected boolean watches() {
        return false;
    }

    @Override
    protected float jobSeconds() {
        // Carrying is walking, however fast the beast is
        return (60 + Math.round(stage.option("kegs")) * 135) * speed / 20f;
    }

    @Override
    protected String task() {
        return "Feed it powder kegs before their fuses run out!";
    }

    @Override
    protected void blocks() {
        ring = bone();
        for (int i = 0; i < 12; i++) {
            double a = Math.PI * 2 * i / 12;
            ring.add(Kit.block("yellow_concrete", sin(a) * DROP, 0.08f, cos(a) * DROP, 0.8f, 0.14f, 0.2f).rotY(a));
        }
        piles = new Bone[3];
        for (int p = 0; p < 3; p++) {
            piles[p] = bone();
            piles[p].add(Kit.block("barrel", -0.4f, 0.4f, 0, 0.75f, 0.8f, 0.75f).rotY(0.3));
            piles[p].add(Kit.block("barrel", 0.4f, 0.4f, 0.2f, 0.75f, 0.8f, 0.75f).rotY(1.1));
            piles[p].add(Kit.block("barrel", 0, 1.15f, 0.1f, 0.7f, 0.75f, 0.7f).rotY(0.7));
            piles[p].add(Kit.block("red_concrete", 0, 1.15f, 0.1f, 0.76f, 0.16f, 0.76f).rotY(0.7));
        }
        held = keg();
        loose = keg();
    }

    private Bone keg() {
        Bone keg = bone();
        keg.add(Kit.block("barrel", 0, 0, 0, 0.7f, 0.8f, 0.7f));
        keg.add(Kit.block("red_concrete", 0, 0, 0, 0.74f, 0.18f, 0.74f));
        keg.add(Kit.block("redstone_block", 0, 0.5f, 0, 0.14f, 0.24f, 0.14f));
        return keg;
    }

    // ---- moves ----

    @Override
    protected void aimed(Act act) {
        switch (act.kind) {
            case "tongue" -> {
                Actor who = quarry();
                act.yaw = Kit.angle(who.pos.x - x, who.pos.z - z);
                act.spots = new float[][]{{x, z}};
            }
            case "flop" -> act.spots = new float[][]{{x, z}, inside(act.aim[0], act.aim[1], 3)};
            default -> act.spots = new float[][]{{x, z}};
        }
    }

    private float[] leapt(Act act, float u) {
        float k = smooth((u - 0.9f) / 0.8f);
        return new float[]{lerp(act.spots[0][0], act.spots[1][0], k), lerp(act.spots[0][1], act.spots[1][1], k)};
    }

    /** How far out the tip of the tongue is. */
    private float licked(float u) {
        return 2 + 9.5f * clamp01((u - 0.95f) / 0.25f);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        float sx = act.spots[0][0], sz = act.spots[0][1];
        switch (act.kind) {
            case "tongue" -> {
                if (u >= 1.0f && u < 1.38f) {
                    hits.add(strip(sx, sz, act.yaw, 1.8f * size, licked(u) * size, 1.3f, -1, 1.4f));
                }
            }
            case "flop" -> {
                float[] end = act.spots[1];
                if (during(act, t, 1.7f, 1.85f)) hits.add(new Hit.Circle(end[0], end[1], 3.2f * size, -1, 3));
                if (u >= 1.8f && u < 2.55f) {
                    hits.add(new Hit.Ring(end[0], end[1], 3.2f * size + 7.8f * (u - 1.8f), 0.9f, -1, 0.5f));
                }
            }
            case "belch" -> {
                if (u >= 1.4f && u < 2.4f) {
                    hits.add(wedge(sx, sz, act.yaw, 0.6f, 2 * size, 9 * size, 1.5f, 2.6f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "tongue" -> {
                if (moment(act, t, 0.95f)) sound(f, "entity.frog.tongue", x, z, 3f, 0.5f);
                if (u >= 1.0f && u < 1.38f) {
                    float[] tip = local(x, z, act.yaw, 0, licked(u) * size);
                    burst(f, "SPLASH", tip[0], 0.6f, tip[1], 10, 0.5f);
                }
            }
            case "flop" -> {
                float[] c = leapt(act, u);
                x = c[0];
                z = c[1];
                if (moment(act, t, 0.9f)) sound(f, "entity.frog.long_jump", x, z, 3f, 0.5f);
                if (moment(act, t, 1.7f)) {
                    sound(f, "entity.generic.explode", x, z, 3f, 0.5f);
                    burst(f, "LARGE_SMOKE", x, 0.4f, z, 50, 2.4f);
                    burst(f, "LAVA", x, 0.3f, z, 30, 2f);
                }
            }
            case "belch" -> {
                if (moment(act, t, 0.5f)) {
                    f.notice("It's filling its bellows - duck!", 0xFFB030);
                    sound(f, "entity.warden.sonic_charge", x, z, 3f, 0.5f);
                }
                if (moment(act, t, 1.4f)) sound(f, "entity.ender_dragon.growl", x, z, 3f, 0.5f);
                if (u >= 1.4f && u < 2.4f) {
                    for (int i = -2; i <= 2; i++) {
                        float a = act.yaw + i * 0.27f;
                        float d = (2.4f + ((t + i * 3 + 20) % 8) * 0.85f) * size;
                        burst(f, "FLAME", x + sin(a) * d, 2.1f, z + cos(a) * d, 4, 0.2f);
                        burst(f, "CAMPFIRE_COSY_SMOKE", x + sin(a) * d, 2.3f, z + cos(a) * d, 1, 0.3f);
                    }
                    float[] mid = local(x, z, act.yaw, 0, 6 * size);
                    f.push(mid[0], mid[1], 3, sin(act.yaw) * 0.04f, 0, cos(act.yaw) * 0.04f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: feed it ----

    @Override
    protected void begin(Act act, int t, Frame f) {
        Actor who = stage.target;
        home = Kit.angle(who.pos.x - x, who.pos.z - z);
        float[] mouth = inside(x + sin(home) * 3.2f * size, z + cos(home) * 3.2f * size, 1);
        drop[0] = mouth[0];
        drop[1] = mouth[1];
        float best = -1, turn = 0;
        float offset = stage.random.nextFloat() * Kit.TAU;
        for (int i = 0; i < 24; i++) {
            float a = offset + Kit.TAU * i / 72;
            float nearest = 99;
            for (int p = 0; p < 3; p++) {
                float b = a + Kit.TAU * p / 3;
                float hx = sin(b) * HEAP_OUT, hz = cos(b) * HEAP_OUT;
                // Clear of you, of the toad and of its mouth
                nearest = Math.min(nearest, Math.min(far(hx, hz, who.pos.x, who.pos.z),
                        Math.min(far(hx, hz, x, z), far(hx, hz, drop[0], drop[1]) + 1)));
            }
            if (nearest > best) {
                best = nearest;
                turn = a;
            }
        }
        for (int p = 0; p < 3; p++) {
            float a = turn + Kit.TAU * p / 3;
            heaps[p][0] = sin(a) * HEAP_OUT;
            heaps[p][1] = cos(a) * HEAP_OUT;
        }
        needed = Math.round(stage.option("kegs"));
        fuse = Math.round(stage.option("fuse-ticks"));
        fed = 0;
        fedAt = -100;
        carrier = null;
        bangAt = -1;
        lashAt = -1;
        nextLash = act.go + seconds(1.0f) + 16;
    }

    private Actor holder() {
        if (carrier == null) return null;
        for (Actor actor : stage.actors) {
            if (actor.id.equals(carrier)) return actor;
        }
        return null;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Actor who = holder();
        if (carrier != null && who == null) carrier = null;
        if (carrier == null && t >= act.go + 12 && t >= bangAt && t >= fedAt + 10) {
            for (Actor actor : stage.actors) {
                for (float[] heap : heaps) {
                    if (carrier != null || actor.distanceXZ(heap[0], heap[1]) > 1.4f) continue;
                    carrier = actor.id;
                    who = actor;
                    picked = t;
                    sound(f, "entity.tnt.primed", heap[0], heap[1], 2.5f, 1.1f);
                    f.notice("Keg lit! Get it to the yellow ring", 0xFFD060);
                }
            }
        }
        if (who != null) {
            int left = picked + fuse - t;
            if (who.distanceXZ(drop[0], drop[1]) <= DROP) {
                fed++;
                fedAt = t;
                carrier = null;
                stage.release(who);
                sound(f, "entity.generic.eat", x, z, 3f, 0.5f);
                burst(f, "LARGE_SMOKE", drop[0], 1.5f, drop[1], 20, 0.8f);
                if (fed < needed) f.notice(fed + " of " + needed + " swallowed", 0x60FF80);
            } else if (left <= SLIP) {
                // Too slow: it slips from your hands, and you have a second to get away from it
                fallen[0] = who.pos.x;
                fallen[1] = who.pos.z;
                carrier = null;
                bangAt = t + SLIP;
                book(bangAt, 4, new Hit.Circle(fallen[0], fallen[1], 2.5f, -1, 3));
                sound(f, "entity.item.break", fallen[0], fallen[1], 3f, 0.6f);
                brand(f, fallen[0], fallen[1], 2);
                f.notice("Dropped it - run!", 0xFF4040);
            } else {
                int beat = left > 50 ? 10 : left > 35 ? 6 : 3;
                if (t % beat == 0) {
                    sound(f, "block.note_block.hat", who.pos.x, who.pos.z, 2f, left > 35 ? 1.2f : 2f);
                }
            }
            if (carrier != null && t >= nextLash && t + stage.warn() + 8 < failAt(act)) {
                // It tries to lick the keg out of your hands
                lashYaw = Kit.angle(who.pos.x - x, who.pos.z - z);
                lashAt = t + Math.max(stage.warn() + 2, seconds(1.2f));
                book(lashAt, 5, strip(x, z, lashYaw, 1.8f * size, 11.5f * size, 1.3f, -1, 1.4f));
                nextLash = lashAt + Math.max(30, ticks(60));
            }
        }
        boolean lashing = lashAt >= 0 && t <= lashAt + seconds(0.8f);
        float want = lashing ? lashYaw : home;
        yaw = wrap(yaw + Math.max(-0.3f, Math.min(0.3f, wrap(want - yaw))));
        if (lashing && t >= lashAt - seconds(1.2f)) {
            animate("tongue", lashAt - seconds(1.2f), lashAt + seconds(0.8f));
            if (t == lashAt - 4) sound(f, "entity.frog.tongue", x, z, 3f, 0.5f);
        } else if (t < fedAt + seconds(1.0f)) {
            animate("swallow", fedAt, fedAt + seconds(1.0f));
        }
    }

    @Override
    protected boolean done() {
        return needed > 0 && fed >= needed;
    }

    @Override
    protected void reel(int t, int done, Frame f) {
        if (t < done + seconds(1.0f)) play("swallow", done);
        else keep("stunned", t);
        if (t == done + seconds(0.6f)) {
            sound(f, "entity.generic.explode", x, z, 3f, 1.0f);
            burst(f, "EXPLOSION", x, 2, z, 8, 1.6f);
        }
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (me.id.equals(carrier)) return Coach.run(drop[0], drop[1], "Carry it to the yellow ring!");
        if (carrier != null) return Coach.NONE;
        int best = 0;
        float shortest = 999;
        for (int p = 0; p < 3; p++) {
            float carried = far(heaps[p][0], heaps[p][1], drop[0], drop[1]);
            float way = me.distanceXZ(heaps[p][0], heaps[p][1]) + carried;
            // A heap too far from its mouth for the fuse is no use
            if (carried > (fuse - SLIP) * 0.21f) way += 100;
            if (way < shortest) {
                shortest = way;
                best = p;
            }
        }
        return Coach.run(heaps[best][0], heaps[best][1], "Fetch a keg");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act);
        float rise = on ? smooth((t - act.go) / 12f) : 0;
        for (int p = 0; p < 3; p++) {
            if (!on) {
                f.bone(piles[p]).hide();
                continue;
            }
            put(f, piles[p], heaps[p][0], -1.6f * (1 - rise), heaps[p][1]).rotY(p * 2);
            if (t % 8 == 0 && carrier == null) dust(f, 0xFFD060, heaps[p][0], 2.3f, heaps[p][1], 3, 0.3f, 1.6f);
        }
        if (on) {
            put(f, ring, drop[0], -0.2f * (1 - rise), drop[1]);
            if (t % 8 == 4 && carrier != null) dust(f, 0xFFF060, drop[0], 0.8f, drop[1], 6, 0.7f, 1.6f);
        } else {
            f.bone(ring).hide();
        }
        Actor who = holder();
        if (on && who != null) {
            int left = picked + fuse - t;
            float y = 2.45f + who.air;
            put(f, held, who.pos.x, y, who.pos.z).rotY(t * 0.1);
            if (left > 35 || t % 4 < 2) {
                dust(f, left > 35 ? 0xFFD060 : 0xFF3020, who.pos.x, y + 0.7f, who.pos.z, 2, 0.1f, 1.4f);
            }
        } else {
            f.bone(held).hide();
        }
        int bang = bangAt - t;
        if (on && bangAt >= 0 && bang >= 0 && bang <= SLIP) {
            put(f, loose, fallen[0], 0.45f, fallen[1]).rotZ(Math.PI / 2);
            if (t % 3 == 0) burst(f, "SMOKE", fallen[0], 1.0f, fallen[1], 4, 0.2f);
            if (bang == 0) {
                sound(f, "entity.generic.explode", fallen[0], fallen[1], 3f, 1.0f);
                burst(f, "EXPLOSION", fallen[0], 0.6f, fallen[1], 5, 1.4f);
                burst(f, "LAVA", fallen[0], 0.3f, fallen[1], 30, 1.8f);
            }
        } else {
            f.bone(loose).hide();
        }
    }
}
