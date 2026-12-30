package com.blockforge.chaoscraft.api.hud;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;

/**
 * Words that jump about on the screen: every few ticks each place shows another one out of a list, and never two places
 * the same. The HUD asks for them from its own threads, so what is shown is only ever swapped as a whole.
 */
public final class Flicker {
    private final List<String> words;
    private final int every;
    private final Random random;
    private int left;
    private int frozen;
    private volatile String[] shown;

    /**
     * @param words  what to pick from; a word that is in it more than once still counts once
     * @param every  ticks until the next ones
     * @param places how many are shown at the same time; those without a word are empty
     */
    public Flicker(List<String> words, int every, int places, Random random) {
        this.words = new ArrayList<>(new LinkedHashSet<>(words));
        this.every = Math.max(1, every);
        this.random = random;
        this.shown = new String[places];
        Arrays.fill(shown, "");
        next();
    }

    /** Once a tick. */
    public void tick() {
        if (frozen > 0) {
            if (--frozen == 0) next();
            return;
        }
        if (--left <= 0) next();
    }

    private void next() {
        left = every;
        String[] before = shown, now = new String[before.length];
        for (int place = 0; place < now.length; place++) {
            int from = words.size() - place;
            if (from <= 0) {
                now[place] = "";
                continue;
            }
            int pick = random.nextInt(from);
            // Another one than before, or it would look as if it had missed a turn
            if (from > 1 && words.get(pick).equals(before[place])) pick = (pick + 1) % from;
            now[place] = words.get(pick);
            // Those taken go to the end, out of the way of the next pick
            words.set(pick, words.get(from - 1));
            words.set(from - 1, now[place]);
        }
        shown = now;
    }

    /** What a place shows, from 0. Any thread may ask. */
    public String at(int place) {
        String[] now = shown;
        return place < 0 || place >= now.length ? "" : now[place];
    }

    /** Shows only this word everywhere for a while, then goes on by itself. */
    public void freeze(String word, int ticks) {
        String[] now = new String[shown.length];
        Arrays.fill(now, word);
        shown = now;
        frozen = Math.max(1, ticks);
    }

    /** Goes on at once. */
    public void thaw() {
        if (frozen == 0) return;
        frozen = 0;
        next();
    }
}