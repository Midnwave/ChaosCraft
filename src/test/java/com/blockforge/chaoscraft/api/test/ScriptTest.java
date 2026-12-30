package com.blockforge.chaoscraft.api.test;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ScriptTest {
    private final List<String> heard = new ArrayList<>();
    private int now;

    private int play(Script script) {
        int ticks = 1;
        now = 0;
        for (; script.tick(); ticks++) now++;
        return ticks;
    }

    @Test
    void thingsHappenOneAfterTheOther() {
        Script script = new Script(heard::add).then(() -> heard.add("a " + now)).pause(5).then(() -> heard.add("b " + now))
                .then(() -> heard.add("c " + now)).during(3, () -> heard.add("d " + now)).then(() -> heard.add("e " + now));
        play(script);
        assertEquals(List.of("a 0", "b 5", "c 5", "d 5", "d 6", "d 7", "e 8"), heard);
    }

    @Test
    void itWaitsForSomethingToBeSo() {
        play(new Script(heard::add).until(100, "never", () -> now == 7).then(() -> heard.add("so at " + now)));
        assertEquals(List.of("so at 7"), heard);
    }

    @Test
    void whatDoesNotComeAboutIsAProblemAndThePlayGoesOn() {
        play(new Script(heard::add).until(10, "too late", () -> false).then(() -> heard.add("on at " + now)).expect("wrong", () -> false).expect("fine", () -> true));
        assertEquals(List.of("too late", "on at 10", "wrong"), heard);
    }

    @Test
    void nothingToDoIsOverAtOnce() {
        assertEquals(1, play(new Script(heard::add)));
        assertTrue(heard.isEmpty());
    }
}
