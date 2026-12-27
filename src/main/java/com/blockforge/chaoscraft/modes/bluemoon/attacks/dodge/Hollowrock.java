package com.blockforge.chaoscraft.modes.bluemoon.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A walking boulder with a cave of crystal in its chest. It slams both fists and splits the crust, stamps
 * the floor up in a chequer, and throws its chest open so its light catches everything that is not behind
 * a boulder. It is opened up by smashing the crystals it grows round the yard.
 */
final class Hollowrock extends MoonFiend {
    private static final float ROCKS = 5.5f, CRYSTALS = 7f, TILE = 2.3f;

    private final Bone[] rocks = new Bone[3];
    private Bone[] crystals, shards;
    private Tasks.WeakPoints points;
    private final float[][] where = new float[4][2];
    private final int[] left = new int[4];
    private int count, blows, round;
    private String[] names;

    @Override public String model() { return "cc_bm_geode"; }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("slam", 1.3f, 2.8f), new Move("flare", 2.4f, 3.8f), new Move("quake", 1.1f, 2.8f));
    }

    @Override protected float jobSeconds() {
        return 6 + Math.round(stage.option("crystals")) * (2 + 0.55f * Math.round(stage.option("blows")));
    }

    @Override protected String task() { return "Smash the crystals it is feeding on"; }

    @Override
    public boolean givesCover(Bone bone) {
        return bone == rocks[0] || bone == rocks[1] || bone == rocks[2];
    }

    @Override
    protected int[] loopCount() {
        return new int[]{3, 1, 0, 3};
    }

    @Override
    protected int[] stripCount() {
        return new int[]{14, 0, 0, 0};
    }

    @Override
    protected void blocks() {
        count = Math.round(stage.option("crystals"));
        blows = Math.round(stage.option("blows"));
        for (int i = 0; i < rocks.length; i++) {
            Bone r = rocks[i] = bone();
            r.add(Lunar.box("stone", 0, 1.35f, 0, 2.5f, 2.7f, 2.3f));
            r.add(Lunar.box("andesite", 0.3f, 0.7f, 0.2f, 2.6f, 1.4f, 2.2f).rotY(PI / 8));
            r.add(Lunar.box("tuff", -0.2f, 2.5f, -0.1f, 1.7f, 0.8f, 1.6f).rotY(PI / 4));
        }
        crystals = new Bone[count];
        names = new String[count];
        for (int i = 0; i < count; i++) {
            Bone c = crystals[i] = bone();
            c.add(Lunar.box("amethyst_block", 0, 0.7f, 0, 0.6f, 1.4f, 0.6f).rotY(PI / 4));
            c.add(Lunar.box("purple_stained_glass", 0, 1.3f, 0, 0.42f, 0.9f, 0.42f));
            c.add(Lunar.box("amethyst_block", 0.45f, 0.4f, 0.1f, 0.34f, 0.9f, 0.34f).rotZ(-0.4));
            c.add(Lunar.box("amethyst_block", -0.4f, 0.35f, -0.2f, 0.3f, 0.8f, 0.3f).rotZ(0.45));
        }
        shards = new Bone[12];
        for (int i = 0; i < shards.length; i++) {
            shards[i] = Lunar.spike(bone(), "amethyst_block", "purple_stained_glass", 0, 0, 1.7f, 0.8f);
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "job", "flare" -> new Vector3f();
            default -> beside(5);
        };
    }

    private Vector3f fists(Act act) {
        return ahead(act.origin, act.yaw, 2.4f * size);
    }

    private static float crack(Act act, int i) {
        return act.yaw + (i - 1) * 0.38f;
    }

    /** Where a boulder stands during a flare: none of them straight in front. */
    private static Vector3f rock(Act act, int i) {
        float a = act.yaw + PI / 3 + TAU * i / 3;
        return new Vector3f(act.origin.x + sin(a) * ROCKS, 0, act.origin.z + cos(a) * ROCKS);
    }

    private Vector3f shelter(Act act, int i) {
        Vector3f r = rock(act, i);
        return ahead(r, heading(act.origin, r), 1.8f);
    }

    /** The {@code k}th square of a chequer round the aim; null when this wave leaves it alone. */
    private static Vector3f tile(Act act, int k, int wave) {
        int i = k % 5 - 2, j = k / 5 - 2;
        if (((i + j) & 1) != wave) return null;
        float x = act.aim.x + i * TILE, z = act.aim.z + j * TILE;
        return Math.hypot(x, z) > YARD + 0.8f ? null : new Vector3f(x, 0, z);
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "slam" -> {
                Vector3f fists = fists(act);
                if (during(act, t, 1.3f, 1.45f)) hits.add(spotHit(fists.x, fists.z, 3.2f));
                if (during(act, t, 1.8f, 1.95f)) {
                    for (int i = 0; i < 3; i++) {
                        hits.add(lane(fists, crack(act, i), 1, Math.max(1.5f, reach(fists, crack(act, i), YARD)), 1.2f));
                    }
                }
            }
            case "flare" -> {
                if (during(act, t, 2.4f, 2.55f)) {
                    hits.add(new Hit.Gaze(new Vector3f(act.origin.x, 3.2f * size, act.origin.z), 0, 0, YARD + 2));
                }
            }
            case "quake" -> {
                for (int wave = 0; wave < 2; wave++) {
                    float at = wave == 0 ? 1.1f : 1.9f;
                    if (!during(act, t, at, at + 0.15f)) continue;
                    for (int k = 0; k < 25; k++) {
                        Vector3f p = tile(act, k, wave);
                        if (p != null) hits.add(new Hit.Rect(p.x, p.z, TILE / 2, TILE / 2, 0, 0, 2.4f));
                    }
                }
            }
            case "job" -> {
                int since = t - act.go - stage.warn();
                float r = 2.5f + (since % 46) * 0.38f;
                if (since >= 0 && r < 14) hits.add(ripple(act.origin.x, act.origin.z, r));
            }
            default -> {
            }
        }
    }

    /** The chequer is painted a wave at a time, or the whole floor would turn red. */
    @Override
    protected boolean unmarked(Hit hit) {
        return hit instanceof Hit.Rect;
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        if (act.kind.equals("quake")) inside(act.aim, ROAM);
    }

    @Override
    protected void begin(Act act, Frame f) {
        round++;
        points = new Tasks.WeakPoints();
        Vector3f target = prey().pos;
        float from = Math.hypot(target.x, target.z) < 0.5f ? 0 : (float) Math.atan2(target.x, target.z);
        for (int i = 0; i < count; i++) {
            float a = from + PI / count + TAU * i / count;
            where[i][0] = sin(a) * CRYSTALS;
            where[i][1] = cos(a) * CRYSTALS;
            left[i] = blows;
            // Fresh names each time, so a crystal from an earlier round cannot be punched
            names[i] = "crystal" + round + "_" + i;
            points.add(names[i], where[i][0], 1.1f, where[i][1], 0.8f, blows);
        }
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        points.declare(f);
        if (t % 6 == 0) {
            for (int i = 0; i < count; i++) {
                if (left[i] <= 0) continue;
                float k = (t % 30) / 30f;
                f.dust(0xB070FF, lerp(where[i][0], act.origin.x, k), lerp(1.4f, 2.8f, k),
                        lerp(where[i][1], act.origin.z, k), 3, 0.1f, 1.4f);
            }
        }
    }

    @Override
    protected boolean done() {
        for (int i = 0; i < count; i++) {
            if (left[i] > 0) return false;
        }
        return true;
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!points.strike(id, now)) return;
        for (int i = 0; i < count; i++) {
            if (!id.equals(names[i])) continue;
            left[i] = points.health(id);
            if (left[i] <= 0) stage.release(by);
        }
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        for (int i = 0; i < count; i++) {
            if (left[i] > 0) return points.coach(me, names[i], "Smash the crystal");
        }
        return Coach.NONE;
    }

    @Override
    protected Coach dodge(Act act, int t, Actor me) {
        if (!act.set || !act.kind.equals("flare") || seconds(act, t) > 2.6f) return super.dodge(act, t, me);
        Vector3f best = shelter(act, 0);
        for (int i = 1; i < 3; i++) {
            Vector3f spot = shelter(act, i);
            if (me.distanceXZ(spot.x, spot.z) < me.distanceXZ(best.x, best.z)) best = spot;
        }
        return Coach.run(best.x, best.z, "Get behind a boulder!");
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "slam" -> {
                Vector3f fists = fists(act);
                if (moment(act, t, 0.6f)) f.sound("block.stone.break", pos.x, 4, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.3f)) {
                    Lunar.impact(f, fists.x, fists.z, 2.5f);
                    burst(f, "CLOUD", fists.x, fists.z, 3, 14);
                }
                if (moment(act, t, 1.8f)) {
                    f.sound("block.amethyst_cluster.break", fists.x, 1, fists.z, 3f, 0.6f);
                    for (int i = 0; i < 3; i++) {
                        for (float d = 2; d < reach(fists, crack(act, i), YARD); d += 2) {
                            Vector3f p = ahead(fists, crack(act, i), d);
                            f.particle("CRIT", p.x, 0.5f, p.z, 5, 0.3f);
                        }
                    }
                }
            }
            case "flare" -> {
                if (moment(act, t, 0.1f)) f.notice("Its chest is charging: get behind a boulder!", 0xB266FF);
                if (moment(act, t, 0.6f)) f.sound("block.beacon.activate", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.6f)) f.sound("block.respawn_anchor.charge", pos.x, 3, pos.z, 3f, 0.6f);
                if (u < 2.4f && t % 4 == 0) f.particle("WITCH", pos.x, 2.8f, pos.z, 14, 1.4f);
                if (moment(act, t, 2.4f)) {
                    f.sound("entity.warden.sonic_boom", pos.x, 3, pos.z, 3f, 1.2f);
                    f.particle("FLASH", pos.x, 3.2f, pos.z, 1, 0);
                    for (int i = 0; i < 24; i++) {
                        float a = TAU * i / 24;
                        for (int d = 2; d <= 10; d += 4) {
                            f.particle("END_ROD", pos.x + sin(a) * d, 1.8f, pos.z + cos(a) * d, 1, 0.1f);
                        }
                    }
                }
            }
            case "quake" -> {
                for (int wave = 0; wave < 2; wave++) {
                    if (!moment(act, t, wave == 0 ? 1.1f : 1.9f)) continue;
                    f.sound("entity.generic.explode", act.aim.x, 0.5f, act.aim.z, 2f, 0.6f);
                    for (int k = 0; k < 25; k++) {
                        Vector3f p = tile(act, k, wave);
                        if (p != null) f.particle("CLOUD", p.x, 0.3f, p.z, 6, 0.7f);
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        for (Bone r : rocks) f.bone(r).hide();
        for (Bone c : crystals) f.bone(c).hide();
        for (Bone s : shards) f.bone(s).hide();
        if (act.set && act.kind.equals("flare")) {
            float up = clamp01((t - act.commit + 1) / 8f) * clamp01((act.end - t) / 6f);
            for (int i = 0; i < 3; i++) {
                Vector3f r = rock(act, i);
                Lunar.on(f, rocks[i]).at(r.x, 0, r.z).rotY(heading(act.origin, r)).scale(1, Math.max(0.1f, up), 1);
                if (u < 2.55f) {
                    Vector3f s = shelter(act, i);
                    loop(f, SAFE, s.x, s.z, 0.8f);
                }
            }
        }
        if (act.set && act.kind.equals("quake") && u < 2.05f) {
            int wave = u < 1.25f ? 0 : 1;
            for (int k = 0; k < 25; k++) {
                Vector3f p = tile(act, k, wave);
                if (p != null) strip(f, RED, p.x, p.z - TILE / 2, p.x, p.z + TILE / 2, TILE * 0.92f);
            }
        }
        if (act.set && act.kind.equals("slam") && u >= 1.8f && u < 2.5f) {
            Vector3f fists = fists(act);
            for (int i = 0; i < 3; i++) {
                float far = reach(fists, crack(act, i), YARD);
                for (int k = 0; k < 4; k++) {
                    Vector3f p = ahead(fists, crack(act, i), 1 + (far - 1) * (k + 0.5f) / 4);
                    Lunar.on(f, shards[i * 4 + k]).at(p.x, 0, p.z)
                            .scale(1, Math.max(0.05f, clamp01((2.5f - u) / 0.3f)), 1);
                }
            }
        }
        if (working(act, t)) {
            for (int i = 0; i < count; i++) {
                if (left[i] <= 0) continue;
                float big = 0.6f + 0.4f * left[i] / blows;
                Lunar.on(f, crystals[i]).at(where[i][0], 0, where[i][1]).rotY(t * 0.03f).scale(big);
            }
        }
    }
}
