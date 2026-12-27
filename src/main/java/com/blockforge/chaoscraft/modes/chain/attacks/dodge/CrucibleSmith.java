package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * A forge built into a man. His hammer lands where you stand and throws a ring out (jump), his belly
 * breathes fire at head height across the yard (sneak) and his ladle flings slag. When he stokes himself
 * he pelts you with slag balls: punch three of them back into his open firebox.
 * Times match the cc_crucible_smith model's animations.
 */
public class CrucibleSmith extends JailBoss {
    private static final int NEEDED = 3, GLOBS = 3;

    private final Bone[] pools = new Bone[GLOBS];
    private Bone wave, catchRing;

    private Tasks.Volley volley;
    private Hit.Circle landing;
    private float landX, landZ;
    private int thrownAt, lands, sent, breathAt;
    private float breathWay;
    private final List<Hit> spent = new ArrayList<>();
    private int spentUntil;

    @Override
    public String model() {
        return "cc_crucible_smith";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("slam", 1.2f, 2.4f), new Move("breathe", 1.1f, 2.8f), new Move("pour", 1.3f, 2.4f));
    }

    @Override
    protected float jobSeconds() {
        return 22;
    }

    @Override
    protected String task() {
        return "Punch three slag balls back into his furnace!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < GLOBS; i++) {
            pools[i] = bone();
            pools[i].addAll(Shapes.ring("magma_block", 1.7f, 16, 0.14f, 0.1f, 0.06f));
            pools[i].add(Part.box("orange_stained_glass", 0, 0.05f, 0, 2.4f, 0.08f, 2.4f));
            pools[i].add(Part.box("shroomlight", 0, 0.08f, 0, 0.9f, 0.08f, 0.9f));
            pools[i].parts.forEach(Part::ghost);
        }
        wave = bone();
        wave.addAll(Shapes.ring("magma_block", 1, 36, 0.05f, 0.3f, 0.18f));
        wave.parts.forEach(Part::ghost);
        catchRing = bone();
        catchRing.addAll(Shapes.ring("orange_concrete", 1.5f, 16, 0.1f, 0.05f, 0.05f));
        catchRing.parts.forEach(Part::ghost);
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "slam" -> beside(3.6f);
            case "breathe" -> beside(6);
            case "pour" -> beside(7);
            default -> new Vector3f(0, 0, 0);
        };
    }

    @Override
    protected void commit(Act act) {
        super.commit(act);
        act.origin.set(pos);
    }

    /** Where each glob of a pour comes down: on you, and to either side. */
    private Vector3f glob(Act act, int i) {
        float side = (i == 0 ? 0 : i == 1 ? 3.4f : -3.4f);
        return new Vector3f(act.aim.x - cos(act.yaw) * side, 0, act.aim.z + sin(act.yaw) * side);
    }

    private float breathHeading(Act act, float u) {
        return act.yaw + lerp(-1.1f, 1.1f, clamp01((u - 1.1f) / 1.3f));
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        if (act.kind.equals("job")) {
            if (landing != null && t >= lands && t < lands + 5) hits.add(landing);
            if (breathAt > 0 && t >= breathAt && t < breathAt + 10) {
                hits.add(wedge(pos, breathWay, 0.5f, 0, 14, 1.5f, 3));
            }
            if (t < spentUntil) hits.addAll(spent);
            return;
        }
        Vector3f start = act.origin;
        switch (act.kind) {
            case "slam" -> {
                if (during(act, t, 1.2f, 1.35f)) {
                    hits.add(new Hit.Circle(act.aim.x, act.aim.z, 2.3f * size, 0, 2.6f));
                }
                if (u >= 1.35f && u <= 2.3f) {
                    hits.add(new Hit.Ring(act.aim.x, act.aim.z, (2.2f + (u - 1.35f) * 9) * size, 0.45f, 0, 0.6f));
                }
            }
            case "breathe" -> {
                if (u >= 1.1f && u <= 2.4f) {
                    float before = breathHeading(act, u - speed / 20), after = breathHeading(act, u);
                    hits.add(new Hit.Sector(start.x, start.z, 0, 13, before - 0.28f, after + 0.28f, 1.5f, 3));
                }
            }
            case "pour" -> {
                for (int i = 0; i < GLOBS; i++) {
                    float lands = 1.3f + i * 0.2f;
                    if (u >= lands && u < lands + 0.7f) {
                        Vector3f at = glob(act, i);
                        hits.add(new Hit.Circle(at.x, at.z, 1.8f * size, 0, 2.4f));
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
            case "slam" -> {
                if (moment(act, t, 0.6f)) f.sound("block.blastfurnace.fire_crackle", pos.x, 4, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.2f)) {
                    f.sound("item.mace.smash_ground_heavy", act.aim.x, 0, act.aim.z, 3f, 0.7f);
                    f.sound("block.anvil.land", act.aim.x, 0, act.aim.z, 3f, 0.6f);
                    f.particle("EXPLOSION", act.aim.x, 0.5f, act.aim.z, 6, 1.2f);
                    f.particle("LAVA", act.aim.x, 0.3f, act.aim.z, 30, 1.2f);
                }
            }
            case "breathe" -> {
                if (moment(act, t, 0.7f)) f.sound("item.firecharge.use", pos.x, 3, pos.z, 3f, 0.5f);
                if (u >= 1.1f && u <= 2.4f) {
                    float way = breathHeading(act, u);
                    for (float d = 1.5f; d < 11; d += 1.4f) {
                        Vector3f at = ahead(act.origin, way, d);
                        f.particle("FLAME", at.x, 2.1f, at.z, 5, 0.3f);
                    }
                    if (t % 5 == 0) f.sound("entity.blaze.shoot", pos.x, 3, pos.z, 2f, 0.6f);
                }
            }
            case "pour" -> {
                for (int i = 0; i < GLOBS; i++) {
                    float lands = 1.3f + i * 0.2f;
                    Vector3f at = glob(act, i);
                    float way = (u - (lands - 0.4f)) / 0.4f;
                    if (way >= 0 && way < 1) {
                        float x = lerp(pos.x, at.x, way), z = lerp(pos.z, at.z, way);
                        f.prop("glob" + i, "item:magma_block", x, 3 + 2.5f * sin(Math.PI * way) - 3 * way, z,
                                t * 0.4f, 2.4f);
                        f.particle("FLAME", x, 3 + 2.5f * sin(Math.PI * way) - 3 * way, z, 3, 0.2f);
                    }
                    if (moment(act, t, lands)) {
                        f.sound("item.bucket.empty_lava", at.x, 0, at.z, 3f, 0.7f);
                        f.particle("LAVA", at.x, 0.3f, at.z, 20, 0.9f);
                    }
                }
            }
            default -> {
            }
        }
    }

    // ---- punching it back ----

    @Override
    protected void begin(Act act, Frame f) {
        sent = 0;
        volley = null;
        landing = null;
        spent.clear();
        thrownAt = now + stage.warn();
        breathAt = 0;
    }

    /** A slag ball at the floor a few steps from him, on your side. */
    private void hurl() {
        float way = heading(pos, stage.target.pos);
        Vector3f catchAt = ahead(pos, way, 5.5f);
        landX = catchAt.x;
        landZ = catchAt.z;
        int flight = Math.max(30, Math.round(40 / speed));
        volley = new Tasks.Volley(pos.x + sin(way), 3.2f, pos.z + cos(way), landX, landZ, now, flight, 0);
        lands = now + flight;
        landing = new Hit.Circle(landX, landZ, 1.7f * size, 0, 2.4f);
        replan();
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (volley == null && t >= thrownAt && t + 40 < failAt(act)) hurl();
        // Now and then he breathes across the yard while you work
        if (breathAt <= 0 && t > act.go + 40 && (t - act.go) % Math.round(90 / speed) == 0) {
            breathAt = t + Math.max(24, stage.warn());
            breathWay = heading(pos, stage.target.pos);
            replan();
        }
        if (breathAt > 0) {
            if (t >= breathAt && t < breathAt + 10) {
                for (float d = 1.5f; d < 11; d += 1.4f) {
                    Vector3f at = ahead(pos, breathWay, d);
                    f.particle("FLAME", at.x, 2.1f, at.z, 6, 0.5f);
                }
                if (t == breathAt) f.sound("entity.blaze.shoot", pos.x, 3, pos.z, 3f, 0.5f);
            }
            if (t >= breathAt + 10) breathAt = 0;
        }
        if (volley == null) return;
        boolean landed = volley.update(f, t);
        int back = volley.returned();
        if (landed) {
            f.sound("entity.generic.explode", landX, 0, landZ, 2f, 0.9f);
            f.particle("LAVA", landX, 0.5f, landZ, 30, 1);
            spent.clear();
            spent.add(landing);
            spentUntil = lands + 5;
            volley = null;
            thrownAt = t + Math.round(14 / speed);
            return;
        }
        if (back > 0) {
            sent++;
            f.sound("entity.generic.explode", pos.x, 3, pos.z, 3f, 1.3f);
            f.particle("EXPLOSION", pos.x, 3, pos.z, 6, 0.6f);
            f.particle("FLAME", pos.x, 3, pos.z, 40, 1.2f);
            volley = null;
            thrownAt = t + Math.round(10 / speed);
            return;
        }
        float[] at = volley.at(t);
        f.prop("ball", "item:fire_charge", at[0], at[1], at[2], t * 0.3f, 3.2f);
        f.particle("FLAME", at[0], at[1], at[2], 4, 0.25f);
    }

    @Override
    protected void struck(String id, Actor by) {
        if (volley == null || !id.equals(Tasks.Volley.ID) || !volley.strike(now)) return;
        // A ball sent back never lands
        landing = null;
        replan();
    }

    @Override
    protected boolean meet(Hit hit) {
        return hit == landing;
    }

    @Override
    protected boolean done() {
        return sent >= NEEDED;
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (volley != null) return volley.coach(me, t, "Punch it back!");
        Vector3f ready = ahead(pos, heading(pos, me.pos), 5.5f);
        return Coach.run(ready.x, ready.z, "Get ready for the next one");
    }

    // ---- blocks ----

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        for (int i = 0; i < GLOBS; i++) {
            float lands = 1.3f + i * 0.2f;
            if (act.kind.equals("pour") && u >= lands && u < lands + 0.9f) {
                Vector3f at = glob(act, i);
                float fade = 1 - smooth((u - lands - 0.6f) / 0.3f);
                f.bone(pools[i]).at(at.x, 0, at.z).scale(size * fade, 1, size * fade);
            } else {
                f.bone(pools[i]).hide();
            }
        }
        if (act.kind.equals("slam") && u >= 1.35f && u <= 2.3f) {
            float r = (2.2f + (u - 1.35f) * 9) * size;
            f.bone(wave).at(act.aim.x, 0, act.aim.z).scale(r, 1, r);
        } else {
            f.bone(wave).hide();
        }
        if (volley != null && act.kind.equals("job") && !finished(act) && !volley.returning()) {
            f.bone(catchRing).at(landX, 0, landZ).rotY(t * 0.1);
        } else {
            f.bone(catchRing).hide();
        }
    }
}
