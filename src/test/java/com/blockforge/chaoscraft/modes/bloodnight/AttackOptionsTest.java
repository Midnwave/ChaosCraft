package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.path.Toughness;
import com.blockforge.chaoscraft.api.test.GameBlocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** What can be changed about each attack on the panel. */
class AttackOptionsTest {
    private static List<GiantAttack> all;

    @BeforeAll
    static void load() {
        GameBlocks.load();
        all = Strikes.all(null);
    }

    @Test
    void everythingBeginsInsideItsLimitsAndSaysWhatItIs() {
        for (GiantAttack attack : all) {
            attack.getConfig().getOptions().forEach((name, option) -> {
                String what = attack.getConfig().getAttackId() + ": " + name;
                assertTrue(name.matches("[a-z]+(-[a-z]+)*"), what);
                assertTrue(option.min() < option.max(), what);
                assertTrue(option.value() >= option.min() && option.value() <= option.max(), what);
                assertFalse(option.label().isBlank(), what);
            });
        }
    }

    /** What staff have set for an attack counts for each time it comes. */
    @Test
    void whatIsSetCounts() {
        for (GiantAttack attack : all) {
            attack.getConfig().getOptions().forEach((name, option) -> attack.getConfig().setOption(name, option.max()));
            var next = attack.newInstance().getConfig();
            next.copyFrom(attack.getConfig());
            next.getOptions().forEach((name, option) -> assertEquals(option.max(), option.value(), attack.getConfig().getAttackId() + ": " + name));
        }
        // Everything else that looks at them here gets new ones
        assertNotEquals(all.getFirst().getConfig().getOptions().values().iterator().next().value(), Strikes.all(null).getFirst().getConfig().getOptions().values().iterator().next().value());
    }

    @Test
    void aBiggerHoleMayBeMoreWork() {
        Hole hole = new Hole(1.6, 30);
        assertEquals(30 * Toughness.STONE, hole.work(1.6));
        assertTrue(hole.work(1) < hole.work(1.6) && hole.work(1.6) < hole.work(3));
        assertTrue(hole.work(8) > 0, "it is not too much to be counted");
        assertEquals(List.of(), hole.tear(null, 0, 64, 0, 0, 1), "there is no hole at all");
    }
}