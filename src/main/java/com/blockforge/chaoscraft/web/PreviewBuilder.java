package com.blockforge.chaoscraft.web;

import com.blockforge.chaoscraft.api.rig.*;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * Plays an attack with a stand-in player and records what it looks like, for the panel's 3D view.
 * It uses the same scripts and hit checks as the game, so what is shown is what would happen.
 */
public final class PreviewBuilder {
    private PreviewBuilder() {}

    /** Ticks before the stand-in starts to react (0.4 seconds). */
    static final int REACTION = 8;
    private static final int MOST_TICKS = 900;

    /**
     * @param options the knobs to play it with
     * @param dodging follow the coach, or ignore the attack and see where it hurts
     */
    public static JsonObject build(DodgeSpec spec, Map<String, Double> options, long seed, boolean dodging) {
        List<Sim> players = new ArrayList<>();
        players.add(new Sim(1));
        DodgeScript script = spec.script().get();
        Stage stage = new Stage(new Random(seed), players.get(0).actor, options);
        if (spec.moves().contains(DodgeSpec.Move.TEAM)) {
            // Its own id, so that each of the two can be given its own job
            Sim partner = new Sim(2);
            partner.actor.pos.set(6, 0, 0);
            players.add(partner);
            stage.actors.add(partner.actor);
        }
        script.init(stage);
        Play play = new Play(script, script.immunityTicks());
        // Ignoring an attack that wants you frozen means carrying on walking
        boolean restless = !dodging && spec.moves().contains(DodgeSpec.Move.STAND_STILL);

        int ticks = Math.min(MOST_TICKS, script.duration());
        int every = ticks > 300 ? 2 : 1;

        JsonArray bones = new JsonArray();
        for (Bone bone : script.bones()) {
            JsonArray parts = new JsonArray();
            for (Part part : bone.parts) {
                JsonObject p = new JsonObject();
                p.addProperty("b", part.block);
                p.add("c", numbers(part.center.x, part.center.y, part.center.z));
                p.add("h", numbers(part.half.x, part.half.y, part.half.z));
                Quaternionf q = part.rot;
                p.add("q", numbers(q.x, q.y, q.z, q.w));
                if (!part.solid) p.addProperty("ghost", true);
                if (part.glow >= 0) p.addProperty("glow", part.glow);
                parts.add(p);
            }
            bones.add(parts);
        }
        ModelFilm model = script.model() == null ? null : ModelFilm.of(script.model());
        if (model != null) model.bones().forEach(bones::add);

        JsonArray frames = new JsonArray();
        JsonArray hitTicks = new JsonArray();
        boolean[] hurt = new boolean[players.size()];
        List<Actor> actors = players.stream().map(s -> s.actor).toList();
        String tip = "";
        Coach[] coaches = new Coach[players.size()];
        /* Floor blocks that look like something else for a while: where -> what and until when */
        Map<String, Frame.Ground> grounds = new LinkedHashMap<>();
        Map<String, Integer> groundUntil = new HashMap<>();
        // Outlines are only drawn every few ticks in game, so each set stays up until the next
        List<Frame.Warning> outlines = List.of();
        int outlinedAt = 0;

        // The picture stays put, so the stand-in is kept in it rather than cut off
        for (Sim player : players) player.alone = false;
        for (int t = 0; t < ticks; t++) {
            // The orrery needs something to point at
            stage.nextThreat = spec.harmless() ? (t / 90) * 2.1f % 6.28f - 3.14f : Float.NaN;
            for (int i = 0; i < players.size(); i++) {
                Sim player = players.get(i);
                Coach coach = Coach.NONE;
                if (t >= REACTION && dodging) coach = script.coach(t, player.actor);
                else if (t >= REACTION && restless) {
                    coach = Coach.go((float) (Math.cos(t * 0.15) * 1.5), (float) (Math.sin(t * 0.15) * 1.5), "");
                }
                coaches[i] = coach;
                player.apply(coach);
                if (i == 0 && !coach.tip().isEmpty()) tip = coach.tip();
            }
            Play.Step step = play.step(t, actors);
            for (int i = 0; i < players.size(); i++) players.get(i).after(step, coaches[i], script, t);
            if (!step.frame().warnings.isEmpty()) {
                outlines = step.frame().warnings;
                outlinedAt = t;
            }
            for (Frame.Ground ground : step.frame().grounds) {
                String where = Math.floor(ground.x()) + "," + Math.floor(ground.z());
                grounds.put(where, ground);
                groundUntil.put(where, t + ground.ticks());
            }
            for (Actor touched : step.touched()) {
                if (spec.harmless()) continue;
                hurt[actors.indexOf(touched)] = true;
                hitTicks.add(t);
            }
            if (t % every != 0) continue;

            JsonObject frame = new JsonObject();
            JsonArray states = new JsonArray();
            for (Bone bone : script.bones()) {
                Frame.State s = step.frame().bone(bone);
                if (!s.visible) {
                    states.add(0);
                    continue;
                }
                JsonArray state = numbers(s.pos.x, s.pos.y, s.pos.z,
                        s.rot.x, s.rot.y, s.rot.z, s.rot.w, s.scale.x, s.scale.y, s.scale.z);
                if (s.danger) state.add(1);
                states.add(state);
            }
            if (model != null) model.pose(step.frame().figure, t, states);
            frame.add("b", states);

            JsonArray standIns = new JsonArray();
            for (int i = 0; i < players.size(); i++) {
                Actor a = players.get(i).actor;
                standIns.add(numbers(a.pos.x, a.pos.y, a.pos.z, a.sneaking ? 1 : 0, hurt[i] ? 1 : 0,
                        (float) Math.atan2(a.facing.x, a.facing.z)));
                hurt[i] = false;
            }
            frame.add("a", standIns);

            if (!step.frame().hits.isEmpty()) {
                JsonArray hits = new JsonArray();
                for (Hit hit : step.frame().hits) hits.add(describe(hit));
                frame.add("h", hits);
            }
            JsonArray dots = new JsonArray();
            for (Frame.Cue cue : step.frame().cues) {
                if (cue.kind() == Frame.Cue.Kind.NOTICE || cue.kind() == Frame.Cue.Kind.SIGN
                        || cue.kind() == Frame.Cue.Kind.TALLY) {
                    tip = cue.key();
                    continue;
                }
                if (cue.kind() == Frame.Cue.Kind.SOUND) continue;
                int colour = cue.kind() == Frame.Cue.Kind.DUST ? cue.color() : particleColour(cue.key());
                JsonArray dot = numbers(cue.x(), cue.y(), cue.z(), Math.min(2, cue.spread()));
                dot.add(colour);
                dot.add(Math.min(24, cue.count()));
                dots.add(dot);
            }
            // Called-in mobs and things to punch are shown as bright puffs
            for (Frame.Summon summon : step.frame().summons) {
                JsonArray dot = numbers(summon.x(), summon.y() + 1, summon.z(), 0.6f);
                dot.add(0x7CFF6B);
                dot.add(20);
                dots.add(dot);
            }
            for (Frame.Target target : step.frame().targets) {
                JsonArray dot = numbers(target.x(), target.y(), target.z(), Math.min(1, target.radius()));
                dot.add(0xFFD84A);
                dot.add(6);
                dots.add(dot);
            }
            if (!dots.isEmpty()) frame.add("d", dots);
            if (!outlines.isEmpty() && t - outlinedAt < 6) {
                JsonArray warnings = new JsonArray();
                for (Frame.Warning warning : outlines) {
                    JsonObject w = new JsonObject();
                    w.addProperty("c", warning.color());
                    w.add("z", describe(warning.zone()));
                    warnings.add(w);
                }
                frame.add("w", warnings);
            }
            int now = t;
            grounds.keySet().removeIf(where -> groundUntil.get(where) <= now);
            if (!grounds.isEmpty()) {
                JsonArray floor = new JsonArray();
                grounds.values().stream().limit(400).forEach(ground -> {
                    JsonArray one = numbers((float) Math.floor(ground.x()), (float) Math.floor(ground.z()));
                    one.add(ground.block());
                    floor.add(one);
                });
                frame.add("g", floor);
            }
            if (!tip.isEmpty()) frame.addProperty("t", tip);
            frames.add(frame);
        }

        JsonObject result = new JsonObject();
        result.addProperty("id", spec.id());
        result.addProperty("name", spec.name());
        result.addProperty("howTo", spec.howTo());
        result.addProperty("every", every);
        result.addProperty("ticks", ticks);
        result.addProperty("warn", stage.warn());
        result.add("bones", bones);
        result.add("frames", frames);
        result.add("hitTicks", hitTicks);
        return result;
    }

    private static JsonArray describe(Hit hit) {
        JsonArray out = new JsonArray();
        switch (hit) {
            case Hit.Ring r -> {
                out.add("ring");
                for (float v : new float[]{r.x(), r.z(), r.radius(), r.width(), r.yMin(), r.yMax()}) out.add(round(v));
            }
            case Hit.Circle c -> {
                out.add("circle");
                for (float v : new float[]{c.x(), c.z(), c.radius(), c.yMin(), c.yMax()}) out.add(round(v));
            }
            case Hit.Sector s -> {
                out.add("sector");
                for (float v : new float[]{s.x(), s.z(), s.rMin(), s.rMax(), s.from(), s.to(), s.yMin(), s.yMax()}) {
                    out.add(round(v));
                }
            }
            case Hit.Lane l -> {
                out.add("lane");
                for (float v : new float[]{l.x1(), l.z1(), l.x2(), l.z2(), l.width(), l.yMin(), l.yMax()}) out.add(round(v));
            }
            case Hit.Rect r -> {
                out.add("rect");
                for (float v : new float[]{r.x(), r.z(), r.halfX(), r.halfZ(), r.yaw(), r.yMin(), r.yMax()}) out.add(round(v));
            }
            case Hit.Idle i -> {
                out.add("idle");
                for (float v : new float[]{i.x(), i.z(), i.radius()}) out.add(round(v));
            }
            case Hit.Stare s -> {
                out.add("stare");
                for (float v : new float[]{s.atX(), s.atZ(), s.x(), s.z(), s.radius()}) out.add(round(v));
            }
            case Hit.Unseen u -> {
                out.add("unseen");
                for (float v : new float[]{u.atX(), u.atZ(), u.x(), u.z(), u.radius()}) out.add(round(v));
            }
            case Hit.Motion m -> {
                out.add("motion");
                for (float v : new float[]{m.x(), m.z(), m.radius()}) out.add(round(v));
            }
            case Hit.Gaze g -> {
                out.add("gaze");
                Vector3f eye = g.eye();
                for (float v : new float[]{eye.x, eye.y, eye.z, g.x(), g.z(), g.radius()}) out.add(round(v));
            }
        }
        return out;
    }

    private static int particleColour(String name) {
        if (name.contains("FLAME") || name.contains("LAVA")) return 0xFF7A1A;
        if (name.contains("SMOKE") || name.contains("ASH") || name.contains("CLOUD")) return 0x777777;
        if (name.contains("SOUL")) return 0x5FD7E0;
        if (name.contains("PORTAL") || name.contains("WITCH")) return 0xB060E0;
        return 0xE8E2D0;
    }

    static JsonArray numbers(float... values) {
        JsonArray array = new JsonArray(values.length);
        for (float value : values) array.add(round(value));
        return array;
    }

    /** Three decimals, and whole numbers without ".0", to keep the file small. */
    private static Number round(float value) {
        double r = Math.round(value * 1000.0) / 1000.0;
        if (r == Math.rint(r)) return (long) r;
        return r;
    }
}
