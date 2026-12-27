package com.blockforge.chaoscraft.api.rig;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertTrue;

class DodgerTest {
    /** A fast ring is past you one tick later, so this tick's sweep is the only chance to see it. */
    @Test
    void jumpsARingThatPassesOnThisVeryTick() {
        Dodger dodger = new Dodger(t -> List.of(new Hit.Ring(0, 0, t * 2f, 0.2f, 0, 0.5f)), 20);
        Actor me = new Actor(new UUID(0, 1));
        me.pos.set(0, 0, 3);

        // At tick 2 the ring goes from 2 blocks out to 4, straight through a player standing at 3
        assertTrue(dodger.coach(2, me, null).jump());
    }
}
