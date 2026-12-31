package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.modes.bloodnight.Targets.Choice;
import com.blockforge.chaoscraft.modes.bloodnight.Targets.Rules;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/** Whom the giant is after, with the settings as they are at first: 25 seconds for each, and nobody is alone for more than 45. */
class TargetsTest {
    private static final Rules RULES = new Rules(ticks(BloodSetting.TURN_MOST), ticks(BloodSetting.TURN_ALONE), ticks(BloodSetting.TURN_RESTS));
    /** It gets so far in a tick, in blocks. */
    private static final double RUNS = BloodSetting.RUNS.field().fallback() / 20;
    private static final UUID ONE = id(0), TWO = id(1), THREE = id(2);

    private final Targets targets = new Targets();

    private static int ticks(BloodSetting setting) {
        return (int) (setting.field().fallback() * 20);
    }

    private static UUID id(int of) {
        return new UUID(0, of);
    }

    @Test
    void itTakesTheClosestOne() {
        assertNull(targets.pick(RULES, List.of(), 1));
        assertEquals(TWO, targets.pick(RULES, List.of(new Choice(ONE, 80, 0), new Choice(TWO, 40, 0)), 2));
        assertFalse(targets.wasAlone());
    }

    /** Whoever got away from it before is worth a longer way. */
    @Test
    void itRemembersWhoGotAway() {
        assertEquals(ONE, targets.pick(RULES, List.of(new Choice(ONE, 60, 3), new Choice(TWO, 40, 0)), 1));
    }

    @Test
    void theLastOneIsNeverLeft() {
        for (int age = 0; age < 6000; age++) assertEquals(ONE, targets.pick(RULES, List.of(new Choice(ONE, 90, 0)), age));
    }

    @Test
    void whoeverIsGoneIsForgotten() {
        List<Choice> both = List.of(new Choice(ONE, 10, 0), new Choice(TWO, 40, 0));
        assertEquals(ONE, targets.pick(RULES, both, 1));
        assertEquals(TWO, targets.pick(RULES, both.subList(1, 2), 2));
        assertNull(targets.pick(RULES, List.of(), 3));
    }

    /** Somebody who comes much closer is worth it, but not right after it has made up its mind. */
    @Test
    void itTakesWhoeverRunsPastIt() {
        assertEquals(ONE, targets.pick(RULES, List.of(new Choice(ONE, 40, 0), new Choice(TWO, 60, 0)), 0));
        List<Choice> past = List.of(new Choice(ONE, 40, 0), new Choice(TWO, 10, 0));
        assertEquals(ONE, targets.pick(RULES, past, Targets.LEAST - 1));
        assertEquals(TWO, targets.pick(RULES, past, Targets.LEAST));
        // And it does not go back and forth between them
        for (int age = Targets.LEAST; age < Targets.LEAST + RULES.rests(); age++) assertEquals(TWO, targets.pick(RULES, List.of(new Choice(ONE, 5, 0), new Choice(TWO, 20, 0)), age));
    }

    /** Whoever stands next to it while it hunts somebody else is close to it all the time, but not safe from it. */
    @Test
    void nobodyCanJustStandNextToIt() {
        List<UUID> after = new ArrayList<>();
        List<Choice> both = List.of(new Choice(ONE, 4, 0), new Choice(TWO, 5, 0));
        for (int age = 0; age < 2400; age++) {
            UUID now = targets.pick(RULES, both, age);
            if (after.isEmpty() || !after.getLast().equals(now)) after.add(now);
        }
        assertTrue(after.size() >= 4, "it only ever went after " + after);
    }

    /** Players all over the place who stay there. It runs from one to the other in a straight line. */
    @ParameterizedTest
    @ValueSource(ints = {2, 3, 4, 6})
    void everybodyGetsTheirTurn(int players) {
        double[] x = new double[players], z = new double[players];
        for (int i = 0; i < players; i++) {
            x[i] = 90 * Math.cos(2 * Math.PI * i / players);
            z[i] = 90 * Math.sin(2 * Math.PI * i / players);
        }
        double atX = 60, atZ = 10;
        Map<UUID, Integer> near = new HashMap<>();
        UUID last = null;
        int since = 0, longest = 0, alone = 0;
        for (int age = 0; age < 12_000; age++) {
            List<Choice> all = new ArrayList<>();
            for (int i = 0; i < players; i++) all.add(new Choice(id(i), Math.hypot(x[i] - atX, z[i] - atZ), 0));
            UUID now = targets.pick(RULES, all, age);
            assertNotNull(now);
            if (!now.equals(last)) since = age;
            last = now;
            longest = Math.max(longest, age - since);
            for (Choice one : all) {
                if (one.distance() <= Targets.WITH) near.put(one.id(), age);
                alone = Math.max(alone, age - near.getOrDefault(one.id(), 0));
            }
            int to = (int) now.getLeastSignificantBits();
            double far = Math.hypot(x[to] - atX, z[to] - atZ), step = far > 5 ? RUNS / far : 0;
            atX += (x[to] - atX) * step;
            atZ += (z[to] - atZ) * step;
        }
        assertTrue(longest <= RULES.longest(), "it stayed with somebody for " + longest / 20.0 + " seconds");
        // More than that it cannot do when there are so many, as it also has to get there
        int most = Math.max(RULES.alone(), (players - 1) * Targets.LEAST) + players * 220;
        assertTrue(alone <= most, "somebody was alone for " + alone / 20.0 + " seconds");
    }

    @Test
    void itKnowsWhoWasLeftAlone() {
        UUID now = null;
        // Somebody far away, and two others next to each other, so that it never has a reason to go there but this one
        List<Choice> all = List.of(new Choice(ONE, 6, 3), new Choice(TWO, 8, 3), new Choice(THREE, 400, 0));
        int age = 0;
        while (!THREE.equals(now) && age < RULES.alone() + 200) now = targets.pick(RULES, all, age++);
        assertEquals(THREE, now, "it never came for whoever was far away");
        assertTrue(age <= RULES.alone() + 2, "it came after " + age / 20.0 + " seconds");
    }
}
