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

/**
 * What the giant can do: how long each of its animations is, and when what can be heard in it. That is written down
 * together with its model, so the two always agree.
 */
final class GiantMoves {
    /** What its model is called in ModelEngine. */
    static final String MODEL = "cc_bn_giant";
    private static final String SHEET = "/models/bloodnight/" + MODEL + ".timing.json";

    /** Each of them is an animation with the same name. */
    enum Pose {
        IDLE(1), WATCH(1), WALK(1), RUN(1), HUNT(1), CROUCH(1), FLAT(0.4), BURROW(0), CLIMB(0), TEAR(0.6), LEAP(0.4), SPAWN(0), EMERGE(0), ROAR(1), TAP(0), REACH(0.3), DEATH(0);

        /** How far it can turn its head in it: 1 is as far as its neck lets it, 0 not at all. */
        final double looks;

        Pose(double looks) {
            this.looks = looks;
        }

        String id() {
            return name().toLowerCase(Locale.ROOT);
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
    record Move(String name, double length, boolean loops, double speed, List<Cue> cues) {
        /** When something can be heard in it for the first time, in seconds, or 0 when it cannot. */
        double when(String cue) {
            return cues.stream().filter(one -> one.name.equals(cue)).mapToDouble(Cue::at).min().orElse(0);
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
            double speed = move.has("speed") ? move.get("speed").getAsDouble() : 0;
            moves.put(one.getKey(), new Move(one.getKey(), move.get("length").getAsDouble(), move.get("loop").getAsBoolean(), speed, List.copyOf(cues)));
        }
        return moves;
    }
}
