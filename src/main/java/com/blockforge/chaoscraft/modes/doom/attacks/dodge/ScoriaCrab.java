package com.blockforge.chaoscraft.modes.doom.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

/**
 * Crustback, the Scoria Crab. It runs sideways at you, claps its claws, hammers the floor and froths slag.
 * Its job: get it to walk over a geyser vent just as the vent blows, which throws it on its back.
 */
final class ScoriaCrab extends DoomFiend {
    private static final float VENT_REACH = 2.4f;
    private static final float VENT_BLOW = 2.0f;

    private final float[][] vents = new float[3][2];
    private int first, period, blows, lure;
    private boolean flipped;
    private float crawl;
    private Bone[] rims, plumes, rocks;
    private final float[][] rockAt = new float[2][];
    private final int[] rockLands = new int[2];
    private int rock;

    @Override
    public String model() {
        return "cc_do_scoria_crab";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("scuttle", 1.0f, 2.6f), new Move("snap", 1.2f, 2.4f),
                new Move("slam", 1.2f, 2.6f), new Move("froth", 1.4f, 3.0f));
    }

    @Override
    protected float reach(String kind) {
        return switch (kind) {
            case "snap" -> 4;
            case "slam" -> 3.5f;
            default -> 6;
        };
    }

    @Override
    protected float jobSeconds() {
        // Time for four blows, whatever the settings: the crab is slow to get across the yard
        float four = stage.warn() + 46 + 4 * Math.max(stage.warn() + 20, ticks(stage.option("vent-every")));
        return four * speed / 20f;
    }

    @Override
    protected String task() {
        return "Lure the crab onto a vent as it blows!";
    }

    @Override
    protected boolean watches() {
        return false;
    }

    @Override
    protected void blocks() {
        rims = new Bone[3];
        plumes = new Bone[3];
        for (int v = 0; v < 3; v++) {
            rims[v] = bone();
            for (int i = 0; i < 10; i++) {
                double a = Math.PI * 2 * i / 10;
                rims[v].add(Kit.block("blackstone", sin(a) * 1.7f, 0.2f, cos(a) * 1.7f, 0.9f, 0.4f, 0.5f).rotY(a));
            }
            rims[v].add(Kit.block("magma_block", 0, 0.06f, 0, 2.6f, 0.1f, 2.6f));
            plumes[v] = bone();
            plumes[v].add(Kit.block("orange_stained_glass", 0, 0.5f, 0, 1.6f, 1, 1.6f));
            plumes[v].add(Kit.block("yellow_stained_glass", 0, 1.3f, 0, 1.0f, 0.8f, 1.0f));
            plumes[v].add(Kit.block("shroomlight", 0, 0.4f, 0, 0.8f, 0.8f, 0.8f));
        }
        rocks = new Bone[2];
        for (int i = 0; i < 2; i++) {
            rocks[i] = bone();
            rocks[i].add(Kit.block("basalt", 0, 0, 0, 1.3f, 1.1f, 1.3f).rotY(0.5));
            rocks[i].add(Kit.block("magma_block", 0.2f, 0.45f, -0.2f, 0.7f, 0.6f, 0.7f).rotY(1.1));
        }
    }

    // ---- moves ----

    @Override
    protected void aimed(Act act) {
        switch (act.kind) {
            case "scuttle" -> {
                float dx = act.aim[0] - x, dz = act.aim[1] - z;
                float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
                float[] end = inside(act.aim[0] + dx / length * 3, act.aim[1] + dz / length * 3, 1.5f);
                act.spots = new float[][]{{x, z}, end};
                // It turns its side to you and runs that way
                act.yaw = wrap(Kit.angle(end[0] - x, end[1] - z) + (act.variant == 0 ? Kit.PI / 2 : -Kit.PI / 2));
            }
            case "froth" -> {
                float[] left = local(act.aim[0], act.aim[1], act.yaw, -3.2f, 0);
                float[] right = local(act.aim[0], act.aim[1], act.yaw, 3.2f, 0);
                act.spots = new float[][]{act.aim.clone(), left, right};
            }
            default -> act.spots = new float[][]{{x, z}};
        }
    }

    private float[] scuttled(Act act, float u) {
        float k = smooth((u - 1.0f) / 0.9f);
        return new float[]{lerp(act.spots[0][0], act.spots[1][0], k), lerp(act.spots[0][1], act.spots[1][1], k)};
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        if (act.kind.equals("job")) return;
        float sx = act.spots[0][0], sz = act.spots[0][1];
        switch (act.kind) {
            case "scuttle" -> {
                if (u >= 1.0f && u < 1.95f) {
                    float[] c = scuttled(act, u);
                    hits.add(new Hit.Circle(c[0], c[1], 1.8f * size, -1, 2.5f));
                }
            }
            case "snap" -> {
                if (during(act, t, 1.2f, 1.35f)) {
                    hits.add(wedge(sx, sz, act.yaw, 1.75f, 2.4f * size, 5.5f * size, -1, 2.5f));
                }
            }
            case "slam" -> {
                float[] c = local(sx, sz, act.yaw, 0, 3 * size);
                if (during(act, t, 1.2f, 1.35f)) hits.add(new Hit.Circle(c[0], c[1], 2.6f * size, -1, 3));
                if (u >= 1.3f && u < 2.4f) {
                    hits.add(new Hit.Ring(c[0], c[1], 2.6f + 6.7f * (u - 1.3f), 0.9f, -1, 0.5f));
                }
            }
            case "froth" -> {
                // Full size from the start, so what is outlined is what burns
                if (u >= 1.4f && u < 2.6f) {
                    for (float[] s : act.spots) hits.add(new Hit.Circle(s[0], s[1], 2.4f * size, -1, 0.6f));
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "scuttle" -> {
                float[] c = scuttled(act, u);
                x = c[0];
                z = c[1];
                if (u >= 1.0f && u < 1.9f && t % 2 == 0) {
                    burst(f, "LAVA", x, 0.3f, z, 6, 1.2f);
                    sound(f, "block.basalt.step", x, z, 1.5f, 0.6f);
                }
            }
            case "snap" -> {
                if (moment(act, t, 1.2f)) {
                    sound(f, "block.anvil.land", x, z, 1.5f, 1.4f);
                    for (int i = -6; i <= 6; i++) {
                        float a = act.yaw + i * 0.27f;
                        burst(f, "FLAME", x + sin(a) * 4, 1, z + cos(a) * 4, 4, 0.4f);
                    }
                }
            }
            case "slam" -> {
                if (moment(act, t, 1.2f)) {
                    float[] c = local(x, z, act.yaw, 0, 3 * size);
                    sound(f, "entity.generic.explode", c[0], c[1], 1.5f, 0.8f);
                    burst(f, "LAVA", c[0], 0.3f, c[1], 40, 1.8f);
                }
            }
            case "froth" -> {
                if (moment(act, t, 1.4f)) sound(f, "entity.llama.spit", x, z, 2f, 0.5f);
                if (u >= 1.4f && u < 2.6f && t % 4 == 0) {
                    for (float[] s : act.spots) burst(f, "LAVA", s[0], 0.2f, s[1], 5, 0.9f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the job: throw it on its back ----

    @Override
    protected void begin(Act act, int t, Frame f) {
        Actor who = stage.target;
        float best = -1, turn = 0;
        float offset = stage.random.nextFloat() * Kit.TAU;
        for (int i = 0; i < 12; i++) {
            float a = offset + Kit.TAU * i / 36;
            float nearest = 99;
            for (int v = 0; v < 3; v++) {
                float b = a + Kit.TAU * v / 3;
                nearest = Math.min(nearest, far(sin(b) * 4.5f, cos(b) * 4.5f, who.pos.x, who.pos.z));
            }
            if (nearest > best) {
                best = nearest;
                turn = a;
            }
        }
        for (int v = 0; v < 3; v++) {
            float a = turn + Kit.TAU * v / 3;
            vents[v][0] = sin(a) * 4.5f;
            vents[v][1] = cos(a) * 4.5f;
        }
        crawl = stage.option("crawl-speed") * speed;
        period = Math.max(stage.warn() + 20, ticks(stage.option("vent-every")));
        first = act.go + stage.warn() + 16;
        blows = 0;
        lure = -1;
        flipped = false;
        for (int n = 0; first + n * period < failAt(act) - seconds(1); n++) {
            int at = first + n * period;
            float[] v = vents[n % 3];
            book(at, 6, new Hit.Circle(v[0], v[1], VENT_BLOW, -1, 6));
            for (int k = 0; k < 12; k++) book(at + 4 + k, 1, new Hit.Ring(v[0], v[1], 2.0f + 0.55f * k, 0.9f, -1, 0.5f));
            blows++;
        }
    }

    /** Which blow comes next at a tick, or -1 when there are no more. */
    private int next(int t) {
        for (int n = 0; n < blows; n++) {
            if (first + n * period >= t) return n;
        }
        return -1;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        Actor who = stage.target;
        float away = far(x, z, who.pos.x, who.pos.z);
        boolean walking = away > 3.5f && t >= act.go + seconds(0.5f);
        if (walking) {
            float step = Math.min(crawl, away - 3.5f);
            x += (who.pos.x - x) / away * step;
            z += (who.pos.z - z) / away * step;
            // Crabs walk side on
            float want = wrap(Kit.angle(who.pos.x - x, who.pos.z - z) + Kit.PI / 2);
            yaw = wrap(yaw + Math.max(-0.2f, Math.min(0.2f, wrap(want - yaw))));
            if (t % 6 == 0) sound(f, "block.basalt.step", x, z, 1.4f, 0.7f);
        } else {
            face(who.pos.x, who.pos.z, 0.12f);
        }
        animate(walking ? "walk" : "idle", t, t + 1);
        int n = next(t);
        if (n >= 0 && first + n * period == t) {
            float[] v = vents[n % 3];
            sound(f, "block.lava.extinguish", v[0], v[1], 2.5f, 0.6f);
            sound(f, "entity.generic.explode", v[0], v[1], 1.5f, 1.3f);
            burst(f, "FLAME", v[0], 1, v[1], 60, 1.2f);
            burst(f, "LAVA", v[0], 0.5f, v[1], 30, 1.4f);
            flipped = far(x, z, v[0], v[1]) <= VENT_REACH;
            // What the vent throws up comes down where you stood
            float[] spot = inside(who.pos.x, who.pos.z, 0.5f);
            rockAt[rock] = spot;
            rockLands[rock] = t + stage.warn() + 6;
            book(rockLands[rock], 3, new Hit.Circle(spot[0], spot[1], 1.5f, -1, 3));
            rock = 1 - rock;
        }
    }

    @Override
    protected boolean done() {
        return flipped;
    }

    @Override
    protected void reel(int t, int done, Frame f) {
        if (t < done + seconds(0.6f)) play("flip", done);
        else keep("stunned", t);
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        int n = next(t);
        // Stay put while a blow's ring is still on its way out, so it can be hopped
        if (t > first && blows > 0 && (t - first) % period < 18) return Coach.NONE;
        if (n < 0) return Coach.NONE;
        // Go for the first blow it can be got to in time for, and stick with that one
        if (lure < n) {
            lure = n;
            while (lure < blows - 1
                    && (far(x, z, vents[lure % 3][0], vents[lure % 3][1]) - 1.5f) / crawl + 30 > first + lure * period - t) {
                lure++;
            }
        }
        float[] v = vents[lure % 3];
        float dx = v[0] - x, dz = v[1] - z;
        float length = (float) Math.hypot(dx, dz);
        if (length < 1.2f) return Coach.go(me.pos.x, me.pos.z, "Hold it there!");
        float[] stand = inside(v[0] + dx / length * 4, v[1] + dz / length * 4, 0.8f);
        return Coach.run(stand[0], stand[1], "Get the vent between you!");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        boolean on = act.kind.equals("job") && act.set && t >= act.go && t < failAt(act);
        int n = on && !flipped ? next(t) : -1;
        for (int v = 0; v < 3; v++) {
            if (!on) {
                f.bone(rims[v]).hide();
                f.bone(plumes[v]).hide();
                continue;
            }
            float rise = smooth((t - act.go) / 10f);
            put(f, rims[v], vents[v][0], -0.5f * (1 - rise), vents[v][1]);
            float up = 0;
            if (n >= 0 && n % 3 == v) {
                int left = first + n * period - t;
                if (left < 30) {
                    up = 0.15f + 0.25f * (1 - left / 30f);
                    if (t % 3 == 0) {
                        burst(f, "LARGE_SMOKE", vents[v][0], 0.4f, vents[v][1], 4, 0.6f);
                        sound(f, "block.lava.pop", vents[v][0], vents[v][1], 1.5f, 1.4f - left / 40f);
                    }
                }
                dust(f, 0xFFC020, vents[v][0], 2.2f, vents[v][1], 2, 0.2f, 1.6f);
            }
            for (int m = 0; m < blows; m++) {
                int since = t - (first + m * period);
                if (m % 3 == v && since >= 0 && since < 14) up = 3.2f * (1 - since / 16f);
            }
            if (up > 0) put(f, plumes[v], vents[v][0], 0, vents[v][1]).scale(1, up, 1);
            else f.bone(plumes[v]).hide();
        }
        for (int i = 0; i < 2; i++) {
            int left = rockLands[i] - t;
            if (rockAt[i] == null || left < 0 || left > 20 || flipped) {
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
