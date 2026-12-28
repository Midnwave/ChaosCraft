package com.blockforge.chaoscraft.api.rig;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

/** The simple attacks: they stay, and hurt within a radius, again and again. */
class AuraTest {

    private static final Aura.Theme THEME = new Aura.Theme("block.bell.use", "block.anvil.land", "SMOKE", 0xFF0000,
            30, 30, 6);

    private static DodgeSpec one(String arrival) {
        return Aura.table(THEME, "Big Bell | BELL | " + arrival + " | stone iron_block gold_block | 4 1").getFirst();
    }

    /** The ticks on which somebody standing still, this far from the middle, is hurt. */
    private static List<Integer> hits(DodgeSpec spec, Map<String, Double> changes, float away) {
        Map<String, Double> options = new HashMap<>(spec.defaults());
        options.putAll(changes);
        Sim sim = new Sim(1);
        DodgeScript script = spec.script().get();
        script.init(new Stage(new Random(1), sim.actor, options));
        Play play = new Play(script, script.immunityTicks());
        List<Integer> ticks = new ArrayList<>();
        for (int t = 0; t < script.duration(); t++) {
            if (t == 1) sim.actor.pos.x = away;
            if (!play.step(t, List.of(sim.actor)).touched().isEmpty()) ticks.add(t);
        }
        return ticks;
    }

    @Test
    void hurtsEverySoManyTicksForAsLongAsItStays() {
        List<Integer> ticks = hits(one("DROP"), Map.of(Aura.EVERY, 10.0, Aura.LASTS, 100.0), 0);
        assertEquals(10, ticks.size(), ticks.toString());
        for (int i = 1; i < ticks.size(); i++) assertEquals(10, ticks.get(i) - ticks.get(i - 1));
    }

    @Test
    void onlyHurtsWithinItsRadius() {
        for (double radius : new double[]{2, 5, 12}) {
            Map<String, Double> wide = Map.of(Aura.RADIUS, radius);
            assertFalse(hits(one("ERUPT"), wide, (float) radius - 0.1f).isEmpty(), "inside " + radius);
            assertTrue(hits(one("ERUPT"), wide, (float) radius + Actor.RADIUS + 0.1f).isEmpty(), "outside " + radius);
        }
    }

    @Test
    void aSecondInsideCostsTheSameHoweverOftenItHurts() {
        for (String arrival : new String[]{"DROP", "ERUPT", "SWELL", "SLAM", "SPIN"}) {
            Map<String, Double> settings = one(arrival).defaults();
            assertEquals(30, settings.get("damage") * 20 / settings.get(Aura.EVERY), 1, arrival);
        }
    }

    @Test
    void someComeAfterYouAndSomeStandStill() {
        // Just too far away for one that stays where it is
        assertTrue(hits(one("DROP"), Map.of(), 6).isEmpty());
        assertFalse(hits(one("SPIN"), Map.of(), 6).isEmpty());
        assertTrue(hits(one("SPIN"), Map.of(Aura.CHASE, 0.0), 6).isEmpty());
    }

    @Test
    void goesAtOnceWhenAskedToMakeRoom() {
        DodgeSpec spec = one("DROP");
        Sim sim = new Sim(1);
        DodgeScript script = spec.script().get();
        script.init(new Stage(new Random(1), sim.actor, spec.defaults()));
        Play play = new Play(script, script.immunityTicks());
        int leaving = script.engagedTicks();
        for (int t = 0; t < leaving; t++) play.step(t, List.of(sim.actor));
        int rest = script.leave();
        assertTrue(rest > 0 && rest <= 20);
        for (int t = leaving; t < leaving + rest; t++) {
            assertTrue(play.step(t, List.of(sim.actor)).touched().isEmpty(), "hurts while it leaves");
        }
    }

    @Test
    void everyModeHasFortyWithTheirOwnDamageRadiusAndTicks() {
        Catalogs.all().forEach((mode, specs) -> {
            List<DodgeSpec> simple = specs.stream().filter(s -> s.category() == DodgeSpec.Category.CLASSIC).toList();
            assertEquals(40, simple.size(), mode);
            for (DodgeSpec spec : simple) {
                assertTrue(spec.defaults().keySet().containsAll(Aura.MAIN), mode + " " + spec.id());
                assertTrue(spec.defaults().get("damage") > 0, mode + " " + spec.id());
            }
        });
    }
}