package com.blockforge.chaoscraft.modes.tutorial.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Vector3f;

import java.util.List;

/**
 * Oompah, the school band in one very round player. It blares a cone out of its sousaphone (step to the
 * side), stamps two beats across the floor (jump) and belly flops on to you (get out of the ring, then
 * jump the splash). Its lesson: it plays great fat notes at you; punch them back into the horn.
 * Times match the cc_tu_tuba_hippo model's animations.
 */
public class OompahHippo extends ClassBoss {
    private Bone[] first, second;
    private Bone note;

    // The note in the air, the one flying home, and where an unstopped one will land
    private Tasks.Volley flying, home;
    private int shootAt, shootAfter, landAt, waveAt, returned, played, homeUntil;
    private float landX, landZ;

    @Override
    public String model() {
        return "cc_tu_tuba_hippo";
    }

    @Override
    protected List<Move> moves() {
        return List.of(new Move("blare", 1.3f, 2.4f), new Move("oompah", 1.1f, 3.0f),
                new Move("bellyflop", 1.4f, 2.6f));
    }

    @Override
    protected float jobSeconds() {
        return 16;
    }

    @Override
    protected String task() {
        return "Punch its notes back into the horn!";
    }

    @Override
    protected void blocks() {
        first = waveBones("light_blue_concrete");
        second = waveBones("light_blue_concrete");
        note = bone();
        note.add(Props.box("black_concrete", 0, 0, 0, 0.9f, 0.7f, 0.6f).rotZ(0.35));
        note.add(Props.box("black_concrete", 0, 0, 0, 0.7f, 0.9f, 0.5f).rotZ(0.35));
        note.add(Props.box("black_concrete", 0.4f, 0.95f, 0, 0.14f, 1.7f, 0.14f));
        note.add(Props.box("purple_concrete", 0.75f, 1.6f, 0, 0.7f, 0.3f, 0.16f).rotZ(-0.35));
        note.parts.forEach(part -> part.glow(0x8040FF));
    }

    @Override
    protected Vector3f spot(Act act) {
        return switch (act.kind) {
            case "bellyflop" -> beside(7);
            case "job" -> super.spot(act);
            default -> beside(5);
        };
    }

    @Override
    protected void aimed(Act act) {
        if (!act.kind.equals("bellyflop")) return;
        if (act.aim.length() > 8.5f) act.aim.normalize().mul(8.5f);
        // Its belly comes down a little ahead of its feet
        act.at.set(ahead(act.aim, act.yaw + (float) Math.PI, 1.8f));
    }

    @Override
    protected void hazards(Act act, int t, float u, List<Hit> hits) {
        Vector3f o = act.origin;
        switch (act.kind) {
            case "blare" -> {
                if (during(act, t, 1.3f, 1.5f)) hits.add(wedge(o, act.yaw, 0.6f, 0, 9 * size, 0, 2.4f));
            }
            case "oompah" -> {
                wave(hits, o.x, o.z, u, 1.1f, 2.1f, 1.8f);
                wave(hits, o.x, o.z, u, 1.9f, 2.9f, 1.8f);
            }
            case "bellyflop" -> {
                if (during(act, t, 1.4f, 1.55f)) hits.add(new Hit.Circle(act.aim.x, act.aim.z, 3f * size, 0, 2.4f));
                wave(hits, act.aim.x, act.aim.z, u, 1.6f, 2.4f, 3.2f);
            }
            default -> {
            }
        }
    }

    @Override
    protected void attack(Act act, int t, float u, Frame f) {
        switch (act.kind) {
            case "blare" -> {
                if (moment(act, t, 0.4f)) f.sound("block.note_block.didgeridoo", pos.x, 4, pos.z, 3f, 0.5f);
                if (moment(act, t, 1.3f)) {
                    f.sound("event.raid.horn", pos.x, 4, pos.z, 2f, 1.3f);
                    for (float d = 2; d < 9; d += 1.4f) {
                        Vector3f at = ahead(act.origin, act.yaw, d);
                        f.particle("NOTE", at.x, 1.6f, at.z, 6, d * 0.2f);
                    }
                }
            }
            case "oompah" -> {
                if (moment(act, t, 1.1f) || moment(act, t, 1.9f)) {
                    f.sound("block.note_block.basedrum", pos.x, 0, pos.z, 3f, 0.6f);
                    f.sound("block.wood.fall", pos.x, 0, pos.z, 3f, 0.5f);
                    f.particle("NOTE", pos.x, 4, pos.z, 8, 1.2f);
                }
            }
            case "bellyflop" -> {
                pos.set(act.origin).lerp(act.at, smooth((u - 0.7f) / 0.7f));
                if (moment(act, t, 0.7f)) f.sound("block.note_block.didgeridoo", pos.x, 3, pos.z, 3f, 1.4f);
                if (moment(act, t, 1.4f)) {
                    f.sound("block.slime_block.fall", act.aim.x, 0, act.aim.z, 3f, 0.5f);
                    f.sound("entity.generic.splash", act.aim.x, 0, act.aim.z, 3f, 0.6f);
                    f.particle("CLOUD", act.aim.x, 0.3f, act.aim.z, 40, 2f);
                }
            }
            default -> {
            }
        }
    }

    // ---- the lesson: send the notes back ----

    @Override
    protected void begin(Act act, Frame f) {
        flying = null;
        home = null;
        returned = 0;
        played = 0;
        landAt = -1;
        waveAt = -1;
        shootAt = -1;
        shootAfter = now + 4;
    }

    @Override
    protected void work(Act act, int t, Frame f) {
        int flight = Math.max(30, Math.round(42 / speed));
        if (flying == null && shootAt < 0 && t >= shootAfter && t + ticks(0.45f) + flight < failAt(act)) {
            shootAt = t + ticks(0.45f);
            animate("note", t);
        }
        if (flying == null && shootAt >= 0 && t >= shootAt) launch(t, flight, f);
        if (flying != null && flying.update(f, t)) {
            // Nobody stopped it: it has just gone off where it landed
            f.sound("entity.generic.explode", landX, 1, landZ, 2f, 1.6f);
            f.particle("NOTE", landX, 1.2f, landZ, 20, 1.2f);
            flying = null;
            shootAt = -1;
            followUp(t);
        }
    }

    private void launch(int t, int flight, Frame f) {
        Vector3f bell = local(pos, yaw, -1.2f, 1.4f);
        Vector3f target = new Vector3f(stage.target.pos.x, 0, stage.target.pos.z);
        if (target.length() > 8.5f) target.normalize().mul(8.5f);
        landX = target.x;
        landZ = target.z;
        flying = new Tasks.Volley(bell.x, 4.4f, bell.z, landX, landZ, t, flight, 10000);
        landAt = t + flight;
        played++;
        replan();
        f.sound("block.note_block.cow_bell", bell.x, 4, bell.z, 3f, 0.8f);
        f.particle("NOTE", bell.x, 4.4f, bell.z, 10, 0.6f);
    }

    /** After a note: every other time, a drum beat rolls out before the next one. */
    private void followUp(int t) {
        if (played % 2 == 1) {
            waveAt = t + Math.max(30, ticks(1.1f));
            animate("oompah", waveAt - ticks(1.1f));
            shootAfter = waveAt + 14;
        } else {
            waveAt = -1;
            shootAfter = t + 8;
            animate(null, 0);
        }
        replan();
    }

    @Override
    protected void struck(String id, Actor by) {
        if (!id.equals(Tasks.Volley.ID) || flying == null || !flying.strike(now)) return;
        home = flying;
        // It is back in the horn in half the time it took to come
        homeUntil = now + Math.max(30, Math.round(42 / speed)) / 2;
        flying = null;
        shootAt = -1;
        landAt = -1;
        returned++;
        followUp(now);
    }

    @Override
    protected boolean done() {
        return returned >= Math.round(stage.option("notes"));
    }

    @Override
    protected boolean meet(Hit hit) {
        return hit instanceof Hit.Circle c && c.radius() == 1.6f;
    }

    @Override
    protected void jobHazards(Act act, int t, List<Hit> hits) {
        if (landAt >= 0 && t >= landAt && t < landAt + 3) hits.add(new Hit.Circle(landX, landZ, 1.6f, 0, 2.4f));
        if (waveAt >= 0) wave(hits, pos.x, pos.z, (t - waveAt) * speed / 20f, 0, 1.0f, 1.8f);
    }

    @Override
    protected Coach jobCoach(Act act, int t, Actor me) {
        if (flying == null) return Coach.NONE;
        return flying.coach(me, t, "Punch the note back!");
    }

    // ---- what is shown ----

    @Override
    protected void footprint(Act act, int t, List<Hit> out) {
        float u = seconds(act, t);
        switch (act.kind) {
            case "blare" -> {
                if (u < 1.5f) out.add(wedge(act.origin, act.yaw, 0.6f, 1.5f, 9 * size, 0, 2.4f));
            }
            case "oompah" -> {
                if (u < 1.9f) out.add(new Hit.Circle(act.origin.x, act.origin.z, 1.8f, 0, 0.55f));
            }
            case "bellyflop" -> {
                if (u < 1.55f) out.add(new Hit.Circle(act.aim.x, act.aim.z, 3f * size, 0, 2.4f));
            }
            case "job" -> {
                if (flying != null) out.add(new Hit.Circle(landX, landZ, 1.6f, 0, 2.4f));
                if (waveAt >= 0 && t < waveAt) out.add(new Hit.Circle(pos.x, pos.z, 1.8f, 0, 0.55f));
            }
            default -> {
            }
        }
    }

    @Override
    protected void pose(Act act, int t, Frame f) {
        float u = act.set ? seconds(act, t) : -99;
        boolean lesson = act.kind.equals("job") && t >= act.go;
        if (act.kind.equals("oompah") && act.set) {
            waveBlocks(f, first, act.origin.x, act.origin.z, u, 1.1f, 2.1f, 1.8f);
            waveBlocks(f, second, act.origin.x, act.origin.z, u, 1.9f, 2.9f, 1.8f);
        } else if (act.kind.equals("bellyflop") && act.set) {
            waveBlocks(f, first, act.aim.x, act.aim.z, u, 1.6f, 2.4f, 3.2f);
            waveBlocks(f, second, 0, 0, -99, 0, 0, 0);
        } else {
            float v = lesson && waveAt >= 0 && !finished(act) ? (t - waveAt) * speed / 20f : -99;
            waveBlocks(f, first, pos.x, pos.z, v, 0, 1.0f, 1.8f);
            waveBlocks(f, second, 0, 0, -99, 0, 0, 0);
        }
        Tasks.Volley shown = flying != null ? flying : t < homeUntil ? home : null;
        if (!lesson || shown == null) {
            f.bone(note).hide();
            return;
        }
        float[] at = shown.at(t);
        f.bone(note).at(at[0], at[1], at[2]).rotY(t * 0.2);
        if (t % 3 == 0) f.particle("NOTE", at[0], at[1], at[2], 1, 0.3f);
    }
}
