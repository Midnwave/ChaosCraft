package com.blockforge.chaoscraft.api.hud;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Where words can flash on the screen of a mode. The HUD's file has them at the same places. */
public final class WordPlaces {
    /** A place on the screen, in percent from the left and from the top. */
    public record Spot(int x, int y) {
        /** From its middle to the closer side of the screen. */
        public int room() {
            return Math.min(x, 100 - x);
        }
    }

    public static final List<Spot> SPOTS = List.of(new Spot(30, 30), new Spot(35, 70), new Spot(75, 30), new Spot(75, 70),
            new Spot(50, 50), new Spot(20, 50), new Spot(50, 80));
    /** How far words have to be above each other to not overlap. */
    private static final int APART = 20;

    private WordPlaces() {}

    /**
     * Somewhere a word fits, out of the way of those that are there already. What is too long for any place goes to the middle.
     *
     * @param width of the word, in percent of the screen
     * @param taken the numbers of the places that have a word
     */
    public static int find(double width, Set<Integer> taken, Random random) {
        List<Integer> fits = new ArrayList<>();
        int widest = 0, room = -1;
        for (int at = 0; at < SPOTS.size(); at++) {
            Spot spot = SPOTS.get(at);
            if (taken.stream().anyMatch(other -> Math.abs(SPOTS.get(other).y() - spot.y()) < APART)) continue;
            if (width / 2 <= spot.room()) fits.add(at);
            if (spot.room() > room) {
                room = spot.room();
                widest = at;
            }
        }
        return fits.isEmpty() ? widest : fits.get(random.nextInt(fits.size()));
    }
}
