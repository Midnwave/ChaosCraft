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
    /** From one of many to the next it takes about so long, in ticks. */
    private static final int WAY = 70;
    private static final UUID ONE = id(0), TWO = id(1), THREE = id(2);

    private final Targets targets = new Targets();
    private UUID last;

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

    /** It runs right past somebody, and is far away from them again whenever it makes up its mind. That is their turn all the same. */
    @Test
    void whoeverItRunsPastHasHadTheirTurn() {
        List<Choice> all = List.of(new Choice(ONE, 30, 0), new Choice(TWO, 40, 0), new Choice(THREE, 40, 0), new Choice(id(3), 40, 0));
        assertEquals(ONE, targets.pick(RULES, all, 1));
        targets.arrives(20);
        int turn = RULES.turn(all.size());
        targets.arrives(20 + turn / 2);
        assertEquals(ONE, targets.pick(RULES, all, 19 + turn));
        assertNotEquals(ONE, targets.pick(RULES, all, 20 + turn));
    }

    /** What the debug command tells about it. */
    @Test
    void itCountsForHowLong() {
        List<Choice> both = List.of(new Choice(ONE, 10, 0), new Choice(TWO, 90, 0));
        for (int age = 0; age <= 60; age++) targets.pick(RULES, both, age);
        assertEquals(60, targets.with(60));
        assertEquals(0, targets.alone(ONE));
        assertEquals(60, targets.alone(TWO));
        targets.rests(RULES, 60);
        assertEquals(0, targets.with(70));
    }

    @Test
    void afterARestItIsSomebodyElsesTurn() {
        List<Choice> both = List.of(new Choice(ONE, 10, 0), new Choice(TWO, 40, 0));
        assertEquals(ONE, targets.pick(RULES, both, 1));
        targets.rests(RULES, 400);
        assertEquals(TWO, targets.pick(RULES, both, 400));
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
    @ValueSource(ints = {2, 3, 4, 6, 12, 24})
    void everybodyGetsTheirTurn(int players) {
        double[] x = new double[players], z = new double[players];
        for (int i = 0; i < players; i++) {
            // As far from each other as the seeds in a sunflower
            double far = 90 * Math.sqrt((i + 0.5) / players), angle = i * Math.PI * (3 - Math.sqrt(5));
            x[i] = far * Math.cos(angle);
            z[i] = far * Math.sin(angle);
        }
        double atX = 60, atZ = 10;
        Map<UUID, Integer> near = new HashMap<>(), had = new HashMap<>();
        UUID last = null;
        int since = 0, longest = 0, alone = 0, waited = 0;
        for (int age = 0; age < 12_000; age++) {
            List<Choice> all = new ArrayList<>();
            for (int i = 0; i < players; i++) all.add(new Choice(id(i), Math.hypot(x[i] - atX, z[i] - atZ), 0));
            UUID now = targets.pick(RULES, all, age);
            assertNotNull(now);
            if (!now.equals(last)) since = age;
            last = now;
            had.put(now, age);
            longest = Math.max(longest, age - since);
            for (Choice one : all) {
                if (one.distance() <= Targets.WITH) near.put(one.id(), age);
                alone = Math.max(alone, age - near.getOrDefault(one.id(), 0));
                waited = Math.max(waited, age - had.getOrDefault(one.id(), 0));
            }
            int to = (int) now.getLeastSignificantBits();
            double far = Math.hypot(x[to] - atX, z[to] - atZ), step = far > 5 ? RUNS / far : 0;
            atX += (x[to] - atX) * step;
            atZ += (z[to] - atZ) * step;
        }
        assertTrue(longest <= RULES.longest(), "it stayed with somebody for " + longest / 20.0 + " seconds");
        // More than that it cannot do in a crowd: it is with each of the others for a while, and has to get to them
        int most = Math.max(RULES.alone(), (players - 1) * (Targets.LEAST + WAY)) + RULES.longest();
        assertTrue(alone <= most, "somebody was alone for " + alone / 20.0 + " seconds");
        assertTrue(waited <= most, "somebody had it after them again only after " + waited / 20.0 + " seconds");
    }

    /** Whoever hides far away, or deep down, is not safe because somebody else has waited for too long before it gets there. */
    @Test
    void itGetsThereBeforeItLeaves() {
        Rules rules = new Rules(500, 200, 200);
        int arrives = 300;
        for (int age = 0; age <= arrives + Targets.LEAST; age++) {
            UUID now = targets.pick(rules, List.of(new Choice(ONE, age < arrives ? 100 : 5, 0), new Choice(TWO, 200, 0)), age);
            assertEquals(age < arrives + Targets.LEAST ? ONE : TWO, now, "after " + age + " ticks");
        }
        assertTrue(targets.wasAlone());
        // But it does not try forever
        Targets others = new Targets();
        for (int age = 0; age <= rules.longest(); age++) {
            UUID now = others.pick(rules, List.of(new Choice(ONE, 100, 0), new Choice(TWO, 200, 0)), age);
            assertEquals(age < rules.longest() ? ONE : TWO, now, "after " + age + " ticks");
        }
    }

    /** When several have been alone for too long it takes whoever is closest, so that it does not only run back and forth. */
    @Test
    void theClosestOfThemComesFirst() {
        List<Choice> all = List.of(new Choice(ONE, 5, 0), new Choice(TWO, 200, 0), new Choice(THREE, 90, 0));
        UUID now = ONE;
        int age = 0;
        for (; now.equals(ONE) && age < 2000; age++) now = targets.pick(new Rules(500, 50, 0), all, age);
        assertEquals(THREE, now);
        assertTrue(targets.wasAlone());
    }

    /** With a crowd there is always somebody who has been alone for too long. The safest place is not right behind it because of that. */
    @Test
    void nobodyIsSafeBehindItInACrowd() {
        int most = 0, had = 0;
        for (int age = 0; age < 12_000; age++) {
            List<Choice> all = new ArrayList<>(List.of(new Choice(ONE, 20, 0)));
            // It gets to each of the others in no time, and they are far away again as soon as it is after somebody else
            for (int i = 1; i < 20; i++) all.add(new Choice(id(i), id(i).equals(last) ? 5 : 60, 0));
            last = targets.pick(RULES, all, age);
            if (ONE.equals(last)) had = age;
            most = Math.max(most, age - had);
        }
        assertTrue(most <= 3 * RULES.alone(), "somebody right behind it was safe for " + most / 20.0 + " seconds");
    }

    /** Between two runs through a crowd it takes those it does not get like that. */
    @Test
    void whoeverIsHardToGetComesFirst() {
        List<Choice> all = List.of(new Choice(ONE, 10, 0, true, 0), new Choice(TWO, 60, 0), new Choice(THREE, 90, 0));
        assertEquals(TWO, targets.pick(RULES, all, 1));
        // When they are all the same it is the closest one again
        assertEquals(ONE, new Targets().pick(RULES, List.of(new Choice(ONE, 10, 0, true, 0), new Choice(TWO, 60, 0, true, 0)), 1));
        // Also when somebody else has been alone for too long
        Targets others = new Targets();
        others.pick(RULES, List.of(new Choice(id(9), 1, 0), new Choice(ONE, 100, 0), new Choice(TWO, 100, 0)), 1);
        others.rests(RULES, 1);
        assertEquals(TWO, others.pick(RULES, all, RULES.alone() + 10));
    }

    /** Somebody on a tower is never run over, so they come before somebody closer it has only missed, and are not left before it gets there. */
    @Test
    void whoeverItNeverRunsOverComesFirst() {
        List<Choice> all = List.of(new Choice(ONE, 10, 0), new Choice(TWO, 90, 0, false, RULES.alone() - Rampage.NEVER));
        targets.passes(all, Rampage.NEVER);
        for (int age = Rampage.NEVER; age < Rampage.NEVER + 2 * Targets.LEAST; age++) assertEquals(TWO, targets.pick(RULES, all, age));
        assertTrue(targets.wasAlone());
        // But they are not the only ones it is ever after
        targets.rests(RULES, 1000);
        targets.passes(all, 1000 + Rampage.NEVER);
        assertEquals(ONE, targets.pick(RULES, all, 1000 + Rampage.NEVER));
    }

    /** Whoever is next has not lost their turn when it runs through all of them before that. */
    @Test
    void nobodyLosesTheirTurn() {
        List<Choice> all = List.of(new Choice(ONE, 5, 0), new Choice(TWO, 60, 0), new Choice(THREE, 70, 0));
        assertEquals(ONE, targets.pick(RULES, all, 0));
        int age = 0;
        while (!targets.isDone(RULES, all, age) && age < 10_000) age++;
        assertEquals(RULES.turn(3), age, 1);
        targets.rests(RULES, age);
        int later = RULES.alone() + 1;
        assertEquals(TWO, targets.pick(RULES, all, later));
        assertTrue(targets.wasAlone(), "they have not waited since it was after somebody else");
        // Whoever is out has had their turn as well
        assertTrue(targets.isDone(RULES, List.of(all.getFirst(), all.getLast()), later + 1));
    }

    @Test
    void whoeverWasHitIsNotAlone() {
        List<Choice> all = List.of(new Choice(ONE, 5, 0), new Choice(TWO, 60, 0), new Choice(THREE, 70, 0));
        for (int age = 0; age < RULES.alone(); age++) {
            targets.passes(all, age);
            if (age % 100 == 0) targets.got(TWO);
        }
        targets.rests(RULES, RULES.alone());
        // Two of them have waited for too long, and the one that is further away for longer
        assertEquals(THREE, targets.pick(new Rules(RULES.longest(), RULES.alone() / 2, 0), all.subList(1, 3), RULES.alone()));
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
