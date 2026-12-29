package com.blockforge.chaoscraft.modes.daybreak;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A house to build with /cc modes daybreak house, block by block. The files are made by
 * tools/daybreak/make_houses.py. x goes to the east and z to the south; as the sun moves from east to west,
 * a house is always built the way it is drawn, with its door in the south.
 *
 * <p>It uses no server types, so it can be tested on its own.
 *
 * @param startX where the feet of a player inside it are, counted from its lowest corner
 * @param ground the layer that takes the place of the ground
 * @param spare  what its innermost walls are made of, to repair them with
 * @param layers from the bottom up: rows from north to south, each from west to east
 */
record HousePlan(String name, String title, String about, int startX, int startY, int startZ, int ground, String spare,
                 Map<Character, String> kinds, List<List<String>> layers) {
    static final List<String> NAMES = List.of("bunker", "pyramid", "keep", "longhouse", "cottage", "citadel");
    static final String AIR = "air";
    private static final char LEFT_ALONE = '~';

    static HousePlan load(String name) throws IOException {
        try (InputStream in = HousePlan.class.getResourceAsStream("/daybreak/houses/" + name + ".txt")) {
            if (in == null) throw new IOException("there is no house called " + name);
            return read(name, new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)).lines().toList());
        }
    }

    static HousePlan read(String name, List<String> lines) throws IOException {
        Map<String, String> head = new HashMap<>();
        Map<Character, String> kinds = new HashMap<>(Map.of('.', AIR));
        List<List<String>> layers = new ArrayList<>();
        int part = 0;
        for (String line : lines) {
            if (line.isBlank()) {
                part++;
            } else if (line.startsWith("layer ")) {
                layers.add(new ArrayList<>());
            } else if (!layers.isEmpty()) {
                layers.getLast().add(line);
            } else if (part == 0) {
                int space = line.indexOf(' ');
                head.put(line.substring(0, space), line.substring(space + 1));
            } else {
                kinds.put(line.charAt(0), line.substring(2));
            }
        }
        for (String needed : List.of("title", "about", "start", "ground", "spare")) {
            if (!head.containsKey(needed)) throw new IOException(name + " does not say its " + needed);
        }
        if (layers.isEmpty()) throw new IOException(name + " has no layers");
        int deep = layers.getFirst().size(), wide = layers.getFirst().getFirst().length();
        for (List<String> layer : layers) {
            if (layer.size() != deep || layer.stream().anyMatch(row -> row.length() != wide)) {
                throw new IOException(name + " has layers of different sizes");
            }
        }
        String[] start = head.get("start").split(" ");
        return new HousePlan(name, head.get("title"), head.get("about"), Integer.parseInt(start[0]), Integer.parseInt(start[1]),
                Integer.parseInt(start[2]), Integer.parseInt(head.get("ground")), head.get("spare"), kinds, layers);
    }

    int wide() {
        return layers.getFirst().getFirst().length();
    }

    int high() {
        return layers.size();
    }

    int deep() {
        return layers.getFirst().size();
    }

    /** The block there in words, {@link #AIR}, or null where whatever is there stays. */
    String at(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= wide() || y >= high() || z >= deep()) return null;
        char kind = layers.get(y).get(z).charAt(x);
        return kind == LEFT_ALONE ? null : kinds.get(kind);
    }
}