package com.blockforge.chaoscraft.modes.bloodnight;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * What the giant can do: how long each of its animations is, when what can be heard in it, and where it hits. That is
 * written down together with its model, so the two always agree.
 */
final class GiantMoves {
    /** What its model is called in ModelEngine. */
    static final String MODEL = "cc_bn_giant";
    private static final String SHEET = "/models/bloodnight/" + MODEL + ".timing.json";
    /** Seconds from one animation to the next. */
    static final double FADE = 0.2;

    /** Each of them is an animation with the same name. */
    enum Pose {
        IDLE(1), WATCH(1), WALK(1), RUN(1), HUNT(1), CROUCH(1), FLAT(0.4), BURROW(0), CLIMB(0), TEAR(0.6), LEAP(0.4), SPAWN(0), EMERGE(0), ROAR(1), TAP(0), REACH(0.3), DEATH(0),
        SWIPE(0), STOMP(0), SWAT(0), SNATCH(0), SNAP(0), SLAM(0.3), LUNGE(0), THROW(0.3), DROP(0), RAKE(1);

        /** How far it can turn its head in it: 1 is as far as its neck lets it, 0 not at all. */
        final double looks;

        Pose(double looks) {
            this.looks = looks;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
        }

        /** Seconds it takes to get from one animation to this one. What it comes out of the ground or through a ceiling with has nothing before it. */
        double fade() {
            return this == EMERGE || this == DROP ? 0 : FADE;
        }

        /** The one an animation is for, or null when nothing uses that yet. */
        static Pose of(Move move) {
            for (Pose pose : values()) if (pose.id().equals(move.name)) return pose;
            return null;
        }
    }

    /** Something that can be heard, so many seconds into it and so many blocks from the middle between its feet. */
    record Cue(double at, String name, double right, double up, double ahead) {}

    /**
     * One animation.
     *
     * @param length how long it is, in seconds
     * @param loops  it goes on and on
     * @param speed  how fast it goes over the ground in it, in blocks a second, or 0 when it stays where it is
     */
    record Move(String name, double length, boolean loops, double speed, List<Cue> cues, List<Blow> blows) {
        /** One in which it does not hit anything. */
        Move(String name, double length, boolean loops, double speed, List<Cue> cues) {
            this(name, length, loops, speed, cues, List.of());
        }

        /** When something can be heard in it for the first time, in seconds, or 0 when it cannot. */
        double when(String cue) {
            return cues.stream().filter(one -> one.name.equals(cue)).mapToDouble(Cue::at).min().orElse(0);
        }

        /** The last moment in which it hits somebody, in seconds. When it never does that is its end. */
        double hits() {
            return blows.stream().mapToDouble(Blow::to).max().orElse(length);
        }

        /** What can be heard between two moments. Goes on at the start when it loops. */
        List<Cue> between(double from, double to) {
            return cues.stream().filter(cue -> cue.at >= from && cue.at < to || loops && cue.at + length >= from && cue.at + length < to).toList();
        }
    }

    private GiantMoves() {}

    static Map<Pose, Move> read() {
        Map<String, Move> all = readAll();
        Map<Pose, Move> moves = new EnumMap<>(Pose.class);
        for (Pose pose : Pose.values()) {
            Move move = all.get(pose.id());
            if (move == null) throw new IllegalStateException("The giant has no animation called " + pose.id());
            moves.put(pose, move);
        }
        return moves;
    }

    /** Also those that nothing uses yet. */
    static Map<String, Move> readAll() {
        try (InputStream in = GiantMoves.class.getResourceAsStream(SHEET)) {
            if (in == null) throw new IOException(SHEET + " is not in the jar");
            return read(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, Move> read(Reader sheet) {
        Map<String, Move> moves = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> one : JsonParser.parseReader(sheet).getAsJsonObject().getAsJsonObject("animations").entrySet()) {
            JsonObject move = one.getValue().getAsJsonObject();
            List<Cue> cues = new ArrayList<>();
            JsonArray heard = move.getAsJsonArray("cues");
            if (heard != null) {
                for (JsonElement each : heard) {
                    JsonObject cue = each.getAsJsonObject();
                    cues.add(new Cue(cue.get("at").getAsDouble(), cue.get("name").getAsString(), cue.get("x").getAsDouble(), cue.get("y").getAsDouble(), cue.get("z").getAsDouble()));
                }
            }
            List<Blow> blows = new ArrayList<>();
            JsonArray hits = move.getAsJsonArray("hits");
            if (hits != null) for (JsonElement each : hits) blows.add(blow(each.getAsJsonObject()));
            double speed = move.has("speed") ? move.get("speed").getAsDouble() : 0;
            moves.put(one.getKey(), new Move(one.getKey(), move.get("length").getAsDouble(), move.get("loop").getAsBoolean(), speed, List.copyOf(cues), List.copyOf(blows)));
        }
        return moves;
    }

    private static Blow blow(JsonObject hit) {
        ToDoubleFunction<String> of = name -> hit.get(name).getAsDouble();
        double x = of.applyAsDouble("x"), z = of.applyAsDouble("z");
        String type = hit.get("type").getAsString();
        Blow.Area area = switch (type) {
            case "circle" -> Blow.circle(x, z, of.applyAsDouble("r"));
            case "lane" -> Blow.lane(x, z, of.applyAsDouble("length"), of.applyAsDouble("width"));
            case "sector" -> Blow.sector(x, z, of.applyAsDouble("rMin"), of.applyAsDouble("rMax"), of.applyAsDouble("angleFrom"), of.applyAsDouble("angleTo"), hit.get("sweep").getAsBoolean());
            default -> throw new IllegalStateException("The giant cannot hit in a " + type);
        };
        return new Blow(of.applyAsDouble("from"), of.applyAsDouble("to"), of.applyAsDouble("yMin"), of.applyAsDouble("yMax"), area);
    }
}
