package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * A runaway process behind a split mask, hunting whoever is most infected. It rakes three furrows and then
 * two between them, pours into the floor and bursts up under you where you must not look away, and forks into
 * three blasts. Its job: it hides among spinning masks, and a watched process cannot move. The one that stops
 * when you look at it is the real one: punch it.
 * Times match the cc_co_fork_daemon model's animations.
 */
public class ForkDaemon extends Strain {
    private static final float AT = 6, FURROW = 2.8f, BLAST = 2.4f, SIDE = 3.4f, SEEN = 0.35f;
    private static final int MASKS = 6;

    private final Bone[] masks = new Bone[MASKS], ghosts = new Bone[3];
    private final float[] spin = new float[MASKS];
    private final Vector3f[] copies = new Vector3f[3];
    private float base;
    private int count, real, found, nextLane, pickedAt, shuffledAt;
    private boolean watched;
    private Actor right, wrong;

    @Override
    public String model() {
        return "cc_co_fork_daemon";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("rake", 1.2f, 3.0f), new Move("vanish", 1.4f, 3.6f), new Move("fork", 1.4f, 3.2f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "A watched process can't move: punch the mask that stops when you look!";
    }

    @Override
    protected Actor prey() {
        return heaviest();
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "rake" -> beside(5);
            case "vanish", "fork" -> beside(6);
            default -> super.spot(act);
        };
    }

    @Override
    protected void dress() {
        for (int i = 0; i < MASKS; i++) face(masks[i] = bone(), "white_concrete", "magenta_concrete");
        for (int i = 0; i < 3; i++) face(ghosts[i] = bone(), "white_stained_glass", "magenta_stained_glass");
    }

    /** A mask of blocks, looking along +z. */
    private static void face(Bone bone, String skin, String crack) {
        bone.add(Glitch.box(skin, 0, 0, 0, 0.95f, 1.1f, 0.22f));
        bone.add(Glitch.box(skin, 0, -0.66f, 0, 0.6f, 0.26f, 0.2f));
        for (int side = -1; side <= 1; side += 2) {
            bone.add(Glitch.box("black_concrete", side * 0.23f, 0.14f, 0.13f, 0.26f, 0.12f, 0.05f));
            bone.add(Glitch.box(skin, side * 0.27f, 0.82f, 0, 0.14f, 0.55f, 0.14f));
        }
        bone.add(Glitch.box(crack, 0, 0.05f, 0.13f, 0.07f, 1.15f, 0.05f));
        // The back is plain, so you can see it turn
        bone.add(Glitch.box("purple_concrete", 0, 0, -0.16f, 0.7f, 0.85f, 0.12f));
    }

    // ---- moves ----

    @Override
    protected void plot(Act act) {
        Vector3f here = act.origin;
        switch (act.kind) {
            case "rake" -> {
                strike(act, 1.2f, 1.35f, furrow(here, act.yaw, -FURROW), furrow(here, act.yaw, 0),
                        furrow(here, act.yaw, FURROW));
                later(act, 2.0f, 2.15f, 1.35f, furrow(here, act.yaw, -FURROW / 2), furrow(here, act.yaw, FURROW / 2));
            }
            case "vanish" -> {
                act.at.set(inside(new Vector3f(act.aim), 10));
                strike(act, 1.4f, 1.55f, circle(act.at, 2.8f * size));
                plan(when(act, 2.2f), Math.max(5, ticks(0.4f)),
                        new Hit.Unseen(act.at.x, act.at.z, 0, 0, YARD + 2));
                roll(act, 2.8f, act.at.x, act.at.z, 1.5f, 8, 9);
            }
            case "fork" -> {
                float way = stage.random.nextBoolean() ? SIDE : -SIDE;
                copies[0] = new Vector3f(act.aim);
                copies[1] = local(act.aim, act.yaw, way, 0);
                copies[2] = local(act.aim, act.yaw, -way, 0);
                strike(act, 1.4f, 1.55f, circle(copies[0], BLAST * size));
                later(act, 1.8f, 1.95f, -1, circle(copies[1], BLAST * size));
                later(act, 2.2f, 2.35f, 1.4f, circle(copies[2], BLAST * size));
            }
            default -> {
            }
        }
    }

    private static Hit furrow(Vector3f from, float facing, float aside) {
        Vector3f a = local(from, facing, aside, 0.5f), b = local(from, facing, aside, 11);
        return new Hit.Lane(a.x, a.z, b.x, b.z, 1.2f, 0, FULL);
    }

    @Override
    protected void perform(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "rake" -> {
                if (moment(act, t, 0.4f)) f.sound("entity.vex.charge", pos.x, 3, pos.z, 3f, 0.6f);
                if (moment(act, t, 1.2f) || moment(act, t, 2.0f)) {
                    f.sound("entity.player.attack.sweep", pos.x, 1, pos.z, 3f, 0.6f);
                    f.sound("block.respawn_anchor.deplete", pos.x, 1, pos.z, 2f, 1.6f);
                    for (Hit hit : at(t)) {
                        if (!(hit instanceof Hit.Lane l)) continue;
                        for (float k = 0; k <= 1; k += 0.1f) {
                            f.particle("CRIT", lerp(l.x1(), l.x2(), k), 0.4f, lerp(l.z1(), l.z2(), k), 4, 0.25f);
                        }
                    }
                }
            }
            case "vanish" -> {
                if (moment(act, t, 0.4f)) {
                    f.sound("entity.enderman.teleport", pos.x, 2, pos.z, 3f, 0.5f);
                    f.notice("It's going under: watch it when it comes up!", 0x80FFFF);
                }
                // While it is under the floor it crosses to where it will come up
                if (u >= 0.95f && u < 1.4f) pos.set(act.at);
                if (u >= 0.9f && u < 1.4f && t % 2 == 0) f.particle("REVERSE_PORTAL", act.at.x, 0.3f, act.at.z, 16, 1.2f);
                if (moment(act, t, 1.4f)) {
                    f.sound("entity.generic.explode", act.at.x, 0, act.at.z, 1.5f, 1.4f);
                    f.sound("entity.vex.ambient", act.at.x, 2, act.at.z, 3f, 0.5f);
                    Glitch.burst(f, act.at.x, 0.6f, act.at.z, 1.8f);
                }
                if (moment(act, t, 1.5f)) f.notice("Don't take your eyes off it!", 0x80FFFF);
                // A column of light climbs it as the stare builds
                if (u >= 1.5f && u < 2.2f && t % 2 == 0) {
                    f.particle("END_ROD", act.at.x, 1 + 3.5f * (u - 1.5f), act.at.z, 5, 0.3f);
                }
                if (moment(act, t, 2.2f)) f.sound("entity.elder_guardian.curse", act.at.x, 3, act.at.z, 2f, 1.8f);
                if (u >= 2.2f && u < 2.6f) f.particle("END_ROD", act.at.x, 3.4f, act.at.z, 8, 0.7f);
            }
            case "fork" -> {
                if (moment(act, t, 0.5f)) f.sound("block.respawn_anchor.charge", pos.x, 3, pos.z, 3f, 1.2f);
                for (int i = 0; i < 3; i++) {
                    if (!moment(act, t, 1.4f + 0.4f * i)) continue;
                    f.sound("entity.generic.explode", copies[i].x, 0, copies[i].z, 1.2f, 1.5f);
                    f.sound("block.glass.break", copies[i].x, 1, copies[i].z, 3f, 0.6f);
                    Glitch.boom(f, copies[i].x, 0.6f, copies[i].z);
                }
            }
            default -> {
            }
        }
    }

    // ---- the masks ----

    private float x(int i) {
        return sin(base + 6.283f * i / count) * AT;
    }

    private float z(int i) {
        return cos(base + 6.283f * i / count) * AT;
    }

    private void shuffle(int t, Frame f) {
        base = stage.random.nextFloat() * 6.283f;
        real = stage.random.nextInt(count);
        shuffledAt = t;
        watched = false;
        for (int i = 0; i < count; i++) {
            spin[i] = stage.random.nextFloat() * 6.283f;
            f.particle("REVERSE_PORTAL", x(i), 1.4f, z(i), 14, 0.5f);
        }
        f.sound("entity.enderman.teleport", pos.x, 2, pos.z, 3f, 1.4f);
    }

    @Override
    protected void begin(Act act, Frame f) {
        count = Math.min(MASKS, Math.round(stage.option("masks")));
        found = 0;
        right = null;
        wrong = null;
        pickedAt = now - 20;
        nextLane = now + ticks(3.0f);
        shuffle(now, f);
        animate(null, 0);
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        if (wrong != null) {
            infect(f, wrong);
            f.notice("A copy! They move.", 0xFF4040);
            f.sound("entity.vex.death", wrong.pos.x, 1, wrong.pos.z, 3f, 0.6f);
            wrong = null;
            shuffle(t, f);
        }
        if (right != null) {
            stage.release(right);
            found++;
            right = null;
            f.notice("Caught it! " + found + " / " + wanted(), 0x60FF80);
            f.sound("entity.vex.hurt", x(real), 2, z(real), 3f, 0.7f);
            f.particle("FLASH", x(real), 1.4f, z(real), 1, 0);
            if (found >= wanted()) return;
            shuffle(t, f);
        }
        boolean seen = false;
        for (Actor actor : stage.actors) {
            seen |= actor.distanceXZ(x(real), z(real)) <= 12 && actor.looksAt(x(real), z(real), SEEN);
        }
        if (seen && !watched) f.sound("block.note_block.hat", x(real), 1, z(real), 2f, 0.6f);
        watched = seen;
        for (int i = 0; i < count; i++) {
            if (i != real || !watched) spin[i] += 0.28f;
        }
        if (t >= nextLane && t + lead() + 8 < failAt(act)) {
            Actor who = stage.actors.get(stage.random.nextInt(stage.actors.size()));
            float way = (float) Math.atan2(who.pos.x, who.pos.z);
            Vector3f end = ahead(new Vector3f(), way, YARD);
            Hit.Lane claw = new Hit.Lane(0, 0, end.x, end.z, 1.4f, 0, LOW);
            plan(t + lead(), 3, claw);
            mark(t, t + lead(), claw);
            f.sound("entity.vex.charge", pos.x, 2, pos.z, 2f, 1.2f);
            nextLane = t + Math.max(lead() + 14, ticks(3.0f));
        }
        for (Hit hit : at(t)) {
            if (hit instanceof Hit.Lane l) {
                for (float k = 0; k <= 1; k += 0.1f) {
                    f.particle("CRIT", lerp(l.x1(), l.x2(), k), 0.3f, lerp(l.z1(), l.z2(), k), 4, 0.2f);
                }
            }
        }
    }

    @Override
    protected void struck(String id, Actor by) {
        if (now - pickedAt < 10 || now - shuffledAt < 6 || right != null || wrong != null) return;
        for (int i = 0; i < count; i++) {
            if (!id.equals("mask" + i)) continue;
            pickedAt = now;
            if (i == real) right = by;
            else wrong = by;
        }
    }

    private int wanted() {
        return Math.round(stage.option("rounds"));
    }

    @Override
    protected boolean done() {
        return found >= wanted();
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        float mx = x(real), mz = z(real);
        float share = (AT - 2.0f) / AT;
        Coach go = Coach.run(mx * share, mz * share, "Look for the one that stops").lookingAt(mx, mz);
        return me.distanceXZ(mx, mz) <= 3.4f && watched ? go.striking("mask" + real) : go;
    }

    @Override
    protected void pose(Act act, int t, boolean job, Frame f) {
        for (int i = 0; i < MASKS; i++) {
            if (!job || i >= count) {
                f.bone(masks[i]).hide();
                continue;
            }
            float turn = spin[i];
            if (i == real && watched) {
                Actor who = stage.target;
                for (Actor actor : stage.actors) {
                    if (actor.looksAt(x(i), z(i), SEEN)) who = actor;
                }
                turn = (float) Math.atan2(who.pos.x - x(i), who.pos.z - z(i));
            }
            Glitch.pose(f, masks[i]).at(x(i), 1.5f + 0.18f * sin(t * 0.12 + i * 2), z(i)).rotY(turn);
            f.target("mask" + i, x(i), 1.5f, z(i), 0.7f);
        }
        float u = act.kind.equals("fork") && t >= act.go ? seconds(act, t) : -1;
        for (int i = 0; i < 3; i++) {
            float bursts = 1.4f + 0.4f * i;
            if (u >= 0.8f && u < bursts + 0.15f) {
                float grown = 0.5f + 1.1f * clamp01((u - 0.8f) / (bursts - 0.8f));
                Glitch.pose(f, ghosts[i]).at(copies[i].x, 2, copies[i].z).rotY(t * 0.5 + i).scale(grown, grown, grown);
            } else {
                f.bone(ghosts[i]).hide();
            }
        }
    }
}
