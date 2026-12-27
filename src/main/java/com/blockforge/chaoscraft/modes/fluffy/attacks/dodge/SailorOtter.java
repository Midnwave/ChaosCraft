package com.blockforge.chaoscraft.modes.fluffy.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Captain Pebblepaws. Belly slides across the yard, tail slaps that send walls of water with a gap in
 * each, and pebbles juggled onto marked spots. Then "catch!": punch his clams straight back at him.
 */
public class SailorOtter extends PetBoss {
    private static final float[] SLAPS = {1.2f, 2.2f}, LANDS = {1.6f, 2.2f, 2.8f};
    private static final int CATCHES = 3;

    private Bone[] walls, gaps, shadows, pebbles;
    private Bone track, shell, mark;
    private Bone[] ripple;

    private Tasks.Volley clam;
    private Vector3f spot;
    private int launch, caught;
    private Actor striker;

    @Override
    public String model() {
        return "cc_fl_otter";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("slide", 1.2f, 3.0f), new Move("slap", 1.2f, 3.6f), new Move("juggle", 1.6f, 3.4f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Catch! Punch three clams straight back at the Captain";
    }

    @Override
    protected String stepSound() {
        return "block.wet_grass.step";
    }

    @Override
    protected void blocks() {
        track = stripBone("light_blue_stained_glass");
        walls = new Bone[4];
        for (int i = 0; i < walls.length; i++) {
            walls[i] = prop();
            FluffyShapes.add(walls[i], "light_blue_stained_glass", 0, 0.75f, 0.5f, 0.6f, 1.5f, 1);
            FluffyShapes.add(walls[i], "white_wool", 0, 1.55f, 0.5f, 0.7f, 0.2f, 1);
        }
        gaps = new Bone[]{stripBone("lime_stained_glass"), stripBone("yellow_stained_glass")};
        shadows = new Bone[3];
        pebbles = new Bone[3];
        for (int i = 0; i < 3; i++) {
            shadows[i] = discBone("gray_concrete_powder");
            pebbles[i] = prop();
            FluffyShapes.ball(pebbles[i], i % 2 == 0 ? "stone" : "andesite", 0, 0.8f, 0, 0.8f);
        }
        ripple = new Bone[]{ringBone("light_blue_wool"), ringBone("light_blue_wool")};
        shell = prop();
        FluffyShapes.disc(shell, "pink_terracotta", 0, -0.22f, 0, 0.75f, 0.3f);
        FluffyShapes.disc(shell, "pink_concrete", 0, 0.22f, 0, 0.75f, 0.3f);
        FluffyShapes.ball(shell, "sea_lantern", 0, 0, 0.55f, 0.24f);
        mark = discBone("pink_stained_glass");
    }

    @Override
    protected void aim(Act act) {
        switch (act.kind) {
            case "slide" -> {
                Vector3f end = within(ahead(act.origin, act.yaw, Math.min(13, flat(act.origin, act.aim) + 5)), 9.5f);
                act.v[0] = end.x;
                act.v[1] = end.z;
            }
            case "slap" -> {
                // The first gap is beside you, on whichever side has more room; the second is back near the middle
                float far = flat(act.origin, act.aim);
                Vector3f right = local(act.origin, act.yaw, 2.8f, far), left = local(act.origin, act.yaw, -2.8f, far);
                float side = right.lengthSquared() < left.lengthSquared() ? 1 : -1;
                act.v[0] = side * 2.8f;
                act.v[1] = side * 0.3f;
            }
            case "juggle" -> {
                float side = stage.random.nextBoolean() ? 2.8f : -2.8f;
                float[] off = {0, side, -side};
                for (int i = 0; i < 3; i++) {
                    Vector3f at = within(local(act.aim, act.yaw, off[i], 0), YARD - 1);
                    act.v[i * 2] = at.x;
                    act.v[i * 2 + 1] = at.z;
                }
            }
            default -> {}
        }
    }

    private Vector3f sliding(Act act, float u) {
        float k = clamp01((u - 1.2f) / 0.8f);
        return new Vector3f(lerp(act.origin.x, act.v[0], k), 0, lerp(act.origin.z, act.v[1], k));
    }

    private static float travel(float u, float from) {
        return 1.5f + 11 * (u - from);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "slide" -> {
                if (during(act, t, 1.2f, 2.05f)) {
                    Vector3f a = sliding(act, u - speed / 20), b = sliding(act, u);
                    hits.add(new Hit.Lane(a.x, a.z, b.x, b.z, 2.6f, 0, 2.2f));
                }
            }
            case "slap" -> {
                for (int w = 0; w < 2; w++) {
                    if (u < SLAPS[w] - 1e-3f || u > SLAPS[w] + 1.25f) continue;
                    float d = travel(u, SLAPS[w]), g = act.v[w];
                    hits.add(wall(act, -8, g - 1.3f, d));
                    hits.add(wall(act, g + 1.3f, 8, d));
                }
            }
            case "juggle" -> {
                for (int i = 0; i < 3; i++) {
                    if (during(act, t, LANDS[i], LANDS[i] + 0.2f)) {
                        hits.add(new Hit.Circle(act.v[i * 2], act.v[i * 2 + 1], 1.5f, 0, 2.4f));
                    }
                }
            }
            case "job" -> {
                if (clam != null && !clam.returning() && spot != null) {
                    int land = launch + flight();
                    if (t >= land && t < land + 3) hits.add(new Hit.Circle(spot.x, spot.z, 1.8f, 0, 2.4f));
                }
                for (float from = 2.5f; from <= u; from += 2.4f) {
                    if (u < from + 1.6f) hits.add(new Hit.Ring(0, 0, 1 + 7 * (u - from), 0.5f, 0, 0.55f));
                }
            }
            default -> {}
        }
    }

    private static Hit.Lane wall(Act act, float from, float to, float forward) {
        Vector3f a = local(act.origin, act.yaw, from, forward), b = local(act.origin, act.yaw, to, forward);
        return new Hit.Lane(a.x, a.z, b.x, b.z, 0.7f, 0, 1.6f);
    }

    private int flight() {
        return Math.max(16, Math.round(42 / speed));
    }

    @Override
    protected boolean meet(Hit hit) {
        return spot != null && hit instanceof Hit.Circle c && c.x() == spot.x && c.z() == spot.z;
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "slide" -> {
                pos.set(sliding(act, u));
                if (moment(act, t, 0.5f)) f.sound("entity.dolphin.play", pos.x, 2, pos.z, 4f, 0.8f);
                if (moment(act, t, 1.2f)) f.sound("entity.dolphin.splash", pos.x, 1, pos.z, 4f, 1f);
                if (u >= 1.2f && u < 2.05f) f.particle("SPLASH", pos.x, 0.3f, pos.z, 20, 1.2f);
            }
            case "slap" -> {
                for (int w = 0; w < 2; w++) {
                    if (moment(act, t, SLAPS[w])) {
                        Vector3f tail = ahead(pos, act.yaw, 1.6f);
                        f.sound("entity.generic.splash", tail.x, 0, tail.z, 4f, 0.7f);
                        f.particle("SPLASH", tail.x, 0.4f, tail.z, 40, 1.4f);
                    }
                }
                if (moment(act, t, 0.4f)) f.sound("entity.dolphin.ambient", pos.x, 2, pos.z, 4f, 0.7f);
            }
            case "juggle" -> {
                if (moment(act, t, 0.4f)) f.sound("block.stone.hit", pos.x, 3, pos.z, 3f, 1.6f);
                for (int i = 0; i < 3; i++) {
                    if (moment(act, t, LANDS[i] - 0.6f)) f.sound("entity.snowball.throw", pos.x, 4, pos.z, 3f, 0.7f);
                    if (moment(act, t, LANDS[i])) {
                        f.sound("block.stone.break", act.v[i * 2], 0, act.v[i * 2 + 1], 3f, 0.8f);
                        f.particle("POOF", act.v[i * 2], 0.4f, act.v[i * 2 + 1], 14, 1);
                    }
                }
            }
            default -> {}
        }
    }

    @Override
    protected void begin(Act act, Frame f) {
        clam = null;
        spot = null;
        caught = 0;
        launch = act.go + ticks(1.1f);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (clam == null) {
            if (t == launch - ticks(0.5f)) {
                // Wind up: the clam will come down a short run from where you are now
                float way = stage.random.nextFloat() * 2 * PI;
                Vector3f from = new Vector3f(stage.target.pos.x, 0, stage.target.pos.z);
                Vector3f at = within(ahead(from, way, 4.5f), 8);
                for (int i = 0; i < 8 && (flat(at, from) < 4 || at.length() < 4); i++) {
                    at = within(ahead(from, way + i * PI / 4, 4.5f), 8);
                }
                spot = at;
                animate("toss", t);
                f.sound("entity.dolphin.play", 0, 2, 0, 4f, 1.2f);
            }
            if (t >= launch && spot != null) {
                clam = new Tasks.Volley(0, 2.8f, 0, spot.x, spot.z, t, flight(), 0);
                launch = t;
                f.sound("entity.snowball.throw", 0, 3, 0, 4f, 0.5f);
                replan();
            }
        }
        if (t == launch + ticks(0.6f)) animate(null, t);
        if (clam == null) return;
        int before = clam.returned();
        if (clam.update(f, t)) {
            f.sound("entity.generic.splash", spot.x, 0, spot.z, 4f, 1f);
            f.particle("SPLASH", spot.x, 0.5f, spot.z, 40, 1.6f);
            next(t);
        } else if (clam.returned() > before) {
            caught++;
            if (striker != null) stage.release(striker);
            f.sound("block.note_block.bell", 0, 3, 0, 4f, 0.9f + caught * 0.3f);
            f.particle("CRIT", 0, 3, 0, 24, 1);
            next(t);
        } else if (u > 0 && t % 2 == 0) {
            float[] at = clam.at(t);
            f.particle(clam.returning() ? "HAPPY_VILLAGER" : "BUBBLE_POP", at[0], at[1], at[2], 3, 0.2f);
        }
    }

    private void next(int t) {
        clam = null;
        spot = null;
        launch = t + ticks(0.9f);
        replan();
    }

    @Override
    protected boolean done() {
        return caught >= CATCHES;
    }

    @Override
    protected void struck(String id, Actor by) {
        if (clam != null && id.equals(Tasks.Volley.ID) && clam.strike(now)) {
            striker = by;
            replan();
        }
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (spot == null) return Coach.NONE;
        if (clam == null) return Coach.run(spot.x, spot.z, "Get under it!").lookingAt(0, 0);
        return clam.coach(me, t, "Punch it back!");
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = seconds(act, t);
        if (!act.set || t < act.commit) return;
        switch (act.kind) {
            case "slide" -> {
                if (u < 2.05f) {
                    Vector3f end = new Vector3f(act.v[0], 0, act.v[1]);
                    strip(f, track, act.origin, act.yaw, 0, flat(act.origin, end) + 1, 2.6f);
                }
            }
            case "slap" -> {
                int n = 0;
                for (int w = 0; w < 2; w++) {
                    float g = act.v[w];
                    if (u < SLAPS[w] + 1.25f && (w == 0 || u >= SLAPS[0])) {
                        Vector3f start = local(act.origin, act.yaw, g, 0);
                        strip(f, gaps[w], start, act.yaw, 1.5f, flat(act.origin, act.aim) + 4, 1.3f);
                    }
                    if (u >= SLAPS[w] && u <= SLAPS[w] + 1.25f) {
                        float d = travel(u, SLAPS[w]);
                        water(f, walls[n++], act, -8, g - 1.3f, d);
                        water(f, walls[n++], act, g + 1.3f, 8, d);
                    }
                }
            }
            case "juggle" -> {
                for (int i = 0; i < 3; i++) {
                    float left = LANDS[i] - u;
                    if (left > -0.2f) disc(f, shadows[i], act.v[i * 2], act.v[i * 2 + 1], 1.5f);
                    if (left > -0.2f && left < 0.6f) {
                        put(f, pebbles[i]).at(act.v[i * 2], Math.max(0, left) * 14, act.v[i * 2 + 1]).rotY(u * 4);
                    }
                }
            }
            case "job" -> {
                if (t < act.go || finished(act) || t >= failAt(act)) return;
                int i = 0;
                for (float from = 2.5f; from <= u; from += 2.4f) {
                    if (u < from + 1.6f && i < ripple.length) ring(f, ripple[i++], 0, 0, 1 + 7 * (u - from));
                }
                if (spot != null && (clam == null || !clam.returning())) disc(f, mark, spot.x, spot.z, 1.8f);
                if (clam != null) {
                    float[] at = clam.at(t);
                    put(f, shell).at(at[0], at[1], at[2]).rotY(t * 0.5f);
                }
            }
            default -> {}
        }
    }

    private void water(Frame f, Bone bone, Act act, float from, float to, float forward) {
        Vector3f a = local(act.origin, act.yaw, from, forward), b = local(act.origin, act.yaw, to, forward);
        put(f, bone).at(a.x, 0, a.z).rotY(heading(a, b)).scale(1, 1, flat(a, b));
    }
}
