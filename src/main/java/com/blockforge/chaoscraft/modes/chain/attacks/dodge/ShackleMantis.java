package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * The Shackle Mantis. It slashes to both sides and stabs the middle, leaps on to where you stood, shears
 * high one way and low the other, and fixes you with a stare that takes anything that moves. Its trick: it
 * wears an iron on each ankle. Cut all four, but stand stock still every time it looks round. Times match
 * the cc_shackle_mantis model.
 */
public class ShackleMantis extends Fiend {
    private final Bone[] irons = new Bone[4];
    private Bone leftEye, rightEye;
    private Tasks.WeakPoints points;

    /** Ankles, as blocks to its right and ahead of it. */
    private static final float[][] ANKLES = {{1.6f, 0.8f}, {-1.6f, 0.8f}, {1.6f, -1.6f}, {-1.6f, -1.6f}};

    @Override
    public String model() {
        return "cc_shackle_mantis";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("scythe", 1.2f, 3.0f), new Move("leap", 1.3f, 3.0f), new Move("stare", 1.5f, 3.0f),
                new Move("shear", 1.2f, 3.0f));
    }

    @Override
    protected float jobSeconds() {
        return 18;
    }

    @Override
    protected String task() {
        return "Cut the four irons off its ankles. Freeze when it looks!";
    }

    @Override
    protected void blocks() {
        for (int i = 0; i < irons.length; i++) {
            irons[i] = bone();
            irons[i].add(Part.box("redstone_block", 0, 0, 0, 0.36f, 0.36f, 0.36f).ghost());
            irons[i].add(Part.box("iron_block", 0, 0, 0, 0.66f, 0.14f, 0.14f).ghost());
            irons[i].add(Part.box("iron_block", 0, 0, 0, 0.14f, 0.14f, 0.66f).ghost());
        }
        leftEye = bone();
        rightEye = bone();
        for (Bone eye : new Bone[]{leftEye, rightEye}) {
            for (Part part : Shapes.orb("verdant_froglight", 0.34f)) eye.add(part.ghost());
        }
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "scythe" -> beside(4.5f);
            case "job" -> beside(7);
            default -> beside(5);
        };
    }

    // ---- the moves ----

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "scythe" -> {
                if (moment(act, t, 0.5f)) f.sound("item.trident.return", pos.x, 3, pos.z, 4f, 0.5f);
                for (float at : new float[]{1.2f, 2.0f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 4f, 0.5f);
                    f.sound("block.anvil.place", pos.x, 0, pos.z, 3f, 1.2f);
                    float[] headings = at < 1.5f ? new float[]{-0.45f, 0.45f} : new float[]{0};
                    for (float heading : headings) {
                        for (float d = 2; d <= 9; d += 1.2f) {
                            Vector3f v = ahead(act.origin, act.yaw + heading, d);
                            f.particle("SWEEP_ATTACK", v.x, 0.8f, v.z, 1, 0.1f);
                        }
                    }
                }
            }
            case "leap" -> {
                float s = clamp01((u - 0.85f) / 0.45f);
                pos.set(act.origin).lerp(act.aim, s);
                height = 3.4f * sin(3.14159f * s);
                if (moment(act, t, 0.85f)) f.sound("entity.spider.ambient", pos.x, 2, pos.z, 4f, 0.5f);
                if (moment(act, t, 1.3f)) {
                    f.sound("block.anvil.land", pos.x, 0, pos.z, 4f, 0.6f);
                    burst(f, "LARGE_SMOKE", pos.x, pos.z, 2.4f, 24);
                }
                if (moment(act, t, 1.8f)) f.sound("entity.ravager.stunned", pos.x, 0, pos.z, 4f, 0.7f);
            }
            case "stare" -> {
                if (moment(act, t, 0.4f)) f.notice("It's looking for movement: get ready to freeze!", 0x80FF60);
                if (moment(act, t, 0.6f)) f.sound("entity.spider.ambient", pos.x, 3, pos.z, 4f, 1.6f);
                if (moment(act, t, 1.5f)) f.sound("block.beacon.activate", pos.x, 3, pos.z, 4f, 0.6f);
                if (moment(act, t, 2.3f)) f.sound("block.beacon.deactivate", pos.x, 3, pos.z, 4f, 0.6f);
            }
            case "shear" -> {
                if (moment(act, t, 0.4f)) f.notice("High first, then low: duck, then jump!", 0xC080FF);
                for (float at : new float[]{1.2f, 2.2f}) {
                    if (!moment(act, t, at)) continue;
                    f.sound("entity.player.attack.sweep", pos.x, 2, pos.z, 4f, at < 2 ? 0.8f : 0.5f);
                    for (float a = -1.4f; a <= 1.41f; a += 0.35f) {
                        Vector3f v = ahead(act.origin, act.yaw + a, 5);
                        f.particle("SWEEP_ATTACK", v.x, at < 2 ? 2 : 0.3f, v.z, 1, 0.1f);
                    }
                }
            }
            default -> {
            }
        }
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        switch (act.kind) {
            case "scythe" -> {
                if (u >= 1.2f && u < 1.4f) {
                    hits.add(lane(act.origin, act.yaw - 0.45f, 1, 9, 1.2f));
                    hits.add(lane(act.origin, act.yaw + 0.45f, 1, 9, 1.2f));
                }
                if (u >= 2.0f && u < 2.2f) hits.add(lane(act.origin, act.yaw, 1, 10, 1.6f));
            }
            case "leap" -> {
                if (u >= 1.3f && u < 1.5f) hits.add(spotHit(act.aim.x, act.aim.z, 2.6f));
                float r = 2.6f + (u - 1.8f) * 8;
                if (u >= 1.8f && r <= 11) hits.add(ripple(act.aim.x, act.aim.z, r));
            }
            case "stare" -> {
                if (u >= 1.5f && u < 2.3f) hits.add(new Hit.Motion(act.origin.x, act.origin.z, 16));
            }
            case "shear" -> {
                if (u >= 1.2f && u < 1.4f) hits.add(wedge(act.origin, act.yaw, 1.6f, 0, 7, 1.55f, 3));
                if (u >= 2.2f && u < 2.4f) hits.add(wedge(act.origin, act.yaw, 1.6f, 0, 7, 0, 0.55f));
            }
            case "job" -> {
                if (watching(act, t)) hits.add(new Hit.Motion(act.origin.x, act.origin.z, 20));
            }
            default -> {
            }
        }
    }

    // ---- the job: the four irons ----

    /** Ticks into a round of looking away that it looks back. */
    private int away() {
        return Math.max(ticks(2.6f), stage.warn() + ticks(0.5f));
    }

    private int round(Act act, int t) {
        return (t - act.go) % (away() + ticks(1.2f));
    }

    private boolean watching(Act act, int t) {
        if (t < act.go) return false;
        int at = round(act, t);
        return at >= away() && at < away() + ticks(0.8f);
    }

    @Override
    protected void begin(Act act, Frame f) {
        points = new Tasks.WeakPoints();
        for (int i = 0; i < ANKLES.length; i++) {
            Vector3f at = local(pos, yaw, ANKLES[i][0], ANKLES[i][1]);
            points.add("iron" + i, at.x, 0.8f, at.z, 0.65f, 2);
        }
    }

    @Override
    protected void jobFacing(Act act, int t) {
        // It stands its ground: the ankles stay where they are
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        points.declare(f);
        if (t < act.go) return;
        int at = round(act, t);
        if (at == away() - ticks(0.8f)) {
            animate("watch", t);
            f.notice("It's turning to look: freeze!", 0x80FF60);
            f.sound("entity.spider.ambient", pos.x, 3, pos.z, 4f, 1.7f);
        }
        if (at == away()) f.sound("block.beacon.activate", pos.x, 3, pos.z, 4f, 0.6f);
        if (at == away() + ticks(0.8f)) {
            animate(null, t);
            f.sound("block.beacon.deactivate", pos.x, 3, pos.z, 4f, 0.6f);
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (points.strike(id, now)) chime = points.broken(id) ? 2 : 1;
    }

    private int chime;

    @Override
    protected boolean done() {
        return points.allBroken();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        return points.coach(me, "Cut the irons while it looks away");
    }

    @Override
    public Coach coach(int t, Actor me) {
        Act act = act(t);
        if (act.kind.equals("job") && act.set && t >= act.go && t < failAt(act) && !finished(act)) {
            // Nothing else is dangerous meanwhile, so it is cut and freeze
            for (int k = 0; k <= 4; k++) if (watching(act, t + k)) return Coach.NONE;
            return jobCoach(act, t, me);
        }
        return super.coach(t, me);
    }

    // ---- looks ----

    @Override
    protected void footfall(int t, Frame f) {
        if (t % 5 == 0) f.sound("entity.spider.step", pos.x, 0, pos.z, 4f, 0.6f);
    }

    @Override
    protected void arrive(Act act, int t, Frame f) {
        if (moment(act, t, 0.5f)) f.sound("block.gravel.break", pos.x, 0, pos.z, 4f, 0.5f);
        if (moment(act, t, 1.5f)) {
            f.sound("entity.spider.ambient", pos.x, 3, pos.z, 4f, 0.5f);
            f.sound("item.trident.return", pos.x, 3, pos.z, 4f, 0.5f);
        }
    }

    @Override
    protected void pose(Act act, int t, float u, Frame f) {
        boolean asking = act.kind.equals("job") && working(act, t);
        for (int i = 0; i < irons.length; i++) {
            Frame.State iron = f.bone(irons[i]);
            if (!asking || points.broken("iron" + i)) {
                iron.hide();
                continue;
            }
            Vector3f at = local(pos, yaw, ANKLES[i][0], ANKLES[i][1]);
            iron.at(at.x, 0.85f, at.z).rotY(t * 0.15f + i).scale(points.health("iron" + i) > 1 ? 1 : 0.65f);
        }
        // Its eyes blaze while it is looking
        boolean looking = asking && watching(act, t)
                || act.kind.equals("stare") && act.set && u >= 1.5f && u < 2.3f;
        Frame.State left = f.bone(leftEye), right = f.bone(rightEye);
        if (!looking) {
            left.hide();
            right.hide();
        } else {
            Vector3f a = local(pos, yaw, -0.62f, 1.05f), b = local(pos, yaw, 0.62f, 1.05f);
            float big = 1 + 0.18f * sin(t * 1.3f);
            left.at(a.x, 4.0f + height, a.z).scale(big);
            right.at(b.x, 4.0f + height, b.z).scale(big);
        }
        if (chime != 0) {
            f.sound(chime == 2 ? "block.chain.break" : "block.anvil.place", pos.x, 1, pos.z, 4f, chime == 2 ? 0.7f : 1.5f);
            chime = 0;
        }
        // Painted while it winds up, so there is time to read it
        if (act.kind.equals("shear") && act.set && u >= 0 && u < 2.2f) {
            int colour = u < 1.4f ? DUCK : HOP;
            for (float side : new float[]{-1.6f, 0, 1.6f}) {
                Vector3f end = ahead(act.origin, act.yaw + side, 7);
                strip(f, colour, act.origin.x, act.origin.z, end.x, end.z, 0.4f);
            }
        }
    }

    @Override
    protected boolean unmarked(Hit hit) {
        return hit instanceof Hit.Sector;
    }

    @Override
    protected int[] stripCount() {
        return new int[]{8, 3, 3, 0};
    }
}
