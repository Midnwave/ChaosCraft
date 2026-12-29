package com.blockforge.chaoscraft.api.terrain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static com.blockforge.chaoscraft.api.terrain.StaleChunks.Spot;
import static org.junit.jupiter.api.Assertions.*;

class StaleChunksTest {

    @Test
    void onlyChunksAroundAPlayerAreToldBlockByBlock() {
        StaleChunks stale = new StaleChunks();
        stale.viewers(List.of(new Spot(10, -4)), 2);
        assertTrue(stale.watched(10, -4));
        assertTrue(stale.watched(12, -6));
        assertFalse(stale.watched(13, -4));
        assertFalse(stale.watched(10, -1));

        stale.viewers(List.of(), 2);
        assertFalse(stale.watched(10, -4), "nobody there to watch it");

        stale.viewers(List.of(), -1);
        assertTrue(stale.watched(500, 500), "switched off: everything is told");
    }

    @Test
    void theRestAreSentLongestWaitingFirstAndOnlyOnce() {
        StaleChunks stale = new StaleChunks();
        stale.viewers(List.of(), 2);
        stale.mark(1, 1);
        stale.mark(2, 2);
        stale.mark(1, 1);
        stale.mark(3, 3);

        assertEquals(List.of(new Spot(1, 1), new Spot(2, 2)), stale.due(6, 2));
        assertEquals(List.of(new Spot(3, 3)), stale.due(6, 2));
        assertTrue(stale.isEmpty());
    }

    @Test
    void aChunkSomeoneComesNearIsSentBeforeItsTurn() {
        StaleChunks stale = new StaleChunks();
        stale.viewers(List.of(), 1);
        stale.mark(0, 0);
        stale.mark(5, 5);
        stale.mark(9, 9);

        stale.viewers(List.of(new Spot(9, 8)), 1);
        assertEquals(List.of(new Spot(9, 9), new Spot(0, 0)), stale.due(6, 1));
    }

    @Test
    void theNearestCanComeFirst() {
        StaleChunks stale = new StaleChunks();
        stale.viewers(List.of(new Spot(0, 0), new Spot(100, 0)), 1);
        for (int x : new int[]{30, 8, 95, 1, 20}) stale.mark(x, 0);
        assertEquals(List.of(new Spot(1, 0), new Spot(95, 0), new Spot(8, 0)), stale.nearest(4, 2));
        assertEquals(List.of(new Spot(20, 0), new Spot(30, 0)), stale.nearest(4, 5));
        assertTrue(stale.isEmpty());

        stale.viewers(List.of(), 1);
        stale.mark(3, 3);
        stale.mark(1, 1);
        assertEquals(List.of(new Spot(3, 3)), stale.nearest(4, 1), "with nobody there it goes by age");
    }
}
