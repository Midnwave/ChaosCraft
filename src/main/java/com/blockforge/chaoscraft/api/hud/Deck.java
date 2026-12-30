package com.blockforge.chaoscraft.api.hud;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Random;

/** Draws things like cards: in a random order, and each of them once before any comes again. */
public final class Deck<T> {
    private final List<T> cards;
    private final Random random;
    /** How many have not been drawn yet. They are at the front. */
    private int left;

    /** @param cards what is in it; the same thing twice still counts once */
    public Deck(List<T> cards, Random random) {
        this.cards = new ArrayList<>(new LinkedHashSet<>(cards));
        this.random = random;
        this.left = this.cards.size();
    }

    /** The next one, or this when there is nothing in it at all. */
    public T draw(T otherwise) {
        if (cards.isEmpty()) return otherwise;
        // The last one of a round is at the very front, and must not be the first of the next
        int skip = left == 0 && cards.size() > 1 ? 1 : 0;
        if (left == 0) left = cards.size();
        int pick = skip + random.nextInt(left - skip);
        T drawn = cards.get(pick);
        left--;
        cards.set(pick, cards.get(left));
        cards.set(left, drawn);
        return drawn;
    }
}
