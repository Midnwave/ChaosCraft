package com.blockforge.chaoscraft.api.hud;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class DeckTest {

    @Test
    void eachComesOnceBeforeAnyComesAgain() {
        List<String> cards = List.of("a", "b", "c", "d", "e");
        for (int seed = 0; seed < 50; seed++) {
            Deck<String> deck = new Deck<>(cards, new Random(seed));
            String last = "";
            for (int round = 0; round < 20; round++) {
                Set<String> drawn = new HashSet<>();
                for (int i = 0; i < cards.size(); i++) {
                    String card = deck.draw("none");
                    assertNotEquals(last, card, "never twice in a row");
                    assertTrue(drawn.add(card));
                    last = card;
                }
                assertEquals(Set.copyOf(cards), drawn);
            }
        }
    }

    @Test
    void oneCardOrNoneIsFineToo() {
        Deck<String> one = new Deck<>(List.of("a", "a"), new Random(1));
        for (int i = 0; i < 5; i++) assertEquals("a", one.draw("none"));
        assertEquals("none", new Deck<>(List.<String>of(), new Random(1)).draw("none"));
    }
}
