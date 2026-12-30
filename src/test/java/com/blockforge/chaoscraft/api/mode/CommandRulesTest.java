package com.blockforge.chaoscraft.api.mode;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CommandRulesTest {
    private static final List<String> FEW = List.of("msg", "r", "cc flashing");

    private static String refused(String typed, List<String> allowed) {
        return CommandRules.refused(typed, allowed, List.of("spawn"));
    }

    @Test
    void withoutAListOnlyTheBlockedOnesDoNotWork() {
        assertNull(refused("/home bed", List.of()));
        assertEquals("spawn", refused("/spawn", List.of()));
        assertEquals("spawn", refused("/Essentials:SPAWN now", List.of()));
    }

    @Test
    void withAListNothingElseWorks() {
        assertNull(refused("/msg somebody /home", FEW));
        assertNull(refused("/minecraft:msg somebody hi", FEW));
        assertEquals("home", refused("/home", FEW));
        assertEquals("msgs", refused("/msgs", FEW));
        assertEquals("tp", refused("/minecraft:tp 0 0 0", FEW));
    }

    @Test
    void onePartOfACommandCanBeAllowed() {
        assertNull(refused("/cc flashing off", FEW));
        assertNull(refused("/cc   Flashing", FEW));
        assertEquals("cc", refused("/cc modes bloodnight stop", FEW));
        assertEquals("cc", refused("/cc", FEW));
    }

    @Test
    void nothingTypedIsNothingRefused() {
        assertNull(refused("/", FEW));
        assertNull(refused("", FEW));
    }
}
