package com.blockforge.chaoscraft.api.rig;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CleanseShrineTest {
    private static final CleanseShrine.Look LOOK = new CleanseShrine.Look("Test Shrine", "smooth_quartz",
            "quartz_pillar", "sea_lantern", "shroomlight", 0xFFFFFF, "END_ROD", "block.note_block.chime");

    /** Plays a shrine with a player standing this far out, and lists the ticks it released them on. */
    private static List<Integer> released(float out) {
        DodgeSpec spec = CleanseShrine.spec(LOOK, "Stand in it.");
        Actor player = new Sim(1).actor;
        player.pos.set(out, 0, 0);
        List<Integer> at = new ArrayList<>();
        int[] now = {0};
        Stage stage = new Stage(new Random(1), player, spec.defaults()) {
            @Override
            public void release(Actor actor) {
                at.add(now[0]);
            }
        };
        DodgeScript script = spec.script().get();
        script.init(stage);
        for (now[0] = 0; now[0] < script.duration(); now[0]++) script.frame(now[0]);
        return at;
    }

    @Test
    void standingInItTakesOneStackOffOnce() {
        assertEquals(List.of(CleanseShrine.HOLD - 1), released(0));
    }

    @Test
    void standingOutsideDoesNothing() {
        assertTrue(released(5).isEmpty());
    }

    @Test
    void itNeverHurts() {
        assertTrue(CleanseShrine.spec(LOOK, "Stand in it.").harmless());
    }
}
