package com.blockforge.chaoscraft.api.dodge;

import com.blockforge.chaoscraft.api.combat.DamageForAll;
import com.blockforge.chaoscraft.api.rig.Aura;
import com.blockforge.chaoscraft.api.rig.DodgeSpec;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** What debug mode says about an attack. */
class AttackFactsTest {

    /** A hit that always does the same. */
    private static DamageForAll.Range does(double damage) {
        return new DamageForAll.Range(damage, damage);
    }

    @Test
    void tellsWhatASimpleAttackDoes() {
        DodgeSpec spec = Aura.table(new Aura.Theme("block.bell.use", "block.anvil.land", "SMOKE", 0, 30, 30, 6),
                "Big Bell | BELL | SWELL | stone iron_block gold_block | 4 1").getFirst();
        Map<String, Double> now = new HashMap<>(spec.defaults());
        now.put("size", 1.5);
        now.put(Aura.EVERY, 10.0);
        assertEquals(List.of("SIMPLE ATTACK (damage radius)", "12.5 damage every 10 ticks (0.5 s)",
                        "Radius 6 blocks, stays 140 ticks (7 s)", "Comes after players at 3.4 blocks a second"),
                AttackFacts.of(spec, now, false, does(12.5)));
        now.put(Aura.CHASE, 0.0);
        assertEquals("Stands still", AttackFacts.of(spec, now, true, does(3)).getLast());
        assertEquals("10 to 30 damage every", AttackFacts.of(spec, now, false, new DamageForAll.Range(10, 30)).get(1).substring(0, 21));
    }

    @Test
    void tellsWhatADodgeAttackAsksForAndWhatWalkingOffDoes() {
        DodgeSpec spec = DodgeSpec.in(DodgeSpec.Category.DODGE, List.of(DodgeSpec.of("test", "Test", DodgeSpec.Kind.BLOCK,
                1, Set.of(DodgeSpec.Move.JUMP, DodgeSpec.Move.KEEP_MOVING), false, "Jump.", 20, 90, 18, () -> null))).getFirst();
        Map<String, Double> now = new HashMap<>(spec.defaults());
        assertEquals(List.of("DODGE ATTACK", "18% of health per hit", "Dodge: jump, keep moving",
                "If you walk off: it comes after you"), AttackFacts.of(spec, now, true, does(18)));
        now.put("keep-up", 2.0);
        now.put("aim-ahead", 20.0);
        List<String> lines = AttackFacts.of(spec, now, false, does(90));
        assertEquals("If you walk off: it cuts you off", lines.get(3));
        assertEquals("Aims 20 ticks (1 s) ahead of runners", lines.get(4));
    }
}